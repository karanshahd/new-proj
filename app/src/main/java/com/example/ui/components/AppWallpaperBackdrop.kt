package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.AppWallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun rememberLocalWallpaperBitmap(path: String): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = path) {
        value = if (path.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else null
                }.getOrNull()
            }
        }
    }
    return bitmap
}

/**
 * Renders the user's chosen app wallpaper behind all Dayleaf screens with an adaptive readability scrim
 * so cards, typography, and charts always preserve crisp contrast in both Light and Dark mode.
 */
@Composable
fun DayleafWallpaperBackdrop(
    preset: AppWallpaperPreset,
    customWallpaperPath: String,
    wallpaperOpacity: Float,
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val clampedOpacity = wallpaperOpacity.coerceIn(0.10f, 0.65f)
    val customBitmap = if (preset == AppWallpaperPreset.CUSTOM_PHOTO) {
        rememberLocalWallpaperBitmap(customWallpaperPath)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        when (preset) {
            AppWallpaperPreset.NONE -> Unit

            AppWallpaperPreset.BOTANICAL_MIST -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_botanical_1798028368238),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AppWallpaperPreset.ALPINE_DUSK -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_alpine_1798028365772),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AppWallpaperPreset.WARM_PAPER -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_paper_1798028367548),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AppWallpaperPreset.AURORA_GLOW -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(color = bg)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = (clampedOpacity * 0.72f).coerceIn(0.08f, 0.45f)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.12f, size.height * 0.08f),
                            radius = size.maxDimension * 0.68f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondary.copy(alpha = (clampedOpacity * 0.62f).coerceIn(0.06f, 0.40f)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.92f, size.height * 0.34f),
                            radius = size.maxDimension * 0.62f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tertiary.copy(alpha = (clampedOpacity * 0.55f).coerceIn(0.06f, 0.36f)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.35f, size.height * 0.88f),
                            radius = size.maxDimension * 0.65f
                        )
                    )
                }
            }

            AppWallpaperPreset.CUSTOM_PHOTO -> {
                if (customBitmap != null) {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Soft theme-matched veil over photographic/illustrated wallpapers to guarantee text contrast
        if (preset != AppWallpaperPreset.NONE && preset != AppWallpaperPreset.AURORA_GLOW) {
            val veilAlpha = (1f - clampedOpacity).coerceIn(0.32f, 0.90f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg.copy(alpha = veilAlpha))
            )
        }
    }
}

fun wallpaperDrawableResOrNull(preset: AppWallpaperPreset): Int? = when (preset) {
    AppWallpaperPreset.BOTANICAL_MIST -> R.drawable.img_wallpaper_botanical_1798028368238
    AppWallpaperPreset.ALPINE_DUSK -> R.drawable.img_wallpaper_alpine_1798028365772
    AppWallpaperPreset.WARM_PAPER -> R.drawable.img_wallpaper_paper_1798028367548
    else -> null
}
