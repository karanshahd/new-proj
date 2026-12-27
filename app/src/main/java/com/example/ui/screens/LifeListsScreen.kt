package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CelebrationCalendarHelper
import com.example.data.CelebrationMilestone
import com.example.data.CelebrationType
import com.example.data.DateUtils
import com.example.data.LifeListCategory
import com.example.data.LifeListItem
import com.example.data.LifeListStatus
import com.example.data.UpcomingCelebration
import com.example.ui.components.CelebrationEditorDialog
import com.example.ui.components.celebrationAccentFor
import com.example.ui.components.celebrationIconFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

enum class LifeHubSection(val label: String) {
    LISTS("Life Lists"),
    CELEBRATIONS("Celebrations")
}

fun lifeListIconFor(category: LifeListCategory): ImageVector = when (category) {
    LifeListCategory.BOOKS -> Icons.Rounded.AutoStories
    LifeListCategory.COURSES -> Icons.Rounded.School
    LifeListCategory.SKILLS -> Icons.Rounded.Psychology
    LifeListCategory.LANGUAGES -> Icons.Rounded.Translate
    LifeListCategory.PODCASTS -> Icons.Rounded.Headphones
    LifeListCategory.PLACES -> Icons.Rounded.Explore
    LifeListCategory.RESTAURANTS -> Icons.Rounded.Restaurant
}

fun lifeListAccentFor(category: LifeListCategory): Color = when (category) {
    LifeListCategory.BOOKS -> Color(0xFF7C3AED)
    LifeListCategory.COURSES -> Color(0xFF2563EB)
    LifeListCategory.SKILLS -> Color(0xFF059669)
    LifeListCategory.LANGUAGES -> Color(0xFF0891B2)
    LifeListCategory.PODCASTS -> Color(0xFFDB2777)
    LifeListCategory.PLACES -> Color(0xFFD97706)
    LifeListCategory.RESTAURANTS -> Color(0xFFEA580C)
}

@Composable
fun LifeListsScreen(
    items: List<LifeListItem>,
    celebrations: List<CelebrationMilestone>,
    upcomingCelebrations: List<UpcomingCelebration>,
    initialSection: LifeHubSection = LifeHubSection.LISTS,
    onSaveListItem: (LifeListItem) -> Unit,
    onAdvanceListProgress: (LifeListItem, Int) -> Unit,
    onToggleListCompleted: (LifeListItem) -> Unit,
    onRateListItem: (LifeListItem, Int) -> Unit,
    onDeleteListItem: (String) -> Unit,
    onLoadStarterItems: () -> Unit,
    onSaveCelebration: (CelebrationMilestone) -> Unit,
    onToggleCelebrationAchieved: (CelebrationMilestone) -> Unit,
    onDeleteCelebration: (String) -> Unit,
    onCelebrate: () -> Unit
) {
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var selectedCategory by remember { mutableStateOf<LifeListCategory?>(null) }
    var selectedStatus by remember { mutableStateOf<LifeListStatus?>(null) }

    var editingListItem by remember { mutableStateOf<LifeListItem?>(null) }
    var showAddListItem by remember { mutableStateOf(false) }

    var editingCelebration by remember { mutableStateOf<CelebrationMilestone?>(null) }
    var showAddCelebration by remember { mutableStateOf(false) }

    val filteredItems = remember(items, selectedCategory, selectedStatus) {
        items.filter { item ->
            val catOk = selectedCategory == null || LifeListCategory.fromRaw(item.category) == selectedCategory
            val statusOk = selectedStatus == null || LifeListStatus.fromRaw(item.status) == selectedStatus
            catOk && statusOk
        }.sortedWith(
            compareBy<LifeListItem> {
                when (LifeListStatus.fromRaw(it.status)) {
                    LifeListStatus.IN_PROGRESS -> 0
                    LifeListStatus.WISHLIST -> 1
                    LifeListStatus.COMPLETED -> 2
                }
            }.thenByDescending { it.updatedAtMillis }
        )
    }

    val sortedCelebrations = remember(celebrations) {
        celebrations.sortedWith(
            compareBy<CelebrationMilestone> {
                val days = CelebrationCalendarHelper.daysUntilOccurrence(it)
                if (days < 0) 10000 - days else days
            }.thenBy { it.title }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header + Add Button
            item(key = "hub_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeSection == LifeHubSection.LISTS) "CURATED WISHLISTS" else "MILESTONES & JOY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (activeSection == LifeHubSection.LISTS) "Life Lists" else "Celebrations",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Button(
                        onClick = {
                            if (activeSection == LifeHubSection.LISTS) {
                                editingListItem = null
                                showAddListItem = true
                            } else {
                                editingCelebration = null
                                showAddCelebration = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("life_hub_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (activeSection == LifeHubSection.LISTS) "Add Item" else "Add Event")
                    }
                }
            }

            // 2. Segmented Switcher: Life Lists | Celebrations
            item(key = "hub_switcher") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LifeHubSection.entries.forEach { section ->
                            val selected = activeSection == section
                            val count = if (section == LifeHubSection.LISTS) items.size else celebrations.size
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { activeSection = section }
                                    .testTag("life_hub_tab_${section.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (section == LifeHubSection.LISTS) Icons.Rounded.Bookmarks else Icons.Rounded.Celebration,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${section.label} ($count)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeSection == LifeHubSection.LISTS) {
                // 3. Category Horizontal Filter Pills (All + 7 Categories)
                item(key = "category_filters") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("life_list_category_row")
                    ) {
                        item(key = "cat_all") {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All (${items.size})") }
                            )
                        }
                        items(LifeListCategory.entries, key = { it.name }) { cat ->
                            val catCount = items.count { LifeListCategory.fromRaw(it.category) == cat }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text("${cat.shortLabel} ($catCount)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = lifeListIconFor(cat),
                                        contentDescription = null,
                                        tint = lifeListAccentFor(cat),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("life_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }

                // 4. Status Filter Chips
                item(key = "status_filters") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatus = null },
                            label = { Text("Any Status") }
                        )
                        LifeListStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = if (selectedStatus == st) null else st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }

                // 5. Empty State or List Cards
                if (filteredItems.isEmpty()) {
                    item(key = "lists_empty") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (items.isEmpty()) "Start your personal Life Lists" else "No items match this filter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Track books to read, courses, skills, languages, podcasts, places to visit, and restaurants to try.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (items.isEmpty()) {
                                        FilledTonalButton(
                                            onClick = onLoadStarterItems,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("load_starter_life_lists")
                                        ) {
                                            Text("Load Starter Ideas")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            editingListItem = null
                                            showAddListItem = true
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Add New")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredItems, key = { it.id }) { item ->
                        LifeListItemCard(
                            item = item,
                            onEdit = {
                                editingListItem = item
                                showAddListItem = true
                            },
                            onAdvanceProgress = { delta -> onAdvanceListProgress(item, delta) },
                            onToggleCompleted = { onToggleListCompleted(item) },
                            onRate = { stars -> onRateListItem(item, stars) },
                            onDelete = { onDeleteListItem(item.id) }
                        )
                    }
                }
            } else {
                // CELEBRATIONS & MILESTONES TAB
                if (upcomingCelebrations.isNotEmpty()) {
                    item(key = "upcoming_strip") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "COMING UP SOON",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(upcomingCelebrations, key = { it.milestone.id }) { up ->
                                    val type = CelebrationType.fromRaw(up.milestone.type)
                                    val accent = celebrationAccentFor(type)
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = accent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .width(210.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { onCelebrate() }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = celebrationIconFor(type),
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = when {
                                                        up.isToday -> "TODAY!"
                                                        up.daysUntil == 1 -> "Tomorrow"
                                                        else -> "In ${up.daysUntil} days"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                            }
                                            Text(
                                                text = up.milestone.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = DateUtils.formatDayMonth(up.milestone.dateKey),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (sortedCelebrations.isEmpty()) {
                    item(key = "celebrations_empty") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Celebration,
                                    contentDescription = null,
                                    tint = Color(0xFFEC4899),
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Celebrate life's best moments",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Add birthdays, anniversaries, big life goals, and personal achievements. Dayleaf counts down and celebrates with confetti!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        editingCelebration = null
                                        showAddCelebration = true
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("empty_add_celebration_button")
                                ) {
                                    Text("Add First Celebration")
                                }
                            }
                        }
                    }
                } else {
                    items(sortedCelebrations, key = { it.id }) { milestone ->
                        CelebrationMilestoneCard(
                            milestone = milestone,
                            onEdit = {
                                editingCelebration = milestone
                                showAddCelebration = true
                            },
                            onToggleAchieved = { onToggleCelebrationAchieved(milestone) },
                            onCelebrate = onCelebrate,
                            onDelete = { onDeleteCelebration(milestone.id) }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddListItem) {
        LifeListItemEditorDialog(
            initial = editingListItem,
            defaultCategory = selectedCategory ?: LifeListCategory.BOOKS,
            onDismiss = {
                showAddListItem = false
                editingListItem = null
            },
            onSave = { saved ->
                onSaveListItem(saved)
                showAddListItem = false
                editingListItem = null
            }
        )
    }

    if (showAddCelebration) {
        CelebrationEditorDialog(
            initial = editingCelebration,
            onDismiss = {
                showAddCelebration = false
                editingCelebration = null
            },
            onSave = { saved ->
                onSaveCelebration(saved)
                showAddCelebration = false
                editingCelebration = null
            }
        )
    }
}

@Composable
private fun LifeListItemCard(
    item: LifeListItem,
    onEdit: () -> Unit,
    onAdvanceProgress: (Int) -> Unit,
    onToggleCompleted: () -> Unit,
    onRate: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val category = LifeListCategory.fromRaw(item.category)
    val status = LifeListStatus.fromRaw(item.status)
    val accent = lifeListAccentFor(category)
    val isDone = status == LifeListStatus.COMPLETED

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDone) accent.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (isDone) accent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("life_list_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = lifeListIconFor(category),
                            contentDescription = category.label,
                            tint = accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = category.shortLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = "• ${status.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier.testTag("toggle_life_item_${item.id}")
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isDone) "Mark incomplete" else "Mark completed",
                        tint = if (isDone) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isDone) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.16f)
                    )
                    Text(
                        text = "${item.progressPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    FilledTonalButton(
                        onClick = { onAdvanceProgress(15) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("+15%")
                    }
                }
            } else {
                // 1–5 Star Rating row for completed items
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { onRate(star) }) {
                                Icon(
                                    imageVector = if (star <= item.rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "Rate $star stars",
                                    tint = if (star <= item.rating) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    if (item.completedDateKey.isNotBlank()) {
                        Text(
                            text = "Done ${DateUtils.formatDayMonth(item.completedDateKey)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF16A34A),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (item.note.isNotBlank()) {
                Text(
                    text = item.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit item",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete item",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CelebrationMilestoneCard(
    milestone: CelebrationMilestone,
    onEdit: () -> Unit,
    onToggleAchieved: () -> Unit,
    onCelebrate: () -> Unit,
    onDelete: () -> Unit
) {
    val type = CelebrationType.fromRaw(milestone.type)
    val accent = celebrationAccentFor(type)
    val days = remember(milestone) { CelebrationCalendarHelper.daysUntilOccurrence(milestone) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (days == 0 || milestone.isAchieved) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.2.dp, if (days == 0 || milestone.isAchieved) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("celebration_card_${milestone.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.20f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = celebrationIconFor(type),
                            contentDescription = type.label,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${type.label.uppercase()}${if (milestone.repeatsYearly) " • YEARLY" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = milestone.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(DateUtils.formatDayMonthYear(milestone.dateKey))
                            when {
                                milestone.isAchieved -> append(" • Achieved!")
                                days == 0 -> append(" • Today!")
                                days == 1 -> append(" • Tomorrow")
                                days in 2..365 -> append(" • In $days days")
                                days < 0 -> append(" • ${-days}d ago")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onCelebrate) {
                    Icon(
                        imageVector = Icons.Rounded.Celebration,
                        contentDescription = "Celebrate with confetti",
                        tint = accent
                    )
                }
            }

            if (milestone.note.isNotBlank()) {
                Text(
                    text = milestone.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (type == CelebrationType.LIFE_GOAL || type == CelebrationType.ACHIEVEMENT) {
                    OutlinedButton(
                        onClick = onToggleAchieved,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (milestone.isAchieved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (milestone.isAchieved) "Achieved" else "Mark Achieved")
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit milestone",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete milestone",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LifeListItemEditorDialog(
    initial: LifeListItem?,
    defaultCategory: LifeListCategory,
    onDismiss: () -> Unit,
    onSave: (LifeListItem) -> Unit
) {
    var category by remember(initial) {
        mutableStateOf(if (initial != null) LifeListCategory.fromRaw(initial.category) else defaultCategory)
    }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var status by remember(initial) {
        mutableStateOf(if (initial != null) LifeListStatus.fromRaw(initial.status) else LifeListStatus.WISHLIST)
    }
    var progress by remember(initial) { mutableIntStateOf(initial?.progressPercent ?: 0) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add to Life Lists" else "Edit List Item",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LifeListCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = lifeListIconFor(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Title (${category.label})") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("life_item_title_input")
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(120) },
                    label = { Text(category.subtitleHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LifeListStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = {
                                status = st
                                if (st == LifeListStatus.COMPLETED) progress = 100
                                if (st == LifeListStatus.WISHLIST && progress == 100) progress = 0
                            },
                            label = { Text(st.label) }
                        )
                    }
                }

                if (status != LifeListStatus.COMPLETED) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Progress", style = MaterialTheme.typography.labelMedium)
                            Text("$progress%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = progress.toFloat(),
                            onValueChange = {
                                progress = it.roundToInt()
                                if (progress >= 100) status = LifeListStatus.COMPLETED
                                else if (progress > 0 && status == LifeListStatus.WISHLIST) status = LifeListStatus.IN_PROGRESS
                            },
                            valueRange = 0f..100f
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(400) },
                    label = { Text("Notes / takeaways (optional)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        val done = status == LifeListStatus.COMPLETED
                        onSave(
                            (initial ?: LifeListItem()).copy(
                                category = category.name,
                                title = cleanTitle,
                                subtitle = subtitle.trim(),
                                status = status.name,
                                progressPercent = if (done) 100 else progress.coerceIn(0, 99),
                                completedDateKey = if (done) (initial?.completedDateKey?.ifBlank { DateUtils.todayKey() } ?: DateUtils.todayKey()) else "",
                                note = note.trim()
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_life_item_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
