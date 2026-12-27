package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.ExpenseItem
import com.example.data.FinanceAccount
import com.example.data.SpendingCategory
import com.example.data.TrackerCatalog
import com.example.data.UserProfile
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickLogExpressCard(
    draft: DailyEntry,
    profile: UserProfile,
    onUpdateDraft: ((DailyEntry) -> DailyEntry) -> Unit,
    onQuickAddSpend: (Double, SpendingCategory, String) -> Unit,
    onJumpToSection: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "1-TAP QUICK LOG",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tap to fill fast",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quick Mood row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Mood",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(44.dp)
                )
                TrackerCatalog.moodLabels.forEach { (score, label) ->
                    val selected = draft.moodScore == score
                    val accent = moodColorFor(score)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable {
                                onUpdateDraft { it.copy(moodScore = if (selected) 0L else score) }
                            }
                            .testTag("quick_mood_$score")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = "$score",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }

            // Quick Sleep + Water row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(6.5, 7.0, 7.5, 8.0).forEach { hrs ->
                    val selected = draft.sleepHours == hrs
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateDraft { it.copy(sleepHours = hrs) } },
                        label = { Text("${if (hrs % 1.0 == 0.0) hrs.toInt() else hrs}h sleep") },
                        modifier = Modifier.testTag("quick_sleep_${hrs}")
                    )
                }
                AssistChip(
                    onClick = {
                        onUpdateDraft {
                            it.copy(waterGlasses = (it.waterGlasses + 1L).coerceAtMost(30L))
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("+1 Water (${draft.waterGlasses}/${profile.waterGoalGlasses})") },
                    modifier = Modifier.testTag("quick_water_plus")
                )
                AssistChip(
                    onClick = { onQuickAddSpend(100.0, SpendingCategory.FOOD, "Quick spend") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyRupee,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("+${profile.currencySymbol}100 Food") },
                    modifier = Modifier.testTag("quick_spend_100")
                )
            }

            // Quick section jump pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val sections = listOf(
                    "chapter_goals" to "Goals",
                    "chapter_mood" to "Mood",
                    "chapter_body" to "Body",
                    "chapter_mind" to "Mind",
                    "chapter_routines" to "Habits",
                    "chapter_spending" to "Spend ${profile.currencySymbol}",
                    "chapter_reflection" to "Notes"
                )
                sections.forEach { (key, label) ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .clickable { onJumpToSection(key) }
                            .testTag("jump_$key")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpendingTrackerContent(
    draft: DailyEntry,
    profile: UserProfile,
    onAddExpense: (Double, SpendingCategory, String) -> Unit,
    onRemoveExpense: (String) -> Unit,
    onUpdateSpendingNote: (String) -> Unit,
    financeAccounts: List<FinanceAccount> = emptyList(),
    onAddExpenseWithAccount: ((Double, SpendingCategory, String, String?) -> Unit)? = null
) {
    val currency = profile.currencySymbol.ifBlank { "₹" }
    var selectedCategory by remember { mutableStateOf(SpendingCategory.FOOD) }
    var selectedAccountId by remember(financeAccounts) { mutableStateOf<String?>(null) }
    var amountInput by remember { mutableStateOf("") }
    var itemNoteInput by remember { mutableStateOf("") }
    val addExpenseAction: (Double, SpendingCategory, String) -> Unit = { amt, cat, note ->
        if (onAddExpenseWithAccount != null) {
            onAddExpenseWithAccount(amt, cat, note, selectedAccountId)
        } else {
            onAddExpense(amt, cat, note)
        }
    }

    val dailyBudget = (profile.monthlySpendingBudget / 30.0).coerceAtLeast(1.0)
    val totalToday = draft.totalSpending
    val ratio = (totalToday / dailyBudget).toFloat().coerceIn(0f, 1f)
    val overDailyPace = profile.monthlySpendingBudget > 0.0 && totalToday > dailyBudget

    // Total spent today summary bar
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (overDailyPace) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SPENT TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatCurrency(totalToday, currency),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (overDailyPace) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (profile.monthlySpendingBudget > 0.0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Daily pace",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${formatCurrency(dailyBudget, currency)} / day",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            if (profile.monthlySpendingBudget > 0.0) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = if (overDailyPace) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Category selector chips
    Text(
        text = "Category",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SpendingCategory.entries.forEach { cat ->
            val selected = selectedCategory == cat
            val catColor = spendingCategoryColor(cat)
            FilterChip(
                selected = selected,
                onClick = { selectedCategory = cat },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color.White else catColor)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = catColor,
                    selectedLabelColor = Color.White
                ),
                label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelMedium) },
                modifier = Modifier.testTag("spend_cat_${cat.name.lowercase()}")
            )
        }
    }

    if (financeAccounts.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Paid via (auto-updates balance)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = selectedAccountId == null,
                onClick = { selectedAccountId = null },
                label = { Text("Unlinked") }
            )
            financeAccounts.forEach { acc ->
                FilterChip(
                    selected = selectedAccountId == acc.id,
                    onClick = { selectedAccountId = if (selectedAccountId == acc.id) null else acc.id },
                    label = { Text("${acc.resolvedType.emoji} ${acc.name}") }
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // 1-tap quick-add ₹ chips for selected category
    Text(
        text = "Quick add to ${selectedCategory.shortLabel}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TrackerCatalog.quickSpendAmounts.forEach { amt ->
            AssistChip(
                onClick = {
                    addExpenseAction(amt, selectedCategory, itemNoteInput.trim())
                    itemNoteInput = ""
                },
                label = {
                    Text(
                        text = "+${formatCurrency(amt, currency)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                },
                modifier = Modifier.testTag("spend_quick_${amt.toInt()}")
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Custom expense input row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = amountInput,
            onValueChange = { raw ->
                amountInput = raw.filter { it.isDigit() || it == '.' }.take(9)
            },
            label = { Text("Amount ($currency)") },
            placeholder = { Text("250") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("spend_amount_input")
        )
        OutlinedTextField(
            value = itemNoteInput,
            onValueChange = { itemNoteInput = it.take(80) },
            label = { Text("What for?") },
            placeholder = { Text("Chai, auto…") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1.3f)
                .testTag("spend_item_note_input")
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    Button(
        onClick = {
            if (parsedAmount > 0.0) {
                addExpenseAction(parsedAmount, selectedCategory, itemNoteInput.trim())
                amountInput = ""
                itemNoteInput = ""
            }
        },
        enabled = parsedAmount > 0.0,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("add_expense_button")
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (parsedAmount > 0.0) {
                "Add ${formatCurrency(parsedAmount, currency)} (${selectedCategory.shortLabel})"
            } else {
                "Add Expense"
            }
        )
    }

    // Logged expense items for today
    if (draft.expenses.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Today's expenses (${draft.expenses.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            draft.expenses.forEach { expense ->
                ExpenseEntryRow(
                    expense = expense,
                    currencySymbol = currency,
                    onRemove = { onRemoveExpense(expense.id) }
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = draft.spendingNote,
        onValueChange = { onUpdateSpendingNote(it.take(160)) },
        label = { Text("Money reflection (optional)") },
        placeholder = { Text("e.g., Cooked lunch at home, skipped delivery") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spending_note_input")
    )
}

@Composable
fun ExpenseEntryRow(
    expense: ExpenseItem,
    currencySymbol: String,
    onRemove: (() -> Unit)? = null,
    dateSubtitle: String? = null
) {
    val category = SpendingCategory.fromRaw(expense.category)
    val catColor = spendingCategoryColor(category)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = if (onRemove != null) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(catColor)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.note.ifBlank { category.label },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(category.label)
                        if (!dateSubtitle.isNullOrBlank()) append(" • $dateSubtitle")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatCurrency(expense.amount, currencySymbol),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_expense_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove expense ${category.label}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
