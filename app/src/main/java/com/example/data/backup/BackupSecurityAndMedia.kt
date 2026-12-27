package com.example.data.backup

import android.content.Context
import android.util.Base64
import com.example.data.DailyEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM + PBKDF2WithHmacSHA256 encryption for exported Dayleaf backups.
 */
object BackupCrypto {
    private const val FORMAT_MARKER = "DAYLEAF_ENCRYPTED_V1"
    private const val KDF_ALGO = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    fun isEncryptedEnvelope(rawContent: String): Boolean {
        val trimmed = rawContent.trim()
        if (!trimmed.startsWith("{")) return false
        return runCatching {
            val obj = JSONObject(trimmed)
            obj.optString("dayleafBackupFormat", "") == FORMAT_MARKER &&
                obj.has("ciphertextB64") &&
                obj.has("saltB64") &&
                obj.has("ivB64")
        }.getOrDefault(false)
    }

    fun encrypt(plainJson: String, passphrase: String): String {
        val cleanPass = passphrase.trim()
        require(cleanPass.length >= 4) { "Passphrase must be at least 4 characters." }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveKey(cleanPass, salt, ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        return JSONObject().apply {
            put("appId", "dayleaf")
            put("dayleafBackupFormat", FORMAT_MARKER)
            put("kdf", KDF_ALGO)
            put("iterations", ITERATIONS)
            put("saltB64", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("ivB64", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ciphertextB64", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }.toString(2)
    }

    fun decrypt(envelopeJson: String, passphrase: String): String {
        val cleanPass = passphrase.trim()
        require(cleanPass.isNotEmpty()) { "Enter your backup passphrase to unlock this file." }
        val obj = JSONObject(envelopeJson)
        require(obj.optString("dayleafBackupFormat") == FORMAT_MARKER) {
            "Unrecognized encrypted Dayleaf backup format."
        }
        val iterations = obj.optInt("iterations", ITERATIONS).coerceIn(10_000, 500_000)
        val salt = Base64.decode(obj.getString("saltB64"), Base64.DEFAULT)
        val iv = Base64.decode(obj.getString("ivB64"), Base64.DEFAULT)
        val ciphertext = Base64.decode(obj.getString("ciphertextB64"), Base64.DEFAULT)
        val key = deriveKey(cleanPass, salt, iterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = try {
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            throw IllegalArgumentException("Incorrect passphrase or corrupted encrypted backup.")
        }
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(KDF_ALGO)
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}

data class MediaBundleReport(
    val bundledCount: Int = 0,
    val skippedCount: Int = 0
)

/**
 * Bundles and restores photo memories (`memories/`) and voice memos (`voice_memos/`)
 * safely inside Dayleaf backups, and writes automatic pre-restore safety copies.
 */
object BackupMediaBundler {
    private val ALLOWED_PREFIXES = listOf("memories/", "voice_memos/")
    private const val MAX_SINGLE_MEDIA_BYTES = 4 * 1024 * 1024 // 4 MB per file
    private const val MAX_TOTAL_MEDIA_BYTES = 40 * 1024 * 1024 // 40 MB combined media
    private const val SAFETY_BACKUP_DIR = "safety_backups"
    private const val MAX_SAFETY_COPIES = 3

    suspend fun attachMediaToBackupJson(
        context: Context,
        rawBackupJson: String,
        entries: List<DailyEntry>
    ): Pair<String, MediaBundleReport> = withContext(Dispatchers.IO) {
        val root = JSONObject(rawBackupJson)
        val paths = linkedSetOf<String>()
        entries.forEach { entry ->
            if (entry.photoPath.isNotBlank()) paths.add(entry.photoPath.trim())
            entry.voiceMemos.forEach { memo ->
                if (memo.filePath.isNotBlank()) paths.add(memo.filePath.trim())
            }
        }

        val mediaObj = JSONObject()
        var bundled = 0
        var skipped = 0
        var totalBytes = 0L

        for (relPath in paths) {
            val file = resolveSafeMediaFile(context, relPath)
            if (file == null || !file.exists() || !file.isFile) continue
            val len = file.length()
            if (len <= 0L || len > MAX_SINGLE_MEDIA_BYTES || totalBytes + len > MAX_TOTAL_MEDIA_BYTES) {
                skipped++
                continue
            }
            val bytes = runCatching { file.readBytes() }.getOrNull() ?: continue
            mediaObj.put(relPath, Base64.encodeToString(bytes, Base64.NO_WRAP))
            totalBytes += len
            bundled++
        }

        if (bundled > 0) {
            root.put("mediaFiles", mediaObj)
        }
        root.toString(2) to MediaBundleReport(bundledCount = bundled, skippedCount = skipped)
    }

    suspend fun extractMediaFromBackupJson(
        context: Context,
        rawBackupJson: String
    ): Int = withContext(Dispatchers.IO) {
        val root = runCatching { JSONObject(rawBackupJson) }.getOrNull() ?: return@withContext 0
        val mediaObj = root.optJSONObject("mediaFiles") ?: return@withContext 0
        var restored = 0
        val keys = mediaObj.keys()
        while (keys.hasNext()) {
            val relPath = keys.next().trim()
            val target = resolveSafeMediaFile(context, relPath) ?: continue
            val b64 = mediaObj.optString(relPath, "")
            if (b64.isBlank()) continue
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                if (bytes.isNotEmpty() && bytes.size <= MAX_SINGLE_MEDIA_BYTES) {
                    target.parentFile?.mkdirs()
                    target.writeBytes(bytes)
                    restored++
                }
            }
        }
        restored
    }

    suspend fun savePreRestoreSafetyCopy(
        context: Context,
        currentBackupJson: String
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, SAFETY_BACKUP_DIR).apply { mkdirs() }
            val file = File(dir, "pre_restore_${System.currentTimeMillis()}.json")
            file.writeText(currentBackupJson, Charsets.UTF_8)
            // Trim older safety copies, keeping newest MAX_SAFETY_COPIES
            val sorted = dir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                .orEmpty()
            sorted.drop(MAX_SAFETY_COPIES).forEach { old -> runCatching { old.delete() } }
            file
        }.getOrNull()
    }

    fun countMediaInBackupJson(rawBackupJson: String): Int {
        return runCatching {
            JSONObject(rawBackupJson).optJSONObject("mediaFiles")?.length() ?: 0
        }.getOrDefault(0)
    }

    private fun resolveSafeMediaFile(context: Context, relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains("..") || relativePath.startsWith("/")) return null
        val allowedPrefix = ALLOWED_PREFIXES.firstOrNull { relativePath.startsWith(it) } ?: return null
        val baseDir = File(context.filesDir, allowedPrefix.trimEnd('/'))
        val target = File(context.filesDir, relativePath)
        return runCatching {
            if (target.canonicalPath.startsWith(baseDir.canonicalPath + File.separator)) target else null
        }.getOrNull()
    }
}
