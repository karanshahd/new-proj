package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberGoals
import com.example.ui.theme.AmberGoalsDark
import com.example.ui.theme.AmberGoalsWash
import com.example.ui.theme.AmberGoalsWashDark
import com.example.ui.theme.AquaWater
import com.example.ui.theme.AquaWaterDark
import com.example.ui.theme.AquaWaterWash
import com.example.ui.theme.AquaWaterWashDark
import com.example.ui.theme.BerryScreen
import com.example.ui.theme.BerryScreenDark
import com.example.ui.theme.BerryScreenWash
import com.example.ui.theme.BerryScreenWashDark
import com.example.ui.theme.CobaltReading
import com.example.ui.theme.CobaltReadingDark
import com.example.ui.theme.CobaltReadingWash
import com.example.ui.theme.CobaltReadingWashDark
import com.example.ui.theme.CoralMood
import com.example.ui.theme.CoralMoodDark
import com.example.ui.theme.CoralMoodWash
import com.example.ui.theme.CoralMoodWashDark
import com.example.ui.theme.EmeraldHabits
import com.example.ui.theme.EmeraldHabitsDark
import com.example.ui.theme.EmeraldHabitsWash
import com.example.ui.theme.EmeraldHabitsWashDark
import com.example.ui.theme.IndigoSleep
import com.example.ui.theme.IndigoSleepDark
import com.example.ui.theme.IndigoSleepWash
import com.example.ui.theme.IndigoSleepWashDark
import com.example.ui.theme.MoodGood
import com.example.ui.theme.MoodLow
import com.example.ui.theme.MoodRadiant
import com.example.ui.theme.MoodRough
import com.example.ui.theme.MoodSteady
import com.example.ui.theme.PlumCycle
import com.example.ui.theme.PlumCycleDark
import com.example.ui.theme.PlumCycleWash
import com.example.ui.theme.PlumCycleWashDark
import com.example.ui.theme.SunGold
import com.example.ui.theme.TealSteps
import com.example.ui.theme.TealStepsDark
import com.example.ui.theme.TealStepsWash
import com.example.ui.theme.TealStepsWashDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ActivityCardPalette(
    val container: Color,
    val accent: Color,
    val border: Color,
    val iconBadge: Color
)

@Composable
fun isDayleafDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun activityPaletteFor(key: String, darkTheme: Boolean = isDayleafDarkTheme()): ActivityCardPalette {
    val accent = when (key.lowercase()) {
        "water", "hydration" -> if (darkTheme) AquaWaterDark else AquaWater
        "sleep" -> if (darkTheme) IndigoSleepDark else IndigoSleep
        "steps", "exercise", "movement" -> if (darkTheme) TealStepsDark else TealSteps
        "reading", "focus", "mind" -> if (darkTheme) CobaltReadingDark else CobaltReading
        "screen" -> if (darkTheme) BerryScreenDark else BerryScreen
        "habits", "medicine", "care" -> if (darkTheme) EmeraldHabitsDark else EmeraldHabits
        "goals" -> if (darkTheme) AmberGoalsDark else AmberGoals
        "cycle", "period" -> if (darkTheme) PlumCycleDark else PlumCycle
        "spending" -> if (darkTheme) CoralMoodDark else CoralMood
        else -> if (darkTheme) CoralMoodDark else CoralMood
    }
    // Calm, quiet card surface blended subtly with accent so data & progress bars pop cleanly in both light and dark themes
    val calmSurface = accent
        .copy(alpha = if (darkTheme) 0.09f else 0.06f)
        .compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
    return ActivityCardPalette(
        container = calmSurface,
        accent = accent,
        border = accent.copy(alpha = if (darkTheme) 0.30f else 0.20f),
        iconBadge = accent.copy(alpha = if (darkTheme) 0.20f else 0.13f)
    )
}

/**
 * Interactive Water Glass / Bottle whose animated liquid rises as the user logs glasses of water.
 */
@Composable
fun FillingWaterGlass(
    glasses: Long,
    goal: Long,
    modifier: Modifier = Modifier.size(56.dp),
    onTapAddGlass: (() -> Unit)? = null
) {
    val targetFraction = (glasses.toFloat() / goal.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "water_fill"
    )
    val dark = isDayleafDarkTheme()
    val waterTop = if (dark) Color(0xFF7DD3FC) else Color(0xFF38BDF8)
    val waterBottom = if (dark) Color(0xFF0284C7) else Color(0xFF0369A1)
    val glassOutline = if (dark) AquaWaterDark else AquaWater

    val clickableModifier = if (onTapAddGlass != null) {
        modifier
            .clickable(role = Role.Button, onClick = onTapAddGlass)
            .semantics { contentDescription = "Water glass, $glasses of $goal glasses, tap to add 1 glass" }
    } else {
        modifier.semantics { contentDescription = "Water glass, $glasses of $goal glasses" }
    }

    Canvas(modifier = clickableModifier) {
        val w = size.width
        val h = size.height
        val topLeftX = w * 0.18f
        val topRightX = w * 0.82f
        val bottomLeftX = w * 0.26f
        val bottomRightX = w * 0.74f
        val topY = h * 0.14f
        val bottomY = h * 0.90f

        val glassPath = Path().apply {
            moveTo(topLeftX, topY)
            lineTo(topRightX, topY)
            lineTo(bottomRightX, bottomY)
            quadraticTo(w * 0.5f, h * 0.96f, bottomLeftX, bottomY)
            close()
        }

        // Faint glass fill background
        drawPath(
            path = glassPath,
            color = glassOutline.copy(alpha = 0.08f)
        )

        // Animated rising liquid inside glass contour
        if (animatedFill > 0.01f) {
            clipPath(glassPath) {
                val liquidTop = bottomY - (bottomY - topY - h * 0.06f) * animatedFill
                val wavePath = Path().apply {
                    moveTo(0f, liquidTop)
                    quadraticTo(w * 0.30f, liquidTop - h * 0.05f, w * 0.52f, liquidTop)
                    quadraticTo(w * 0.75f, liquidTop + h * 0.05f, w, liquidTop - h * 0.02f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(waterTop, waterBottom),
                        startY = liquidTop,
                        endY = bottomY
                    )
                )

                // Meniscus shimmer line
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(w * 0.24f, liquidTop + h * 0.02f),
                    end = Offset(w * 0.52f, liquidTop + h * 0.02f),
                    strokeWidth = (w * 0.035f).coerceAtLeast(1.5f),
                    cap = StrokeCap.Round
                )

                // Sparkle bubbles when partially or fully filled
                if (animatedFill > 0.35f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.6f),
                        radius = w * 0.032f,
                        center = Offset(w * 0.40f, liquidTop + (bottomY - liquidTop) * 0.45f)
                    )
                }
                if (animatedFill >= 0.75f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f),
                        radius = w * 0.042f,
                        center = Offset(w * 0.58f, liquidTop + (bottomY - liquidTop) * 0.30f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = w * 0.026f,
                        center = Offset(w * 0.48f, liquidTop + (bottomY - liquidTop) * 0.68f)
                    )
                }
            }
        }

        // Subtle glass specular highlight
        drawLine(
            color = Color.White.copy(alpha = if (dark) 0.25f else 0.65f),
            start = Offset(topLeftX + w * 0.09f, topY + h * 0.12f),
            end = Offset(bottomLeftX + w * 0.07f, bottomY - h * 0.16f),
            strokeWidth = (w * 0.045f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )

        // Crisp glass outline
        drawPath(
            path = glassPath,
            color = glassOutline,
            style = Stroke(width = (w * 0.055f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
        )

        // Celebratory water drop sparkle above rim at 100%+
        if (glasses >= goal && goal > 0L) {
            drawCircle(
                color = waterTop,
                radius = w * 0.055f,
                center = Offset(w * 0.50f, h * 0.06f)
            )
        }
    }
}

/**
 * Moon-to-Sun Sleep Arc visual transitioning from starry night indigo to warm sunrise gold as sleep climbs toward goal.
 */
@Composable
fun MoonSunSleepArc(
    sleepHours: Double,
    goalHours: Double,
    modifier: Modifier = Modifier.size(64.dp, 46.dp)
) {
    val progress by animateFloatAsState(
        targetValue = (sleepHours / goalHours.coerceAtLeast(4.0)).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "sleep_arc"
    )
    val dark = isDayleafDarkTheme()
    val nightColor = if (dark) IndigoSleepDark else IndigoSleep
    val moonCutout = MaterialTheme.colorScheme.surfaceContainerLow
    val dawnColor = SunGold

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Sleep arc showing ${"%.1f".format(sleepHours)} hours of ${"%.1f".format(goalHours)} hour goal"
        }
    ) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.80f
        val arcRect = Rect(w * 0.12f, h * 0.14f, w * 0.88f, h * 1.46f)

        // Horizon baseline
        drawLine(
            color = nightColor.copy(alpha = 0.25f),
            start = Offset(w * 0.06f, horizonY),
            end = Offset(w * 0.94f, horizonY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Background track arc
        drawArc(
            color = nightColor.copy(alpha = 0.18f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = arcRect.topLeft,
            size = arcRect.size,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Progress arc from moon (left) toward sun (right)
        if (progress > 0.01f) {
            drawArc(
                brush = Brush.horizontalGradient(listOf(nightColor, dawnColor)),
                startAngle = 180f,
                sweepAngle = 180f * progress,
                useCenter = false,
                topLeft = arcRect.topLeft,
                size = arcRect.size,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Left crescent moon
        val moonCenter = Offset(w * 0.20f, h * 0.44f)
        val moonR = h * 0.17f
        drawCircle(color = nightColor, radius = moonR, center = moonCenter)
        drawCircle(
            color = moonCutout,
            radius = moonR * 0.82f,
            center = Offset(moonCenter.x + moonR * 0.42f, moonCenter.y - moonR * 0.18f)
        )

        // Twinkling star near moon
        drawCircle(
            color = nightColor.copy(alpha = 0.65f),
            radius = h * 0.035f,
            center = Offset(w * 0.36f, h * 0.24f)
        )

        // Right rising sun (brightens as progress approaches goal)
        val sunAlpha = (0.35f + 0.65f * progress).coerceIn(0.35f, 1f)
        val sunCenter = Offset(w * 0.78f, h * 0.46f)
        val sunR = h * 0.14f
        drawCircle(
            color = dawnColor.copy(alpha = sunAlpha * 0.28f),
            radius = sunR * 1.65f,
            center = sunCenter
        )
        drawCircle(
            color = dawnColor.copy(alpha = sunAlpha),
            radius = sunR,
            center = sunCenter
        )
        // Sun rays
        for (i in 0 until 6) {
            val angle = (i * 60.0) * PI / 180.0
            val start = Offset(
                sunCenter.x + (sunR * 1.25f * cos(angle)).toFloat(),
                sunCenter.y + (sunR * 1.25f * sin(angle)).toFloat()
            )
            val end = Offset(
                sunCenter.x + (sunR * 1.65f * cos(angle)).toFloat(),
                sunCenter.y + (sunR * 1.65f * sin(angle)).toFloat()
            )
            drawLine(
                color = dawnColor.copy(alpha = sunAlpha),
                start = start,
                end = end,
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Progressive Footsteps Trail lighting up left/right teal footprints as daily steps climb toward goal.
 */
@Composable
fun FootstepsTrail(
    steps: Long,
    goal: Long,
    modifier: Modifier = Modifier.size(120.dp, 34.dp),
    footprintCount: Int = 6
) {
    val progress = (steps.toFloat() / goal.coerceAtLeast(1000L).toFloat()).coerceIn(0f, 1f)
    val litCount = (progress * footprintCount).toInt().coerceIn(0, footprintCount)
    val dark = isDayleafDarkTheme()
    val activeColor = if (dark) TealStepsDark else TealSteps
    val inactiveColor = activeColor.copy(alpha = 0.20f)

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Footsteps trail, $steps of $goal steps"
        }
    ) {
        val w = size.width
        val h = size.height
        val slotW = w / footprintCount.coerceAtLeast(1)

        for (i in 0 until footprintCount) {
            val lit = i < litCount || (i == 0 && steps > 0L)
            val color = if (lit) activeColor else inactiveColor
            val cx = slotW * (i + 0.5f)
            val isUpper = i % 2 == 0
            val cy = if (isUpper) h * 0.36f else h * 0.66f
            val tilt = if (isUpper) -12f else 12f
            val footLen = (slotW * 0.58f).coerceAtMost(h * 0.44f)

            rotate(degrees = tilt, pivot = Offset(cx, cy)) {
                // Sole (oval)
                drawOval(
                    color = color,
                    topLeft = Offset(cx - footLen * 0.46f, cy - footLen * 0.28f),
                    size = Size(footLen * 0.64f, footLen * 0.56f)
                )
                // Heel
                drawCircle(
                    color = color,
                    radius = footLen * 0.22f,
                    center = Offset(cx - footLen * 0.42f, cy)
                )
                // Front toes
                drawCircle(
                    color = color,
                    radius = footLen * 0.10f,
                    center = Offset(cx + footLen * 0.30f, cy - footLen * 0.14f)
                )
                drawCircle(
                    color = color,
                    radius = footLen * 0.085f,
                    center = Offset(cx + footLen * 0.34f, cy + footLen * 0.02f)
                )
                drawCircle(
                    color = color,
                    radius = footLen * 0.07f,
                    center = Offset(cx + footLen * 0.28f, cy + footLen * 0.16f)
                )
            }
        }
    }
}

/**
 * Compact dual-footprint icon badge for Dashboard cards.
 */
@Composable
fun FootstepsBadgeIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Left footprint
        rotate(-14f, pivot = Offset(w * 0.34f, h * 0.42f)) {
            drawOval(color = tint, topLeft = Offset(w * 0.20f, h * 0.22f), size = Size(w * 0.26f, h * 0.40f))
            drawCircle(color = tint, radius = w * 0.10f, center = Offset(w * 0.33f, h * 0.70f))
            drawCircle(color = tint, radius = w * 0.045f, center = Offset(w * 0.24f, h * 0.14f))
            drawCircle(color = tint, radius = w * 0.042f, center = Offset(w * 0.34f, h * 0.11f))
            drawCircle(color = tint, radius = w * 0.036f, center = Offset(w * 0.43f, h * 0.15f))
        }
        // Right footprint
        rotate(14f, pivot = Offset(w * 0.68f, h * 0.56f)) {
            drawOval(color = tint.copy(alpha = 0.85f), topLeft = Offset(w * 0.54f, h * 0.36f), size = Size(w * 0.26f, h * 0.40f))
            drawCircle(color = tint.copy(alpha = 0.85f), radius = w * 0.10f, center = Offset(w * 0.67f, h * 0.84f))
            drawCircle(color = tint.copy(alpha = 0.85f), radius = w * 0.045f, center = Offset(w * 0.58f, h * 0.28f))
            drawCircle(color = tint.copy(alpha = 0.85f), radius = w * 0.042f, center = Offset(w * 0.68f, h * 0.25f))
            drawCircle(color = tint.copy(alpha = 0.85f), radius = w * 0.036f, center = Offset(w * 0.77f, h * 0.29f))
        }
    }
}

/**
 * Expressive Colourful Mood Face Glyph for scores 1..5 (or neutral outline when 0).
 */
@Composable
fun MoodFaceGlyph(
    moodScore: Long,
    modifier: Modifier = Modifier.size(30.dp)
) {
    val faceColor = when (moodScore) {
        1L -> MoodRough
        2L -> MoodLow
        3L -> MoodSteady
        4L -> MoodGood
        5L -> MoodRadiant
        else -> Color(0xFF9C9488)
    }

    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        val strokeW = (r * 0.16f).coerceAtLeast(2f)

        // Face backdrop & ring
        drawCircle(color = faceColor.copy(alpha = 0.18f), radius = r, center = c)
        drawCircle(color = faceColor, radius = r - strokeW / 2f, center = c, style = Stroke(width = strokeW))

        // Eyes
        val eyeY = c.y - r * 0.18f
        val eyeXOffset = r * 0.32f
        if (moodScore == 5L) {
            // Happy squinting arcs
            drawArc(
                color = faceColor,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(c.x - eyeXOffset - r * 0.14f, eyeY - r * 0.10f),
                size = Size(r * 0.28f, r * 0.22f),
                style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
            )
            drawArc(
                color = faceColor,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(c.x + eyeXOffset - r * 0.14f, eyeY - r * 0.10f),
                size = Size(r * 0.28f, r * 0.22f),
                style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
            )
        } else {
            drawCircle(color = faceColor, radius = r * 0.10f, center = Offset(c.x - eyeXOffset, eyeY))
            drawCircle(color = faceColor, radius = r * 0.10f, center = Offset(c.x + eyeXOffset, eyeY))
        }

        // Mouth expression
        val mouthPath = Path()
        val mouthW = r * 0.42f
        val mouthY = c.y + r * 0.24f
        when (moodScore) {
            5L -> {
                mouthPath.moveTo(c.x - mouthW, mouthY - r * 0.06f)
                mouthPath.quadraticTo(c.x, mouthY + r * 0.42f, c.x + mouthW, mouthY - r * 0.06f)
            }
            4L -> {
                mouthPath.moveTo(c.x - mouthW * 0.85f, mouthY)
                mouthPath.quadraticTo(c.x, mouthY + r * 0.28f, c.x + mouthW * 0.85f, mouthY)
            }
            3L, 0L -> {
                mouthPath.moveTo(c.x - mouthW * 0.7f, mouthY + r * 0.06f)
                mouthPath.lineTo(c.x + mouthW * 0.7f, mouthY + r * 0.06f)
            }
            2L -> {
                mouthPath.moveTo(c.x - mouthW * 0.75f, mouthY + r * 0.14f)
                mouthPath.quadraticTo(c.x, mouthY - r * 0.10f, c.x + mouthW * 0.75f, mouthY + r * 0.14f)
            }
            else -> {
                mouthPath.moveTo(c.x - mouthW * 0.85f, mouthY + r * 0.22f)
                mouthPath.quadraticTo(c.x, mouthY - r * 0.20f, c.x + mouthW * 0.85f, mouthY + r * 0.22f)
            }
        }
        drawPath(
            path = mouthPath,
            color = faceColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}

/**
 * Colour-shifting Phone Screen Time Gauge (Emerald -> Amber -> Berry Rose).
 */
@Composable
fun ScreenTimeGaugeIcon(
    minutes: Long,
    limitMinutes: Long,
    modifier: Modifier = Modifier.size(30.dp)
) {
    val ratio = (minutes.toFloat() / limitMinutes.coerceAtLeast(30L).toFloat()).coerceIn(0f, 1.2f)
    val fillColor = when {
        minutes == 0L -> Color(0xFF8C867C)
        ratio <= 0.75f -> EmeraldHabits
        ratio <= 1.0f -> SunGold
        else -> BerryScreen
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val phoneW = w * 0.62f
        val phoneH = h * 0.86f
        val left = (w - phoneW) / 2f
        val top = (h - phoneH) / 2f

        drawRoundRect(
            color = fillColor.copy(alpha = 0.14f),
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        // Screen usage fill bar inside phone
        val fillH = (phoneH * 0.68f) * ratio.coerceIn(0f, 1f)
        if (fillH > 1f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(left + phoneW * 0.16f, top + phoneH * 0.82f - fillH),
                size = Size(phoneW * 0.68f, fillH),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
        }
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = 2.dp.toPx())
        )
        // Speaker pill
        drawLine(
            color = fillColor,
            start = Offset(w * 0.42f, top + phoneH * 0.10f),
            end = Offset(w * 0.58f, top + phoneH * 0.10f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Colourful Open Book icon with ribbon bookmark for Reading & Focus.
 */
@Composable
fun OpenBookBadgeIcon(
    tint: Color,
    ribbonColor: Color = SunGold,
    modifier: Modifier = Modifier.size(30.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leftPage = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            quadraticTo(w * 0.30f, h * 0.14f, w * 0.10f, h * 0.24f)
            lineTo(w * 0.10f, h * 0.78f)
            quadraticTo(w * 0.30f, h * 0.68f, w * 0.50f, h * 0.78f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            quadraticTo(w * 0.70f, h * 0.14f, w * 0.90f, h * 0.24f)
            lineTo(w * 0.90f, h * 0.78f)
            quadraticTo(w * 0.70f, h * 0.68f, w * 0.50f, h * 0.78f)
            close()
        }
        drawPath(leftPage, color = tint.copy(alpha = 0.20f))
        drawPath(rightPage, color = tint.copy(alpha = 0.32f))
        drawPath(leftPage, color = tint, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(rightPage, color = tint, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        // Ribbon bookmark
        val ribbon = Path().apply {
            moveTo(w * 0.64f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.54f)
            lineTo(w * 0.70f, h * 0.46f)
            lineTo(w * 0.64f, h * 0.54f)
            close()
        }
        drawPath(ribbon, color = ribbonColor)
    }
}

/**
 * Botanical Cycle Phase Ring illustrating Menstrual, Follicular, Ovulatory, and Luteal phases.
 */
@Composable
fun CyclePhaseRingIcon(
    phase: String,
    modifier: Modifier = Modifier.size(30.dp)
) {
    val activeArcStart = when {
        phase.equals("Menstrual", ignoreCase = true) -> -90f
        phase.equals("Follicular", ignoreCase = true) -> -20f
        phase.equals("Ovulatory", ignoreCase = true) -> 75f
        phase.equals("Luteal", ignoreCase = true) -> 130f
        else -> -90f
    }
    val activeColor = when {
        phase.equals("Menstrual", ignoreCase = true) -> BerryScreen
        phase.equals("Follicular", ignoreCase = true) -> TealSteps
        phase.equals("Ovulatory", ignoreCase = true) -> SunGold
        phase.equals("Luteal", ignoreCase = true) -> IndigoSleep
        else -> PlumCycle
    }

    Canvas(modifier = modifier) {
        val pad = 4.dp.toPx()
        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
        val topLeft = Offset(pad, pad)
        drawArc(
            color = PlumCycle.copy(alpha = 0.20f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = 4.dp.toPx())
        )
        drawArc(
            color = activeColor,
            startAngle = activeArcStart,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
        )
        // Center droplet dot
        drawCircle(
            color = activeColor,
            radius = size.minDimension * 0.16f,
            center = Offset(size.width / 2f, size.height / 2f)
        )
    }
}
