package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Stores compressed photo memories inside app-internal storage (`filesDir/memories/<dateKey>_<ts>.jpg`)
 * using zero-permission Android Photo Picker URIs so attachments persist reliably across reboots.
 */
object MemoryPhotoStorage {
    private const val DIR_NAME = "memories"
    private const val MAX_DIM_PX = 1440
    private const val JPEG_QUALITY = 85

    // Up to 24 decoded thumbnails / full photos in memory for silky-smooth gallery scrolling.
    private val bitmapCache = object : LruCache<String, ImageBitmap>(24) {}

    suspend fun savePickedPhoto(
        context: Context,
        dateKey: String,
        sourceUri: Uri,
        previousRelativePath: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeDownscaledBitmap(context, sourceUri)
                ?: error("Could not read selected image.")
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val safeDate = dateKey.replace(Regex("[^0-9-]"), "").ifBlank { "photo" }
            val filename = "${safeDate}_${System.currentTimeMillis()}.jpg"
            val dest = File(dir, filename)
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()

            if (previousRelativePath.isNotBlank()) {
                deletePhotoSync(context, previousRelativePath)
            }
            val relPath = "$DIR_NAME/$filename"
            bitmapCache.remove(relPath)
            relPath
        }
    }

    suspend fun deletePhoto(context: Context, relativePath: String) = withContext(Dispatchers.IO) {
        deletePhotoSync(context, relativePath)
    }

    private fun deletePhotoSync(context: Context, relativePath: String) {
        if (relativePath.isBlank()) return
        bitmapCache.remove(relativePath)
        bitmapCache.remove("thumb:$relativePath")
        runCatching {
            val file = resolvePhotoFile(context, relativePath)
            if (file != null && file.exists()) {
                file.delete()
            }
        }
    }

    fun resolvePhotoFile(context: Context, relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains("..")) return null
        val file = File(context.filesDir, relativePath)
        val canonicalDir = File(context.filesDir, DIR_NAME).canonicalPath
        return if (file.canonicalPath.startsWith(canonicalDir)) file else null
    }

    suspend fun loadImageBitmap(
        context: Context,
        relativePath: String,
        thumbnail: Boolean = false
    ): ImageBitmap? {
        if (relativePath.isBlank()) return null
        val cacheKey = if (thumbnail) "thumb:$relativePath" else relativePath
        bitmapCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val file = resolvePhotoFile(context, relativePath) ?: return@runCatching null
                if (!file.exists()) return@runCatching null
                val targetMax = if (thumbnail) 540 else MAX_DIM_PX
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > targetMax || bounds.outHeight / sample > targetMax) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
                val imageBmp = bmp.asImageBitmap()
                bitmapCache.put(cacheKey, imageBmp)
                imageBmp
            }.getOrNull()
        }
    }

    private fun decodeDownscaledBitmap(context: Context, uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = maxOf(w, h)
                if (largest > MAX_DIM_PX && largest > 0) {
                    val scale = MAX_DIM_PX.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > MAX_DIM_PX || bounds.outHeight / sample > MAX_DIM_PX) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }
    }
}

@Composable
fun LocalMemoryPhotoImage(
    relativePath: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    thumbnail: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    var bitmap by remember(relativePath, thumbnail) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(relativePath, thumbnail) {
        bitmap = MemoryPhotoStorage.loadImageBitmap(context, relativePath, thumbnail = thumbnail)
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
