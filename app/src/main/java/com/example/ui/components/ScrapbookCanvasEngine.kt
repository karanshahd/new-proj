package com.example.ui.components

import android.graphics.BitmapFactory
import android.os.Build
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.scrapbook.PhotoFrameStyle
import com.example.data.scrapbook.ScrapbookDecorativeKind
import com.example.data.scrapbook.ScrapbookElement
import com.example.data.scrapbook.ScrapbookElementKind
import com.example.data.scrapbook.ScrapbookPage
import com.example.data.scrapbook.ScrapbookPaperBackground
import com.example.data.scrapbook.ScrapbookPenTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-fidelity S Pen & Freeform Scrapbook Canvas.
 *
 * Preserves every S Pen capability from Dayleaf's existing InkPadCanvas:
 * - Pressure sensitivity & historical stylus sample capture
 * - Pen, Pencil, Fountain, Highlighter, Eraser, plus Lasso selection
 * - Variable thickness multiplier & custom ink colors
 * - Hardware palm rejection (ACTION_CANCEL, FLAG_CANCELED, stylus preemption)
 * - Stylus-writes / Finger-pans-zooms separation when in Stylus/Navigate mode
 * - Normalized 0..1 page coordinates so handwriting remains crisp and aligned across zoom, pan, save & reopen
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ScrapbookInteractiveCanvas(
    page: ScrapbookPage,
    activeTool: ScrapbookPenTool,
    inkColorArgb: Long,
    thicknessMultiplier: Float,
    stylusOnlyInk: Boolean,
    inkLayerActive: Boolean,
    selectedElementId: String?,
    zoomScale: Float,
    panOffset: Offset,
    onTransformChange: (Float, Offset) -> Unit,
    onSelectElement: (String?) -> Unit,
    onMoveElement: (String, Float, Float) -> Unit,
    onInkStrokesCommitted: (String) -> Unit,
    onLassoCaptured: (strokeIndices: List<Int>, elementIds: List<String>) -> Unit,
    lassoSelectedStrokeIndices: Set<Int>,
    modifier: Modifier = Modifier
) {
    val dark = isDayleafDarkTheme()
    val customPaper = remember(page.customPaperColorHex) { parseHexColorOrNull(page.customPaperColorHex) }
    val paperBgColor = customPaper ?: Color(
        if (dark) page.paperBackground.baseDarkArgb else page.paperBackground.baseLightArgb
    )
    val guideColor = Color(
        if (dark) page.paperBackground.guideDarkArgb else page.paperBackground.guideLightArgb
    )

    val committedStrokes = remember { mutableStateListOf<InkStroke>() }
    var activeStroke by remember { mutableStateOf<InkStroke?>(null) }
    var activePointerId by remember { mutableStateOf<PointerId?>(null) }
    var lassoPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var lastSerialized by remember { mutableStateOf("") }

    LaunchedEffect(page.id, page.inkStrokesJson) {
        if (page.inkStrokesJson != lastSerialized) {
            committedStrokes.clear()
            committedStrokes.addAll(InkStrokeSerializer.decode(page.inkStrokesJson))
            activeStroke = null
            lastSerialized = page.inkStrokesJson
        }
    }

    val currentTool by rememberUpdatedState(activeTool)
    val currentColor by rememberUpdatedState(inkColorArgb)
    val currentThickness by rememberUpdatedState(thicknessMultiplier)
    val currentStylusOnly by rememberUpdatedState(stylusOnlyInk)
    val currentInkActive by rememberUpdatedState(inkLayerActive)
    val currentOnInkCommitted by rememberUpdatedState(onInkStrokesCommitted)
    val currentOnLasso by rememberUpdatedState(onLassoCaptured)
    val currentElements by rememberUpdatedState(page.elements)

    fun persistStrokes() {
        val encoded = InkStrokeSerializer.encode(committedStrokes.toList())
        lastSerialized = encoded
        currentOnInkCommitted(encoded)
    }

    fun eraseNearNormalized(nx: Float, ny: Float, radius: Float = 0.042f) {
        val removed = committedStrokes.removeAll { stroke ->
            stroke.points.any { p -> hypot(p.x - nx, p.y - ny) <= radius }
        }
        if (removed) persistStrokes()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .pointerInput(inkLayerActive, stylusOnlyInk) {
                detectTransformGestures { _, pan, zoom, _ ->
                    // Allow pinch-zoom & pan whenever finger isn't actively drawing in finger-ink mode
                    if (!currentInkActive || currentStylusOnly || zoom != 1f) {
                        val nextZoom = (zoomScale * zoom).coerceIn(0.85f, 3.0f)
                        val maxPanX = size.width * (nextZoom - 0.8f).coerceAtLeast(0.15f)
                        val maxPanY = size.height * (nextZoom - 0.8f).coerceAtLeast(0.15f)
                        val nextPan = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                            y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                        )
                        onTransformChange(nextZoom, nextPan)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        // Maintain an editorial 3:4 portrait scrapbook page sheet inside available viewport
        val pageAspect = 0.72f
        val availW = maxWidth
        val availH = maxHeight
        val (sheetW, sheetH) = remember(availW, availH) {
            val wByH = availH * pageAspect
            if (wByH <= availW) wByH to availH else availW to (availW / pageAspect)
        }
        val sheetWPx = with(density) { sheetW.toPx() }.coerceAtLeast(1f)
        val sheetHPx = with(density) { sheetH.toPx() }.coerceAtLeast(1f)

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = paperBgColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(width = sheetW, height = sheetH)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
                .clip(RoundedCornerShape(18.dp))
                .testTag("scrapbook_canvas_page")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 1: Paper background & texture guides
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawScrapbookPaper(page.paperBackground, guideColor)
                }

                // Layer 2: Scrapbook Collage Elements (Text, Photos, Stickers, Washi Tape, Stamps, Sticky Notes)
                page.elements.sortedBy { it.zIndex }.forEach { el ->
                    val isSelected = el.id == selectedElementId
                    val elW = sheetW * el.width
                    val elH = sheetH * el.height
                    val leftPx = (el.x * sheetWPx - (el.width * sheetWPx) / 2f).roundToInt()
                    val topPx = (el.y * sheetHPx - (el.height * sheetHPx) / 2f).roundToInt()

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(leftPx, topPx) }
                            .size(width = elW, height = elH)
                            .rotate(el.rotationDeg)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = 1.8.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(el.id, inkLayerActive, stylusOnlyInk) {
                                if (!currentInkActive || currentStylusOnly) {
                                    detectDragGestures(
                                        onDragStart = { onSelectElement(el.id) },
                                        onDrag = { change, dragAmount ->
                                            // Do not steal stylus strokes when stylus touches element
                                            if (change.type == PointerType.Stylus || change.type == PointerType.Eraser) {
                                                return@detectDragGestures
                                            }
                                            change.consume()
                                            val dxNorm = dragAmount.x / sheetWPx
                                            val dyNorm = dragAmount.y / sheetHPx
                                            onMoveElement(el.id, dxNorm, dyNorm)
                                        }
                                    )
                                }
                            }
                            .testTag("scrapbook_element_${el.id}")
                    ) {
                        ScrapbookElementVisual(
                            element = el,
                            onTapSelect = { onSelectElement(el.id) }
                        )
                    }
                }

                // Layer 3: High-Fidelity S Pen Handwriting & Drawing Layer (always receives Stylus events!)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page.id) {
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
                                        // Hardware Palm Rejection: cleanly cancel in-progress stroke
                                        activeStroke = null
                                        activePointerId = null
                                        lassoPoints = emptyList()
                                        continue
                                    }

                                    // Prefer Samsung S Pen / Stylus / Eraser pointer over palm/finger
                                    val preferredChange = event.changes.firstOrNull {
                                        it.type == PointerType.Stylus || it.type == PointerType.Eraser
                                    } ?: event.changes.firstOrNull() ?: continue

                                    val isStylusOrEraser = preferredChange.type == PointerType.Stylus ||
                                        preferredChange.type == PointerType.Eraser

                                    // If finger touch and either S-Pen Only mode OR Select/Arrange mode is active,
                                    // pass through so finger can pan/zoom/drag elements with zero accidental marks!
                                    if (!isStylusOrEraser && (currentStylusOnly || !currentInkActive)) {
                                        continue
                                    }

                                    // Multi-touch finger pinch should zoom, not draw
                                    if (!isStylusOrEraser && event.changes.size > 1) {
                                        activeStroke = null
                                        activePointerId = null
                                        continue
                                    }

                                    if (activePointerId != null && preferredChange.id != activePointerId) {
                                        if (isStylusOrEraser) {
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
                                        preferredChange.pressure.coerceIn(0.15f, 1.45f)
                                    } else {
                                        0.58f
                                    }

                                    val usingEraser = preferredChange.type == PointerType.Eraser ||
                                        currentTool == ScrapbookPenTool.ERASER
                                    val usingLasso = !usingEraser && currentTool == ScrapbookPenTool.LASSO

                                    if (preferredChange.pressed) {
                                        preferredChange.consume()
                                        if (usingEraser) {
                                            activeStroke = null
                                            eraseNearNormalized(nx, ny)
                                        } else if (usingLasso) {
                                            activePointerId = preferredChange.id
                                            lassoPoints = lassoPoints + Offset(nx, ny)
                                        } else if (activeStroke == null) {
                                            activePointerId = preferredChange.id
                                            val tool = currentTool
                                            activeStroke = InkStroke(
                                                tool = tool.name,
                                                colorArgb = currentColor,
                                                baseWidthDp = (tool.defaultWidthDp * currentThickness).coerceIn(1f, 36f),
                                                alpha = tool.alpha,
                                                points = listOf(InkPoint(nx, ny, pressure))
                                            )
                                        } else {
                                            val prev = activeStroke!!
                                            val last = prev.points.lastOrNull()
                                            val dist = if (last != null) hypot(nx - last.x, ny - last.y) else 1f
                                            if (dist >= 0.0022f) {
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
                                        if (usingLasso && lassoPoints.size >= 4) {
                                            val minX = lassoPoints.minOf { it.x }
                                            val maxX = lassoPoints.maxOf { it.x }
                                            val minY = lassoPoints.minOf { it.y }
                                            val maxY = lassoPoints.maxOf { it.y }
                                            val hitStrokes = committedStrokes.mapIndexedNotNull { idx, st ->
                                                val inside = st.points.any { p ->
                                                    p.x in minX..maxX && p.y in minY..maxY
                                                }
                                                if (inside) idx else null
                                            }
                                            val hitElements = currentElements.filter { el ->
                                                el.x in minX..maxX && el.y in minY..maxY
                                            }.map { it.id }
                                            currentOnLasso(hitStrokes, hitElements)
                                        }
                                        lassoPoints = emptyList()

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
                    committedStrokes.forEachIndexed { idx, stroke ->
                        drawScrapbookInkStroke(
                            stroke = stroke,
                            highlighted = idx in lassoSelectedStrokeIndices
                        )
                    }
                    activeStroke?.let { drawScrapbookInkStroke(it, highlighted = false) }
                    if (lassoPoints.size >= 2) {
                        val path = Path().apply {
                            moveTo(lassoPoints.first().x * size.width, lassoPoints.first().y * size.height)
                            lassoPoints.drop(1).forEach { pt ->
                                lineTo(pt.x * size.width, pt.y * size.height)
                            }
                        }
                        drawPath(
                            path = path,
                            color = Color(0xFF355E4B),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrapbookElementVisual(
    element: ScrapbookElement,
    onTapSelect: () -> Unit
) {
    when (element.kind) {
        ScrapbookElementKind.TEXT_BOX -> {
            val bg = if (element.backgroundArgb != 0L) Color(element.backgroundArgb) else Color.Transparent
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .padding(6.dp)
            ) {
                Text(
                    text = element.text.ifBlank { "Tap Edit to type" },
                    color = Color(element.colorArgb),
                    fontSize = element.fontSizeSp.sp,
                    fontWeight = if (element.isBold) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = if (element.isSerif) FontFamily.Serif else FontFamily.SansSerif,
                    textAlign = when (element.textAlign) {
                        1 -> TextAlign.Center
                        2 -> TextAlign.End
                        else -> TextAlign.Start
                    },
                    lineHeight = (element.fontSizeSp * 1.32f).sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ScrapbookElementKind.STICKY_NOTE -> {
            val noteBg = if (element.backgroundArgb != 0L) Color(element.backgroundArgb) else Color(0xFFFBF3D5)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = noteBg,
                shadowElevation = 3.dp,
                border = BorderStroke(0.8.dp, Color(0x22000000)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    Text(
                        text = element.text.ifBlank { "Sticky note" },
                        color = Color(element.colorArgb),
                        fontSize = element.fontSizeSp.sp,
                        fontFamily = if (element.isSerif) FontFamily.Serif else FontFamily.SansSerif,
                        lineHeight = (element.fontSizeSp * 1.32f).sp
                    )
                }
            }
        }

        ScrapbookElementKind.PHOTO -> {
            ScrapbookPhotoCard(element = element)
        }

        ScrapbookElementKind.WASHI_TAPE -> {
            val tapeColor = Color(element.colorArgb)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = tapeColor)
                // Subtle diagonal linen hatch for authentic washi texture
                val stripe = Color.White.copy(alpha = 0.22f)
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = stripe,
                        start = Offset(x, 0f),
                        end = Offset(x + size.height * 0.6f, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                    x += 10.dp.toPx()
                }
            }
        }

        ScrapbookElementKind.STAMP -> {
            val stampColor = Color(element.colorArgb)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = stampColor.copy(alpha = 0.08f),
                border = BorderStroke(1.8.dp, stampColor.copy(alpha = 0.78f)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                    Text(
                        text = element.text.ifBlank { "DAYLEAF" },
                        color = stampColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        ScrapbookElementKind.STICKER, ScrapbookElementKind.SHAPE -> {
            val kind = ScrapbookDecorativeKind.fromRaw(element.decorativeKind)
            val tint = Color(element.colorArgb)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDecorativeVector(kind, tint)
            }
        }
    }
}

@Composable
private fun ScrapbookPhotoCard(element: ScrapbookElement) {
    var bitmap by remember(element.photoPath) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(element.photoPath) {
        if (element.photoPath.isNotBlank()) {
            bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(element.photoPath)
                    if (!file.exists()) return@runCatching null
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }

    val shape = when (element.frameStyle) {
        PhotoFrameStyle.ARCH -> RoundedCornerShape(topStart = 90.dp, topEnd = 90.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
        PhotoFrameStyle.DECKLE -> RoundedCornerShape(4.dp)
        else -> RoundedCornerShape(10.dp)
    }
    val frameColor = when (element.frameStyle) {
        PhotoFrameStyle.DECKLE -> Color(0xFFF6EFE0)
        else -> Color(0xFFFFFDF9)
    }
    val innerPad = when (element.frameStyle) {
        PhotoFrameStyle.POLAROID -> 6.dp
        PhotoFrameStyle.DECKLE -> 5.dp
        else -> 3.dp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            shape = shape,
            color = frameColor,
            shadowElevation = 4.dp,
            border = BorderStroke(0.8.dp, Color(0x22000000)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = innerPad,
                        end = innerPad,
                        top = innerPad,
                        bottom = if (element.frameStyle == PhotoFrameStyle.POLAROID) 8.dp else innerPad
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(shape)
                        .background(Color(0xFFE7E2D8)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = bitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = element.caption.ifBlank { "Scrapbook photo" },
                            contentScale = if (element.cropFill) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "Photo",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6B655D)
                        )
                    }
                }
                if (element.frameStyle == PhotoFrameStyle.POLAROID || element.caption.isNotBlank()) {
                    Text(
                        text = element.caption.ifBlank { "Memory" },
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Serif,
                        color = Color(0xFF474139),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }
            }
        }
        if (element.frameStyle == PhotoFrameStyle.TAPED) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-6).dp)
                    .size(width = 48.dp, height = 14.dp)
                    .rotate(-3f)
                    .background(Color(0xCC95B29A))
            )
        }
    }
}

fun DrawScope.drawScrapbookPaper(style: ScrapbookPaperBackground, guideColor: Color) {
    when (style) {
        ScrapbookPaperBackground.PLAIN_WHITE,
        ScrapbookPaperBackground.WARM_IVORY,
        ScrapbookPaperBackground.PASTEL_SAGE,
        ScrapbookPaperBackground.PASTEL_BLUSH,
        ScrapbookPaperBackground.PASTEL_SKY -> Unit
        ScrapbookPaperBackground.LINED -> {
            val spacing = 26.dp.toPx()
            var y = spacing * 1.5f
            while (y < size.height) {
                drawLine(guideColor, Offset(18.dp.toPx(), y), Offset(size.width - 18.dp.toPx(), y), strokeWidth = 1.dp.toPx())
                y += spacing
            }
        }
        ScrapbookPaperBackground.DOTTED -> {
            val step = 20.dp.toPx()
            var y = step
            while (y < size.height) {
                var x = step
                while (x < size.width) {
                    drawCircle(guideColor, radius = 1.15.dp.toPx(), center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        ScrapbookPaperBackground.GRID -> {
            val step = 22.dp.toPx()
            var y = step
            while (y < size.height) {
                drawLine(guideColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
                y += step
            }
            var x = step
            while (x < size.width) {
                drawLine(guideColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8.dp.toPx())
                x += step
            }
        }
        ScrapbookPaperBackground.VINTAGE, ScrapbookPaperBackground.TEXTURED_LINEN -> {
            val step = 16.dp.toPx()
            var y = step
            while (y < size.height) {
                drawLine(guideColor.copy(alpha = 0.22f), Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7.dp.toPx())
                y += step
            }
            // Editorial inset border line
            drawRoundRect(
                color = guideColor.copy(alpha = 0.45f),
                topLeft = Offset(12.dp.toPx(), 12.dp.toPx()),
                size = Size(size.width - 24.dp.toPx(), size.height - 24.dp.toPx()),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawScrapbookInkStroke(stroke: InkStroke, highlighted: Boolean) {
    val pts = stroke.points
    if (pts.isEmpty()) return
    val basePx = stroke.baseWidthDp.dp.toPx()
    val isFountain = stroke.tool == ScrapbookPenTool.FOUNTAIN.name
    val isPencil = stroke.tool == ScrapbookPenTool.PENCIL.name
    val color = if (highlighted) {
        Color(0xFF355E4B).copy(alpha = 0.95f)
    } else {
        Color(stroke.colorArgb).copy(alpha = stroke.alpha.coerceIn(0.1f, 1f))
    }

    if (pts.size == 1) {
        val p = pts[0]
        drawCircle(
            color = color,
            radius = (basePx * (0.55f + p.pressure * 0.6f) / 2f).coerceAtLeast(1.2f),
            center = Offset(p.x * size.width, p.y * size.height)
        )
        return
    }

    for (i in 0 until pts.size - 1) {
        val a = pts[i]
        val b = pts[i + 1]
        val avgP = ((a.pressure + b.pressure) / 2f).coerceIn(0.2f, 1.45f)
        val widthPx = when {
            isFountain -> basePx * (0.42f + avgP * 1.18f)
            isPencil -> basePx * (0.65f + avgP * 0.45f)
            else -> basePx * (0.72f + avgP * 0.52f)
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

fun DrawScope.drawDecorativeVector(kind: ScrapbookDecorativeKind, tint: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    when (kind) {
        ScrapbookDecorativeKind.BOTANICAL_EUCALYPTUS,
        ScrapbookDecorativeKind.BOTANICAL_FERN,
        ScrapbookDecorativeKind.BOTANICAL_OLIVE -> {
            // Elegant curved botanical stem + paired oval leaves
            val stem = Path().apply {
                moveTo(w * 0.18f, h * 0.88f)
                quadraticTo(w * 0.46f, h * 0.50f, w * 0.82f, h * 0.14f)
            }
            drawPath(stem, tint, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            val leafOffsets = listOf(0.26f, 0.44f, 0.62f, 0.78f)
            leafOffsets.forEachIndexed { idx, t ->
                val sx = w * (0.18f + t * 0.64f)
                val sy = h * (0.88f - t * 0.74f)
                val side = if (idx % 2 == 0) -1f else 1f
                drawOval(
                    color = tint.copy(alpha = 0.34f),
                    topLeft = Offset(sx + side * w * 0.04f - w * 0.11f, sy - h * 0.08f),
                    size = Size(w * 0.22f, h * 0.15f)
                )
                drawOval(
                    color = tint.copy(alpha = 0.82f),
                    topLeft = Offset(sx + side * w * 0.04f - w * 0.11f, sy - h * 0.08f),
                    size = Size(w * 0.22f, h * 0.15f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }
        ScrapbookDecorativeKind.BOTANICAL_WILDFLOWER -> {
            drawLine(tint, Offset(cx, h * 0.92f), Offset(cx, h * 0.38f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            val r = minOf(w, h) * 0.16f
            for (k in 0 until 6) {
                val angle = Math.toRadians(k * 60.0)
                val px = cx + (cos(angle) * r).toFloat()
                val py = h * 0.34f + (sin(angle) * r).toFloat()
                drawCircle(tint.copy(alpha = 0.38f), radius = r * 0.62f, center = Offset(px, py))
                drawCircle(tint, radius = r * 0.62f, center = Offset(px, py), style = Stroke(width = 1.2.dp.toPx()))
            }
            drawCircle(Color(0xFFD4A84E), radius = r * 0.35f, center = Offset(cx, h * 0.34f))
        }
        ScrapbookDecorativeKind.PAPER_CLIP -> {
            val clipPath = Path().apply {
                moveTo(w * 0.36f, h * 0.80f)
                lineTo(w * 0.36f, h * 0.24f)
                quadraticTo(w * 0.36f, h * 0.10f, w * 0.52f, h * 0.10f)
                quadraticTo(w * 0.68f, h * 0.10f, w * 0.68f, h * 0.24f)
                lineTo(w * 0.68f, h * 0.74f)
                quadraticTo(w * 0.68f, h * 0.88f, w * 0.54f, h * 0.88f)
                quadraticTo(w * 0.42f, h * 0.88f, w * 0.42f, h * 0.74f)
                lineTo(w * 0.42f, h * 0.32f)
            }
            drawPath(clipPath, tint, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
        }
        ScrapbookDecorativeKind.LABEL_TAG -> {
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.06f, h * 0.18f),
                size = Size(w * 0.88f, h * 0.64f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = Color(0x66000000),
                topLeft = Offset(w * 0.10f, h * 0.24f),
                size = Size(w * 0.80f, h * 0.52f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        ScrapbookDecorativeKind.SHAPE_CIRCLE -> {
            drawCircle(tint, radius = minOf(w, h) * 0.44f, center = Offset(cx, cy))
        }
        ScrapbookDecorativeKind.SHAPE_ARCH -> {
            val arch = Path().apply {
                moveTo(w * 0.12f, h * 0.90f)
                lineTo(w * 0.12f, h * 0.44f)
                quadraticTo(w * 0.12f, h * 0.10f, cx, h * 0.10f)
                quadraticTo(w * 0.88f, h * 0.10f, w * 0.88f, h * 0.44f)
                lineTo(w * 0.88f, h * 0.90f)
                close()
            }
            drawPath(arch, tint)
        }
        ScrapbookDecorativeKind.SHAPE_STAR, ScrapbookDecorativeKind.DOODLE_SPARKLE -> {
            val outer = minOf(w, h) * 0.44f
            val inner = outer * 0.34f
            val path = Path()
            for (i in 0 until 8) {
                val r = if (i % 2 == 0) outer else inner
                val angle = Math.toRadians(i * 45.0 - 90.0)
                val x = cx + (cos(angle) * r).toFloat()
                val y = cy + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, tint.copy(alpha = 0.35f))
            drawPath(path, tint, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))
        }
        ScrapbookDecorativeKind.SHAPE_HEART -> {
            val heart = Path().apply {
                moveTo(cx, h * 0.84f)
                cubicTo(w * 0.08f, h * 0.56f, w * 0.10f, h * 0.18f, cx, h * 0.34f)
                cubicTo(w * 0.90f, h * 0.18f, w * 0.92f, h * 0.56f, cx, h * 0.84f)
                close()
            }
            drawPath(heart, tint.copy(alpha = 0.36f))
            drawPath(heart, tint, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
        }
        ScrapbookDecorativeKind.DOODLE_SWOOSH -> {
            val swoosh = Path().apply {
                moveTo(w * 0.08f, cy)
                quadraticTo(w * 0.34f, h * 0.24f, w * 0.52f, cy)
                quadraticTo(w * 0.74f, h * 0.74f, w * 0.92f, cy)
            }
            drawPath(swoosh, tint, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
        }
        else -> {
            drawRoundRect(
                color = tint.copy(alpha = 0.3f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
        }
    }
}
