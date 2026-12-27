package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyEntry
import com.example.data.challenges.PersonalChallengesState
import com.example.data.languages.DailyLanguagesState
import com.example.data.nutrition.NutritionJournalState
import com.example.data.scrapbook.ScrapbookAssetHelper
import com.example.data.scrapbook.ScrapbookWorkspaceState
import com.example.data.yearbook.YearbookCustomization
import com.example.data.yearbook.YearbookEdition
import com.example.data.yearbook.YearbookEngine
import com.example.data.yearbook.YearbookExporter
import com.example.data.yearbook.YearbookSectionId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YearbookScreen(
    entries: List<DailyEntry>,
    scrapbook: ScrapbookWorkspaceState,
    nutrition: NutritionJournalState,
    challenges: PersonalChallengesState,
    languages: DailyLanguagesState,
    customization: YearbookCustomization,
    currencySymbol: String,
    onUpdateCustomization: (YearbookCustomization) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showReflectionsDialog by remember { mutableStateOf(false) }

    val activeYear = customization.year.takeIf { it in 2020..2100 } ?: LocalDate.now().year
    val edition = remember(activeYear, entries, scrapbook, nutrition, challenges, languages, customization) {
        YearbookEngine.compile(
            year = activeYear,
            entries = entries,
            scrapbook = scrapbook,
            nutrition = nutrition,
            challenges = challenges,
            languages = languages,
            customization = customization
        )
    }

    val sections = remember(customization) { customization.visibleSections() }
    val pagerState = rememberPagerState(pageCount = { sections.size.coerceAtLeast(1) })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "My Year with Dayleaf",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    "${edition.year} Edition • Page ${pagerState.currentPage + 1} of ${sections.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(
                    onClick = { showReflectionsDialog = true },
                    modifier = Modifier.testTag("yearbook_edit_reflections")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit yearbook reflections")
                }
                IconButton(
                    onClick = { showCustomizeSheet = true },
                    modifier = Modifier.testTag("yearbook_customize_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Customize yearbook sections")
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            pageSpacing = 12.dp
        ) { pageIdx ->
            val section = sections.getOrNull(pageIdx) ?: YearbookSectionId.COVER
            YearbookMagazinePage(
                edition = edition,
                section = section,
                currencySymbol = currencySymbol,
                onEditReflections = { showReflectionsDialog = true }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val currentSection = sections.getOrNull(pagerState.currentPage) ?: YearbookSectionId.COVER
                    scope.launch {
                        val png = YearbookExporter.exportSectionPng(context, edition, currentSection, currencySymbol)
                        if (png != null) {
                            ScrapbookAssetHelper.shareFile(context, png, "image/png", "Share Yearbook Page")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("yearbook_share_page_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Page")
            }
            Button(
                onClick = {
                    scope.launch {
                        val pdf = YearbookExporter.exportFullPdf(context, edition, currencySymbol)
                        if (pdf != null) {
                            ScrapbookAssetHelper.shareFile(context, pdf, "application/pdf", "Export Yearbook PDF")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("yearbook_export_pdf_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export PDF")
            }
        }
    }

    if (showCustomizeSheet) {
        YearbookCustomizeSheet(
            customization = customization,
            onDismiss = { showCustomizeSheet = false },
            onSave = { updated ->
                onUpdateCustomization(updated)
                showCustomizeSheet = false
            }
        )
    }

    if (showReflectionsDialog) {
        YearbookReflectionsDialog(
            customization = customization,
            onDismiss = { showReflectionsDialog = false },
            onSave = { updated ->
                onUpdateCustomization(updated)
                showReflectionsDialog = false
            }
        )
    }
}

@Composable
private fun YearbookMagazinePage(
    edition: YearbookEdition,
    section: YearbookSectionId,
    currencySymbol: String,
    onEditReflections: () -> Unit
) {
    if (section == YearbookSectionId.COVER) {
        Card(
            shape = RoundedCornerShape(30.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(R.drawable.img_yearbook_cover_1798050419277),
                    contentDescription = "Dayleaf Yearbook Cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "ANNUAL EDITION",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            edition.year.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "My Year with Dayleaf",
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = FontFamily.Serif,
                            color = Color.White
                        )
                        Text(
                            edition.customization.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${edition.recordedDays} days chronicled • ${edition.journalEntriesCount} reflections • ${edition.scrapbookPagesCount} scrapbook pages",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
        return
    }

    Card(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text(
                    "CHAPTER • ${edition.year}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    section.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
            }

            when (section) {
                YearbookSectionId.AT_A_GLANCE -> {
                    item {
                        YearbookStatGrid(
                            listOf(
                                "Days Recorded" to edition.recordedDays.toString(),
                                "Journal Entries" to edition.journalEntriesCount.toString(),
                                "Words Written" to edition.totalWordsWritten.toString(),
                                "Scrapbook Pages" to edition.scrapbookPagesCount.toString(),
                                "Habit Check-Ins" to edition.habitCompletions.toString(),
                                "Places Visited" to edition.uniquePlacesCount.toString()
                            )
                        )
                    }
                }

                YearbookSectionId.EMOTIONAL_JOURNEY -> {
                    item {
                        YearbookStatGrid(
                            listOf(
                                "Average Mood" to (edition.avgMood?.let { "${"%.1f".format(it)} / 5" } ?: "No data"),
                                "Most Frequent" to (edition.topMoodLabel ?: "No data"),
                                "Brightest Day" to (edition.happiestDateKey ?: "—")
                            )
                        )
                    }
                    if (!edition.happiestHighlight.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Remembered Moment", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "\"${edition.happiestHighlight}\"",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontFamily = FontFamily.Serif,
                                        fontStyle = FontStyle.Italic
                                    )
                                }
                            }
                        }
                    }
                }

                YearbookSectionId.HEALTH_NOURISHMENT -> {
                    item {
                        YearbookStatGrid(
                            listOf(
                                "Average Sleep" to (edition.avgSleepHours?.let { "${"%.1f".format(it)} hrs" } ?: "No data"),
                                "Steps Recorded" to edition.totalSteps.toString(),
                                "Exercise Time" to "${edition.totalExerciseMinutes} min",
                                "Avg Hydration" to (edition.avgWaterLiters?.let { "${"%.2f".format(it)} L" } ?: "No data"),
                                "Meals Logged" to edition.mealsLoggedCount.toString()
                            )
                        )
                    }
                }

                YearbookSectionId.HABITS_CHALLENGES -> {
                    item {
                        YearbookStatGrid(
                            listOf(
                                "Habit Completions" to edition.habitCompletions.toString(),
                                "Challenges Finished" to edition.challengesCompleted.toString(),
                                "Challenge Check-Ins" to edition.challengeCheckIns.toString()
                            )
                        )
                    }
                }

                YearbookSectionId.LANGUAGES_LEARNING -> {
                    item {
                        YearbookStatGrid(
                            listOf(
                                "Words Mastered" to edition.languageWordsMastered.toString(),
                                "Practice Days" to edition.languagePracticeDays.toString()
                            )
                        )
                    }
                }

                YearbookSectionId.PLACES_MEMORIES -> {
                    item {
                        Text(
                            if (edition.topPlaces.isEmpty()) "No places recorded yet in ${edition.year}."
                            else "Most Visited Spots: ${edition.topPlaces.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (edition.photoMemories.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(edition.photoMemories, key = { it.path }) { mem ->
                                    YearbookPhotoTile(path = mem.path, caption = mem.caption, dateKey = mem.dateKey)
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                "Photos from your Daily Journal and Digital Scrapbook automatically appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                YearbookSectionId.FINANCIAL_OVERVIEW -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Private Section (Opt-in)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    item {
                        YearbookStatGrid(
                            listOf(
                                "Recorded Spending" to (edition.totalSpending?.let { "$currencySymbol${it.roundToInt()}" } ?: "No data")
                            )
                        )
                    }
                }

                YearbookSectionId.REFLECTIONS -> {
                    item {
                        ReflectionBlock("What I learned this year", edition.customization.reflectionLearned)
                    }
                    item {
                        ReflectionBlock("What I am proud of", edition.customization.reflectionProudOf)
                    }
                    item {
                        ReflectionBlock("What I am leaving behind", edition.customization.reflectionLeaveBehind)
                    }
                    item {
                        ReflectionBlock("Intentions for ${edition.year + 1}", edition.customization.reflectionNextYear)
                    }
                    item {
                        OutlinedButton(onClick = onEditReflections) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Reflections")
                        }
                    }
                }

                YearbookSectionId.COVER -> Unit
            }
        }
    }
}

@Composable
private fun YearbookStatGrid(pairs: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        pairs.chunked(2).forEach { rowPairs ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowPairs.forEach { (label, value) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (rowPairs.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ReflectionBlock(prompt: String, answer: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(prompt, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                answer.ifBlank { "Tap Edit Reflections to add your personal note." },
                style = MaterialTheme.typography.bodyMedium,
                color = if (answer.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun YearbookPhotoTile(path: String, caption: String, dateKey: String) {
    var bmp by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) {
        bmp = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(path)
                if (!f.exists()) return@runCatching null
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Column(modifier = Modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp!!,
                    contentDescription = caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(dateKey, style = MaterialTheme.typography.labelSmall)
            }
        }
        Text(caption, style = MaterialTheme.typography.labelSmall, maxLines = 2)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YearbookCustomizeSheet(
    customization: YearbookCustomization,
    onDismiss: () -> Unit,
    onSave: (YearbookCustomization) -> Unit
) {
    var order by remember { mutableStateOf(customization.sectionOrder) }
    var hidden by remember { mutableStateOf(customization.hiddenSections) }
    var includeFinance by remember { mutableStateOf(customization.includeFinancialSection) }
    var subtitle by remember { mutableStateOf(customization.subtitle) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Customize Yearbook", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Cover subtitle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Include Financial Section", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("Hidden by default for privacy before exporting or sharing.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = includeFinance,
                    onCheckedChange = { enabled ->
                        includeFinance = enabled
                        hidden = if (enabled) hidden - YearbookSectionId.FINANCIAL_OVERVIEW
                        else hidden + YearbookSectionId.FINANCIAL_OVERVIEW
                    }
                )
            }
            order.forEachIndexed { idx, sec ->
                if (sec == YearbookSectionId.FINANCIAL_OVERVIEW && !includeFinance) return@forEachIndexed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(sec.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            val list = order.toMutableList()
                            val item = list.removeAt(idx)
                            list.add(idx - 1, item)
                            order = list
                        }
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move section up")
                    }
                    IconButton(
                        enabled = idx < order.lastIndex,
                        onClick = {
                            val list = order.toMutableList()
                            val item = list.removeAt(idx)
                            list.add(idx + 1, item)
                            order = list
                        }
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move section down")
                    }
                    if (sec != YearbookSectionId.COVER) {
                        Switch(
                            checked = sec !in hidden,
                            onCheckedChange = { visible ->
                                hidden = if (visible) hidden - sec else hidden + sec
                            }
                        )
                    }
                }
            }
            Button(
                onClick = {
                    onSave(
                        customization.copy(
                            subtitle = subtitle.trim().ifBlank { "A private anthology of days lived" },
                            sectionOrder = order,
                            hiddenSections = hidden,
                            includeFinancialSection = includeFinance
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Yearbook Layout")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun YearbookReflectionsDialog(
    customization: YearbookCustomization,
    onDismiss: () -> Unit,
    onSave: (YearbookCustomization) -> Unit
) {
    var learned by remember { mutableStateOf(customization.reflectionLearned) }
    var proud by remember { mutableStateOf(customization.reflectionProudOf) }
    var leaveBehind by remember { mutableStateOf(customization.reflectionLeaveBehind) }
    var nextYear by remember { mutableStateOf(customization.reflectionNextYear) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yearbook Reflections") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = learned,
                    onValueChange = { learned = it },
                    label = { Text("What I learned this year") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = proud,
                    onValueChange = { proud = it },
                    label = { Text("What I am proud of") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = leaveBehind,
                    onValueChange = { leaveBehind = it },
                    label = { Text("What I am leaving behind") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextYear,
                    onValueChange = { nextYear = it },
                    label = { Text("Intentions for next year") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        customization.copy(
                            reflectionLearned = learned.trim(),
                            reflectionProudOf = proud.trim(),
                            reflectionLeaveBehind = leaveBehind.trim(),
                            reflectionNextYear = nextYear.trim()
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
