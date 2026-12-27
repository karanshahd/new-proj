package com.example.ui.components

import android.os.Build
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Note
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot

enum class InkTool(val label: String, val baseWidthDp: Float, val alpha: Float) {
    PEN("Pen", 2.8f, 1f),
    FOUNTAIN("Fountain", 4.6f, 0.96f),
    HIGHLIGHTER("Highlight", 14f, 0.32f),
    ERASER("Eraser", 18f, 1f)
}

enum class PaperStyle(val label: String) {
    LINED("Lined"),
    DOTTED("Dotted"),
    BLANK("Blank")
}

data class InkPoint(
    val x: Float, // normalized 0..1
    val y: Float, // normalized 0..1
    val pressure: Float = 0.5f
)

data class InkStroke(
    val tool: String,
    val colorArgb: Long,
    val baseWidthDp: Float,
    val alpha: Float,
    val points: List<InkPoint>
)

object InkStrokeSerializer {
    fun encode(strokes: List<InkStroke>): String {
        if (strokes.isEmpty()) return ""
        val root = JSONArray()
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val obj = JSONObject()
            obj.put("t", stroke.tool)
            obj.put("c", stroke.colorArgb)
            obj.put("w", stroke.baseWidthDp.toDouble())
            obj.put("a", stroke.alpha.toDouble())
            val pts = JSONArray()
            stroke.points.forEach { p ->
                val arr = JSONArray()
                arr.put((p.x * 10000f).toInt() / 10000.0)
                arr.put((p.y * 10000f).toInt() / 10000.0)
                arr.put((p.pressure * 100f).toInt() / 100.0)
                pts.put(arr)
            }
            obj.put("p", pts)
            root.put(obj)
        }
        return root.toString()
    }

    fun decode(raw: String): List<InkStroke> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val root = JSONArray(raw)
            val result = mutableListOf<InkStroke>()
            for (i in 0 until root.length()) {
                val obj = root.optJSONObject(i) ?: continue
                val ptsArr = obj.optJSONArray("p") ?: continue
                val pts = mutableListOf<InkPoint>()
                for (j in 0 until ptsArr.length()) {
                    val p = ptsArr.optJSONArray(j) ?: continue
                    if (p.length() >= 2) {
                        pts.add(
                            InkPoint(
                                x = p.optDouble(0, 0.0).toFloat(),
                                y = p.optDouble(1, 0.0).toFloat(),
                                pressure = p.optDouble(2, 0.5).toFloat().coerceIn(0.1f, 1.5f)
                            )
                        )
                    }
                }
                if (pts.isNotEmpty()) {
                    result.add(
                        InkStroke(
                            tool = obj.optString("t", InkTool.PEN.name),
                            colorArgb = obj.optLong("c", 0xFF1F2421L),
                            baseWidthDp = obj.optDouble("w", 2.8).toFloat(),
                            alpha = obj.optDouble("a", 1.0).toFloat(),
                            points = pts
                        )
                    )
                }
            }
            result
        }.getOrDefault(emptyList())
    }
}

private val BotanicalInkSwatches: List<Pair<String, Long>> = listOf(
    "Ink Black" to 0xFF1F2421L,
    "Deep Sage" to 0xFF2D5A45L,
    "Indigo" to 0xFF3E458AL,
    "Terracotta" to 0xFFC75B3AL,
    "Ocean" to 0xFF0E7C7BL,
    "Berry" to 0xFFB8336AL
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FreehandInkPad(
    initialInkJson: String,
    onInkJsonChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    canvasModifier: Modifier = Modifier
        .fillMaxWidth()
        .height(340.dp)
) {
    val dark = isDayleafDarkTheme()
    val paperBg = if (dark) Color(0xFF1E221F) else Color(0xFFFFFCF7)
    val guideColor = if (dark) Color(0xFF333A34) else Color(0xFFE6DEC9)

    var selectedTool by remember { mutableStateOf(InkTool.PEN) }
    var selectedColorArgb by remember { mutableStateOf(if (dark) 0xFFE6ECE8L else 0xFF1F2421L) }
    var paperStyle by remember { mutableStateOf(PaperStyle.LINED) }
    var stylusOnly by remember { mutableStateOf(false) }

    val committedStrokes = remember { mutableStateListOf<InkStroke>() }
    val redoStack = remember { mutableStateListOf<InkStroke>() }
    var activeStroke by remember { mutableStateOf<InkStroke?>(null) }
    var activePointerId by remember { mutableStateOf<PointerId?>(null) }
    var lastSerialized by remember { mutableStateOf(initialInkJson) }

    // Synchronize when date or external ink changes
    LaunchedEffect(initialInkJson) {
        if (initialInkJson != lastSerialized) {
            committedStrokes.clear()
            committedStrokes.addAll(InkStrokeSerializer.decode(initialInkJson))
            redoStack.clear()
            activeStroke = null
            lastSerialized = initialInkJson
        }
    }

    val currentTool by rememberUpdatedState(selectedTool)
    val currentColor by rememberUpdatedState(selectedColorArgb)
    val currentStylusOnly by rememberUpdatedState(stylusOnly)
    val currentOnChanged by rememberUpdatedState(onInkJsonChanged)

    fun persistStrokes() {
        val encoded = InkStrokeSerializer.encode(committedStrokes.toList())
        lastSerialized = encoded
        currentOnChanged(encoded)
    }

    fun eraseNearNormalized(nx: Float, ny: Float, radius: Float = 0.045f) {
        val removed = committedStrokes.removeAll { stroke ->
            stroke.points.any { p -> hypot(p.x - nx, p.y - ny) <= radius }
        }
        if (removed) {
            persistStrokes()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tool & Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InkTool.entries.forEach { tool ->
                val icon = when (tool) {
                    InkTool.PEN -> Icons.Rounded.Edit
                    InkTool.FOUNTAIN -> Icons.Rounded.Brush
                    InkTool.HIGHLIGHTER -> Icons.Rounded.Highlight
                    InkTool.ERASER -> Icons.Rounded.CleaningServices
                }
                FilterChip(
                    selected = selectedTool == tool,
                    onClick = { selectedTool = tool },
                    label = { Text(tool.label) },
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("ink_tool_${tool.name.lowercase()}")
                )
            }

            FilterChip(
                selected = stylusOnly,
                onClick = { stylusOnly = !stylusOnly },
                label = { Text("S-Pen Only") },
                leadingIcon = {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.testTag("ink_stylus_only_toggle")
            )
        }

        // Color Palette + Paper Style + Undo/Redo/Clear Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                val swatches = if (dark) {
                    listOf("Chalk White" to 0xFFE6ECE8L) + BotanicalInkSwatches.drop(1)
                } else {
                    BotanicalInkSwatches
                }
                swatches.forEach { (name, argb) ->
                    val isSelected = selectedColorArgb == argb && selectedTool != InkTool.ERASER
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .clickable {
                                selectedColorArgb = argb
                                if (selectedTool == InkTool.ERASER) selectedTool = InkTool.PEN
                            }
                            .semantics { contentDescription = "Ink color $name" },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (argb == 0xFFE6ECE8L) Color(0xFF1F2421) else Color.White)
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        paperStyle = when (paperStyle) {
                            PaperStyle.LINED -> PaperStyle.DOTTED
                            PaperStyle.DOTTED -> PaperStyle.BLANK
                            PaperStyle.BLANK -> PaperStyle.LINED
                        }
                    },
                    modifier = Modifier.testTag("ink_paper_style_button")
                ) {
                    Icon(
                        imageVector = when (paperStyle) {
                            PaperStyle.LINED -> Icons.Rounded.FormatListBulleted
                            PaperStyle.DOTTED -> Icons.Rounded.GridOn
                            PaperStyle.BLANK -> Icons.Rounded.Note
                        },
                        contentDescription = "Paper style: ${paperStyle.label}"
                    )
                }
                IconButton(
                    onClick = {
                        if (committedStrokes.isNotEmpty()) {
                            redoStack.add(committedStrokes.removeAt(committedStrokes.lastIndex))
                            persistStrokes()
                        }
                    },
                    enabled = committedStrokes.isNotEmpty(),
                    modifier = Modifier.testTag("ink_undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke")
                }
                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            committedStrokes.add(redoStack.removeAt(redoStack.lastIndex))
                            persistStrokes()
                        }
                    },
                    enabled = redoStack.isNotEmpty(),
                    modifier = Modifier.testTag("ink_redo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo stroke")
                }
                IconButton(
                    onClick = {
                        if (committedStrokes.isNotEmpty()) {
                            committedStrokes.clear()
                            redoStack.clear()
                            activeStroke = null
                            persistStrokes()
                        }
                    },
                    enabled = committedStrokes.isNotEmpty(),
                    modifier = Modifier.testTag("ink_clear_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear ink pad")
                }
            }
        }

        // Drawing Canvas with S-Pen Pressure & Hardware Palm Rejection
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = paperBg,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = canvasModifier
                .clip(RoundedCornerShape(22.dp))
                .testTag("ink_pad_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val motionEvent = event.motionEvent
                                    val isCanceled = motionEvent != null && (
                                        motionEvent.actionMasked == MotionEvent.ACTION_CANCEL ||
                                            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                motionEvent.actionMasked == MotionEvent.ACTION_POINTER_UP &&
                                                (motionEvent.flags and MotionEvent.FLAG_CANCELED) != 0)
                                        )

                                    if (isCanceled) {
                                        // Palm rejection: discard accidental in-progress stroke cleanly
                                        activeStroke = null
                                        activePointerId = null
                                        continue
                                    }

                                    // Prefer stylus/eraser pointer when present
                                    val preferredChange = event.changes.firstOrNull {
                                        it.type == PointerType.Stylus || it.type == PointerType.Eraser
                                    } ?: event.changes.firstOrNull() ?: continue

                                    val isStylusOrEraser = preferredChange.type == PointerType.Stylus ||
                                        preferredChange.type == PointerType.Eraser

                                    // If S-Pen Only mode is enabled, ignore finger touches
                                    if (currentStylusOnly && !isStylusOrEraser) {
                                        continue
                                    }

                                    // If active stroke is owned by a different pointer, ignore secondary palm touches
                                    if (activePointerId != null && preferredChange.id != activePointerId) {
                                        if (isStylusOrEraser) {
                                            // Stylus preempts accidental finger touch
                                            activeStroke = null
                                            activePointerId = null
                                        } else {
                                            continue
                                        }
                                    }

                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val nx = (preferredChange.position.x / w).coerceIn(0f, 1f)
                                    val ny = (preferredChange.position.y / h).coerceIn(0f, 1f)
                                    val pressure = if (isStylusOrEraser && preferredChange.pressure > 0f) {
                                        preferredChange.pressure.coerceIn(0.15f, 1.4f)
                                    } else {
                                        0.55f
                                    }

                                    val usingEraser = preferredChange.type == PointerType.Eraser ||
                                        currentTool == InkTool.ERASER

                                    if (preferredChange.pressed) {
                                        preferredChange.consume()
                                        if (usingEraser) {
                                            activeStroke = null
                                            eraseNearNormalized(nx, ny)
                                        } else if (activeStroke == null) {
                                            activePointerId = preferredChange.id
                                            redoStack.clear()
                                            val tool = currentTool
                                            activeStroke = InkStroke(
                                                tool = tool.name,
                                                colorArgb = currentColor,
                                                baseWidthDp = tool.baseWidthDp,
                                                alpha = tool.alpha,
                                                points = listOf(InkPoint(nx, ny, pressure))
                                            )
                                        } else {
                                            val prev = activeStroke!!
                                            val last = prev.points.lastOrNull()
                                            val dist = if (last != null) hypot(nx - last.x, ny - last.y) else 1f
                                            if (dist >= 0.0025f) {
                                                // Include historical stylus samples for silky curves
                                                val newPoints = prev.points.toMutableList()
                                                preferredChange.historical.forEach { hist ->
                                                    val hx = (hist.position.x / w).coerceIn(0f, 1f)
                                                    val hy = (hist.position.y / h).coerceIn(0f, 1f)
                                                    newPoints.add(InkPoint(hx, hy, pressure))
                                                }
                                                newPoints.add(InkPoint(nx, ny, pressure))
                                                activeStroke = prev.copy(points = newPoints)
                                            }
                                        }
                                    } else {
                                        val finished = activeStroke
                                        if (finished != null && finished.points.isNotEmpty()) {
                                            committedStrokes.add(finished)
                                            persistStrokes()
                                        }
                                        activeStroke = null
                                        activePointerId = null
                                    }
                                }
                            }
                        }
                ) {
                    drawPaperBackground(paperStyle, guideColor)
                    committedStrokes.forEach { stroke -> drawInkStroke(stroke) }
                    activeStroke?.let { drawInkStroke(it) }
                }

                if (committedStrokes.isEmpty() && activeStroke == null) {
                    Text(
                        text = if (stylusOnly) {
                            "Write or sketch with S-Pen / Stylus (palm rejected)"
                        } else {
                            "Write freely with S-Pen, stylus, or finger"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun InkThumbnailPreview(
    inkStrokesJson: String,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(120.dp)
) {
    val strokes = remember(inkStrokesJson) { InkStrokeSerializer.decode(inkStrokesJson) }
    val dark = isDayleafDarkTheme()
    val paperBg = if (dark) Color(0xFF1E221F) else Color(0xFFFFFCF7)
    val guideColor = if (dark) Color(0xFF333A34) else Color(0xFFE6DEC9)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = paperBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPaperBackground(PaperStyle.LINED, guideColor)
            strokes.forEach { drawInkStroke(it, scaleWidth = 0.55f) }
        }
    }
}

private fun DrawScope.drawPaperBackground(style: PaperStyle, guideColor: Color) {
    when (style) {
        PaperStyle.BLANK -> Unit
        PaperStyle.LINED -> {
            val spacing = 28.dp.toPx()
            var y = spacing
            while (y < size.height) {
                drawLine(
                    color = guideColor,
                    start = Offset(16.dp.toPx(), y),
                    end = Offset(size.width - 16.dp.toPx(), y),
                    strokeWidth = 1.dp.toPx()
                )
                y += spacing
            }
        }
        PaperStyle.DOTTED -> {
            val step = 22.dp.toPx()
            val dotR = 1.2.dp.toPx()
            var y = step
            while (y < size.height) {
                var x = step
                while (x < size.width) {
                    drawCircle(color = guideColor, radius = dotR, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
    }
}

private fun DrawScope.drawInkStroke(stroke: InkStroke, scaleWidth: Float = 1f) {
    val pts = stroke.points
    if (pts.isEmpty()) return
    val basePx = stroke.baseWidthDp.dp.toPx() * scaleWidth
    val color = Color(stroke.colorArgb).copy(alpha = stroke.alpha.coerceIn(0.1f, 1f))
    val isFountain = stroke.tool == InkTool.FOUNTAIN.name

    if (pts.size == 1) {
        val p = pts[0]
        val r = (basePx * (0.6f + p.pressure * 0.7f)) / 2f
        drawCircle(
            color = color,
            radius = r.coerceAtLeast(1.2f),
            center = Offset(p.x * size.width, p.y * size.height)
        )
        return
    }

    for (i in 0 until pts.size - 1) {
        val a = pts[i]
        val b = pts[i + 1]
        val avgP = ((a.pressure + b.pressure) / 2f).coerceIn(0.2f, 1.4f)
        val widthPx = if (isFountain) {
            basePx * (0.45f + avgP * 1.15f)
        } else {
            basePx * (0.72f + avgP * 0.52f)
        }
        drawLine(
            color = color,
            start = Offset(a.x * size.width, a.y * size.height),
            end = Offset(b.x * size.width, b.y * size.height),
            strokeWidth = widthPx.coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }
}
