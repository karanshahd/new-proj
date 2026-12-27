package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.scrapbook.PhotoFrameStyle
import com.example.data.scrapbook.ScrapbookAssetHelper
import com.example.data.scrapbook.ScrapbookCollection
import com.example.data.scrapbook.ScrapbookDecorativeKind
import com.example.data.scrapbook.ScrapbookElement
import com.example.data.scrapbook.ScrapbookElementKind
import com.example.data.scrapbook.ScrapbookPage
import com.example.data.scrapbook.ScrapbookPaperBackground
import com.example.data.scrapbook.ScrapbookPenTool
import com.example.data.scrapbook.ScrapbookTemplateType
import com.example.data.scrapbook.ScrapbookTemplates
import com.example.data.scrapbook.ScrapbookWorkspaceState
import com.example.ui.components.InkStrokeSerializer
import com.example.ui.components.ScrapbookInteractiveCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private val EditorialInkPalette = listOf(
    "Ink Black" to 0xFF1F2421L,
    "Forest Sage" to 0xFF2D5A45L,
    "Indigo" to 0xFF3E458AL,
    "Terracotta" to 0xFFC75B3AL,
    "Ochre Gold" to 0xFFC89B3CL,
    "Plum Berry" to 0xFF9C3E65L,
    "Ocean Slate" to 0xFF1F6B88L,
    "Warm Chalk" to 0xFFF4F1EAL
)

private val CustomPaperHexSwatches = listOf(
    "" to "Default",
    "#FFFDF8" to "Alabaster",
    "#F5EFE2" to "Oatmeal",
    "#EBF2EB" to "Eucalyptus",
    "#F6ECEA" to "Clay Blush",
    "#E9F0F5" to "Sky Mist",
    "#1E221F" to "Charcoal"
)

private enum class ScrapbookSheet {
    NONE,
    DECORATIONS,
    PAPER_AND_TEMPLATES,
    COLLECTIONS,
    EDIT_ELEMENT
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScrapbookEditorScreen(
    dateKey: String,
    workspace: ScrapbookWorkspaceState,
    dailyEntryForDate: DailyEntry?,
    onSavePage: (ScrapbookPage) -> Unit,
    onDeletePage: (String) -> Unit,
    onDuplicatePage: (ScrapbookPage) -> Unit,
    onReorderDatePages: (String, String, Int) -> Unit,
    onCreateCollection: (ScrapbookCollection) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pagesForDate = remember(workspace.pages, dateKey) {
        workspace.pages.filter { it.dateKey == dateKey }.sortedBy { it.pageOrder }
    }

    var activePageId by remember(dateKey) { mutableStateOf(pagesForDate.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(pagesForDate.size, dateKey) {
        if (pagesForDate.none { it.id == activePageId }) {
            activePageId = pagesForDate.firstOrNull()?.id.orEmpty()
        }
    }

    // Ensure at least one page exists for the selected date when opening the scrapbook editor
    var draftPage by remember(activePageId, dateKey) {
        mutableStateOf(
            pagesForDate.firstOrNull { it.id == activePageId }
                ?: ScrapbookTemplates.createPageFromTemplate(
                    template = ScrapbookTemplateType.DAILY_JOURNAL,
                    dateKey = dateKey,
                    locationName = dailyEntryForDate?.locationName.orEmpty(),
                    moodLabel = dailyEntryForDate?.moodLabel.orEmpty()
                )
        )
    }

    val undoHistory = remember(draftPage.id) { mutableStateListOf<ScrapbookPage>() }
    val redoHistory = remember(draftPage.id) { mutableStateListOf<ScrapbookPage>() }

    var inkLayerActive by remember { mutableStateOf(true) }
    var activeTool by remember { mutableStateOf(ScrapbookPenTool.PEN) }
    var inkColorArgb by remember { mutableStateOf(EditorialInkPalette.first().second) }
    var thicknessMultiplier by remember { mutableFloatStateOf(1.0f) }
    var stylusOnlyInk by remember { mutableStateOf(false) }

    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var lassoStrokeIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var openSheet by remember { mutableStateOf(ScrapbookSheet.NONE) }
    var showNewCollectionDialog by remember { mutableStateOf(false) }
    var autosaveLabel by remember { mutableStateOf("Saved ✓") }

    fun commitPageChange(recordUndo: Boolean = true, transform: (ScrapbookPage) -> ScrapbookPage) {
        if (recordUndo) {
            undoHistory.add(draftPage)
            if (undoHistory.size > 30) undoHistory.removeAt(0)
            redoHistory.clear()
        }
        val next = transform(draftPage).copy(updatedAtMillis = System.currentTimeMillis())
        draftPage = next
        activePageId = next.id
        autosaveLabel = "Saved ✓"
        onSavePage(next)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val paths = withContext(Dispatchers.IO) {
                    uris.mapNotNull { ScrapbookAssetHelper.copyPickedPhoto(context, it) }
                }
                if (paths.isNotEmpty()) {
                    commitPageChange { p ->
                        var z = (p.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                        val added = paths.mapIndexed { idx, path ->
                            ScrapbookElement(
                                kind = ScrapbookElementKind.PHOTO,
                                x = (0.35f + idx * 0.14f).coerceAtMost(0.75f),
                                y = (0.45f + idx * 0.08f).coerceAtMost(0.76f),
                                width = 0.44f,
                                height = 0.30f,
                                rotationDeg = if (idx % 2 == 0) -2.5f else 2.5f,
                                zIndex = z++,
                                photoPath = path,
                                frameStyle = PhotoFrameStyle.POLAROID,
                                caption = DateUtils.formatShortDate(dateKey)
                            )
                        }
                        selectedElementId = added.last().id
                        inkLayerActive = false
                        p.copy(elements = p.elements + added)
                    }
                    onNotify("Added ${paths.size} photo${if (paths.size > 1) "s" else ""} to page.")
                }
            }
        }
    }

    val hasClassicDiaryToDuplicate = remember(dailyEntryForDate, workspace.pages, dateKey) {
        val e = dailyEntryForDate ?: return@remember false
        val hasContent = e.diaryText.isNotBlank() || e.diaryTitle.isNotBlank() ||
            e.inkStrokesJson.isNotBlank() || e.photoPath.isNotBlank()
        val alreadyDuplicated = workspace.pages.any { it.sourceDiaryDateKey == dateKey }
        hasContent && !alreadyDuplicated
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 1.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = {
                                    onSavePage(draftPage)
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("scrapbook_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close scrapbook")
                            }
                            Column {
                                Text(
                                    text = draftPage.title.ifBlank { "Digital Scrapbook" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${DateUtils.formatShortDate(dateKey)} · $autosaveLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (undoHistory.isNotEmpty()) {
                                        redoHistory.add(draftPage)
                                        val prev = undoHistory.removeAt(undoHistory.lastIndex)
                                        draftPage = prev
                                        onSavePage(prev)
                                    }
                                },
                                enabled = undoHistory.isNotEmpty(),
                                modifier = Modifier.testTag("scrapbook_undo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                            }
                            IconButton(
                                onClick = {
                                    if (redoHistory.isNotEmpty()) {
                                        undoHistory.add(draftPage)
                                        val next = redoHistory.removeAt(redoHistory.lastIndex)
                                        draftPage = next
                                        onSavePage(next)
                                    }
                                },
                                enabled = redoHistory.isNotEmpty(),
                                modifier = Modifier.testTag("scrapbook_redo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                            }
                            IconButton(
                                onClick = { openSheet = ScrapbookSheet.COLLECTIONS },
                                modifier = Modifier.testTag("scrapbook_collections_btn")
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = "Collections & pages")
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        onSavePage(draftPage)
                                        val file = withContext(Dispatchers.IO) {
                                            ScrapbookAssetHelper.exportPageAsHighResPng(context, draftPage)
                                        }
                                        if (file != null) {
                                            ScrapbookAssetHelper.shareFile(
                                                context = context,
                                                file = file,
                                                mimeType = "image/png",
                                                chooserTitle = "Export Scrapbook Page"
                                            )
                                        } else {
                                            onNotify("Could not export scrapbook image.")
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("scrapbook_export_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Export high-resolution page")
                            }
                        }
                    }

                    // Multi-page strip for this date + safe Diary Duplicate banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val effectivePages = if (pagesForDate.isEmpty()) listOf(draftPage) else pagesForDate
                        effectivePages.forEachIndexed { idx, p ->
                            FilterChip(
                                selected = p.id == draftPage.id,
                                onClick = {
                                    onSavePage(draftPage)
                                    draftPage = p
                                    activePageId = p.id
                                    selectedElementId = null
                                    lassoStrokeIndices = emptySet()
                                },
                                label = { Text("Page ${idx + 1}") },
                                modifier = Modifier.testTag("scrapbook_page_chip_$idx")
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                onSavePage(draftPage)
                                val newPage = ScrapbookTemplates.createPageFromTemplate(
                                    template = ScrapbookTemplateType.FREEFORM,
                                    dateKey = dateKey,
                                    collectionId = draftPage.collectionId
                                ).copy(pageOrder = effectivePages.size, title = "Page ${effectivePages.size + 1}")
                                draftPage = newPage
                                activePageId = newPage.id
                                onSavePage(newPage)
                                onNotify("Added new scrapbook page.")
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("scrapbook_add_page_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Page", style = MaterialTheme.typography.labelMedium)
                        }

                        if (hasClassicDiaryToDuplicate && dailyEntryForDate != null) {
                            OutlinedButton(
                                onClick = {
                                    val copy = ScrapbookTemplates.duplicateFromDailyEntry(dailyEntryForDate)
                                        .copy(pageOrder = effectivePages.size)
                                    draftPage = copy
                                    activePageId = copy.id
                                    onSavePage(copy)
                                    onNotify("Copied today's diary into a new Scrapbook page. Original diary untouched.")
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("scrapbook_import_diary_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy Classic Diary", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Contextual Selected Element Bar
                    val selectedEl = draftPage.elements.firstOrNull { it.id == selectedElementId }
                    if (selectedEl != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { openSheet = ScrapbookSheet.EDIT_ELEMENT },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    commitPageChange { p ->
                                        p.copy(elements = p.elements.map {
                                            if (it.id == selectedEl.id) it.copy(
                                                width = (it.width * 1.12f).coerceAtMost(0.94f),
                                                height = (it.height * 1.12f).coerceAtMost(0.90f)
                                            ) else it
                                        })
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Larger") }
                            OutlinedButton(
                                onClick = {
                                    commitPageChange { p ->
                                        p.copy(elements = p.elements.map {
                                            if (it.id == selectedEl.id) it.copy(
                                                width = (it.width * 0.88f).coerceAtLeast(0.10f),
                                                height = (it.height * 0.88f).coerceAtLeast(0.05f)
                                            ) else it
                                        })
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Smaller") }
                            IconButton(
                                onClick = {
                                    commitPageChange { p ->
                                        p.copy(elements = p.elements.map {
                                            if (it.id == selectedEl.id) it.copy(rotationDeg = it.rotationDeg - 10f) else it
                                        })
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate left")
                            }
                            IconButton(
                                onClick = {
                                    commitPageChange { p ->
                                        p.copy(elements = p.elements.map {
                                            if (it.id == selectedEl.id) it.copy(rotationDeg = it.rotationDeg + 10f) else it
                                        })
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate right")
                            }
                            IconButton(
                                onClick = {
                                    commitPageChange { p ->
                                        val dup = selectedEl.copy(
                                            id = UUID.randomUUID().toString(),
                                            x = (selectedEl.x + 0.05f).coerceAtMost(0.9f),
                                            y = (selectedEl.y + 0.05f).coerceAtMost(0.9f),
                                            zIndex = (p.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
                                        )
                                        selectedElementId = dup.id
                                        p.copy(elements = p.elements + dup)
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate element")
                            }
                            IconButton(
                                onClick = {
                                    commitPageChange { p ->
                                        p.copy(elements = p.elements.filterNot { it.id == selectedEl.id })
                                    }
                                    selectedElementId = null
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete element", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    // Contextual Lasso Stroke Action Bar
                    if (lassoStrokeIndices.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${lassoStrokeIndices.size} ink stroke(s) selected",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { lassoStrokeIndices = emptySet() }) { Text("Clear") }
                                FilledTonalButton(
                                    onClick = {
                                        val strokes = InkStrokeSerializer.decode(draftPage.inkStrokesJson)
                                        val kept = strokes.filterIndexed { idx, _ -> idx !in lassoStrokeIndices }
                                        commitPageChange { it.copy(inkStrokesJson = InkStrokeSerializer.encode(kept)) }
                                        lassoStrokeIndices = emptySet()
                                    }
                                ) {
                                    Text("Delete Selected")
                                }
                            }
                        }
                    }

                    // Primary Mode + Insert Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = inkLayerActive,
                            onClick = {
                                inkLayerActive = true
                                selectedElementId = null
                            },
                            label = { Text("Ink / S Pen") },
                            leadingIcon = { Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("scrapbook_mode_ink")
                        )
                        FilterChip(
                            selected = !inkLayerActive,
                            onClick = { inkLayerActive = false },
                            label = { Text("Arrange") },
                            leadingIcon = { Icon(Icons.Rounded.PanTool, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("scrapbook_mode_arrange")
                        )
                        FilterChip(
                            selected = stylusOnlyInk,
                            onClick = { stylusOnlyInk = !stylusOnlyInk },
                            label = { Text("S-Pen Only") },
                            modifier = Modifier.testTag("scrapbook_spen_only")
                        )
                        FilledTonalButton(
                            onClick = {
                                commitPageChange { p ->
                                    val el = ScrapbookElement(
                                        kind = ScrapbookElementKind.TEXT_BOX,
                                        x = 0.50f, y = 0.45f, width = 0.68f, height = 0.16f,
                                        zIndex = (p.elements.maxOfOrNull { it.zIndex } ?: 0) + 1,
                                        text = "Tap Edit to write your note..."
                                    )
                                    selectedElementId = el.id
                                    inkLayerActive = false
                                    openSheet = ScrapbookSheet.EDIT_ELEMENT
                                    p.copy(elements = p.elements + el)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("scrapbook_add_text_btn")
                        ) {
                            Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Text")
                        }
                        FilledTonalButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("scrapbook_add_photo_btn")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Photos")
                        }
                        FilledTonalButton(
                            onClick = { openSheet = ScrapbookSheet.DECORATIONS },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("scrapbook_decorations_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Decor")
                        }
                        FilledTonalButton(
                            onClick = { openSheet = ScrapbookSheet.PAPER_AND_TEMPLATES },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("scrapbook_paper_btn")
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paper")
                        }
                        if (zoomScale != 1f || panOffset != Offset.Zero) {
                            IconButton(onClick = { zoomScale = 1f; panOffset = Offset.Zero }) {
                                Icon(Icons.Rounded.ZoomOutMap, contentDescription = "Reset zoom")
                            }
                        }
                    }

                    // S Pen Tool & Ink Palette Bar (shown when ink layer is active)
                    if (inkLayerActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ScrapbookPenTool.entries.forEach { tool ->
                                val icon = when (tool) {
                                    ScrapbookPenTool.PEN -> Icons.Rounded.Edit
                                    ScrapbookPenTool.PENCIL -> Icons.Rounded.Draw
                                    ScrapbookPenTool.FOUNTAIN -> Icons.Rounded.Brush
                                    ScrapbookPenTool.HIGHLIGHTER -> Icons.Rounded.Highlight
                                    ScrapbookPenTool.ERASER -> Icons.Rounded.CleaningServices
                                    ScrapbookPenTool.LASSO -> Icons.Rounded.Gesture
                                }
                                FilterChip(
                                    selected = activeTool == tool,
                                    onClick = { activeTool = tool },
                                    label = { Text(tool.label, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    modifier = Modifier.testTag("scrapbook_tool_${tool.name.lowercase()}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                EditorialInkPalette.forEach { (_, argb) ->
                                    val selected = inkColorArgb == argb &&
                                        activeTool != ScrapbookPenTool.ERASER &&
                                        activeTool != ScrapbookPenTool.LASSO
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .clickable {
                                                inkColorArgb = argb
                                                if (activeTool == ScrapbookPenTool.ERASER || activeTool == ScrapbookPenTool.LASSO) {
                                                    activeTool = ScrapbookPenTool.PEN
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(if (argb == 0xFFF4F1EAL) Color(0xFF1F2421) else Color.White)
                                            )
                                        }
                                    }
                                }
                            }
                            Slider(
                                value = thicknessMultiplier,
                                onValueChange = { thicknessMultiplier = it },
                                valueRange = 0.5f..2.6f,
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(10.dp)
        ) {
            ScrapbookInteractiveCanvas(
                page = draftPage,
                activeTool = activeTool,
                inkColorArgb = inkColorArgb,
                thicknessMultiplier = thicknessMultiplier,
                stylusOnlyInk = stylusOnlyInk,
                inkLayerActive = inkLayerActive,
                selectedElementId = selectedElementId,
                zoomScale = zoomScale,
                panOffset = panOffset,
                onTransformChange = { z, pan ->
                    zoomScale = z
                    panOffset = pan
                },
                onSelectElement = { id ->
                    selectedElementId = id
                    if (id != null) inkLayerActive = false
                },
                onMoveElement = { id, dx, dy ->
                    commitPageChange(recordUndo = false, transform = { p ->
                        p.copy(elements = p.elements.map { el ->
                            if (el.id == id) {
                                el.copy(
                                    x = (el.x + dx).coerceIn(0.05f, 0.95f),
                                    y = (el.y + dy).coerceIn(0.05f, 0.95f)
                                )
                            } else el
                        })
                    })
                },
                onInkStrokesCommitted = { json ->
                    commitPageChange { it.copy(inkStrokesJson = json) }
                },
                onLassoCaptured = { strokeIdx, elIds ->
                    lassoStrokeIndices = strokeIdx.toSet()
                    if (elIds.isNotEmpty()) {
                        selectedElementId = elIds.first()
                    }
                },
                lassoSelectedStrokeIndices = lassoStrokeIndices
            )
        }
    }

    // Bottom Sheet: Adult Decorative Library (Washi Tapes, Botanicals, Stamps, Sticky Notes, Shapes)
    if (openSheet == ScrapbookSheet.DECORATIONS) {
        ModalBottomSheet(onDismissRequest = { openSheet = ScrapbookSheet.NONE }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("Editorial Decorative Library", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Washi tapes, botanical art, stamps, paper clips, and sticky notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    FilledTonalButton(
                        onClick = {
                            commitPageChange { p ->
                                val note = ScrapbookElement(
                                    kind = ScrapbookElementKind.STICKY_NOTE,
                                    x = 0.50f, y = 0.55f, width = 0.52f, height = 0.24f, rotationDeg = -1.5f,
                                    zIndex = (p.elements.maxOfOrNull { it.zIndex } ?: 0) + 1,
                                    text = "A small thought to keep...",
                                    backgroundArgb = 0xFFFBF3D5L,
                                    colorArgb = 0xFF2D271EL
                                )
                                selectedElementId = note.id
                                inkLayerActive = false
                                p.copy(elements = p.elements + note)
                            }
                            openSheet = ScrapbookSheet.EDIT_ELEMENT
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.StickyNote2, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Warm Sticky Note")
                    }
                }
                val grouped = ScrapbookDecorativeKind.entries.groupBy { it.category }
                grouped.forEach { (category, itemsList) ->
                    item(key = "cat_$category") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(category.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsList.forEach { dec ->
                                    OutlinedButton(
                                        onClick = {
                                            val kind = when (dec.category) {
                                                "Tape" -> ScrapbookElementKind.WASHI_TAPE
                                                "Stamp" -> ScrapbookElementKind.STAMP
                                                "Shape" -> ScrapbookElementKind.SHAPE
                                                else -> ScrapbookElementKind.STICKER
                                            }
                                            val stampText = when (dec) {
                                                ScrapbookDecorativeKind.STAMP_DATE -> DateUtils.formatShortDate(dateKey)
                                                ScrapbookDecorativeKind.STAMP_LOCATION -> dailyEntryForDate?.locationName?.ifBlank { "HERE NOW" } ?: "HERE NOW"
                                                ScrapbookDecorativeKind.STAMP_TRAVEL -> "TRAVEL LOG"
                                                ScrapbookDecorativeKind.STAMP_MOOD -> dailyEntryForDate?.moodLabel?.ifBlank { "PRESENT" }?.uppercase() ?: "PRESENT"
                                                else -> ""
                                            }
                                            commitPageChange { p ->
                                                val el = ScrapbookElement(
                                                    kind = kind,
                                                    x = 0.50f,
                                                    y = 0.35f,
                                                    width = if (kind == ScrapbookElementKind.WASHI_TAPE) 0.44f else if (kind == ScrapbookElementKind.STAMP) 0.32f else 0.24f,
                                                    height = if (kind == ScrapbookElementKind.WASHI_TAPE) 0.055f else if (kind == ScrapbookElementKind.STAMP) 0.09f else 0.18f,
                                                    rotationDeg = if (kind == ScrapbookElementKind.WASHI_TAPE) -4f else 0f,
                                                    zIndex = (p.elements.maxOfOrNull { it.zIndex } ?: 0) + 1,
                                                    decorativeKind = dec.name,
                                                    text = stampText,
                                                    colorArgb = dec.defaultColorArgb
                                                )
                                                selectedElementId = el.id
                                                inkLayerActive = false
                                                p.copy(elements = p.elements + el)
                                            }
                                            openSheet = ScrapbookSheet.NONE
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(dec.defaultColorArgb))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(dec.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    // Bottom Sheet: Paper Backgrounds, Custom Paper Color & 10 Reusable Page Templates
    if (openSheet == ScrapbookSheet.PAPER_AND_TEMPLATES) {
        ModalBottomSheet(onDismissRequest = { openSheet = ScrapbookSheet.NONE }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("Paper & Page Templates", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                item {
                    Text("PAPER STYLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScrapbookPaperBackground.entries.forEach { bg ->
                            FilterChip(
                                selected = draftPage.paperBackground == bg && draftPage.customPaperColorHex.isBlank(),
                                onClick = {
                                    commitPageChange { it.copy(paperBackground = bg, customPaperColorHex = "") }
                                },
                                label = { Text(bg.label) }
                            )
                        }
                    }
                }
                item {
                    Text("CUSTOM PAPER TINT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CustomPaperHexSwatches.forEach { (hex, label) ->
                            FilterChip(
                                selected = draftPage.customPaperColorHex == hex,
                                onClick = { commitPageChange { it.copy(customPaperColorHex = hex) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                item {
                    Text("REUSABLE TEMPLATES (CREATES NEW PAGE)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                items(ScrapbookTemplateType.entries) { tpl ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSavePage(draftPage)
                                val created = ScrapbookTemplates.createPageFromTemplate(
                                    template = tpl,
                                    dateKey = dateKey,
                                    collectionId = draftPage.collectionId,
                                    locationName = dailyEntryForDate?.locationName.orEmpty(),
                                    moodLabel = dailyEntryForDate?.moodLabel.orEmpty()
                                ).copy(pageOrder = pagesForDate.size)
                                draftPage = created
                                activePageId = created.id
                                onSavePage(created)
                                openSheet = ScrapbookSheet.NONE
                                onNotify("Created \"${tpl.label}\" page.")
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(tpl.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    // Bottom Sheet: Page Manager & Named Collections
    if (openSheet == ScrapbookSheet.COLLECTIONS) {
        ModalBottomSheet(onDismissRequest = { openSheet = ScrapbookSheet.NONE }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pages & Collections", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        FilledTonalButton(onClick = { showNewCollectionDialog = true }) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Collection")
                        }
                    }
                }
                item {
                    var titleEdit by remember(draftPage.id) { mutableStateOf(draftPage.title) }
                    OutlinedTextField(
                        value = titleEdit,
                        onValueChange = {
                            titleEdit = it.take(80)
                            commitPageChange(recordUndo = false) { p -> p.copy(title = titleEdit) }
                        },
                        label = { Text("Current Page Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            onDuplicatePage(draftPage)
                            openSheet = ScrapbookSheet.NONE
                            onNotify("Duplicated page.")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Duplicate Page")
                        }
                        if (pagesForDate.size > 1) {
                            OutlinedButton(onClick = {
                                val idToDel = draftPage.id
                                onDeletePage(idToDel)
                                openSheet = ScrapbookSheet.NONE
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete Page", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                if (workspace.collections.isNotEmpty()) {
                    item {
                        Text("ASSIGN TO COLLECTION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(workspace.collections, key = { it.id }) { col ->
                        val assigned = draftPage.collectionId == col.id
                        val count = workspace.pages.count { it.collectionId == col.id }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (assigned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    commitPageChange { it.copy(collectionId = if (assigned) "" else col.id) }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(col.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("$count page(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (assigned) Icon(Icons.Rounded.Check, contentDescription = "Assigned")
                                IconButton(onClick = { onDeleteCollection(col.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete collection")
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    // Bottom Sheet: Edit Selected Element (Text Formatting / Photo Frames / Captions)
    val editingEl = draftPage.elements.firstOrNull { it.id == selectedElementId }
    if (openSheet == ScrapbookSheet.EDIT_ELEMENT && editingEl != null) {
        ModalBottomSheet(onDismissRequest = { openSheet = ScrapbookSheet.NONE }) {
            var textVal by remember(editingEl.id) { mutableStateOf(editingEl.text) }
            var captionVal by remember(editingEl.id) { mutableStateOf(editingEl.caption) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit ${editingEl.kind.label}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (editingEl.kind == ScrapbookElementKind.PHOTO) {
                    OutlinedTextField(
                        value = captionVal,
                        onValueChange = {
                            captionVal = it.take(80)
                            commitPageChange(recordUndo = false) { p ->
                                p.copy(elements = p.elements.map { if (it.id == editingEl.id) it.copy(caption = captionVal) else it })
                            }
                        },
                        label = { Text("Photo Caption") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("FRAME STYLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PhotoFrameStyle.entries.forEach { st ->
                            FilterChip(
                                selected = editingEl.frameStyle == st,
                                onClick = {
                                    commitPageChange { p ->
                                        p.copy(elements = p.elements.map { if (it.id == editingEl.id) it.copy(frameStyle = st) else it })
                                    }
                                },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    FilterChip(
                        selected = editingEl.cropFill,
                        onClick = {
                            commitPageChange { p ->
                                p.copy(elements = p.elements.map { if (it.id == editingEl.id) it.copy(cropFill = !it.cropFill) else it })
                            }
                        },
                        label = { Text(if (editingEl.cropFill) "Crop: Fill Frame" else "Crop: Fit Whole Photo") }
                    )
                } else {
                    OutlinedTextField(
                        value = textVal,
                        onValueChange = {
                            textVal = it.take(2000)
                            commitPageChange(recordUndo = false) { p ->
                                p.copy(elements = p.elements.map { if (it.id == editingEl.id) it.copy(text = textVal) else it })
                            }
                        },
                        label = { Text("Text Content") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = editingEl.isBold,
                            onClick = {
                                commitPageChange { p ->
                                    p.copy(elements = p.elements.map { if (it.id == editingEl.id) it.copy(isBold = !it.isBold) else it })
                                }
                            },
                            label = { Text("Bold") }
                        )
                        FilterChip(
                            selected = editingEl.isSerif,
                            onClick = {
                                commitPageChange { p ->
                                    p.copy(elements = p.elements.map { if (it.id == editingEl.id) it.copy(isSerif = !it.isSerif) else it })
                                }
                            },
                            label = { Text("Editorial Serif") }
                        )
                        FilterChip(
                            selected = editingEl.textAlign == 1,
                            onClick = {
                                commitPageChange { p ->
                                    p.copy(elements = p.elements.map {
                                        if (it.id == editingEl.id) it.copy(textAlign = if (it.textAlign == 1) 0 else 1) else it
                                    })
                                }
                            },
                            label = { Text("Centered") }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Size", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(12.dp))
                        Slider(
                            value = editingEl.fontSizeSp,
                            onValueChange = { sz ->
                                commitPageChange(recordUndo = false) { p ->
                                    p.copy(elements = p.elements.map { if (it.id == editingEl.id) it.copy(fontSizeSp = sz) else it })
                                }
                            },
                            valueRange = 11f..28f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = { openSheet = ScrapbookSheet.NONE },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Done") }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showNewCollectionDialog) {
        var name by remember { mutableStateOf("") }
        var sub by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCollectionDialog = false },
            title = { Text("New Scrapbook Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text("Collection Name") }, singleLine = true)
                    OutlinedTextField(value = sub, onValueChange = { sub = it.take(80) }, label = { Text("Subtitle (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val col = ScrapbookCollection(name = name.trim(), subtitle = sub.trim())
                            onCreateCollection(col)
                            commitPageChange { it.copy(collectionId = col.id) }
                            showNewCollectionDialog = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCollectionDialog = false }) { Text("Cancel") }
            }
        )
    }
}
