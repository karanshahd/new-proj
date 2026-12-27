package com.example.data.backup

import com.example.data.CelebrationMilestone
import com.example.data.CelebrationType
import com.example.data.DailyEntry
import com.example.data.DailyTodoItem
import com.example.data.DateUtils
import com.example.data.DayleafSnapshot
import com.example.data.ExpenseItem
import com.example.data.FinanceAccount
import com.example.data.FinanceAccountType
import com.example.data.GoalCategory
import com.example.data.GoalItem
import com.example.data.GoalPriority
import com.example.data.GoalRecurrence
import com.example.data.GoalTrackingType
import com.example.data.HabitCategory
import com.example.data.HabitItem
import com.example.data.LifeExtensionsBundle
import com.example.data.LifeListCategory
import com.example.data.LifeListItem
import com.example.data.LifeListStatus
import com.example.data.MedicineFrequency
import com.example.data.MedicineItem
import com.example.data.MedicineTimeOfDay
import com.example.data.PeriodFlow
import com.example.data.PlaceCategory
import com.example.data.SpendingCategory
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.data.VisitedPlaceItem
import com.example.data.VoiceMemoItem
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class BackupPreviewSummary(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val entriesCount: Int,
    val habitsCount: Int,
    val medicinesCount: Int,
    val goalsCount: Int,
    val listsAndCelebrationsCount: Int,
    val accountsCount: Int,
    val lifeModulesCount: Int,
    val mediaFilesCount: Int
)

object BackupSerializer {
    const val MAX_JSON_BYTES = 64 * 1024 * 1024 // 64 MB matching export/import safety ceiling
    private val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    fun encode(snapshot: DayleafSnapshot): String {
        val root = JSONObject().apply {
            put("appId", "dayleaf")
            put("schemaVersion", 13)
            put("exportedAtMillis", snapshot.exportedAtMillis)
            put("profile", encodeProfile(snapshot.profile))
            put("entries", JSONArray().apply {
                snapshot.entries.forEach { put(encodeEntry(it)) }
            })
            put("habits", JSONArray().apply {
                snapshot.habits.forEach { put(encodeHabit(it)) }
            })
            put("medicines", JSONArray().apply {
                snapshot.medicines.forEach { put(encodeMedicine(it)) }
            })
            put("goals", JSONArray().apply {
                snapshot.goals.forEach { put(encodeGoal(it)) }
            })
            put("lifeListItems", JSONArray().apply {
                snapshot.lifeListItems.forEach { put(encodeLifeListItem(it)) }
            })
            put("celebrations", JSONArray().apply {
                snapshot.celebrations.forEach { put(encodeCelebration(it)) }
            })
            put("financeAccounts", JSONArray().apply {
                snapshot.financeAccounts.forEach { put(encodeFinanceAccount(it)) }
            })
            put("lifeExtensions", LifeExtensionsBundle.encode(snapshot.lifeExtensions))
        }
        val encoded = root.toString(2)
        require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_JSON_BYTES) {
            "Backup exceeds the 64 MB export limit. Try removing large media attachments."
        }
        return encoded
    }

    fun inspect(rawJson: String): BackupPreviewSummary {
        val snapshot = decode(rawJson)
        val mediaCount = BackupMediaBundler.countMediaInBackupJson(rawJson)
        val ext = snapshot.lifeExtensions
        val extCount = ext.timeCapsules.size + ext.peopleLogs.size + ext.trips.size +
            ext.renewalDocuments.size + ext.focusSessions.size
        return BackupPreviewSummary(
            schemaVersion = snapshot.schemaVersion,
            exportedAtMillis = snapshot.exportedAtMillis,
            entriesCount = snapshot.entries.size,
            habitsCount = snapshot.habits.size,
            medicinesCount = snapshot.medicines.size,
            goalsCount = snapshot.goals.size,
            listsAndCelebrationsCount = snapshot.lifeListItems.size + snapshot.celebrations.size,
            accountsCount = snapshot.financeAccounts.size,
            lifeModulesCount = extCount,
            mediaFilesCount = mediaCount
        )
    }

    fun decode(rawJson: String): DayleafSnapshot {
        val trimmed = rawJson.trim()
        require(trimmed.startsWith("{") && trimmed.endsWith("}")) {
            "This file is not a valid Dayleaf backup JSON."
        }
        require(rawJson.toByteArray(Charsets.UTF_8).size <= MAX_JSON_BYTES) {
            "Backup file exceeds the 64 MB safety limit."
        }
        val root = JSONObject(trimmed)
        val hasDayleafHeader = root.has("schemaVersion") ||
            root.optString("appId", "").equals("dayleaf", ignoreCase = true)
        val hasRecognizedSection = root.has("entries") || root.has("profile") ||
            root.has("habits") || root.has("medicines") || root.has("goals") ||
            root.has("lifeListItems") || root.has("celebrations") ||
            root.has("financeAccounts") || root.has("lifeExtensions")
        require(hasDayleafHeader && hasRecognizedSection) {
            "Unrecognized or empty backup file. Choose a valid Dayleaf backup."
        }

        val version = root.optInt("schemaVersion", -1)
        require(version in 1..13) { "Unsupported Dayleaf backup version: $version" }

        val profileObj = root.optJSONObject("profile")
        val profile = if (profileObj != null) decodeProfile(profileObj) else UserProfile()

        val entriesArray = root.optJSONArray("entries") ?: JSONArray()
        val entries = buildList {
            for (i in 0 until entriesArray.length()) {
                val obj = entriesArray.optJSONObject(i) ?: continue
                val dateKey = obj.optString("dateKey", "").trim()
                if (!DATE_KEY_REGEX.matches(dateKey)) continue
                add(decodeEntry(obj, dateKey))
            }
        }

        val habitsArray = root.optJSONArray("habits") ?: JSONArray()
        val habits = buildList {
            for (i in 0 until habitsArray.length()) {
                val obj = habitsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().take(60)
                if (name.isEmpty()) continue
                add(decodeHabit(obj, name))
            }
        }

        val medsArray = root.optJSONArray("medicines") ?: JSONArray()
        val medicines = buildList {
            for (i in 0 until medsArray.length()) {
                val obj = medsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().take(60)
                if (name.isEmpty()) continue
                add(decodeMedicine(obj, name))
            }
        }

        val goalsArray = root.optJSONArray("goals") ?: JSONArray()
        val goals = buildList {
            for (i in 0 until minOf(goalsArray.length(), 100)) {
                val obj = goalsArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim().take(80)
                if (title.isEmpty()) continue
                add(decodeGoal(obj, title))
            }
        }

        val lifeListArray = root.optJSONArray("lifeListItems") ?: JSONArray()
        val lifeListItems = buildList {
            for (i in 0 until minOf(lifeListArray.length(), 400)) {
                val obj = lifeListArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim().take(120)
                if (title.isEmpty()) continue
                add(decodeLifeListItem(obj, title))
            }
        }

        val celebrationsArray = root.optJSONArray("celebrations") ?: JSONArray()
        val celebrations = buildList {
            for (i in 0 until minOf(celebrationsArray.length(), 200)) {
                val obj = celebrationsArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim().take(120)
                if (title.isEmpty()) continue
                add(decodeCelebration(obj, title))
            }
        }

        val financeArray = root.optJSONArray("financeAccounts") ?: JSONArray()
        val financeAccounts = buildList {
            for (i in 0 until minOf(financeArray.length(), 100)) {
                val obj = financeArray.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().take(60)
                if (name.isEmpty()) continue
                add(decodeFinanceAccount(obj, name))
            }
        }

        val lifeExtensions = LifeExtensionsBundle.decode(root.optJSONObject("lifeExtensions"))

        return DayleafSnapshot(
            schemaVersion = version,
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            profile = profile,
            entries = entries,
            habits = habits,
            medicines = medicines,
            goals = goals,
            lifeListItems = lifeListItems,
            celebrations = celebrations,
            financeAccounts = financeAccounts,
            lifeExtensions = lifeExtensions
        )
    }

    private fun encodeProfile(p: UserProfile): JSONObject = JSONObject().apply {
        put("displayName", p.displayName)
        put("gender", p.gender)
        put("sleepGoalHours", p.sleepGoalHours)
        put("stepsGoal", p.stepsGoal)
        put("readingGoalMinutes", p.readingGoalMinutes)
        put("screenTimeLimitMinutes", p.screenTimeLimitMinutes)
        put("waterGoalGlasses", p.waterGoalGlasses)
        put("monthlySpendingBudget", p.monthlySpendingBudget)
        put("currencySymbol", p.currencySymbol)
        put("averageCycleLengthDays", p.averageCycleLengthDays)
        put("averagePeriodLengthDays", p.averagePeriodLengthDays)
        put("trackCycleEnabled", p.trackCycleEnabled)
        put("createdAtMillis", p.createdAtMillis)
        put("updatedAtMillis", p.updatedAtMillis)
    }

    private fun decodeProfile(obj: JSONObject): UserProfile {
        val rawCurrency = obj.optString("currencySymbol", "₹").trim()
        val normalizedCurrency = if (rawCurrency.isEmpty() || rawCurrency == "$") "₹" else rawCurrency.take(5)
        val budget = when {
            obj.has("monthlySpendingBudget") -> obj.optDouble("monthlySpendingBudget", 15000.0)
            else -> 15000.0
        }
        val gender = UserGender.fromRaw(obj.optString("gender", UserGender.UNSPECIFIED.name))
        return UserProfile(
            id = "local_profile",
            displayName = obj.optString("displayName", "").trim().take(80),
            gender = gender.name,
            sleepGoalHours = obj.optDouble("sleepGoalHours", 8.0).coerceIn(1.0, 16.0),
            stepsGoal = obj.optLong("stepsGoal", 8000L).coerceIn(1000L, 100000L),
            readingGoalMinutes = obj.optLong("readingGoalMinutes", 30L).coerceIn(5L, 600L),
            screenTimeLimitMinutes = obj.optLong("screenTimeLimitMinutes", 180L).coerceIn(15L, 960L),
            waterGoalGlasses = obj.optLong("waterGoalGlasses", 8L).coerceIn(1L, 24L),
            monthlySpendingBudget = budget.coerceIn(0.0, 10_000_000.0),
            currencySymbol = normalizedCurrency,
            averageCycleLengthDays = obj.optInt("averageCycleLengthDays", 28).coerceIn(20, 45),
            averagePeriodLengthDays = obj.optInt("averagePeriodLengthDays", 5).coerceIn(2, 10),
            trackCycleEnabled = gender == UserGender.FEMALE && obj.optBoolean("trackCycleEnabled", false),
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    private fun encodeEntry(e: DailyEntry): JSONObject = JSONObject().apply {
        put("dateKey", e.dateKey)
        put("moodScore", e.moodScore)
        put("moodEmoji", e.moodEmoji)
        put("moodLabel", e.moodLabel)
        put("energyScore", e.energyScore)
        put("calmScore", e.calmScore)
        put("moodTags", JSONArray(e.moodTags))
        put("sleepHours", e.sleepHours)
        put("sleepQuality", e.sleepQuality)
        put("exerciseMinutes", e.exerciseMinutes)
        put("exerciseType", e.exerciseType)
        put("stepsCount", e.stepsCount)
        put("restingHeartRate", e.restingHeartRate)
        put("periodFlow", e.periodFlow)
        put("cycleDay", e.cycleDay)
        put("cyclePhase", e.cyclePhase)
        put("cycleSymptoms", JSONArray(e.cycleSymptoms))
        put("healthSyncSources", JSONArray(e.healthSyncSources))
        put("waterGlasses", e.waterGlasses)
        put("readingMinutes", e.readingMinutes)
        put("bookTitle", e.bookTitle)
        put("screenTimeMinutes", e.screenTimeMinutes)
        put("computerScreenTimeMinutes", e.computerScreenTimeMinutes)
        put("computerScreenCategory", e.computerScreenCategory)
        put("focusMinutes", e.focusMinutes)
        put("spendingAmount", e.totalSpending)
        put("spendingNote", e.spendingNote)
        put("expenses", JSONArray().apply {
            e.expenses.forEach { exp ->
                put(
                    JSONObject().apply {
                        put("id", exp.id)
                        put("amount", exp.amount)
                        put("category", exp.category)
                        put("note", exp.note)
                        put("accountId", exp.accountId)
                        put("createdAtMillis", exp.createdAtMillis)
                    }
                )
            }
        })
        put("visitedPlaces", JSONArray().apply {
            e.visitedPlaces.forEach { place ->
                put(
                    JSONObject().apply {
                        put("id", place.id)
                        put("name", place.name)
                        put("category", place.category)
                        put("areaLabel", place.areaLabel)
                        if (!place.latitude.isNaN()) put("latitude", place.latitude)
                        if (!place.longitude.isNaN()) put("longitude", place.longitude)
                        put("arrivedTimeText", place.arrivedTimeText)
                        put("durationMinutes", place.durationMinutes)
                        put("note", place.note)
                        put("createdAtMillis", place.createdAtMillis)
                    }
                )
            }
        })
        put("completedHabitIds", JSONArray(e.completedHabitIds))
        put("takenMedicineIds", JSONArray(e.takenMedicineIds))
        put("goalProgress", JSONObject().apply {
            e.goalProgress.forEach { (k, v) ->
                if (k.isNotBlank() && v > 0.0 && !v.isNaN() && !v.isInfinite()) {
                    put(k, v)
                }
            }
        })
        put("loggedTimeText", e.loggedTimeText)
        put("locationName", e.locationName)
        put("weatherCondition", e.weatherCondition)
        put("weatherCode", e.weatherCode)
        put("temperatureC", e.temperatureC)
        put("humidityPercent", e.humidityPercent)
        put("precipitationChancePercent", e.precipitationChancePercent)
        put("sunriseTime", e.sunriseTime)
        put("sunsetTime", e.sunsetTime)
        put("daylightMinutes", e.daylightMinutes)
        put("moonPhaseName", e.moonPhaseName)
        put("moonIlluminationPercent", e.moonIlluminationPercent)
        put("promptQuestion", e.promptQuestion)
        put("journalText", e.journalText)
        put("gratitudeText", e.gratitudeText)
        put("highlightText", e.highlightText)
        put("diaryTitle", e.diaryTitle)
        put("diaryText", e.diaryText)
        put("diaryBgColorHex", e.diaryBgColorHex)
        put("diaryTextColorHex", e.diaryTextColorHex)
        put("inkStrokesJson", e.inkStrokesJson)
        put("photoPath", e.photoPath)
        put("photoCaption", e.photoCaption)
        put("dailyTodos", JSONArray().apply {
            e.dailyTodos.forEach { todo ->
                put(
                    JSONObject().apply {
                        put("id", todo.id)
                        put("title", todo.title)
                        put("timeLabel", todo.timeLabel)
                        put("completed", todo.completed)
                        put("sourceCalendarEventId", todo.sourceCalendarEventId)
                    }
                )
            }
        })
        put("voiceMemos", JSONArray().apply {
            e.voiceMemos.forEach { memo ->
                put(
                    JSONObject().apply {
                        put("id", memo.id)
                        put("filePath", memo.filePath)
                        put("durationSeconds", memo.durationSeconds)
                        put("title", memo.title)
                        put("createdAtMillis", memo.createdAtMillis)
                    }
                )
            }
        })
        put("createdAtMillis", e.createdAtMillis)
        put("updatedAtMillis", e.updatedAtMillis)
    }

    private fun decodeEntry(obj: JSONObject, dateKey: String): DailyEntry {
        val expenses = decodeExpenses(obj.optJSONArray("expenses"))
        val fallbackSpend = obj.optDouble("spendingAmount", 0.0)
            .let { if (it.isNaN() || it.isInfinite()) 0.0 else it.coerceIn(0.0, 10_000_000.0) }
        val effectiveSpend = if (expenses.isNotEmpty()) expenses.sumOf { it.amount } else fallbackSpend

        val gpObj = obj.optJSONObject("goalProgress")
        val goalProgress = buildMap {
            if (gpObj != null) {
                val keys = gpObj.keys()
                var count = 0
                while (keys.hasNext() && count < 100) {
                    val k = keys.next().trim().take(64)
                    val v = gpObj.optDouble(k, 0.0)
                    if (k.isNotEmpty() && v > 0.0 && !v.isNaN() && !v.isInfinite()) {
                        put(k, v.coerceIn(0.0, 100_000.0))
                        count++
                    }
                }
            }
        }

        val rawTemp = obj.optDouble("temperatureC", DailyEntry.NO_TEMPERATURE)
        val cleanTemp = if (rawTemp.isNaN() || rawTemp.isInfinite()) DailyEntry.NO_TEMPERATURE else rawTemp.coerceIn(-999.0, 80.0)

        return DailyEntry(
            id = dateKey,
            dateKey = dateKey,
            moodScore = obj.optLong("moodScore", 0L).coerceIn(0L, 5L),
            moodEmoji = obj.optString("moodEmoji", "").trim().take(12),
            moodLabel = obj.optString("moodLabel", "").trim().take(32),
            energyScore = obj.optLong("energyScore", 0L).coerceIn(0L, 5L),
            calmScore = obj.optLong("calmScore", 0L).coerceIn(0L, 5L),
            moodTags = decodeStringArray(obj.optJSONArray("moodTags"), maxItems = 8, maxLen = 40),
            sleepHours = obj.optDouble("sleepHours", 0.0).coerceIn(0.0, 24.0),
            sleepQuality = obj.optLong("sleepQuality", 0L).coerceIn(0L, 5L),
            exerciseMinutes = obj.optLong("exerciseMinutes", 0L).coerceIn(0L, 600L),
            exerciseType = obj.optString("exerciseType", "").trim().take(60),
            stepsCount = obj.optLong("stepsCount", 0L).coerceIn(0L, 200000L),
            restingHeartRate = obj.optLong("restingHeartRate", 0L).coerceIn(0L, 240L),
            periodFlow = PeriodFlow.fromRaw(obj.optString("periodFlow", PeriodFlow.NONE.name)).name,
            cycleDay = obj.optInt("cycleDay", 0).coerceIn(0, 90),
            cyclePhase = obj.optString("cyclePhase", "").trim().take(32),
            cycleSymptoms = decodeStringArray(obj.optJSONArray("cycleSymptoms"), maxItems = 10, maxLen = 40),
            healthSyncSources = decodeStringArray(obj.optJSONArray("healthSyncSources"), maxItems = 8, maxLen = 40),
            waterGlasses = obj.optLong("waterGlasses", 0L).coerceIn(0L, 30L),
            readingMinutes = obj.optLong("readingMinutes", 0L).coerceIn(0L, 600L),
            bookTitle = obj.optString("bookTitle", "").trim().take(120),
            screenTimeMinutes = obj.optLong("screenTimeMinutes", 0L).coerceIn(0L, 1440L),
            computerScreenTimeMinutes = obj.optLong("computerScreenTimeMinutes", 0L).coerceIn(0L, 1440L),
            computerScreenCategory = obj.optString("computerScreenCategory", "").trim().take(32),
            focusMinutes = obj.optLong("focusMinutes", 0L).coerceIn(0L, 960L),
            spendingAmount = effectiveSpend,
            spendingNote = obj.optString("spendingNote", "").trim().take(160),
            expenses = expenses,
            visitedPlaces = decodeVisitedPlaces(obj.optJSONArray("visitedPlaces")),
            completedHabitIds = decodeStringArray(obj.optJSONArray("completedHabitIds"), maxItems = 50, maxLen = 128),
            takenMedicineIds = decodeStringArray(obj.optJSONArray("takenMedicineIds"), maxItems = 50, maxLen = 128),
            goalProgress = goalProgress,
            loggedTimeText = obj.optString("loggedTimeText", "").trim().take(20),
            locationName = obj.optString("locationName", "").trim().take(80),
            weatherCondition = obj.optString("weatherCondition", "").trim().take(60),
            weatherCode = obj.optInt("weatherCode", -1).coerceIn(-1, 100),
            temperatureC = cleanTemp,
            humidityPercent = obj.optInt("humidityPercent", -1).coerceIn(-1, 100),
            precipitationChancePercent = obj.optInt("precipitationChancePercent", -1).coerceIn(-1, 100),
            sunriseTime = obj.optString("sunriseTime", "").trim().take(20),
            sunsetTime = obj.optString("sunsetTime", "").trim().take(20),
            daylightMinutes = obj.optInt("daylightMinutes", 0).coerceIn(0, 1440),
            moonPhaseName = obj.optString("moonPhaseName", "").trim().take(40),
            moonIlluminationPercent = obj.optInt("moonIlluminationPercent", -1).coerceIn(-1, 100),
            promptQuestion = obj.optString("promptQuestion", "").trim().take(200),
            journalText = obj.optString("journalText", "").take(5000),
            gratitudeText = obj.optString("gratitudeText", "").take(500),
            highlightText = obj.optString("highlightText", "").take(300),
            diaryTitle = obj.optString("diaryTitle", "").trim().take(120),
            diaryText = obj.optString("diaryText", "").take(20_000),
            diaryBgColorHex = obj.optString("diaryBgColorHex", "").trim().take(12),
            diaryTextColorHex = obj.optString("diaryTextColorHex", "").trim().take(12),
            inkStrokesJson = obj.optString("inkStrokesJson", "").take(400_000),
            photoPath = obj.optString("photoPath", "").trim().take(200),
            photoCaption = obj.optString("photoCaption", "").trim().take(240),
            dailyTodos = decodeTodos(obj.optJSONArray("dailyTodos")),
            voiceMemos = decodeVoiceMemos(obj.optJSONArray("voiceMemos")),
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    private fun decodeVoiceMemos(array: JSONArray?): List<VoiceMemoItem> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until minOf(array.length(), 30)) {
                val obj = array.optJSONObject(i) ?: continue
                val path = obj.optString("filePath", "").trim().take(240)
                if (path.isEmpty()) continue
                add(
                    VoiceMemoItem(
                        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
                        filePath = path,
                        durationSeconds = obj.optInt("durationSeconds", 0).coerceIn(0, 3600),
                        title = obj.optString("title", "").trim().take(80),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun decodeTodos(array: JSONArray?): List<DailyTodoItem> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until minOf(array.length(), 100)) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim().take(120)
                if (title.isEmpty()) continue
                add(
                    DailyTodoItem(
                        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
                        title = title,
                        timeLabel = obj.optString("timeLabel", "").trim().take(32),
                        completed = obj.optBoolean("completed", false),
                        sourceCalendarEventId = obj.optString("sourceCalendarEventId", "").trim().take(64)
                    )
                )
            }
        }
    }

    private fun decodeExpenses(array: JSONArray?): List<ExpenseItem> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until minOf(array.length(), 100)) {
                val obj = array.optJSONObject(i) ?: continue
                val amt = obj.optDouble("amount", 0.0)
                if (amt <= 0.0 || amt.isNaN() || amt.isInfinite()) continue
                add(
                    ExpenseItem(
                        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
                        amount = amt.coerceIn(0.0, 10_000_000.0),
                        category = SpendingCategory.fromRaw(obj.optString("category", SpendingCategory.OTHER.name)).name,
                        note = obj.optString("note", "").trim().take(80),
                        accountId = obj.optString("accountId", "").trim().take(64),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun decodeVisitedPlaces(array: JSONArray?): List<VisitedPlaceItem> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until minOf(array.length(), 60)) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().take(80)
                if (name.isEmpty()) continue
                add(
                    VisitedPlaceItem(
                        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
                        name = name,
                        category = PlaceCategory.fromRaw(obj.optString("category", PlaceCategory.OTHER.name)).name,
                        areaLabel = obj.optString("areaLabel", "").trim().take(80),
                        latitude = if (obj.has("latitude")) obj.optDouble("latitude", Double.NaN) else Double.NaN,
                        longitude = if (obj.has("longitude")) obj.optDouble("longitude", Double.NaN) else Double.NaN,
                        arrivedTimeText = obj.optString("arrivedTimeText", "").trim().take(24),
                        durationMinutes = obj.optInt("durationMinutes", 30).coerceIn(0, 1440),
                        note = obj.optString("note", "").trim().take(120),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun encodeHabit(h: HabitItem): JSONObject = JSONObject().apply {
        put("id", h.id)
        put("name", h.name)
        put("category", h.category)
        put("cue", h.cue)
        put("active", h.active)
        put("sortOrder", h.sortOrder)
        put("createdAtMillis", h.createdAtMillis)
        put("updatedAtMillis", h.updatedAtMillis)
    }

    private fun decodeHabit(obj: JSONObject, name: String): HabitItem = HabitItem(
        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(128),
        name = name,
        category = HabitCategory.fromRaw(obj.optString("category", HabitCategory.BODY.name)).name,
        cue = obj.optString("cue", "").trim().take(80),
        active = obj.optBoolean("active", true),
        sortOrder = obj.optLong("sortOrder", 0L).coerceIn(0L, 1000L),
        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
    )

    private fun encodeMedicine(m: MedicineItem): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("name", m.name)
        put("dosage", m.dosage)
        put("timeOfDay", m.timeOfDay)
        put("frequency", m.frequency)
        put("intervalDays", m.intervalDays)
        put("daysOfWeek", JSONArray(m.daysOfWeek))
        put("dayOfMonth", m.dayOfMonth)
        put("startDateKey", m.startDateKey)
        put("active", m.active)
        put("createdAtMillis", m.createdAtMillis)
        put("updatedAtMillis", m.updatedAtMillis)
    }

    private fun decodeMedicine(obj: JSONObject, name: String): MedicineItem = MedicineItem(
        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(128),
        name = name,
        dosage = obj.optString("dosage", "").trim().take(60),
        timeOfDay = MedicineTimeOfDay.fromRaw(obj.optString("timeOfDay", MedicineTimeOfDay.MORNING.name)).name,
        frequency = MedicineFrequency.fromRaw(obj.optString("frequency", MedicineFrequency.DAILY.name)).name,
        intervalDays = obj.optInt("intervalDays", 2).coerceIn(1, 90),
        daysOfWeek = decodeIntArray(obj.optJSONArray("daysOfWeek"), 1..7),
        dayOfMonth = obj.optInt("dayOfMonth", 1).coerceIn(1, 31),
        startDateKey = obj.optString("startDateKey", "").trim(),
        active = obj.optBoolean("active", true),
        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
    )

    private fun encodeGoal(g: GoalItem): JSONObject = JSONObject().apply {
        put("id", g.id)
        put("title", g.title)
        put("description", g.description)
        put("category", g.category)
        put("priority", g.priority)
        put("recurrence", g.recurrence)
        put("intervalDays", g.intervalDays)
        put("daysOfWeek", JSONArray(g.daysOfWeek))
        put("daysOfMonth", JSONArray(g.daysOfMonth))
        put("includeLastDayOfMonth", g.includeLastDayOfMonth)
        put("monthsOfYear", JSONArray(g.monthsOfYear))
        put("trackingType", g.trackingType)
        put("targetValue", g.targetValue)
        put("stepValue", g.stepValue)
        put("unit", g.unit)
        put("startDateKey", g.startDateKey)
        put("active", g.active)
        put("createdAtMillis", g.createdAtMillis)
        put("updatedAtMillis", g.updatedAtMillis)
    }

    private fun decodeGoal(obj: JSONObject, title: String): GoalItem {
        val rawStart = obj.optString("startDateKey", "").trim()
        val startKey = if (DATE_KEY_REGEX.matches(rawStart)) rawStart else DateUtils.todayKey()
        return GoalItem(
            id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
            title = title,
            description = obj.optString("description", "").trim().take(160),
            category = GoalCategory.fromRaw(obj.optString("category", GoalCategory.PERSONAL.name)).name,
            priority = GoalPriority.fromRaw(obj.optString("priority", GoalPriority.MEDIUM.name)).name,
            recurrence = GoalRecurrence.fromRaw(obj.optString("recurrence", GoalRecurrence.DAILY.name)).name,
            intervalDays = obj.optInt("intervalDays", 1).coerceIn(1, 365),
            daysOfWeek = decodeIntArray(obj.optJSONArray("daysOfWeek"), 1..7),
            daysOfMonth = decodeIntArray(obj.optJSONArray("daysOfMonth"), 1..31),
            includeLastDayOfMonth = obj.optBoolean("includeLastDayOfMonth", false),
            monthsOfYear = decodeIntArray(obj.optJSONArray("monthsOfYear"), 1..12),
            trackingType = GoalTrackingType.fromRaw(obj.optString("trackingType", GoalTrackingType.CHECKBOX.name)).name,
            targetValue = obj.optDouble("targetValue", 1.0).let { if (it.isNaN() || it.isInfinite()) 1.0 else it.coerceIn(1.0, 100_000.0) },
            stepValue = obj.optDouble("stepValue", 1.0).let { if (it.isNaN() || it.isInfinite()) 1.0 else it.coerceIn(0.5, 10_000.0) },
            unit = obj.optString("unit", "").trim().take(24),
            startDateKey = startKey,
            active = obj.optBoolean("active", true),
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    private fun encodeLifeListItem(item: LifeListItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("category", item.category)
        put("title", item.title)
        put("subtitle", item.subtitle)
        put("status", item.status)
        put("progressPercent", item.progressPercent)
        put("rating", item.rating)
        put("note", item.note)
        put("targetDateKey", item.targetDateKey)
        put("completedDateKey", item.completedDateKey)
        put("createdAtMillis", item.createdAtMillis)
        put("updatedAtMillis", item.updatedAtMillis)
    }

    private fun decodeLifeListItem(obj: JSONObject, title: String): LifeListItem = LifeListItem(
        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
        category = LifeListCategory.fromRaw(obj.optString("category", LifeListCategory.BOOKS.name)).name,
        title = title,
        subtitle = obj.optString("subtitle", "").trim().take(120),
        status = LifeListStatus.fromRaw(obj.optString("status", LifeListStatus.WISHLIST.name)).name,
        progressPercent = obj.optInt("progressPercent", 0).coerceIn(0, 100),
        rating = obj.optInt("rating", 0).coerceIn(0, 5),
        note = obj.optString("note", "").trim().take(400),
        targetDateKey = obj.optString("targetDateKey", "").trim().take(20),
        completedDateKey = obj.optString("completedDateKey", "").trim().take(20),
        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
    )

    private fun encodeCelebration(m: CelebrationMilestone): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("title", m.title)
        put("type", m.type)
        put("dateKey", m.dateKey)
        put("repeatsYearly", m.repeatsYearly)
        put("isAchieved", m.isAchieved)
        put("note", m.note)
        put("createdAtMillis", m.createdAtMillis)
        put("updatedAtMillis", m.updatedAtMillis)
    }

    private fun decodeCelebration(obj: JSONObject, title: String): CelebrationMilestone {
        val rawDate = obj.optString("dateKey", "").trim()
        val dateKey = if (DATE_KEY_REGEX.matches(rawDate)) rawDate else DateUtils.todayKey()
        return CelebrationMilestone(
            id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
            title = title,
            type = CelebrationType.fromRaw(obj.optString("type", CelebrationType.LIFE_GOAL.name)).name,
            dateKey = dateKey,
            repeatsYearly = obj.optBoolean("repeatsYearly", false),
            isAchieved = obj.optBoolean("isAchieved", false),
            note = obj.optString("note", "").trim().take(400),
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    private fun encodeFinanceAccount(a: FinanceAccount): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("name", a.name)
        put("institution", a.institution)
        put("type", a.type)
        put("balance", a.balance)
        put("creditLimit", a.creditLimit)
        put("lastFourDigits", a.lastFourDigits)
        put("createdAtMillis", a.createdAtMillis)
        put("updatedAtMillis", a.updatedAtMillis)
    }

    private fun decodeFinanceAccount(obj: JSONObject, name: String): FinanceAccount = FinanceAccount(
        id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }.take(64),
        name = name,
        institution = obj.optString("institution", "").trim().take(60),
        type = FinanceAccountType.fromRaw(obj.optString("type", FinanceAccountType.BANK.name)).name,
        balance = obj.optDouble("balance", 0.0).let { if (it.isNaN() || it.isInfinite()) 0.0 else it.coerceIn(-100_000_000.0, 100_000_000.0) },
        creditLimit = obj.optDouble("creditLimit", 0.0).let { if (it.isNaN() || it.isInfinite()) 0.0 else it.coerceIn(0.0, 100_000_000.0) },
        lastFourDigits = obj.optString("lastFourDigits", "").filter { it.isDigit() }.take(4),
        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
    )

    private fun decodeIntArray(array: JSONArray?, validRange: IntRange): List<Int> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until minOf(array.length(), 40)) {
                val v = array.optInt(i, -1)
                if (v in validRange) add(v)
            }
        }.distinct().sorted()
    }

    private fun decodeStringArray(array: JSONArray?, maxItems: Int, maxLen: Int): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until minOf(array.length(), maxItems)) {
                val item = array.optString(i, "").trim().take(maxLen)
                if (item.isNotEmpty()) add(item)
            }
        }.distinct()
    }
}
