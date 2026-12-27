package com.example.data.finance

import com.example.data.DateUtils
import com.example.data.SpendingCategory
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class BillingCycle(val label: String, val shortLabel: String) {
    WEEKLY("Weekly", "/wk"),
    MONTHLY("Monthly", "/mo"),
    QUARTERLY("Quarterly", "/qtr"),
    YEARLY("Yearly", "/yr");

    fun monthlyEquivalent(amount: Double): Double = when (this) {
        WEEKLY -> amount * 52.0 / 12.0
        MONTHLY -> amount
        QUARTERLY -> amount / 3.0
        YEARLY -> amount / 12.0
    }

    fun advanceDateKey(dateKey: String): String {
        val base = runCatching { LocalDate.parse(dateKey) }.getOrElse { LocalDate.now() }
        val next = when (this) {
            WEEKLY -> base.plusWeeks(1)
            MONTHLY -> base.plusMonths(1)
            QUARTERLY -> base.plusMonths(3)
            YEARLY -> base.plusYears(1)
        }
        return next.toString()
    }

    companion object {
        fun fromRaw(raw: String): BillingCycle =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: MONTHLY
    }
}

data class RecurringSubscription(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val amount: Double = 0.0,
    val category: SpendingCategory = SpendingCategory.BILLS,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val nextRenewalDateKey: String = DateUtils.shiftDateKey(DateUtils.todayKey(), 30),
    val autoPay: Boolean = true,
    val remindDaysBefore: Int = 3,
    val active: Boolean = true,
    val notes: String = "",
    val lastPaidDateKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun daysUntilRenewal(todayKey: String = DateUtils.todayKey()): Int {
        val today = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        val due = runCatching { LocalDate.parse(nextRenewalDateKey) }.getOrElse { today }
        return ChronoUnit.DAYS.between(today, due).toInt()
    }
}

data class SubscriptionsState(
    val subscriptions: List<RecurringSubscription> = emptyList(),
    val monthlyBudgetOverride: Double? = null
) {
    fun activeSubscriptions(): List<RecurringSubscription> =
        subscriptions.filter { it.active }.sortedBy { it.nextRenewalDateKey }

    fun monthlyRecurringTotal(): Double =
        activeSubscriptions().sumOf { it.billingCycle.monthlyEquivalent(it.amount) }

    fun annualRecurringTotal(): Double = monthlyRecurringTotal() * 12.0

    fun upcomingRenewals(todayKey: String, withinDays: Int = 14): List<RecurringSubscription> =
        activeSubscriptions().filter { it.daysUntilRenewal(todayKey) <= withinDays }

    fun remainingBillsDueThisMonth(todayKey: String): List<RecurringSubscription> {
        val today = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        val monthEnd = YearMonth.from(today).atEndOfMonth()
        return activeSubscriptions().filter { sub ->
            val due = runCatching { LocalDate.parse(sub.nextRenewalDateKey) }.getOrNull() ?: return@filter false
            !due.isBefore(today) && !due.isAfter(monthEnd)
        }
    }
}

data class SafeToSpendSnapshot(
    val hasBudgetConfigured: Boolean,
    val monthlyBudget: Double,
    val monthToDateSpent: Double,
    val upcomingBillsThisMonth: Double,
    val upcomingBillsCount: Int,
    val remainingForMonth: Double,
    val daysRemainingInMonth: Int,
    val dailySafeToSpend: Double,
    val budgetUsedFraction: Float
) {
    val isOverBudget: Boolean get() = hasBudgetConfigured && remainingForMonth < 0.0
}

object SafeToSpendCalculator {
    fun calculate(
        todayKey: String,
        profileMonthlyBudget: Double,
        monthToDateSpent: Double,
        subscriptionsState: SubscriptionsState
    ): SafeToSpendSnapshot {
        val today = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        val ym = YearMonth.from(today)
        val daysLeft = (ym.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
        val effectiveBudget = (subscriptionsState.monthlyBudgetOverride ?: profileMonthlyBudget).coerceAtLeast(0.0)
        val dueBills = subscriptionsState.remainingBillsDueThisMonth(todayKey)
        val billsTotal = dueBills.sumOf { it.amount }

        if (effectiveBudget <= 0.0) {
            return SafeToSpendSnapshot(
                hasBudgetConfigured = false,
                monthlyBudget = 0.0,
                monthToDateSpent = monthToDateSpent,
                upcomingBillsThisMonth = billsTotal,
                upcomingBillsCount = dueBills.size,
                remainingForMonth = 0.0,
                daysRemainingInMonth = daysLeft,
                dailySafeToSpend = 0.0,
                budgetUsedFraction = 0f
            )
        }

        val committed = monthToDateSpent + billsTotal
        val remaining = effectiveBudget - committed
        val daily = remaining / daysLeft.toDouble()
        val fraction = (committed / effectiveBudget).toFloat().coerceIn(0f, 1.25f)

        return SafeToSpendSnapshot(
            hasBudgetConfigured = true,
            monthlyBudget = effectiveBudget,
            monthToDateSpent = monthToDateSpent,
            upcomingBillsThisMonth = billsTotal,
            upcomingBillsCount = dueBills.size,
            remainingForMonth = remaining,
            daysRemainingInMonth = daysLeft,
            dailySafeToSpend = daily,
            budgetUsedFraction = fraction
        )
    }
}

object SubscriptionsCodec {
    fun encode(state: SubscriptionsState): String {
        val root = JSONObject()
        state.monthlyBudgetOverride?.let { root.put("monthlyBudgetOverride", it) }
        val arr = JSONArray()
        state.subscriptions.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("amount", s.amount)
                    put("category", s.category.name)
                    put("billingCycle", s.billingCycle.name)
                    put("nextRenewalDateKey", s.nextRenewalDateKey)
                    put("autoPay", s.autoPay)
                    put("remindDaysBefore", s.remindDaysBefore)
                    put("active", s.active)
                    put("notes", s.notes)
                    put("lastPaidDateKey", s.lastPaidDateKey)
                    put("createdAtMillis", s.createdAtMillis)
                }
            )
        }
        root.put("subscriptions", arr)
        return root.toString()
    }

    fun decode(raw: String?): SubscriptionsState {
        if (raw.isNullOrBlank()) return SubscriptionsState()
        return runCatching {
            val root = JSONObject(raw)
            val override = if (root.has("monthlyBudgetOverride") && !root.isNull("monthlyBudgetOverride")) {
                root.optDouble("monthlyBudgetOverride").takeIf { !it.isNaN() && !it.isInfinite() && it >= 0.0 }
            } else null
            val arr = root.optJSONArray("subscriptions") ?: JSONArray()
            val list = buildList {
                for (i in 0 until minOf(arr.length(), 300)) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim().take(100)
                    if (name.isEmpty()) continue
                    val amount = o.optDouble("amount", 0.0).takeIf { !it.isNaN() && !it.isInfinite() && it >= 0.0 } ?: 0.0
                    add(
                        RecurringSubscription(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = name,
                            amount = amount,
                            category = SpendingCategory.fromRaw(o.optString("category")),
                            billingCycle = BillingCycle.fromRaw(o.optString("billingCycle")),
                            nextRenewalDateKey = o.optString("nextRenewalDateKey").ifBlank { DateUtils.todayKey() },
                            autoPay = o.optBoolean("autoPay", true),
                            remindDaysBefore = o.optInt("remindDaysBefore", 3).coerceIn(0, 60),
                            active = o.optBoolean("active", true),
                            notes = o.optString("notes").take(300),
                            lastPaidDateKey = o.optString("lastPaidDateKey"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            SubscriptionsState(subscriptions = list, monthlyBudgetOverride = override)
        }.getOrDefault(SubscriptionsState())
    }
}
