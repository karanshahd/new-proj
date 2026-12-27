package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TimeCapsuleLetter(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val body: String = "",
    val createdDateKey: String = DateUtils.todayKey(),
    val unlockDateKey: String = DateUtils.shiftDateKey(DateUtils.todayKey(), 30),
    val openedAtMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun isUnlocked(todayKey: String = DateUtils.todayKey()): Boolean = unlockDateKey <= todayKey
    fun daysUntilUnlock(todayKey: String = DateUtils.todayKey()): Int =
        DateUtils.daysBetween(todayKey, unlockDateKey).coerceAtLeast(0)
}

enum class PersonRelationship(val label: String) {
    FAMILY("Family"),
    CLOSE_FRIEND("Close Friend"),
    FRIEND("Friend"),
    COLLEAGUE("Colleague"),
    MENTOR("Mentor"),
    COMMUNITY("Community");

    companion object {
        fun fromRaw(raw: String): PersonRelationship =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: FRIEND
    }
}

data class PersonContactLog(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val relationship: String = PersonRelationship.FRIEND.name,
    val lastSeenDateKey: String = DateUtils.todayKey(),
    val catchUpEveryDays: Int = 21,
    val notes: String = "",
    val hangoutCount: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val resolvedRelationship: PersonRelationship
        get() = PersonRelationship.fromRaw(relationship)

    fun daysSinceLastSeen(todayKey: String = DateUtils.todayKey()): Int =
        DateUtils.daysBetween(lastSeenDateKey, todayKey).coerceAtLeast(0)

    fun isDueForCatchUp(todayKey: String = DateUtils.todayKey()): Boolean =
        catchUpEveryDays > 0 && daysSinceLastSeen(todayKey) >= catchUpEveryDays
}

data class TripStory(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val destination: String = "",
    val startDateKey: String = DateUtils.todayKey(),
    val endDateKey: String = DateUtils.shiftDateKey(DateUtils.todayKey(), 3),
    val coverEmoji: String = "✈️",
    val summaryNote: String = "",
    val budgetAmount: Double = 0.0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun containsDate(dateKey: String): Boolean =
        dateKey >= startDateKey && dateKey <= endDateKey
}

enum class RenewalCategory(val label: String) {
    PASSPORT("Passport"),
    INSURANCE("Insurance"),
    LICENSE("Driver's Licence"),
    WARRANTY("Warranty"),
    VISA("Visa / Permit"),
    SUBSCRIPTION("Subscription"),
    OTHER("Document");

    companion object {
        fun fromRaw(raw: String): RenewalCategory =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OTHER
    }
}

enum class RenewalUrgency { EXPIRED, DUE_SOON, ACTIVE }

data class RenewalDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val category: String = RenewalCategory.OTHER.name,
    val issuer: String = "",
    val lastFourChars: String = "",
    val expiryDateKey: String = DateUtils.shiftDateKey(DateUtils.todayKey(), 90),
    val remindDaysBefore: Int = 30,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val resolvedCategory: RenewalCategory
        get() = RenewalCategory.fromRaw(category)

    fun daysUntilExpiry(todayKey: String = DateUtils.todayKey()): Int =
        DateUtils.daysBetween(todayKey, expiryDateKey)

    fun urgency(todayKey: String = DateUtils.todayKey()): RenewalUrgency {
        val days = daysUntilExpiry(todayKey)
        return when {
            days < 0 -> RenewalUrgency.EXPIRED
            days <= remindDaysBefore.coerceIn(7, 180) -> RenewalUrgency.DUE_SOON
            else -> RenewalUrgency.ACTIVE
        }
    }
}

enum class FocusActivityType(val label: String, val defaultMinutes: Int) {
    READING("Reading", 25),
    STUDY("Study", 45),
    MEDITATION("Meditation", 15),
    DEEP_WORK("Deep Work", 50);

    companion object {
        fun fromRaw(raw: String): FocusActivityType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: DEEP_WORK
    }
}

data class FocusSessionLog(
    val id: String = UUID.randomUUID().toString(),
    val dateKey: String = DateUtils.todayKey(),
    val activity: String = FocusActivityType.DEEP_WORK.name,
    val durationMinutes: Int = 25,
    val note: String = "",
    val completedAtMillis: Long = System.currentTimeMillis()
) {
    val resolvedActivity: FocusActivityType
        get() = FocusActivityType.fromRaw(activity)
}

enum class DashboardSubView(val label: String) {
    OVERVIEW("Overview"),
    HEALTH("Health"),
    MONEY("Money"),
    TRENDS("Trends")
}

enum class DashboardCardId(val title: String, val subtitle: String, val subView: DashboardSubView) {
    TODAY_DIARY("Today's Diary", "Quick read-only view of today's journal & voice memos", DashboardSubView.OVERVIEW),
    LIFE_SCORE("Life Score", "Daily, weekly, and monthly weighted life score", DashboardSubView.OVERVIEW),
    KEY_METRICS("Key Metrics", "Core summary tiles for sleep, mood, steps, and water", DashboardSubView.OVERVIEW),
    TOP_INSIGHT("Top Insight", "Your highest-signal personal insight right now", DashboardSubView.OVERVIEW),
    WEATHER("Weather & Sky", "Temperature, rain chance, sunrise/sunset, and moon phase", DashboardSubView.OVERVIEW),
    ACTIONABLE_TIPS("Coach Tips", "Actionable suggestions based on recent entries", DashboardSubView.TRENDS),
    WEEKLY_DIGEST("Weekly Digest", "7-day comparisons and automatic personal correlations", DashboardSubView.TRENDS),
    DAILY_PROMPT("Reflection Prompt", "Personalized daily prompt from your patterns", DashboardSubView.TRENDS),
    HEALTH_METRICS("Health & Body", "Sleep, steps, exercise, heart rate, water, and screen time", DashboardSubView.HEALTH),
    PLACES_ANALYTICS("Places Analytics", "Where you spent your time across the period", DashboardSubView.TRENDS),
    FINANCE_ACCOUNTS("Bank & Cards", "Account balances, credit utilization, and smart paste", DashboardSubView.MONEY),
    SPENDING_BREAKDOWN("Spending Breakdown", "Total spending, monthly budget bar, and categories", DashboardSubView.MONEY);

    companion object {
        val defaultOrder: List<DashboardCardId> = entries.toList()
        fun fromRaw(raw: String): DashboardCardId? =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

data class LifeExtensionsBundle(
    val timeCapsules: List<TimeCapsuleLetter> = emptyList(),
    val peopleLogs: List<PersonContactLog> = emptyList(),
    val trips: List<TripStory> = emptyList(),
    val renewalDocuments: List<RenewalDocument> = emptyList(),
    val focusSessions: List<FocusSessionLog> = emptyList()
) {
    fun isEmpty(): Boolean =
        timeCapsules.isEmpty() && peopleLogs.isEmpty() && trips.isEmpty() &&
            renewalDocuments.isEmpty() && focusSessions.isEmpty()

    companion object {
        const val MODULE_KEY = "life_extensions_v1"

        fun encode(bundle: LifeExtensionsBundle): JSONObject = JSONObject().apply {
            put("timeCapsules", JSONArray().apply {
                bundle.timeCapsules.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("title", c.title)
                        put("body", c.body)
                        put("createdDateKey", c.createdDateKey)
                        put("unlockDateKey", c.unlockDateKey)
                        put("openedAtMillis", c.openedAtMillis)
                        put("createdAtMillis", c.createdAtMillis)
                    })
                }
            })
            put("peopleLogs", JSONArray().apply {
                bundle.peopleLogs.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("relationship", p.relationship)
                        put("lastSeenDateKey", p.lastSeenDateKey)
                        put("catchUpEveryDays", p.catchUpEveryDays)
                        put("notes", p.notes)
                        put("hangoutCount", p.hangoutCount)
                        put("createdAtMillis", p.createdAtMillis)
                    })
                }
            })
            put("trips", JSONArray().apply {
                bundle.trips.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("destination", t.destination)
                        put("startDateKey", t.startDateKey)
                        put("endDateKey", t.endDateKey)
                        put("coverEmoji", t.coverEmoji)
                        put("summaryNote", t.summaryNote)
                        put("budgetAmount", t.budgetAmount)
                        put("createdAtMillis", t.createdAtMillis)
                    })
                }
            })
            put("renewalDocuments", JSONArray().apply {
                bundle.renewalDocuments.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("title", d.title)
                        put("category", d.category)
                        put("issuer", d.issuer)
                        put("lastFourChars", d.lastFourChars)
                        put("expiryDateKey", d.expiryDateKey)
                        put("remindDaysBefore", d.remindDaysBefore)
                        put("notes", d.notes)
                        put("createdAtMillis", d.createdAtMillis)
                    })
                }
            })
            put("focusSessions", JSONArray().apply {
                bundle.focusSessions.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("dateKey", s.dateKey)
                        put("activity", s.activity)
                        put("durationMinutes", s.durationMinutes)
                        put("note", s.note)
                        put("completedAtMillis", s.completedAtMillis)
                    })
                }
            })
        }

        fun decode(obj: JSONObject?): LifeExtensionsBundle {
            if (obj == null) return LifeExtensionsBundle()
            val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
            val today = DateUtils.todayKey()

            val capsulesArr = obj.optJSONArray("timeCapsules") ?: JSONArray()
            val capsules = buildList {
                for (i in 0 until minOf(capsulesArr.length(), 200)) {
                    val o = capsulesArr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim().take(120)
                    val body = o.optString("body", "").take(10_000)
                    if (title.isEmpty() && body.isEmpty()) continue
                    val created = o.optString("createdDateKey", today).takeIf { dateRegex.matches(it) } ?: today
                    val unlock = o.optString("unlockDateKey", today).takeIf { dateRegex.matches(it) } ?: today
                    add(
                        TimeCapsuleLetter(
                            id = o.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            title = title.ifBlank { "Letter to Future Me" },
                            body = body,
                            createdDateKey = created,
                            unlockDateKey = unlock,
                            openedAtMillis = o.optLong("openedAtMillis", 0L),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            val peopleArr = obj.optJSONArray("peopleLogs") ?: JSONArray()
            val people = buildList {
                for (i in 0 until minOf(peopleArr.length(), 300)) {
                    val o = peopleArr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim().take(80)
                    if (name.isEmpty()) continue
                    val lastSeen = o.optString("lastSeenDateKey", today).takeIf { dateRegex.matches(it) } ?: today
                    add(
                        PersonContactLog(
                            id = o.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            name = name,
                            relationship = PersonRelationship.fromRaw(o.optString("relationship", "FRIEND")).name,
                            lastSeenDateKey = lastSeen,
                            catchUpEveryDays = o.optInt("catchUpEveryDays", 21).coerceIn(0, 365),
                            notes = o.optString("notes", "").trim().take(400),
                            hangoutCount = o.optInt("hangoutCount", 1).coerceIn(0, 5000),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            val tripsArr = obj.optJSONArray("trips") ?: JSONArray()
            val trips = buildList {
                for (i in 0 until minOf(tripsArr.length(), 200)) {
                    val o = tripsArr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim().take(100)
                    if (name.isEmpty()) continue
                    val start = o.optString("startDateKey", today).takeIf { dateRegex.matches(it) } ?: today
                    val end = o.optString("endDateKey", start).takeIf { dateRegex.matches(it) && it >= start } ?: start
                    add(
                        TripStory(
                            id = o.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            name = name,
                            destination = o.optString("destination", "").trim().take(100),
                            startDateKey = start,
                            endDateKey = end,
                            coverEmoji = o.optString("coverEmoji", "✈️").trim().take(8).ifBlank { "✈️" },
                            summaryNote = o.optString("summaryNote", "").trim().take(500),
                            budgetAmount = o.optDouble("budgetAmount", 0.0)
                                .let { if (it.isNaN() || it.isInfinite()) 0.0 else it.coerceIn(0.0, 100_000_000.0) },
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            val renewalsArr = obj.optJSONArray("renewalDocuments") ?: JSONArray()
            val renewals = buildList {
                for (i in 0 until minOf(renewalsArr.length(), 200)) {
                    val o = renewalsArr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim().take(100)
                    if (title.isEmpty()) continue
                    val expiry = o.optString("expiryDateKey", today).takeIf { dateRegex.matches(it) } ?: today
                    add(
                        RenewalDocument(
                            id = o.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            title = title,
                            category = RenewalCategory.fromRaw(o.optString("category", "OTHER")).name,
                            issuer = o.optString("issuer", "").trim().take(80),
                            lastFourChars = o.optString("lastFourChars", "").trim().take(8),
                            expiryDateKey = expiry,
                            remindDaysBefore = o.optInt("remindDaysBefore", 30).coerceIn(1, 365),
                            notes = o.optString("notes", "").trim().take(400),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            val focusArr = obj.optJSONArray("focusSessions") ?: JSONArray()
            val focus = buildList {
                for (i in 0 until minOf(focusArr.length(), 500)) {
                    val o = focusArr.optJSONObject(i) ?: continue
                    val mins = o.optInt("durationMinutes", 0).coerceIn(1, 480)
                    val dk = o.optString("dateKey", today).takeIf { dateRegex.matches(it) } ?: today
                    add(
                        FocusSessionLog(
                            id = o.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            dateKey = dk,
                            activity = FocusActivityType.fromRaw(o.optString("activity", "DEEP_WORK")).name,
                            durationMinutes = mins,
                            note = o.optString("note", "").trim().take(200),
                            completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            return LifeExtensionsBundle(
                timeCapsules = capsules,
                peopleLogs = people,
                trips = trips,
                renewalDocuments = renewals,
                focusSessions = focus
            )
        }

        fun decodeString(raw: String?): LifeExtensionsBundle {
            if (raw.isNullOrBlank()) return LifeExtensionsBundle()
            return runCatching { decode(JSONObject(raw)) }.getOrDefault(LifeExtensionsBundle())
        }
    }
}
