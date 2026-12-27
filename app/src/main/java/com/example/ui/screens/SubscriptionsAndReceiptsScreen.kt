package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.data.SpendingCategory
import com.example.data.finance.BillingCycle
import com.example.data.finance.RecurringSubscription
import com.example.data.finance.SafeToSpendCalculator
import com.example.data.finance.SafeToSpendSnapshot
import com.example.data.finance.SubscriptionsState
import com.example.data.scanner.OnDeviceScanParsers
import com.example.data.scanner.ParsedReceiptData
import com.example.ui.components.SmartCameraScannerDialog
import com.example.ui.components.SmartScannerMode
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsAndReceiptsScreen(
    todayKey: String,
    currencySymbol: String,
    profileMonthlyBudget: Double,
    entries: List<DailyEntry>,
    state: SubscriptionsState,
    onSaveSubscription: (RecurringSubscription) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onMarkSubscriptionPaid: (RecurringSubscription) -> Unit,
    onSetMonthlyBudget: (Double) -> Unit,
    onLogScannedExpense: (amount: Double, category: SpendingCategory, note: String, dateKey: String) -> Unit,
    onBack: () -> Unit
) {
    var showScanner by remember { mutableStateOf(false) }
    var scannedReceipt by remember { mutableStateOf<ParsedReceiptData?>(null) }
    var editingSubscription by remember { mutableStateOf<RecurringSubscription?>(null) }
    var showNewSubDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showPaused by remember { mutableStateOf(false) }

    val currentYm = remember(todayKey) {
        runCatching { YearMonth.from(LocalDate.parse(todayKey)) }.getOrElse { YearMonth.now() }
    }
    val monthPrefix = remember(currentYm) { currentYm.toString() }
    val monthToDateSpent = remember(entries, monthPrefix) {
        entries.filter { it.dateKey.startsWith(monthPrefix) }.sumOf { it.totalSpending }
    }

    val safeToSpend = remember(todayKey, profileMonthlyBudget, monthToDateSpent, state) {
        SafeToSpendCalculator.calculate(
            todayKey = todayKey,
            profileMonthlyBudget = profileMonthlyBudget,
            monthToDateSpent = monthToDateSpent,
            subscriptionsState = state
        )
    }

    val upcoming = remember(state, todayKey) { state.upcomingRenewals(todayKey, withinDays = 14) }
    val visibleSubs = remember(state, showPaused) {
        if (showPaused) state.subscriptions.filterNot { it.active }
        else state.activeSubscriptions()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Bills, Receipts & Budget", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Safe-to-spend & recurring renewals",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subs_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showScanner = true },
                        modifier = Modifier.testTag("subs_top_scan_receipt_button")
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = "Scan receipt or bill")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewSubDialog = true },
                modifier = Modifier.testTag("subs_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add subscription or bill")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Daily Safe-to-Spend Hero Card
            item {
                SafeToSpendHeroCard(
                    snapshot = safeToSpend,
                    currencySymbol = currencySymbol,
                    onEditBudget = { showBudgetDialog = true }
                )
            }

            // 2. 1-Tap Receipt & Bill Scanner Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    onClick = { showScanner = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scan_receipt_hero_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Scan Receipt or Bill",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "On-device OCR extracts merchant, total, date & category — log an expense or recurring bill in 1 tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // 3. Burn Rate Summary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BurnMetricTile(
                        label = "Monthly Fixed",
                        value = formatMoney(currencySymbol, state.monthlyRecurringTotal()),
                        modifier = Modifier.weight(1f)
                    )
                    BurnMetricTile(
                        label = "Yearly Total",
                        value = formatMoney(currencySymbol, state.annualRecurringTotal()),
                        modifier = Modifier.weight(1f)
                    )
                    BurnMetricTile(
                        label = "Active Plans",
                        value = "${state.activeSubscriptions().size}",
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }

            // 4. Upcoming Renewals Strip
            if (upcoming.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Upcoming Renewals (Next 14 Days)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(upcoming, key = { "up_${it.id}" }) { sub ->
                                val days = sub.daysUntilRenewal(todayKey)
                                val dueLabel = when {
                                    days < 0 -> "${-days}d overdue"
                                    days == 0 -> "Due today"
                                    days == 1 -> "Due tomorrow"
                                    else -> "In $days days"
                                }
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (days <= 2) {
                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(sub.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${formatMoney(currencySymbol, sub.amount)} • $dueLabel",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        TextButton(
                                            onClick = { onMarkSubscriptionPaid(sub) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Mark Paid")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Filter Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Recurring Bills & Subscriptions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showPaused,
                            onClick = { showPaused = false },
                            label = { Text("Active (${state.activeSubscriptions().size})") }
                        )
                        FilterChip(
                            selected = showPaused,
                            onClick = { showPaused = true },
                            label = { Text("Paused (${state.subscriptions.count { !it.active }})") }
                        )
                    }
                }
            }

            if (visibleSubs.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                if (showPaused) "No paused subscriptions." else "No recurring bills tracked yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Add rent, streaming, phone, gym, or utility bills — Dayleaf automatically deducts upcoming bills from your Daily Safe-to-Spend.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!showPaused) {
                                Button(onClick = { showNewSubDialog = true }) {
                                    Text("Add First Subscription")
                                }
                            }
                        }
                    }
                }
            } else {
                items(visibleSubs, key = { it.id }) { sub ->
                    val days = sub.daysUntilRenewal(todayKey)
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${sub.category.label} • ${sub.billingCycle.label}" + if (sub.autoPay) " • Auto-pay" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${formatMoney(currencySymbol, sub.amount)}${sub.billingCycle.shortLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "Next: ${DateUtils.formatShortDate(sub.nextRenewalDateKey)}" +
                                            if (days >= 0) " (${days}d)" else " (${-days}d ago)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (days <= 3) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (sub.active) {
                                    TextButton(onClick = { onMarkSubscriptionPaid(sub) }) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Mark Paid")
                                    }
                                }
                                IconButton(
                                    onClick = { onSaveSubscription(sub.copy(active = !sub.active)) }
                                ) {
                                    Icon(
                                        if (sub.active) Icons.Default.PauseCircleOutline else Icons.Default.PlayCircleOutline,
                                        contentDescription = if (sub.active) "Pause subscription" else "Resume subscription"
                                    )
                                }
                                IconButton(onClick = { editingSubscription = sub }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit subscription")
                                }
                                IconButton(onClick = { onDeleteSubscription(sub.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete subscription")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showScanner) {
        SmartCameraScannerDialog(
            mode = SmartScannerMode.RECEIPT_OR_BILL,
            onDismiss = { showScanner = false },
            onTextRecognized = { rawText ->
                showScanner = false
                scannedReceipt = OnDeviceScanParsers.parseReceiptOrBill(rawText)
            }
        )
    }

    val receiptToReview = scannedReceipt
    if (receiptToReview != null) {
        ReceiptReviewBottomSheet(
            todayKey = todayKey,
            currencySymbol = currencySymbol,
            parsed = receiptToReview,
            onDismiss = { scannedReceipt = null },
            onSave = { merchant, amount, dateKey, category, logExpense, saveAsSub, cycle ->
                if (logExpense && amount > 0.0) {
                    onLogScannedExpense(amount, category, merchant.ifBlank { "Scanned Receipt" }, dateKey)
                }
                if (saveAsSub && amount > 0.0) {
                    onSaveSubscription(
                        RecurringSubscription(
                            name = merchant.ifBlank { "Recurring Bill" },
                            amount = amount,
                            category = category,
                            billingCycle = cycle,
                            nextRenewalDateKey = cycle.advanceDateKey(dateKey),
                            autoPay = true,
                            lastPaidDateKey = if (logExpense) dateKey else ""
                        )
                    )
                }
                scannedReceipt = null
            }
        )
    }

    if (showNewSubDialog || editingSubscription != null) {
        SubscriptionEditorDialog(
            initial = editingSubscription,
            todayKey = todayKey,
            currencySymbol = currencySymbol,
            onDismiss = {
                showNewSubDialog = false
                editingSubscription = null
            },
            onSave = { sub ->
                onSaveSubscription(sub)
                showNewSubDialog = false
                editingSubscription = null
            }
        )
    }

    if (showBudgetDialog) {
        var budgetInput by remember(safeToSpend.monthlyBudget) {
            mutableStateOf(
                if (safeToSpend.monthlyBudget > 0.0) String.format(Locale.US, "%.0f", safeToSpend.monthlyBudget) else ""
            )
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Monthly Spending Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Dayleaf subtracts your month-to-date spending and upcoming unpaid bills due this month, then divides by remaining days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        label = { Text("Monthly budget ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("monthly_budget_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = budgetInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onSetMonthlyBudget(parsed)
                        showBudgetDialog = false
                    },
                    modifier = Modifier.testTag("save_monthly_budget_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SafeToSpendHeroCard(
    snapshot: SafeToSpendSnapshot,
    currencySymbol: String,
    onEditBudget: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (snapshot.isOverBudget) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("safe_to_spend_hero_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "Daily Safe-to-Spend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = onEditBudget,
                    modifier = Modifier.testTag("edit_monthly_budget_button")
                ) {
                    Text(if (snapshot.hasBudgetConfigured) "Edit Budget" else "Set Budget")
                }
            }

            if (!snapshot.hasBudgetConfigured) {
                Text(
                    "Set a monthly budget to see exactly how much you can safely spend each day after upcoming bills.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Spent this month: ${formatMoney(currencySymbol, snapshot.monthToDateSpent)} • Upcoming bills: ${formatMoney(currencySymbol, snapshot.upcomingBillsThisMonth)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                val dailyValue = snapshot.dailySafeToSpend.coerceAtLeast(0.0)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (snapshot.isOverBudget) {
                            "-${formatMoney(currencySymbol, -snapshot.remainingForMonth)}"
                        } else {
                            formatMoney(currencySymbol, dailyValue)
                        },
                        style = MaterialTheme.typography.displaySmall,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = if (snapshot.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (snapshot.isOverBudget) "over monthly plan" else "/ day for ${snapshot.daysRemainingInMonth}d",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                LinearProgressIndicator(
                    progress = { snapshot.budgetUsedFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = if (snapshot.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BudgetBreakdownColumn("Budget", formatMoney(currencySymbol, snapshot.monthlyBudget))
                    BudgetBreakdownColumn("Spent", formatMoney(currencySymbol, snapshot.monthToDateSpent))
                    BudgetBreakdownColumn("Bills Due (${snapshot.upcomingBillsCount})", formatMoney(currencySymbol, snapshot.upcomingBillsThisMonth))
                    BudgetBreakdownColumn("Left", formatMoney(currencySymbol, snapshot.remainingForMonth))
                }
            }
        }
    }
}

@Composable
private fun BudgetBreakdownColumn(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BurnMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptReviewBottomSheet(
    todayKey: String,
    currencySymbol: String,
    parsed: ParsedReceiptData,
    onDismiss: () -> Unit,
    onSave: (
        merchant: String,
        amount: Double,
        dateKey: String,
        category: SpendingCategory,
        logExpense: Boolean,
        saveAsSub: Boolean,
        cycle: BillingCycle
    ) -> Unit
) {
    var merchant by remember(parsed) { mutableStateOf(parsed.merchantName) }
    var amountText by remember(parsed) {
        mutableStateOf(parsed.totalAmount?.let { String.format(Locale.US, "%.2f", it) }.orEmpty())
    }
    var dateKey by remember(parsed) { mutableStateOf(parsed.dateKey ?: todayKey) }
    var category by remember(parsed) { mutableStateOf(parsed.suggestedCategory) }
    var logAsExpense by remember(parsed) { mutableStateOf(true) }
    var trackAsRecurring by remember(parsed) { mutableStateOf(parsed.looksRecurring) }
    var billingCycle by remember(parsed) { mutableStateOf(BillingCycle.MONTHLY) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Scanned Receipt & Bill Review",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (parsed.totalAmount != null) {
                    "Extracted on device. Verify the total and choose whether to log an expense, track a recurring bill, or both."
                } else {
                    "Could not detect a clear total automatically — type the amount below to save."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text("Merchant / Service Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_merchant_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Total ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt_amount_input")
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SpendingCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.shortLabel) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = logAsExpense, onCheckedChange = { logAsExpense = it })
                Text("Log as an expense on $dateKey", style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = trackAsRecurring, onCheckedChange = { trackAsRecurring = it })
                Text("Also track as a recurring bill / subscription", style = MaterialTheme.typography.bodyMedium)
            }

            if (trackAsRecurring) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BillingCycle.entries) { cycle ->
                        FilterChip(
                            selected = billingCycle == cycle,
                            onClick = { billingCycle = cycle },
                            label = { Text(cycle.label) }
                        )
                    }
                }
            }

            val parsedAmount = amountText.toDoubleOrNull()?.takeIf { it > 0.0 }
            Button(
                enabled = parsedAmount != null && (logAsExpense || trackAsRecurring),
                onClick = {
                    val safeDate = runCatching { LocalDate.parse(dateKey.trim()).toString() }.getOrElse { todayKey }
                    onSave(
                        merchant.trim(),
                        parsedAmount ?: 0.0,
                        safeDate,
                        category,
                        logAsExpense,
                        trackAsRecurring,
                        billingCycle
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_receipt_save_button")
            ) {
                Text("Save Scanned Item")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SubscriptionEditorDialog(
    initial: RecurringSubscription?,
    todayKey: String,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (RecurringSubscription) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var amountText by remember(initial) {
        mutableStateOf(initial?.amount?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.2f", it) }.orEmpty())
    }
    var category by remember(initial) { mutableStateOf(initial?.category ?: SpendingCategory.BILLS) }
    var cycle by remember(initial) { mutableStateOf(initial?.billingCycle ?: BillingCycle.MONTHLY) }
    var nextDate by remember(initial) {
        mutableStateOf(initial?.nextRenewalDateKey ?: DateUtils.shiftDateKey(todayKey, 30))
    }
    var autoPay by remember(initial) { mutableStateOf(initial?.autoPay ?: true) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Subscription or Bill" else "Edit Subscription") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (e.g. Spotify, Internet, Gym)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextDate,
                    onValueChange = { nextDate = it },
                    label = { Text("Next renewal date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Billing Cycle", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BillingCycle.entries) { c ->
                        FilterChip(
                            selected = cycle == c,
                            onClick = { cycle = c },
                            label = { Text(c.label) }
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SpendingCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-pay enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoPay, onCheckedChange = { autoPay = it })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val validAmount = amountText.toDoubleOrNull()?.takeIf { it > 0.0 }
            Button(
                enabled = name.trim().isNotEmpty() && validAmount != null,
                onClick = {
                    val safeDate = runCatching { LocalDate.parse(nextDate.trim()).toString() }.getOrElse { todayKey }
                    onSave(
                        (initial ?: RecurringSubscription()).copy(
                            name = name.trim(),
                            amount = validAmount ?: 0.0,
                            category = category,
                            billingCycle = cycle,
                            nextRenewalDateKey = safeDate,
                            autoPay = autoPay,
                            notes = notes.trim()
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatMoney(symbol: String, value: Double): String {
    val clean = if (value < 0.0) 0.0 else value
    return if (clean % 1.0 == 0.0) "$symbol${clean.toInt()}"
    else "$symbol${String.format(Locale.US, "%.2f", clean)}"
}
