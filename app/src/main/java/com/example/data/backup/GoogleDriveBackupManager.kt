package com.example.data.backup

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleUserInfo(
    val email: String,
    val name: String?
)

data class DriveBackupMetadata(
    val fileId: String,
    val modifiedTime: String?,
    val sizeBytes: Long
)

class GoogleDriveBackupManager(
    private val appContext: Context
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // Held strictly in memory; never persisted to disk or logged.
    @Volatile
    private var cachedAccessToken: String? = null

    fun hasActiveAccessToken(): Boolean = !cachedAccessToken.isNullOrBlank()

    fun cacheAccessToken(token: String?) {
        cachedAccessToken = token?.takeIf { it.isNotBlank() }
    }

    fun buildAuthorizationRequest(): AuthorizationRequest {
        val scopes = listOf(
            Scope(SCOPE_DRIVE_APPDATA),
            Scope(SCOPE_USERINFO_EMAIL),
            Scope(SCOPE_USERINFO_PROFILE)
        )
        return AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .build()
    }

    suspend fun authorize(activity: Activity): AuthorizationResult {
        val client = Identity.getAuthorizationClient(activity)
        val request = buildAuthorizationRequest()
        return suspendCancellableCoroutine { cont ->
            client.authorize(request)
                .addOnSuccessListener { result ->
                    if (!result.hasResolution() && !result.accessToken.isNullOrBlank()) {
                        cacheAccessToken(result.accessToken)
                    }
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) cont.resumeWithException(error)
                }
        }
    }

    /**
     * Attempts silent token recovery after an app restart using previously granted scopes.
     * Returns true if a fresh access token was acquired without user UI.
     */
    suspend fun tryRefreshTokenSilently(): Boolean {
        if (hasActiveAccessToken()) return true
        return runCatching {
            val client = Identity.getAuthorizationClient(appContext)
            val request = buildAuthorizationRequest()
            val result = suspendCancellableCoroutine<AuthorizationResult> { cont ->
                client.authorize(request)
                    .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
                    .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
            }
            if (!result.hasResolution() && !result.accessToken.isNullOrBlank()) {
                cacheAccessToken(result.accessToken)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun parseAuthorizationIntentResult(data: Intent?): AuthorizationResult {
        val result = Identity.getAuthorizationClient(appContext)
            .getAuthorizationResultFromIntent(data)
        cacheAccessToken(result.accessToken)
        return result
    }

    suspend fun clearSession(@Suppress("UNUSED_PARAMETER") activity: Activity?) {
        val tokenToRevoke = cachedAccessToken
        cachedAccessToken = null
        if (!tokenToRevoke.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val body = FormBody.Builder()
                        .add("token", tokenToRevoke)
                        .build()
                    val request = Request.Builder()
                        .url("https://oauth2.googleapis.com/revoke")
                        .post(body)
                        .build()
                    httpClient.newCall(request).execute().use { /* best-effort revoke */ }
                }
            }
        }
    }

    suspend fun fetchUserInfo(accessToken: String? = cachedAccessToken): GoogleUserInfo =
        withContext(Dispatchers.IO) {
            val token = accessToken?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Google Drive authorization required.")
            val request = Request.Builder()
                .url(USERINFO_ENDPOINT)
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 401) cachedAccessToken = null
                    throw IOException("Failed to fetch Google account info (HTTP ${response.code}).")
                }
                val bodyStr = response.body?.string().orEmpty()
                val json = JSONObject(bodyStr)
                val email = json.optString("email", "").trim()
                if (email.isEmpty()) {
                    throw IOException("Google account email was not returned.")
                }
                val name = json.optString("name", "").trim().ifEmpty { null }
                GoogleUserInfo(email = email, name = name)
            }
        }

    suspend fun findBackupMetadata(accessToken: String? = cachedAccessToken): DriveBackupMetadata? =
        withContext(Dispatchers.IO) {
            val token = accessToken?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Google Drive authorization required.")

            val url = DRIVE_FILES_ENDPOINT.toHttpUrl().newBuilder()
                .addQueryParameter("spaces", "appDataFolder")
                .addQueryParameter("q", "name = '$BACKUP_FILE_NAME' and trashed = false")
                .addQueryParameter("fields", "files(id,name,modifiedTime,size)")
                .addQueryParameter("orderBy", "modifiedTime desc")
                .addQueryParameter("pageSize", "1")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 401) cachedAccessToken = null
                    throw IOException("Could not check Google Drive backups (HTTP ${response.code}).")
                }
                val json = JSONObject(response.body?.string().orEmpty())
                val files = json.optJSONArray("files") ?: JSONArray()
                if (files.length() == 0) return@withContext null
                val first = files.getJSONObject(0)
                DriveBackupMetadata(
                    fileId = first.getString("id"),
                    modifiedTime = first.optString("modifiedTime", "").ifEmpty { null },
                    sizeBytes = first.optString("size", "0").toLongOrNull() ?: 0L
                )
            }
        }

    suspend fun uploadBackupJson(jsonPayload: String, accessToken: String? = cachedAccessToken): DriveBackupMetadata =
        withContext(Dispatchers.IO) {
            val token = accessToken?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Google Drive authorization required.")

            val existing = findBackupMetadata(token)
            val jsonMediaType = "application/json; charset=utf-8".toMediaType()

            val request = if (existing != null) {
                val updateUrl = "$DRIVE_UPLOAD_ENDPOINT/${existing.fileId}".toHttpUrl().newBuilder()
                    .addQueryParameter("uploadType", "media")
                    .addQueryParameter("fields", "id,modifiedTime,size")
                    .build()
                Request.Builder()
                    .url(updateUrl)
                    .header("Authorization", "Bearer $token")
                    .patch(jsonPayload.toRequestBody(jsonMediaType))
                    .build()
            } else {
                val metadataJson = JSONObject().apply {
                    put("name", BACKUP_FILE_NAME)
                    put("parents", JSONArray(listOf("appDataFolder")))
                    put("mimeType", "application/json")
                }.toString()

                val multipartBody = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(metadataJson.toRequestBody(jsonMediaType))
                    .addPart(jsonPayload.toRequestBody(jsonMediaType))
                    .build()

                val createUrl = DRIVE_UPLOAD_ENDPOINT.toHttpUrl().newBuilder()
                    .addQueryParameter("uploadType", "multipart")
                    .addQueryParameter("fields", "id,modifiedTime,size")
                    .build()

                Request.Builder()
                    .url(createUrl)
                    .header("Authorization", "Bearer $token")
                    .post(multipartBody)
                    .build()
            }

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 401) cachedAccessToken = null
                    throw IOException("Google Drive backup upload failed (HTTP ${response.code}).")
                }
                val body = JSONObject(response.body?.string().orEmpty())
                DriveBackupMetadata(
                    fileId = body.optString("id", existing?.fileId.orEmpty()),
                    modifiedTime = body.optString("modifiedTime", "").ifEmpty { null },
                    sizeBytes = body.optString("size", jsonPayload.toByteArray().size.toString()).toLongOrNull() ?: 0L
                )
            }
        }

    suspend fun downloadBackupJson(accessToken: String? = cachedAccessToken): String? =
        withContext(Dispatchers.IO) {
            val token = accessToken?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Google Drive authorization required.")

            val meta = findBackupMetadata(token) ?: return@withContext null
            if (meta.sizeBytes > MAX_DOWNLOAD_BYTES) {
                throw IOException("Backup file in Google Drive exceeds the 64 MB limit.")
            }

            val url = "$DRIVE_FILES_ENDPOINT/${meta.fileId}".toHttpUrl().newBuilder()
                .addQueryParameter("alt", "media")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 401) cachedAccessToken = null
                    throw IOException("Failed to download Google Drive backup (HTTP ${response.code}).")
                }
                response.body?.string()
            }
        }

    companion object {
        const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
        const val SCOPE_USERINFO_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
        const val SCOPE_USERINFO_PROFILE = "https://www.googleapis.com/auth/userinfo.profile"

        private const val BACKUP_FILE_NAME = "dayleaf_backup.json"
        private const val USERINFO_ENDPOINT = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val DRIVE_FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"
        private const val MAX_DOWNLOAD_BYTES = 64L * 1024L * 1024L
    }
}

internal tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
