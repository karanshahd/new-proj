package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WelcomeSplashOverlay(
    displayName: String,
    isFirstVisit: Boolean = false,
    onFinished: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var dismissing by remember { mutableStateOf(false) }

    val emblemScale = remember { Animatable(0.72f) }
    val contentAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    val greeting = remember(displayName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val salutation = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Peaceful night"
        }
        val firstName = displayName.trim().substringBefore(" ").take(24)
        if (firstName.isNotBlank()) "$salutation, $firstName" else salutation
    }

    val todayFormatted = remember { DateUtils.formatFullDate(DateUtils.todayKey()) }

    fun dismissNow() {
        if (dismissing) return
        dismissing = true
        scope.launch {
            exitAlpha.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
            )
        }
        delay(1750L)
        dismissNow()
    }

    val bgTop = MaterialTheme.colorScheme.background
    val bgMid = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val bgBottom = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgMid, bgBottom)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissNow() }
            )
            .semantics { contentDescription = "Welcome to Dayleaf splash screen. Tap anywhere to continue." }
            .testTag("welcome_splash_overlay")
    ) {
        // Subtle animated botanical aura rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.43f)
            val baseRadius = size.minDimension * 0.22f
            val p = ringProgress.value

            drawCircle(
                color = primaryColor.copy(alpha = 0.08f * (1f - p * 0.35f)),
                radius = baseRadius * (1.25f + p * 0.45f),
                center = center
            )
            drawCircle(
                color = secondaryColor.copy(alpha = 0.14f),
                radius = baseRadius * (0.95f + p * 0.18f),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            // Sweeping golden/botanical arc
            drawArc(
                color = primaryColor.copy(alpha = 0.55f),
                startAngle = -90f,
                sweepAngle = 360f * p,
                useCenter = false,
                topLeft = Offset(center.x - baseRadius * 0.78f, center.y - baseRadius * 0.78f),
                size = androidx.compose.ui.geometry.Size(baseRadius * 1.56f, baseRadius * 1.56f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // 6 gentle floating accent dots around the emblem
            for (i in 0 until 6) {
                val angleRad = Math.toRadians((i * 60.0) - 30.0 + p * 24.0)
                val orbit = baseRadius * (1.18f + (i % 2) * 0.22f)
                val dx = center.x + (cos(angleRad) * orbit).toFloat()
                val dy = center.y + (sin(angleRad) * orbit).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) tertiaryColor.copy(alpha = 0.45f * p) else primaryColor.copy(alpha = 0.38f * p),
                    radius = (3.5f + (i % 2) * 1.5f).dp.toPx(),
                    center = Offset(dx, dy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Brand emblem
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(92.dp)
                    .scale(emblemScale.value)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = "Dayleaf logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.alpha(contentAlpha.value)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                ) {
                    Text(
                        text = todayFormatted.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isFirstVisit) {
                        "Welcome to Dayleaf — your private daily journal & life rhythm"
                    } else {
                        "Welcome back to Dayleaf"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(1.25f))

            Text(
                text = "Tap anywhere to continue",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f * contentAlpha.value),
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}
