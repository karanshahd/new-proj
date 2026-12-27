package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.nutrition.CuratedWholeFoodsLibrary
import com.example.data.nutrition.CustomRecipe
import com.example.data.nutrition.DailyNutritionSummary
import com.example.data.nutrition.FoodItem
import com.example.data.nutrition.FoodLookupService
import com.example.data.nutrition.MealLogEntry
import com.example.data.nutrition.MealSlot
import com.example.data.nutrition.NutritionAnalytics
import com.example.data.nutrition.NutritionJournalState
import com.example.data.nutrition.NutritionObjective
import com.example.data.nutrition.NutritionTargets
import com.example.data.nutrition.PeriodNutritionAnalytics
import com.example.data.nutrition.RecipeIngredient
import com.example.data.nutrition.SavedMealTemplate
import com.example.data.scanner.OnDeviceScanParsers
import com.example.ui.components.NutritionScannerReviewSheet
import com.example.ui.components.ScannedFoodDraft
import com.example.ui.components.SmartCameraScannerDialog
import com.example.ui.components.SmartScannerMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionJournalScreen(
    dateKey: String,
    state: NutritionJournalState,
    todayWaterLiters: Double,
    onAddWaterLiters: (Double) -> Unit,
    onLogMeal: (MealLogEntry) -> Unit,
    onDeleteMealLog: (String) -> Unit,
    onSaveCustomFood: (FoodItem) -> Unit,
    onToggleFavoriteFood: (String) -> Unit,
    onSaveMealTemplate: (SavedMealTemplate) -> Unit,
    onSaveRecipe: (CustomRecipe) -> Unit,
    onDeleteRecipe: (String) -> Unit,
    onUpdateTargets: (NutritionTargets) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeAddSlot by remember { mutableStateOf<MealSlot?>(null) }
    var showObjectivesSheet by remember { mutableStateOf(false) }
    var showRecipeDialog by remember { mutableStateOf(false) }
    var activeScannerMode by remember { mutableStateOf<SmartScannerMode?>(null) }
    var isLookingUpBarcode by remember { mutableStateOf(false) }
    var scannedFoodDraft by remember { mutableStateOf<ScannedFoodDraft?>(null) }

    val dayLogs = remember(state.logs, dateKey) { state.logsForDate(dateKey) }
    val summary = remember(dayLogs, dateKey) { NutritionAnalytics.summarizeDay(dateKey, dayLogs) }
    val weeklyStats = remember(state.logs, dateKey) {
        NutritionAnalytics.summarizeLastDays(state.logs, dateKey, 7)
    }
    val monthlyStats = remember(state.logs, dateKey) {
        val ym = runCatching { YearMonth.from(LocalDate.parse(dateKey)) }.getOrElse { YearMonth.now() }
        NutritionAnalytics.summarizeMonth(state.logs, ym)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Nutrition Journal", fontWeight = FontWeight.SemiBold)
                        Text(
                            state.targets.objective.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("nutrition_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { activeScannerMode = SmartScannerMode.FOOD_BARCODE },
                        modifier = Modifier.testTag("nutrition_scan_barcode_top_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan food barcode")
                    }
                    IconButton(
                        onClick = { showObjectivesSheet = true },
                        modifier = Modifier.testTag("nutrition_objectives_button")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Nutrition goals and preferences")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Today") },
                    modifier = Modifier.testTag("nutrition_tab_today")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Recipes (${state.recipes.size})") },
                    modifier = Modifier.testTag("nutrition_tab_recipes")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Trends") },
                    modifier = Modifier.testTag("nutrition_tab_trends")
                )
            }

            when (selectedTab) {
                0 -> NutritionTodayTab(
                    dateKey = dateKey,
                    targets = state.targets,
                    summary = summary,
                    dayLogs = dayLogs,
                    todayWaterLiters = todayWaterLiters,
                    savedMeals = state.savedMeals,
                    onAddWaterLiters = onAddWaterLiters,
                    onOpenAddForSlot = { activeAddSlot = it },
                    onScanBarcode = { activeScannerMode = SmartScannerMode.FOOD_BARCODE },
                    onScanNutritionLabel = { activeScannerMode = SmartScannerMode.NUTRITION_LABEL },
                    isLookingUpBarcode = isLookingUpBarcode,
                    onDeleteLog = onDeleteMealLog,
                    onLogSavedMeal = { template ->
                        template.items.forEach { item ->
                            onLogMeal(
                                MealLogEntry(
                                    dateKey = dateKey,
                                    slot = template.defaultSlot,
                                    foodName = item.name,
                                    servingDescription = item.servingDescription,
                                    servings = 1.0,
                                    caloriesKcal = item.caloriesKcal,
                                    proteinG = item.proteinG,
                                    carbsG = item.carbsG,
                                    fatG = item.fatG,
                                    fiberG = item.fiberG,
                                    sugarG = item.sugarG,
                                    sourceLabel = item.sourceLabel,
                                    isEstimate = item.isEstimate
                                )
                            )
                        }
                    }
                )

                1 -> NutritionRecipesTab(
                    recipes = state.recipes,
                    onCreateRecipe = { showRecipeDialog = true },
                    onDeleteRecipe = onDeleteRecipe,
                    onLogRecipeServing = { recipe, slot ->
                        onLogMeal(
                            MealLogEntry(
                                dateKey = dateKey,
                                slot = slot,
                                foodName = recipe.title,
                                servingDescription = "1 serving (1/${recipe.servingsCount})",
                                servings = 1.0,
                                caloriesKcal = recipe.caloriesPerServing,
                                proteinG = recipe.proteinPerServing,
                                carbsG = recipe.carbsPerServing,
                                fatG = recipe.fatPerServing,
                                fiberG = recipe.fiberPerServing,
                                sugarG = recipe.sugarPerServing,
                                sourceLabel = "My Recipe",
                                isEstimate = false,
                                photoPath = recipe.photoPath
                            )
                        )
                    }
                )

                else -> NutritionTrendsTab(
                    targets = state.targets,
                    weekly = weeklyStats,
                    monthly = monthlyStats
                )
            }
        }
    }

    val slotForSheet = activeAddSlot
    if (slotForSheet != null) {
        AddMealBottomSheet(
            dateKey = dateKey,
            initialSlot = slotForSheet,
            state = state,
            onDismiss = { activeAddSlot = null },
            onCopyPhoto = { uri -> copyNutritionPhoto(context, uri) },
            onLogMeal = { entry ->
                onLogMeal(entry)
                activeAddSlot = null
            },
            onSaveCustomFood = onSaveCustomFood,
            onToggleFavorite = onToggleFavoriteFood,
            onSaveMealTemplate = onSaveMealTemplate
        )
    }

    if (showObjectivesSheet) {
        NutritionObjectivesSheet(
            current = state.targets,
            onDismiss = { showObjectivesSheet = false },
            onSave = { updated ->
                onUpdateTargets(updated)
                showObjectivesSheet = false
            }
        )
    }

    if (showRecipeDialog) {
        CreateRecipeDialog(
            onDismiss = { showRecipeDialog = false },
            onCopyPhoto = { uri -> copyNutritionPhoto(context, uri) },
            onSave = { recipe ->
                onSaveRecipe(recipe)
                showRecipeDialog = false
            }
        )
    }

    val scannerMode = activeScannerMode
    if (scannerMode != null) {
        SmartCameraScannerDialog(
            mode = scannerMode,
            onDismiss = { activeScannerMode = null },
            onBarcodeDetected = { code ->
                activeScannerMode = null
                isLookingUpBarcode = true
                scope.launch {
                    val found = FoodLookupService.lookupByBarcode(code)
                    isLookingUpBarcode = false
                    scannedFoodDraft = ScannedFoodDraft.FromBarcode(code, found)
                }
            },
            onTextRecognized = { rawText ->
                activeScannerMode = null
                val parsed = OnDeviceScanParsers.parseNutritionLabel(rawText)
                scannedFoodDraft = ScannedFoodDraft.FromLabel(parsed)
            }
        )
    }

    val draftToReview = scannedFoodDraft
    if (draftToReview != null) {
        val defaultSlot = remember {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            when {
                hour < 11 -> MealSlot.BREAKFAST
                hour < 15 -> MealSlot.LUNCH
                hour < 21 -> MealSlot.DINNER
                else -> MealSlot.SNACK
            }
        }
        NutritionScannerReviewSheet(
            dateKey = dateKey,
            draft = draftToReview,
            defaultSlot = defaultSlot,
            onDismiss = { scannedFoodDraft = null },
            onSwitchToLabelScan = {
                scannedFoodDraft = null
                activeScannerMode = SmartScannerMode.NUTRITION_LABEL
            },
            onConfirmLog = { entry, customFood ->
                if (customFood != null) onSaveCustomFood(customFood)
                onLogMeal(entry)
                scannedFoodDraft = null
            }
        )
    }
}

@Composable
private fun NutritionTodayTab(
    dateKey: String,
    targets: NutritionTargets,
    summary: DailyNutritionSummary,
    dayLogs: List<MealLogEntry>,
    todayWaterLiters: Double,
    savedMeals: List<SavedMealTemplate>,
    onAddWaterLiters: (Double) -> Unit,
    onOpenAddForSlot: (MealSlot) -> Unit,
    onScanBarcode: () -> Unit,
    onScanNutritionLabel: () -> Unit,
    isLookingUpBarcode: Boolean,
    onDeleteLog: (String) -> Unit,
    onLogSavedMeal: (SavedMealTemplate) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onScanBarcode,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nutrition_scan_barcode_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isLookingUpBarcode) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column {
                            Text(
                                "Scan Barcode",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "1-tap product lookup",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = onScanNutritionLabel,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nutrition_scan_label_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.DocumentScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Column {
                            Text(
                                "Scan Label",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                "On-device OCR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        item {
            NutritionDashboardCard(
                targets = targets,
                summary = summary,
                todayWaterLiters = todayWaterLiters,
                onAddWaterLiters = onAddWaterLiters
            )
        }

        if (savedMeals.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saved Meals",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(savedMeals, key = { it.id }) { template ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                onClick = { onLogSavedMeal(template) },
                                modifier = Modifier.testTag("saved_meal_${template.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            template.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "${template.items.size} items • ${template.defaultSlot.shortLabel}",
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
        }

        items(MealSlot.entries, key = { it.name }) { slot ->
            val slotLogs = dayLogs.filter { it.slot == slot }
            MealSlotCard(
                slot = slot,
                logs = slotLogs,
                showCalories = targets.showCaloriesOnDashboard || targets.objective.emphasizeCalories,
                onAdd = { onOpenAddForSlot(slot) },
                onDelete = onDeleteLog
            )
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun NutritionDashboardCard(
    targets: NutritionTargets,
    summary: DailyNutritionSummary,
    todayWaterLiters: Double,
    onAddWaterLiters: (Double) -> Unit
) {
    val showCalories = targets.showCaloriesOnDashboard || targets.objective.emphasizeCalories
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        if (showCalories) "Daily Nourishment" else "Mindful Nourishment",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (summary.mealCount == 0) "Log meals or drinks to see your daily balance"
                        else "${summary.mealCount} ${if (summary.mealCount == 1) "entry" else "entries"} recorded today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        targets.objective.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (showCalories) {
                    NutrientRingBadge(
                        label = "Calories",
                        valueText = summary.caloriesKcal?.roundToInt()?.toString() ?: "—",
                        targetText = "/ ${targets.dailyCaloriesKcal}",
                        progress = ((summary.caloriesKcal ?: 0.0) / targets.dailyCaloriesKcal.coerceAtLeast(1)).toFloat(),
                        ringColor = primaryColor,
                        trackColor = trackColor
                    )
                } else {
                    NutrientRingBadge(
                        label = "Meals",
                        valueText = summary.mealCount.toString(),
                        targetText = "logged",
                        progress = (summary.mealCount / 4f).coerceIn(0f, 1f),
                        ringColor = primaryColor,
                        trackColor = trackColor
                    )
                }
                NutrientRingBadge(
                    label = "Protein",
                    valueText = summary.proteinG?.let { "${it.roundToInt()}g" } ?: "—",
                    targetText = "/ ${targets.dailyProteinG}g",
                    progress = ((summary.proteinG ?: 0.0) / targets.dailyProteinG.coerceAtLeast(1)).toFloat(),
                    ringColor = secondaryColor,
                    trackColor = trackColor
                )
                NutrientRingBadge(
                    label = "Fibre",
                    valueText = summary.fiberG?.let { "${it.roundToInt()}g" } ?: "—",
                    targetText = "/ ${targets.dailyFiberG}g",
                    progress = ((summary.fiberG ?: 0.0) / targets.dailyFiberG.coerceAtLeast(1)).toFloat(),
                    ringColor = tertiaryColor,
                    trackColor = trackColor
                )
            }

            // Macronutrient distribution bar (only when macro data exists)
            val p = summary.proteinG ?: 0.0
            val c = summary.carbsG ?: 0.0
            val f = summary.fatG ?: 0.0
            val totalMacro = p + c + f
            if (totalMacro > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "P ${NutritionAnalytics.formatNutrient(summary.proteinG, "g")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondaryColor
                        )
                        Text(
                            "C ${NutritionAnalytics.formatNutrient(summary.carbsG, "g")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryColor
                        )
                        Text(
                            "F ${NutritionAnalytics.formatNutrient(summary.fatG, "g")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tertiaryColor
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        val pW = (p / totalMacro).toFloat() * size.width
                        val cW = (c / totalMacro).toFloat() * size.width
                        drawRect(color = secondaryColor, topLeft = Offset.Zero, size = Size(pW, size.height))
                        drawRect(color = primaryColor, topLeft = Offset(pW, 0f), size = Size(cW, size.height))
                        drawRect(color = tertiaryColor, topLeft = Offset(pW + cW, 0f), size = Size(size.width - pW - cW, size.height))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Integrated hydration controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Default.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            "Hydration • ${"%.2f".format(todayWaterLiters)} / ${"%.1f".format(targets.dailyWaterLiters)} L",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                        LinearProgressIndicator(
                            progress = { (todayWaterLiters / targets.dailyWaterLiters.coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(130.dp)
                                .padding(top = 4.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onAddWaterLiters(0.25) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("nutrition_add_water_250")
                    ) {
                        Text("+250ml", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onAddWaterLiters(0.5) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("nutrition_add_water_500")
                    ) {
                        Text("+500ml", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientRingBadge(
    label: String,
    valueText: String,
    targetText: String,
    progress: Float,
    ringColor: Color,
    trackColor: Color
) {
    val clamped = progress.coerceIn(0f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 7.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(valueText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(
                    targetText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun MealSlotCard(
    slot: MealSlot,
    logs: List<MealLogEntry>,
    showCalories: Boolean,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Default.LocalDining,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(slot.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val slotKcal = logs.mapNotNull { it.caloriesKcal }.takeIf { it.isNotEmpty() }?.sum()
                        if (showCalories && slotKcal != null) {
                            Text(
                                "${slotKcal.roundToInt()} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onAdd,
                    modifier = Modifier.testTag("nutrition_add_${slot.name.lowercase()}")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add ${slot.label}")
                }
            }

            if (logs.isEmpty()) {
                Text(
                    "Nothing logged yet for ${slot.label.lowercase()}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                logs.forEach { entry ->
                    MealLogItemRow(entry = entry, showCalories = showCalories, onDelete = { onDelete(entry.id) })
                }
            }
        }
    }
}

@Composable
private fun MealLogItemRow(
    entry: MealLogEntry,
    showCalories: Boolean,
    onDelete: () -> Unit
) {
    val thumb by rememberDecodedBitmap(entry.photoPath)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!,
                contentDescription = entry.foodName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                entry.foodName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val servingText = if (entry.servings == 1.0) entry.servingDescription
            else "${"%.1f".format(entry.servings)} × ${entry.servingDescription}"
            val macroBits = buildList {
                if (showCalories) entry.caloriesKcal?.let { add("${it.roundToInt()} kcal") }
                entry.proteinG?.let { add("P ${it.roundToInt()}g") }
                entry.carbsG?.let { add("C ${it.roundToInt()}g") }
                entry.fatG?.let { add("F ${it.roundToInt()}g") }
                entry.fiberG?.let { if (it > 0) add("Fib ${it.roundToInt()}g") }
            }.joinToString(" • ")
            Text(
                buildString {
                    append(servingText)
                    if (macroBits.isNotBlank()) append(" • ").append(macroBits)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Text(
                entry.sourceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Delete meal entry",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMealBottomSheet(
    dateKey: String,
    initialSlot: MealSlot,
    state: NutritionJournalState,
    onDismiss: () -> Unit,
    onCopyPhoto: suspend (Uri) -> String?,
    onLogMeal: (MealLogEntry) -> Unit,
    onSaveCustomFood: (FoodItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSaveMealTemplate: (SavedMealTemplate) -> Unit
) {
    val scope = rememberCoroutineScope()
    var slot by remember { mutableStateOf(initialSlot) }
    var mode by remember { mutableIntStateOf(0) } // 0 = Search, 1 = Favourites, 2 = Manual/Custom
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf(state.customFoods + CuratedWholeFoodsLibrary.items) }
    var selectedFood by remember { mutableStateOf<FoodItem?>(null) }
    var servingsText by remember { mutableStateOf("1") }
    var mealPhotoPath by remember { mutableStateOf<String?>(null) }
    var mealNotes by remember { mutableStateOf("") }

    // Manual / Custom food fields
    var manualName by remember { mutableStateOf("") }
    var manualServing by remember { mutableStateOf("1 serving") }
    var manualCalories by remember { mutableStateOf("") }
    var manualProtein by remember { mutableStateOf("") }
    var manualCarbs by remember { mutableStateOf("") }
    var manualFat by remember { mutableStateOf("") }
    var manualFiber by remember { mutableStateOf("") }
    var manualSugar by remember { mutableStateOf("") }
    var saveToCustomLibrary by remember { mutableStateOf(true) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch { mealPhotoPath = onCopyPhoto(uri) }
        }
    }

    LaunchedEffect(query, state.customFoods) {
        if (query.isBlank()) {
            results = state.customFoods + CuratedWholeFoodsLibrary.items
            statusMessage = null
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Log ${slot.label}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MealSlot.entries) { candidate ->
                    FilterChip(
                        selected = slot == candidate,
                        onClick = { slot = candidate },
                        label = { Text(candidate.shortLabel) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0; selectedFood = null }, label = { Text("Search") })
                FilterChip(selected = mode == 1, onClick = { mode = 1; selectedFood = null }, label = { Text("Favourites") })
                FilterChip(selected = mode == 2, onClick = { mode = 2; selectedFood = null }, label = { Text("Manual / Custom") })
            }

            if (selectedFood != null) {
                val food = selectedFood!!
                val mult = servingsText.toDoubleOrNull()?.coerceIn(0.1, 20.0) ?: 1.0
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(food.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${food.servingDescription} • ${food.sourceLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = servingsText,
                            onValueChange = { servingsText = it },
                            label = { Text("Servings") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mealNotes,
                            onValueChange = { mealNotes = it },
                            label = { Text("Notes (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Estimated total: ${NutritionAnalytics.formatNutrient(food.caloriesKcal?.times(mult), "kcal")} • " +
                                "P ${NutritionAnalytics.formatNutrient(food.proteinG?.times(mult), "g")} • " +
                                "C ${NutritionAnalytics.formatNutrient(food.carbsG?.times(mult), "g")} • " +
                                "F ${NutritionAnalytics.formatNutrient(food.fatG?.times(mult), "g")}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (mealPhotoPath == null) "Meal Photo" else "Photo Added")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveMealTemplate(
                                        SavedMealTemplate(
                                            title = food.name,
                                            defaultSlot = slot,
                                            items = listOf(food)
                                        )
                                    )
                                }
                            ) {
                                Text("Save Meal")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { selectedFood = null }) { Text("Back") }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onLogMeal(
                                        MealLogEntry(
                                            dateKey = dateKey,
                                            slot = slot,
                                            foodName = food.name,
                                            servingDescription = food.servingDescription,
                                            servings = mult,
                                            caloriesKcal = food.caloriesKcal?.times(mult),
                                            proteinG = food.proteinG?.times(mult),
                                            carbsG = food.carbsG?.times(mult),
                                            fatG = food.fatG?.times(mult),
                                            fiberG = food.fiberG?.times(mult),
                                            sugarG = food.sugarG?.times(mult),
                                            sourceLabel = food.sourceLabel,
                                            isEstimate = food.isEstimate,
                                            photoPath = mealPhotoPath,
                                            notes = mealNotes.trim()
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("confirm_log_food_button")
                            ) {
                                Text("Log Entry")
                            }
                        }
                    }
                }
            } else when (mode) {
                0 -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search foods (e.g. oats, yogurt, dal)...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nutrition_food_search_input")
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    searching = true
                                    val r = FoodLookupService.searchFoods(query, state.customFoods, allowOnlineSearch = true)
                                    results = r.items
                                    statusMessage = r.statusMessage
                                    searching = false
                                }
                            },
                            modifier = Modifier.testTag("nutrition_food_search_button")
                        ) {
                            Text("Find")
                        }
                    }
                    if (searching) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Searching Open Food Facts...", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (statusMessage != null) {
                        Text(
                            statusMessage!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.id }) { food ->
                            val isFav = state.favoriteFoodIds.contains(food.id)
                            FoodCandidateRow(
                                food = food,
                                isFavorite = isFav,
                                onToggleFavorite = { onToggleFavorite(food.id) },
                                onSelect = {
                                    selectedFood = food
                                    servingsText = "1"
                                }
                            )
                        }
                    }
                }

                1 -> {
                    val allKnown = state.customFoods + CuratedWholeFoodsLibrary.items
                    val favs = allKnown.filter { state.favoriteFoodIds.contains(it.id) }
                    if (favs.isEmpty()) {
                        Text(
                            "Tap the heart icon on any food while searching to save your favourites here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(favs, key = { it.id }) { food ->
                                FoodCandidateRow(
                                    food = food,
                                    isFavorite = true,
                                    onToggleFavorite = { onToggleFavorite(food.id) },
                                    onSelect = { selectedFood = food; servingsText = "1" }
                                )
                            }
                        }
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualName,
                            onValueChange = { manualName = it },
                            label = { Text("Food or meal name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_food_name_input")
                        )
                        OutlinedTextField(
                            value = manualServing,
                            onValueChange = { manualServing = it },
                            label = { Text("Serving size (e.g. 1 bowl, 200 g)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualCalories,
                                onValueChange = { manualCalories = it },
                                label = { Text("Calories (opt)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualProtein,
                                onValueChange = { manualProtein = it },
                                label = { Text("Protein g") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualCarbs,
                                onValueChange = { manualCarbs = it },
                                label = { Text("Carbs g") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualFat,
                                onValueChange = { manualFat = it },
                                label = { Text("Fat g") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualFiber,
                                onValueChange = { manualFiber = it },
                                label = { Text("Fibre g") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualSugar,
                                onValueChange = { manualSugar = it },
                                label = { Text("Sugar g") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Save to my custom foods", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = saveToCustomLibrary, onCheckedChange = { saveToCustomLibrary = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (mealPhotoPath == null) "Add Photo" else "Photo Added")
                            }
                            Button(
                                enabled = manualName.isNotBlank(),
                                onClick = {
                                    val kcal = manualCalories.toDoubleOrNull()
                                    val pro = manualProtein.toDoubleOrNull()
                                    val carb = manualCarbs.toDoubleOrNull()
                                    val fat = manualFat.toDoubleOrNull()
                                    val fib = manualFiber.toDoubleOrNull()
                                    val sug = manualSugar.toDoubleOrNull()
                                    val cleanName = manualName.trim()
                                    val cleanServing = manualServing.trim().ifBlank { "1 serving" }
                                    if (saveToCustomLibrary) {
                                        onSaveCustomFood(
                                            FoodItem(
                                                name = cleanName,
                                                servingDescription = cleanServing,
                                                caloriesKcal = kcal,
                                                proteinG = pro,
                                                carbsG = carb,
                                                fatG = fat,
                                                fiberG = fib,
                                                sugarG = sug,
                                                sourceLabel = "Custom",
                                                isEstimate = false,
                                                isCustom = true
                                            )
                                        )
                                    }
                                    onLogMeal(
                                        MealLogEntry(
                                            dateKey = dateKey,
                                            slot = slot,
                                            foodName = cleanName,
                                            servingDescription = cleanServing,
                                            servings = 1.0,
                                            caloriesKcal = kcal,
                                            proteinG = pro,
                                            carbsG = carb,
                                            fatG = fat,
                                            fiberG = fib,
                                            sugarG = sug,
                                            sourceLabel = "Custom",
                                            isEstimate = false,
                                            photoPath = mealPhotoPath
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("save_manual_food_button")
                            ) {
                                Text("Log Food")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FoodCandidateRow(
    food: FoodItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    food.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    buildString {
                        if (food.brand.isNotBlank()) append(food.brand).append(" • ")
                        append(food.servingDescription)
                        append(" • ")
                        append(NutritionAnalytics.formatNutrient(food.caloriesKcal, "kcal"))
                        append(" • P ")
                        append(NutritionAnalytics.formatNutrient(food.proteinG, "g"))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Text(
                    food.sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favourite" else "Add favourite",
                    tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NutritionRecipesTab(
    recipes: List<CustomRecipe>,
    onCreateRecipe: () -> Unit,
    onDeleteRecipe: (String) -> Unit,
    onLogRecipeServing: (CustomRecipe, MealSlot) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Button(
                onClick = onCreateRecipe,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_recipe_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create Custom Recipe")
            }
        }

        if (recipes.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("Your Recipe Book", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Save home-cooked recipes with ingredients, servings, instructions, and automatic per-serving nutrition.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recipes, key = { it.id }) { recipe ->
                val photo by rememberDecodedBitmap(recipe.photoPath)
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (photo != null) {
                                Image(
                                    bitmap = photo!!,
                                    contentDescription = recipe.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(recipe.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${recipe.servingsCount} servings • ${recipe.ingredients.size} ingredients",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteRecipe(recipe.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete recipe")
                            }
                        }
                        Text(
                            "Per serving: ${NutritionAnalytics.formatNutrient(recipe.caloriesPerServing, "kcal")} • " +
                                "P ${NutritionAnalytics.formatNutrient(recipe.proteinPerServing, "g")} • " +
                                "C ${NutritionAnalytics.formatNutrient(recipe.carbsPerServing, "g")} • " +
                                "F ${NutritionAnalytics.formatNutrient(recipe.fatPerServing, "g")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (recipe.instructions.isNotBlank()) {
                            Text(
                                recipe.instructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onLogRecipeServing(recipe, MealSlot.LUNCH) }) {
                                Text("Log for Lunch")
                            }
                            OutlinedButton(onClick = { onLogRecipeServing(recipe, MealSlot.DINNER) }) {
                                Text("Log for Dinner")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionTrendsTab(
    targets: NutritionTargets,
    weekly: PeriodNutritionAnalytics,
    monthly: PeriodNutritionAnalytics
) {
    val barColor = MaterialTheme.colorScheme.primary
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            NutritionPeriodSummaryCard(
                title = "Last 7 Days",
                analytics = weekly,
                showCalories = targets.showCaloriesOnDashboard || targets.objective.emphasizeCalories
            )
        }

        if (weekly.dailyCaloriesSeries.any { it.second != null }) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "7-Day Energy Pattern (kcal)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val maxVal = (weekly.dailyCaloriesSeries.mapNotNull { it.second }.maxOrNull() ?: 2000.0)
                            .coerceAtLeast(targets.dailyCaloriesKcal.toDouble())
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val count = weekly.dailyCaloriesSeries.size.coerceAtLeast(1)
                            val slotW = size.width / count
                            val barW = slotW * 0.56f
                            weekly.dailyCaloriesSeries.forEachIndexed { idx, (_, value) ->
                                val x = idx * slotW + (slotW - barW) / 2f
                                if (value == null) {
                                    drawRoundRect(
                                        color = emptyBarColor,
                                        topLeft = Offset(x, size.height - 10.dp.toPx()),
                                        size = Size(barW, 10.dp.toPx()),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                } else {
                                    val h = ((value / maxVal).toFloat().coerceIn(0.05f, 1f)) * (size.height - 8.dp.toPx())
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(x, size.height - h),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            weekly.dailyCaloriesSeries.forEach { (key, _) ->
                                Text(
                                    key.takeLast(2),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            NutritionPeriodSummaryCard(
                title = "This Month",
                analytics = monthly,
                showCalories = targets.showCaloriesOnDashboard || targets.objective.emphasizeCalories
            )
        }
    }
}

@Composable
private fun NutritionPeriodSummaryCard(
    title: String,
    analytics: PeriodNutritionAnalytics,
    showCalories: Boolean
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                if (analytics.daysLogged == 0) "No meals recorded in this period yet."
                else "${analytics.daysLogged} active days • ${analytics.totalMeals} meals logged",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (showCalories) {
                    MetricPill("Avg kcal", NutritionAnalytics.formatNutrient(analytics.avgCaloriesKcal, "kcal"))
                }
                MetricPill("Avg Protein", NutritionAnalytics.formatNutrient(analytics.avgProteinG, "g"))
                MetricPill("Avg Fibre", NutritionAnalytics.formatNutrient(analytics.avgFiberG, "g"))
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutritionObjectivesSheet(
    current: NutritionTargets,
    onDismiss: () -> Unit,
    onSave: (NutritionTargets) -> Unit
) {
    var objective by remember { mutableStateOf(current.objective) }
    var showCalories by remember { mutableStateOf(current.showCaloriesOnDashboard) }
    var kcalText by remember { mutableStateOf(current.dailyCaloriesKcal.toString()) }
    var proteinText by remember { mutableStateOf(current.dailyProteinG.toString()) }
    var fiberText by remember { mutableStateOf(current.dailyFiberG.toString()) }
    var waterText by remember { mutableStateOf(current.dailyWaterLiters.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Nutrition Objectives", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            NutritionObjective.entries.forEach { option ->
                val selected = objective == option
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = {
                        objective = option
                        showCalories = option.emphasizeCalories
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(option.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                option.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show calorie target on dashboard", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = showCalories, onCheckedChange = { showCalories = it })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = { Text("Calories") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fiberText,
                    onValueChange = { fiberText = it },
                    label = { Text("Fibre (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = waterText,
                    onValueChange = { waterText = it },
                    label = { Text("Water (L)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    onSave(
                        current.copy(
                            objective = objective,
                            showCaloriesOnDashboard = showCalories,
                            dailyCaloriesKcal = kcalText.toIntOrNull()?.coerceIn(1000, 5000) ?: current.dailyCaloriesKcal,
                            dailyProteinG = proteinText.toIntOrNull()?.coerceIn(30, 300) ?: current.dailyProteinG,
                            dailyFiberG = fiberText.toIntOrNull()?.coerceIn(10, 80) ?: current.dailyFiberG,
                            dailyWaterLiters = waterText.toDoubleOrNull()?.coerceIn(0.8, 6.0) ?: current.dailyWaterLiters
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_nutrition_objectives_button")
            ) {
                Text("Save Preferences")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CreateRecipeDialog(
    onDismiss: () -> Unit,
    onCopyPhoto: suspend (Uri) -> String?,
    onSave: (CustomRecipe) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var servings by remember { mutableStateOf("2") }
    var instructions by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }

    var ingName by remember { mutableStateOf("") }
    var ingQty by remember { mutableStateOf("") }
    var ingKcal by remember { mutableStateOf("") }
    var ingProtein by remember { mutableStateOf("") }
    val ingredients = remember { mutableStateListOf<RecipeIngredient>() }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch { photoPath = onCopyPhoto(uri) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Custom Recipe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Recipe title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = servings,
                    onValueChange = { servings = it },
                    label = { Text("Servings count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Ingredients (${ingredients.size})", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = ingName,
                        onValueChange = { ingName = it },
                        label = { Text("Ingredient") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = ingQty,
                        onValueChange = { ingQty = it },
                        label = { Text("Qty") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = ingKcal,
                        onValueChange = { ingKcal = it },
                        label = { Text("kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ingProtein,
                        onValueChange = { ingProtein = it },
                        label = { Text("Prot g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = ingName.isNotBlank(),
                        onClick = {
                            ingredients += RecipeIngredient(
                                name = ingName.trim(),
                                quantityLabel = ingQty.trim().ifBlank { "1 portion" },
                                caloriesKcal = ingKcal.toDoubleOrNull(),
                                proteinG = ingProtein.toDoubleOrNull()
                            )
                            ingName = ""
                            ingQty = ""
                            ingKcal = ""
                            ingProtein = ""
                        }
                    ) {
                        Text("Add")
                    }
                }
                if (ingredients.isNotEmpty()) {
                    Text(
                        ingredients.joinToString(", ") { "${it.name} (${it.quantityLabel})" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoPath == null) "Add Recipe Photo" else "Recipe Photo Attached")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        CustomRecipe(
                            title = title.trim(),
                            servingsCount = servings.toIntOrNull()?.coerceIn(1, 24) ?: 2,
                            instructions = instructions.trim(),
                            photoPath = photoPath,
                            ingredients = ingredients.toList()
                        )
                    )
                }
            ) {
                Text("Save Recipe")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun rememberDecodedBitmap(path: String?): androidx.compose.runtime.State<ImageBitmap?> {
    val state = remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) {
        if (path.isNullOrBlank()) {
            state.value = null
            return@LaunchedEffect
        }
        state.value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) return@runCatching null
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return state
}

private suspend fun copyNutritionPhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, "nutrition").apply { mkdirs() }
        val target = File(dir, "meal_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        target.absolutePath
    }.getOrNull()
}
