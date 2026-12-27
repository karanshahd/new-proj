package com.example.data.local

import com.example.data.CelebrationMilestone
import com.example.data.CelebrationType
import com.example.data.DailyEntry
import com.example.data.DailyTodoItem
import com.example.data.DateUtils
import com.example.data.ExpenseItem
import com.example.data.FinanceAccount
import com.example.data.FinanceAccountType
import com.example.data.GoalCategory
import com.example.data.GoalItem
import com.example.data.GoalPriority
import com.example.data.GoalRecurrence
import com.example.data.GoalTrackingType
import com.example.data.HabitItem
import com.example.data.LifeListCategory
import com.example.data.LifeListItem
import com.example.data.LifeListStatus
import com.example.data.MedicineFrequency
import com.example.data.MedicineItem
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

data class UserProfileEntity(
    val id: String = "local_profile",
    val displayName: String = "",
    val gender: String = UserGender.UNSPECIFIED.name,
    val sleepGoalHours: Double = 8.0,
    val stepsGoal: Long = 8000L,
    val readingGoalMinutes: Long = 30L,
    val screenTimeLimitMinutes: Long = 180L,
    val waterGoalGlasses: Long = 8L,
    val monthlySpendingBudget: Double = 15000.0,
    val currencySymbol: String = "₹",
    val averageCycleLengthDays: Int = 28,
    val averagePeriodLengthDays: Int = 5,
    val trackCycleEnabled: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class DailyEntryEntity(
    val dateKey: String,
    val moodScore: Long = 0L,
    val moodEmoji: String = "",
    val moodLabel: String = "",
    val energyScore: Long = 0L,
    val calmScore: Long = 0L,
    val moodTags: List<String> = emptyList(),
    val sleepHours: Double = 0.0,
    val sleepQuality: Long = 0L,
    val exerciseMinutes: Long = 0L,
    val exerciseType: String = "",
    val stepsCount: Long = 0L,
    val restingHeartRate: Long = 0L,
    val periodFlow: String = PeriodFlow.NONE.name,
    val cycleDay: Int = 0,
    val cyclePhase: String = "",
    val cycleSymptoms: List<String> = emptyList(),
    val healthSyncSources: List<String> = emptyList(),
    val waterGlasses: Long = 0L,
    val readingMinutes: Long = 0L,
    val bookTitle: String = "",
    val screenTimeMinutes: Long = 0L,
    val computerScreenTimeMinutes: Long = 0L,
    val computerScreenCategory: String = "",
    val focusMinutes: Long = 0L,
    val spendingAmount: Double = 0.0,
    val spendingNote: String = "",
    val expenses: List<ExpenseItem> = emptyList(),
    val visitedPlaces: List<VisitedPlaceItem> = emptyList(),
    val completedHabitIds: List<String> = emptyList(),
    val takenMedicineIds: List<String> = emptyList(),
    val goalProgress: Map<String, Double> = emptyMap(),
    val loggedTimeText: String = "",
    val locationName: String = "",
    val weatherCondition: String = "",
    val weatherCode: Int = -1,
    val temperatureC: Double = DailyEntry.NO_TEMPERATURE,
    val humidityPercent: Int = -1,
    val precipitationChancePercent: Int = -1,
    val sunriseTime: String = "",
    val sunsetTime: String = "",
    val daylightMinutes: Int = 0,
    val moonPhaseName: String = "",
    val moonIlluminationPercent: Int = -1,
    val promptQuestion: String = "",
    val journalText: String = "",
    val gratitudeText: String = "",
    val highlightText: String = "",
    val diaryTitle: String = "",
    val diaryText: String = "",
    val diaryBgColorHex: String = "",
    val diaryTextColorHex: String = "",
    val inkStrokesJson: String = "",
    val photoPath: String = "",
    val photoCaption: String = "",
    val dailyTodos: List<DailyTodoItem> = emptyList(),
    val voiceMemos: List<VoiceMemoItem> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class HabitEntity(
    val id: String,
    val name: String,
    val category: String,
    val cue: String,
    val active: Boolean,
    val sortOrder: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class MedicineEntity(
    val id: String,
    val name: String,
    val dosage: String,
    val timeOfDay: String,
    val frequency: String = MedicineFrequency.DAILY.name,
    val intervalDays: Int = 2,
    val daysOfWeek: List<Int> = emptyList(),
    val dayOfMonth: Int = 1,
    val startDateKey: String = "",
    val active: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class GoalEntity(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val priority: String,
    val recurrence: String,
    val intervalDays: Int,
    val daysOfWeek: List<Int>,
    val daysOfMonth: List<Int>,
    val includeLastDayOfMonth: Boolean,
    val monthsOfYear: List<Int>,
    val trackingType: String,
    val targetValue: Double,
    val stepValue: Double,
    val unit: String,
    val startDateKey: String,
    val active: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class LifeListItemEntity(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val status: String,
    val progressPercent: Int,
    val rating: Int,
    val note: String,
    val targetDateKey: String,
    val completedDateKey: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class CelebrationEntity(
    val id: String,
    val title: String,
    val type: String,
    val dateKey: String,
    val repeatsYearly: Boolean,
    val isAchieved: Boolean,
    val note: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class FinanceAccountEntity(
    val id: String,
    val name: String,
    val institution: String,
    val type: String,
    val balance: Double,
    val creditLimit: Double,
    val lastFourDigits: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

class DayleafTypeConverters {
    fun fromStringList(list: List<String>): String {
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }

    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index -> array.optString(index) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun fromIntList(list: List<Int>): String {
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }

    fun toIntList(raw: String): List<Int> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index -> array.optInt(index, -1) }.filter { it >= 0 }
        }.getOrDefault(emptyList())
    }

    fun fromDoubleMap(map: Map<String, Double>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            if (k.isNotBlank() && v > 0.0 && !v.isNaN() && !v.isInfinite()) {
                obj.put(k, v)
            }
        }
        return obj.toString()
    }

    fun toDoubleMap(raw: String): Map<String, Double> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, 0.0)
                if (k.isNotBlank() && v > 0.0 && !v.isNaN() && !v.isInfinite()) {
                    result[k] = v
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun fromExpenseList(list: List<ExpenseItem>): String {
        val array = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("amount", item.amount)
                put("category", item.category)
                put("note", item.note)
                put("accountId", item.accountId)
                put("createdAtMillis", item.createdAtMillis)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun toExpenseList(raw: String): List<ExpenseItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val amt = obj.optDouble("amount", 0.0)
                    if (amt <= 0.0 || amt.isNaN() || amt.isInfinite()) continue
                    add(
                        ExpenseItem(
                            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            amount = amt.coerceIn(0.0, 10_000_000.0),
                            category = SpendingCategory.fromRaw(obj.optString("category", SpendingCategory.OTHER.name)).name,
                            note = obj.optString("note", "").trim().take(80),
                            accountId = obj.optString("accountId", "").trim().take(64),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun fromVisitedPlaceList(list: List<VisitedPlaceItem>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("category", item.category)
                    put("areaLabel", item.areaLabel)
                    if (!item.latitude.isNaN()) put("latitude", item.latitude)
                    if (!item.longitude.isNaN()) put("longitude", item.longitude)
                    put("arrivedTimeText", item.arrivedTimeText)
                    put("durationMinutes", item.durationMinutes)
                    put("note", item.note)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        return array.toString()
    }

    fun toVisitedPlaceList(raw: String): List<VisitedPlaceItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until minOf(array.length(), 60)) {
                    val obj = array.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim().take(80)
                    if (name.isEmpty()) continue
                    add(
                        VisitedPlaceItem(
                            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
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
        }.getOrDefault(emptyList())
    }

    fun fromTodoList(list: List<DailyTodoItem>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("timeLabel", item.timeLabel)
                    put("completed", item.completed)
                    put("sourceCalendarEventId", item.sourceCalendarEventId)
                }
            )
        }
        return array.toString()
    }

    fun toTodoList(raw: String): List<DailyTodoItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until minOf(array.length(), 100)) {
                    val obj = array.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim().take(120)
                    if (title.isEmpty()) continue
                    add(
                        DailyTodoItem(
                            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            title = title,
                            timeLabel = obj.optString("timeLabel", "").trim().take(32),
                            completed = obj.optBoolean("completed", false),
                            sourceCalendarEventId = obj.optString("sourceCalendarEventId", "").trim().take(64)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun fromVoiceMemoList(list: List<VoiceMemoItem>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("filePath", item.filePath)
                    put("durationSeconds", item.durationSeconds)
                    put("title", item.title)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        return array.toString()
    }

    fun toVoiceMemoList(raw: String): List<VoiceMemoItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until minOf(array.length(), 40)) {
                    val obj = array.optJSONObject(i) ?: continue
                    val path = obj.optString("filePath", "").trim().take(240)
                    if (path.isEmpty()) continue
                    add(
                        VoiceMemoItem(
                            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }.take(64),
                            filePath = path,
                            durationSeconds = obj.optInt("durationSeconds", 0).coerceIn(0, 3600),
                            title = obj.optString("title", "").trim().take(80),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

fun UserProfileEntity.toDomain(): UserProfile {
    val cleanGender = UserGender.fromRaw(gender)
    return UserProfile(
        id = id,
        displayName = displayName,
        gender = cleanGender.name,
        sleepGoalHours = sleepGoalHours,
        stepsGoal = stepsGoal,
        readingGoalMinutes = readingGoalMinutes,
        screenTimeLimitMinutes = screenTimeLimitMinutes,
        waterGoalGlasses = waterGoalGlasses,
        monthlySpendingBudget = monthlySpendingBudget,
        currencySymbol = currencySymbol.ifBlank { "₹" },
        averageCycleLengthDays = averageCycleLengthDays.coerceIn(20, 45),
        averagePeriodLengthDays = averagePeriodLengthDays.coerceIn(2, 10),
        trackCycleEnabled = cleanGender == UserGender.FEMALE && trackCycleEnabled,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

fun UserProfile.toEntity(): UserProfileEntity {
    val cleanGender = UserGender.fromRaw(gender)
    return UserProfileEntity(
        id = "local_profile",
        displayName = displayName.trim().take(80),
        gender = cleanGender.name,
        sleepGoalHours = sleepGoalHours.coerceIn(1.0, 16.0),
        stepsGoal = stepsGoal.coerceIn(1000L, 100000L),
        readingGoalMinutes = readingGoalMinutes.coerceIn(5L, 600L),
        screenTimeLimitMinutes = screenTimeLimitMinutes.coerceIn(15L, 960L),
        waterGoalGlasses = waterGoalGlasses.coerceIn(1L, 24L),
        monthlySpendingBudget = monthlySpendingBudget.coerceIn(0.0, 10_000_000.0),
        currencySymbol = currencySymbol.trim().ifEmpty { "₹" }.take(5),
        averageCycleLengthDays = averageCycleLengthDays.coerceIn(20, 45),
        averagePeriodLengthDays = averagePeriodLengthDays.coerceIn(2, 10),
        trackCycleEnabled = cleanGender == UserGender.FEMALE && trackCycleEnabled,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

fun DailyEntryEntity.toDomain(): DailyEntry = DailyEntry(
    id = dateKey,
    dateKey = dateKey,
    moodScore = moodScore,
    moodEmoji = moodEmoji,
    moodLabel = moodLabel,
    energyScore = energyScore,
    calmScore = calmScore,
    moodTags = moodTags,
    sleepHours = sleepHours,
    sleepQuality = sleepQuality,
    exerciseMinutes = exerciseMinutes,
    exerciseType = exerciseType,
    stepsCount = stepsCount,
    restingHeartRate = restingHeartRate,
    periodFlow = PeriodFlow.fromRaw(periodFlow).name,
    cycleDay = cycleDay,
    cyclePhase = cyclePhase,
    cycleSymptoms = cycleSymptoms,
    healthSyncSources = healthSyncSources,
    waterGlasses = waterGlasses,
    readingMinutes = readingMinutes,
    bookTitle = bookTitle,
    screenTimeMinutes = screenTimeMinutes,
    computerScreenTimeMinutes = computerScreenTimeMinutes,
    computerScreenCategory = computerScreenCategory,
    focusMinutes = focusMinutes,
    spendingAmount = if (expenses.isNotEmpty()) expenses.sumOf { it.amount } else spendingAmount,
    spendingNote = spendingNote,
    expenses = expenses,
    visitedPlaces = visitedPlaces,
    completedHabitIds = completedHabitIds,
    takenMedicineIds = takenMedicineIds,
    goalProgress = goalProgress,
    loggedTimeText = loggedTimeText,
    locationName = locationName,
    weatherCondition = weatherCondition,
    weatherCode = weatherCode,
    temperatureC = temperatureC,
    humidityPercent = humidityPercent,
    precipitationChancePercent = precipitationChancePercent,
    sunriseTime = sunriseTime,
    sunsetTime = sunsetTime,
    daylightMinutes = daylightMinutes,
    moonPhaseName = moonPhaseName,
    moonIlluminationPercent = moonIlluminationPercent,
    promptQuestion = promptQuestion,
    journalText = journalText,
    gratitudeText = gratitudeText,
    highlightText = highlightText,
    diaryTitle = diaryTitle,
    diaryText = diaryText,
    diaryBgColorHex = diaryBgColorHex,
    diaryTextColorHex = diaryTextColorHex,
    inkStrokesJson = inkStrokesJson,
    photoPath = photoPath,
    photoCaption = photoCaption,
    dailyTodos = dailyTodos,
    voiceMemos = voiceMemos,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun DailyEntry.toEntity(): DailyEntryEntity {
    val cleanExpenses = expenses
        .filter { it.amount > 0.0 && !it.amount.isNaN() && !it.amount.isInfinite() }
        .take(100)
        .map {
            it.copy(
                id = it.id.ifBlank { UUID.randomUUID().toString() }.take(64),
                amount = it.amount.coerceIn(0.0, 10_000_000.0),
                category = SpendingCategory.fromRaw(it.category).name,
                note = it.note.trim().take(80)
            )
        }
    val effectiveSpend = if (cleanExpenses.isNotEmpty()) {
        cleanExpenses.sumOf { it.amount }
    } else {
        spendingAmount.coerceIn(0.0, 10_000_000.0)
    }
    val cleanGoalProgress = goalProgress
        .filter { (k, v) -> k.isNotBlank() && v > 0.0 && !v.isNaN() && !v.isInfinite() }
        .entries
        .take(100)
        .associate { (k, v) -> k.take(64) to v.coerceIn(0.0, 100_000.0) }

    return DailyEntryEntity(
        dateKey = dateKey.trim(),
        moodScore = moodScore.coerceIn(0L, 5L),
        moodEmoji = moodEmoji.trim().take(12),
        moodLabel = moodLabel.trim().take(32),
        energyScore = energyScore.coerceIn(0L, 5L),
        calmScore = calmScore.coerceIn(0L, 5L),
        moodTags = moodTags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(8),
        sleepHours = sleepHours.coerceIn(0.0, 24.0),
        sleepQuality = sleepQuality.coerceIn(0L, 5L),
        exerciseMinutes = exerciseMinutes.coerceIn(0L, 600L),
        exerciseType = exerciseType.trim().take(60),
        stepsCount = stepsCount.coerceIn(0L, 200000L),
        restingHeartRate = restingHeartRate.coerceIn(0L, 240L),
        periodFlow = PeriodFlow.fromRaw(periodFlow).name,
        cycleDay = cycleDay.coerceIn(0, 90),
        cyclePhase = cyclePhase.trim().take(32),
        cycleSymptoms = cycleSymptoms.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(10),
        healthSyncSources = healthSyncSources.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(8),
        waterGlasses = waterGlasses.coerceIn(0L, 30L),
        readingMinutes = readingMinutes.coerceIn(0L, 600L),
        bookTitle = bookTitle.trim().take(120),
        screenTimeMinutes = screenTimeMinutes.coerceIn(0L, 1440L),
        computerScreenTimeMinutes = computerScreenTimeMinutes.coerceIn(0L, 1440L),
        computerScreenCategory = computerScreenCategory.trim().take(32),
        focusMinutes = focusMinutes.coerceIn(0L, 960L),
        spendingAmount = effectiveSpend,
        spendingNote = spendingNote.trim().take(160),
        expenses = cleanExpenses,
        visitedPlaces = visitedPlaces
            .filter { it.name.isNotBlank() }
            .take(60)
            .map {
                it.copy(
                    id = it.id.ifBlank { UUID.randomUUID().toString() }.take(64),
                    name = it.name.trim().take(80),
                    category = PlaceCategory.fromRaw(it.category).name,
                    areaLabel = it.areaLabel.trim().take(80),
                    arrivedTimeText = it.arrivedTimeText.trim().take(24),
                    durationMinutes = it.durationMinutes.coerceIn(0, 1440),
                    note = it.note.trim().take(120)
                )
            },
        completedHabitIds = completedHabitIds.filter { it.isNotBlank() }.distinct().take(50),
        takenMedicineIds = takenMedicineIds.filter { it.isNotBlank() }.distinct().take(50),
        goalProgress = cleanGoalProgress,
        loggedTimeText = loggedTimeText.trim().take(20),
        locationName = locationName.trim().take(80),
        weatherCondition = weatherCondition.trim().take(60),
        weatherCode = weatherCode.coerceIn(-1, 100),
        temperatureC = if (temperatureC.isNaN() || temperatureC.isInfinite()) DailyEntry.NO_TEMPERATURE else temperatureC.coerceIn(-999.0, 80.0),
        humidityPercent = humidityPercent.coerceIn(-1, 100),
        precipitationChancePercent = precipitationChancePercent.coerceIn(-1, 100),
        sunriseTime = sunriseTime.trim().take(20),
        sunsetTime = sunsetTime.trim().take(20),
        daylightMinutes = daylightMinutes.coerceIn(0, 1440),
        moonPhaseName = moonPhaseName.trim().take(40),
        moonIlluminationPercent = moonIlluminationPercent.coerceIn(-1, 100),
        promptQuestion = promptQuestion.trim().take(200),
        journalText = journalText.take(5000),
        gratitudeText = gratitudeText.take(500),
        highlightText = highlightText.take(300),
        diaryTitle = diaryTitle.trim().take(120),
        diaryText = diaryText.take(20_000),
        diaryBgColorHex = diaryBgColorHex.trim().take(12),
        diaryTextColorHex = diaryTextColorHex.trim().take(12),
        inkStrokesJson = inkStrokesJson.take(400_000),
        photoPath = photoPath.trim().take(200),
        photoCaption = photoCaption.trim().take(240),
        dailyTodos = dailyTodos
            .filter { it.title.isNotBlank() }
            .take(80)
            .map {
                it.copy(
                    id = it.id.ifBlank { UUID.randomUUID().toString() }.take(64),
                    title = it.title.trim().take(120),
                    timeLabel = it.timeLabel.trim().take(32),
                    sourceCalendarEventId = it.sourceCalendarEventId.trim().take(64)
                )
            },
        voiceMemos = voiceMemos
            .filter { it.filePath.isNotBlank() }
            .take(30)
            .map {
                it.copy(
                    id = it.id.ifBlank { UUID.randomUUID().toString() }.take(64),
                    filePath = it.filePath.trim().take(240),
                    durationSeconds = it.durationSeconds.coerceIn(0, 3600),
                    title = it.title.trim().take(80)
                )
            },
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

fun HabitEntity.toDomain(): HabitItem = HabitItem(
    id = id,
    name = name,
    category = category,
    cue = cue,
    active = active,
    sortOrder = sortOrder,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun HabitItem.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name.trim().take(60),
    category = category,
    cue = cue.trim().take(80),
    active = active,
    sortOrder = sortOrder.coerceIn(0L, 1000L),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun MedicineEntity.toDomain(): MedicineItem = MedicineItem(
    id = id,
    name = name,
    dosage = dosage,
    timeOfDay = timeOfDay,
    frequency = MedicineFrequency.fromRaw(frequency).name,
    intervalDays = intervalDays.coerceIn(1, 90),
    daysOfWeek = daysOfWeek.filter { it in 1..7 }.distinct().sorted(),
    dayOfMonth = dayOfMonth.coerceIn(1, 31),
    startDateKey = startDateKey,
    active = active,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun MedicineItem.toEntity(): MedicineEntity = MedicineEntity(
    id = id,
    name = name.trim().take(60),
    dosage = dosage.trim().take(60),
    timeOfDay = timeOfDay,
    frequency = MedicineFrequency.fromRaw(frequency).name,
    intervalDays = intervalDays.coerceIn(1, 90),
    daysOfWeek = daysOfWeek.filter { it in 1..7 }.distinct().sorted(),
    dayOfMonth = dayOfMonth.coerceIn(1, 31),
    startDateKey = startDateKey.trim().ifBlank { DateUtils.todayKey() },
    active = active,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GoalEntity.toDomain(): GoalItem = GoalItem(
    id = id,
    title = title,
    description = description,
    category = category,
    priority = priority,
    recurrence = recurrence,
    intervalDays = intervalDays,
    daysOfWeek = daysOfWeek,
    daysOfMonth = daysOfMonth,
    includeLastDayOfMonth = includeLastDayOfMonth,
    monthsOfYear = monthsOfYear,
    trackingType = trackingType,
    targetValue = targetValue,
    stepValue = stepValue,
    unit = unit,
    startDateKey = startDateKey,
    active = active,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun GoalItem.toEntity(): GoalEntity = GoalEntity(
    id = id.ifBlank { UUID.randomUUID().toString() }.take(64),
    title = title.trim().take(80),
    description = description.trim().take(160),
    category = GoalCategory.fromRaw(category).name,
    priority = GoalPriority.fromRaw(priority).name,
    recurrence = GoalRecurrence.fromRaw(recurrence).name,
    intervalDays = intervalDays.coerceIn(1, 365),
    daysOfWeek = daysOfWeek.filter { it in 1..7 }.distinct().sorted(),
    daysOfMonth = daysOfMonth.filter { it in 1..31 }.distinct().sorted(),
    includeLastDayOfMonth = includeLastDayOfMonth,
    monthsOfYear = monthsOfYear.filter { it in 1..12 }.distinct().sorted(),
    trackingType = GoalTrackingType.fromRaw(trackingType).name,
    targetValue = targetValue.coerceIn(1.0, 100_000.0),
    stepValue = stepValue.coerceIn(0.5, 10_000.0),
    unit = unit.trim().take(24),
    startDateKey = startDateKey.trim().ifBlank { DateUtils.todayKey() },
    active = active,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun LifeListItemEntity.toDomain(): LifeListItem = LifeListItem(
    id = id,
    category = LifeListCategory.fromRaw(category).name,
    title = title,
    subtitle = subtitle,
    status = LifeListStatus.fromRaw(status).name,
    progressPercent = progressPercent.coerceIn(0, 100),
    rating = rating.coerceIn(0, 5),
    note = note,
    targetDateKey = targetDateKey,
    completedDateKey = completedDateKey,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun LifeListItem.toEntity(): LifeListItemEntity = LifeListItemEntity(
    id = id.ifBlank { UUID.randomUUID().toString() }.take(64),
    category = LifeListCategory.fromRaw(category).name,
    title = title.trim().take(120),
    subtitle = subtitle.trim().take(120),
    status = LifeListStatus.fromRaw(status).name,
    progressPercent = progressPercent.coerceIn(0, 100),
    rating = rating.coerceIn(0, 5),
    note = note.trim().take(400),
    targetDateKey = targetDateKey.trim().take(20),
    completedDateKey = completedDateKey.trim().take(20),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun CelebrationEntity.toDomain(): CelebrationMilestone = CelebrationMilestone(
    id = id,
    title = title,
    type = CelebrationType.fromRaw(type).name,
    dateKey = dateKey,
    repeatsYearly = repeatsYearly,
    isAchieved = isAchieved,
    note = note,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun CelebrationMilestone.toEntity(): CelebrationEntity = CelebrationEntity(
    id = id.ifBlank { UUID.randomUUID().toString() }.take(64),
    title = title.trim().take(120),
    type = CelebrationType.fromRaw(type).name,
    dateKey = dateKey.trim().ifBlank { DateUtils.todayKey() }.take(20),
    repeatsYearly = repeatsYearly,
    isAchieved = isAchieved,
    note = note.trim().take(400),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun FinanceAccountEntity.toDomain(): FinanceAccount = FinanceAccount(
    id = id,
    name = name,
    institution = institution,
    type = FinanceAccountType.fromRaw(type).name,
    balance = balance,
    creditLimit = creditLimit,
    lastFourDigits = lastFourDigits,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun FinanceAccount.toEntity(): FinanceAccountEntity = FinanceAccountEntity(
    id = id.ifBlank { UUID.randomUUID().toString() }.take(64),
    name = name.trim().take(60),
    institution = institution.trim().take(60),
    type = FinanceAccountType.fromRaw(type).name,
    balance = if (balance.isNaN() || balance.isInfinite()) 0.0 else balance.coerceIn(-100_000_000.0, 100_000_000.0),
    creditLimit = if (creditLimit.isNaN() || creditLimit.isInfinite()) 0.0 else creditLimit.coerceIn(0.0, 100_000_000.0),
    lastFourDigits = lastFourDigits.filter { it.isDigit() }.take(4),
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
