package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.data.DailyEntry
import com.example.data.MedicineFrequency
import com.example.data.PeriodFlow
import com.example.data.UserGender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

interface DayleafDao {
    fun observeProfile(): Flow<UserProfileEntity?>
    suspend fun getProfileOnce(): UserProfileEntity?
    suspend fun upsertProfile(profile: UserProfileEntity)

    fun observeEntries(): Flow<List<DailyEntryEntity>>
    suspend fun getAllEntriesOnce(): List<DailyEntryEntity>
    suspend fun getEntryByDateKeyOnce(dateKey: String): DailyEntryEntity?
    suspend fun upsertEntry(entry: DailyEntryEntity)
    suspend fun upsertEntries(entries: List<DailyEntryEntity>)
    suspend fun deleteEntryByDateKey(dateKey: String)
    suspend fun clearAllEntries()

    fun observeHabits(): Flow<List<HabitEntity>>
    suspend fun getAllHabitsOnce(): List<HabitEntity>
    suspend fun upsertHabit(habit: HabitEntity)
    suspend fun upsertHabits(habits: List<HabitEntity>)
    suspend fun deleteHabitById(habitId: String)
    suspend fun clearAllHabits()

    fun observeMedicines(): Flow<List<MedicineEntity>>
    suspend fun getAllMedicinesOnce(): List<MedicineEntity>
    suspend fun upsertMedicine(medicine: MedicineEntity)
    suspend fun upsertMedicines(medicines: List<MedicineEntity>)
    suspend fun deleteMedicineById(medicineId: String)
    suspend fun clearAllMedicines()

    fun observeGoals(): Flow<List<GoalEntity>>
    suspend fun getAllGoalsOnce(): List<GoalEntity>
    suspend fun upsertGoal(goal: GoalEntity)
    suspend fun upsertGoals(goals: List<GoalEntity>)
    suspend fun deleteGoalById(goalId: String)
    suspend fun clearAllGoals()

    fun observeLifeListItems(): Flow<List<LifeListItemEntity>>
    suspend fun getAllLifeListItemsOnce(): List<LifeListItemEntity>
    suspend fun upsertLifeListItem(item: LifeListItemEntity)
    suspend fun deleteLifeListItemById(itemId: String)

    fun observeCelebrations(): Flow<List<CelebrationEntity>>
    suspend fun getAllCelebrationsOnce(): List<CelebrationEntity>
    suspend fun upsertCelebration(milestone: CelebrationEntity)
    suspend fun deleteCelebrationById(milestoneId: String)

    fun observeFinanceAccounts(): Flow<List<FinanceAccountEntity>>
    suspend fun getAllFinanceAccountsOnce(): List<FinanceAccountEntity>
    suspend fun upsertFinanceAccount(account: FinanceAccountEntity)
    suspend fun deleteFinanceAccountById(accountId: String)

    fun observeLifeModuleJson(moduleKey: String): Flow<String?>
    suspend fun getLifeModuleJsonOnce(moduleKey: String): String?
    suspend fun upsertLifeModuleJson(moduleKey: String, payloadJson: String)

    suspend fun replaceAllData(
        profile: UserProfileEntity,
        entries: List<DailyEntryEntity>,
        habits: List<HabitEntity>,
        medicines: List<MedicineEntity>,
        goals: List<GoalEntity>,
        lifeListItems: List<LifeListItemEntity> = emptyList(),
        celebrations: List<CelebrationEntity> = emptyList(),
        financeAccounts: List<FinanceAccountEntity> = emptyList(),
        lifeExtensionsJson: String? = null
    )
}

/**
 * Pure Android SQLiteOpenHelper database implementation (zero KSP / zero annotation processors).
 * Keeps full schema compatibility with dayleaf.db v1..v5.
 */
class DayleafDatabase private constructor(context: Context) {

    private val helper = DayleafSqliteOpenHelper(context.applicationContext)
    private val daoImpl = SqliteDayleafDao(helper)

    fun dayleafDao(): DayleafDao = daoImpl

    companion object {
        private const val DB_NAME = "dayleaf.db"
        private const val DB_VERSION = 13

        @Volatile
        private var instance: DayleafDatabase? = null

        fun getInstance(context: Context): DayleafDatabase {
            return instance ?: synchronized(this) {
                instance ?: DayleafDatabase(context.applicationContext).also { instance = it }
            }
        }
    }

    private class DayleafSqliteOpenHelper(context: Context) :
        SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS user_profile (
                    id TEXT NOT NULL PRIMARY KEY,
                    displayName TEXT NOT NULL,
                    gender TEXT NOT NULL DEFAULT 'UNSPECIFIED',
                    sleepGoalHours REAL NOT NULL,
                    stepsGoal INTEGER NOT NULL,
                    readingGoalMinutes INTEGER NOT NULL,
                    screenTimeLimitMinutes INTEGER NOT NULL,
                    waterGoalGlasses INTEGER NOT NULL,
                    monthlySpendingBudget REAL NOT NULL,
                    currencySymbol TEXT NOT NULL,
                    averageCycleLengthDays INTEGER NOT NULL DEFAULT 28,
                    averagePeriodLengthDays INTEGER NOT NULL DEFAULT 5,
                    trackCycleEnabled INTEGER NOT NULL DEFAULT 0,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS daily_entries (
                    dateKey TEXT NOT NULL PRIMARY KEY,
                    moodScore INTEGER NOT NULL,
                    moodEmoji TEXT NOT NULL DEFAULT '',
                    moodLabel TEXT NOT NULL DEFAULT '',
                    energyScore INTEGER NOT NULL,
                    calmScore INTEGER NOT NULL,
                    moodTags TEXT NOT NULL,
                    sleepHours REAL NOT NULL,
                    sleepQuality INTEGER NOT NULL,
                    exerciseMinutes INTEGER NOT NULL,
                    exerciseType TEXT NOT NULL,
                    stepsCount INTEGER NOT NULL,
                    restingHeartRate INTEGER NOT NULL DEFAULT 0,
                    periodFlow TEXT NOT NULL DEFAULT 'NONE',
                    cycleDay INTEGER NOT NULL DEFAULT 0,
                    cyclePhase TEXT NOT NULL DEFAULT '',
                    cycleSymptoms TEXT NOT NULL DEFAULT '[]',
                    healthSyncSources TEXT NOT NULL DEFAULT '[]',
                    waterGlasses INTEGER NOT NULL,
                    readingMinutes INTEGER NOT NULL,
                    bookTitle TEXT NOT NULL,
                    screenTimeMinutes INTEGER NOT NULL,
                    computerScreenTimeMinutes INTEGER NOT NULL DEFAULT 0,
                    computerScreenCategory TEXT NOT NULL DEFAULT '',
                    focusMinutes INTEGER NOT NULL,
                    spendingAmount REAL NOT NULL,
                    spendingNote TEXT NOT NULL,
                    expenses TEXT NOT NULL,
                    visitedPlaces TEXT NOT NULL DEFAULT '[]',
                    completedHabitIds TEXT NOT NULL,
                    takenMedicineIds TEXT NOT NULL,
                    goalProgress TEXT NOT NULL DEFAULT '{}',
                    loggedTimeText TEXT NOT NULL DEFAULT '',
                    locationName TEXT NOT NULL DEFAULT '',
                    weatherCondition TEXT NOT NULL DEFAULT '',
                    weatherCode INTEGER NOT NULL DEFAULT -1,
                    temperatureC REAL NOT NULL DEFAULT -999.0,
                    humidityPercent INTEGER NOT NULL DEFAULT -1,
                    precipitationChancePercent INTEGER NOT NULL DEFAULT -1,
                    sunriseTime TEXT NOT NULL DEFAULT '',
                    sunsetTime TEXT NOT NULL DEFAULT '',
                    daylightMinutes INTEGER NOT NULL DEFAULT 0,
                    moonPhaseName TEXT NOT NULL DEFAULT '',
                    moonIlluminationPercent INTEGER NOT NULL DEFAULT -1,
                    promptQuestion TEXT NOT NULL,
                    journalText TEXT NOT NULL,
                    gratitudeText TEXT NOT NULL,
                    highlightText TEXT NOT NULL,
                    diaryTitle TEXT NOT NULL DEFAULT '',
                    diaryText TEXT NOT NULL DEFAULT '',
                    diaryBgColorHex TEXT NOT NULL DEFAULT '',
                    diaryTextColorHex TEXT NOT NULL DEFAULT '',
                    inkStrokesJson TEXT NOT NULL DEFAULT '',
                    photoPath TEXT NOT NULL DEFAULT '',
                    photoCaption TEXT NOT NULL DEFAULT '',
                    dailyTodos TEXT NOT NULL DEFAULT '[]',
                    voiceMemos TEXT NOT NULL DEFAULT '[]',
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS habits (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    category TEXT NOT NULL,
                    cue TEXT NOT NULL,
                    active INTEGER NOT NULL,
                    sortOrder INTEGER NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS medicines (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    dosage TEXT NOT NULL,
                    timeOfDay TEXT NOT NULL,
                    frequency TEXT NOT NULL DEFAULT 'DAILY',
                    intervalDays INTEGER NOT NULL DEFAULT 2,
                    daysOfWeek TEXT NOT NULL DEFAULT '[]',
                    dayOfMonth INTEGER NOT NULL DEFAULT 1,
                    startDateKey TEXT NOT NULL DEFAULT '',
                    active INTEGER NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS goals (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    category TEXT NOT NULL,
                    priority TEXT NOT NULL,
                    recurrence TEXT NOT NULL,
                    intervalDays INTEGER NOT NULL,
                    daysOfWeek TEXT NOT NULL,
                    daysOfMonth TEXT NOT NULL,
                    includeLastDayOfMonth INTEGER NOT NULL,
                    monthsOfYear TEXT NOT NULL,
                    trackingType TEXT NOT NULL,
                    targetValue REAL NOT NULL,
                    stepValue REAL NOT NULL,
                    unit TEXT NOT NULL,
                    startDateKey TEXT NOT NULL,
                    active INTEGER NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS life_list_items (
                    id TEXT NOT NULL PRIMARY KEY,
                    category TEXT NOT NULL,
                    title TEXT NOT NULL,
                    subtitle TEXT NOT NULL DEFAULT '',
                    status TEXT NOT NULL DEFAULT 'WISHLIST',
                    progressPercent INTEGER NOT NULL DEFAULT 0,
                    rating INTEGER NOT NULL DEFAULT 0,
                    note TEXT NOT NULL DEFAULT '',
                    targetDateKey TEXT NOT NULL DEFAULT '',
                    completedDateKey TEXT NOT NULL DEFAULT '',
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS celebrations (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    type TEXT NOT NULL,
                    dateKey TEXT NOT NULL,
                    repeatsYearly INTEGER NOT NULL DEFAULT 0,
                    isAchieved INTEGER NOT NULL DEFAULT 0,
                    note TEXT NOT NULL DEFAULT '',
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS finance_accounts (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    institution TEXT NOT NULL DEFAULT '',
                    type TEXT NOT NULL DEFAULT 'BANK',
                    balance REAL NOT NULL DEFAULT 0.0,
                    creditLimit REAL NOT NULL DEFAULT 0.0,
                    lastFourDigits TEXT NOT NULL DEFAULT '',
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS life_modules (
                    moduleKey TEXT NOT NULL PRIMARY KEY,
                    payloadJson TEXT NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) {
                migrate1To2(db)
            }
            if (oldVersion < 3) {
                migrate2To3(db)
            }
            if (oldVersion < 4) {
                migrate3To4(db)
            }
            if (oldVersion < 5) {
                migrate4To5(db)
            }
            if (oldVersion < 6) {
                migrate5To6(db)
            }
            if (oldVersion < 7) {
                migrate6To7(db)
            }
            if (oldVersion < 8) {
                migrate7To8(db)
            }
            if (oldVersion < 9) {
                migrate8To9(db)
            }
            if (oldVersion < 10) {
                migrate9To10(db)
            }
            if (oldVersion < 11) {
                migrate10To11(db)
            }
            if (oldVersion < 12) {
                migrate11To12(db)
            }
            if (oldVersion < 13) {
                migrate12To13(db)
            }
        }

        /**
         * Non-destructive downgrade handler: never drops user tables or erases data.
         * Ensures expected tables exist while preserving all rows safely.
         */
        override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            android.util.Log.w("DayleafDB", "Preserving existing data during DB downgrade ($oldVersion -> $newVersion)")
            onCreate(db)
        }

        private fun migrate1To2(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS user_profile_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    displayName TEXT NOT NULL,
                    sleepGoalHours REAL NOT NULL,
                    stepsGoal INTEGER NOT NULL,
                    readingGoalMinutes INTEGER NOT NULL,
                    screenTimeLimitMinutes INTEGER NOT NULL,
                    waterGoalGlasses INTEGER NOT NULL,
                    monthlySpendingBudget REAL NOT NULL,
                    currencySymbol TEXT NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO user_profile_new (
                    id, displayName, sleepGoalHours, stepsGoal, readingGoalMinutes,
                    screenTimeLimitMinutes, waterGoalGlasses, monthlySpendingBudget,
                    currencySymbol, createdAtMillis, updatedAtMillis
                )
                SELECT
                    id, displayName, sleepGoalHours, stepsGoal, readingGoalMinutes,
                    screenTimeLimitMinutes, waterGoalGlasses,
                    CASE WHEN monthlySavingsGoal > 0 AND monthlySavingsGoal != 500.0 THEN monthlySavingsGoal ELSE 15000.0 END,
                    CASE WHEN currencySymbol = '$' OR currencySymbol = '' THEN '₹' ELSE currencySymbol END,
                    createdAtMillis, updatedAtMillis
                FROM user_profile
                """.trimIndent()
            )
            db.execSQL("DROP TABLE user_profile")
            db.execSQL("ALTER TABLE user_profile_new RENAME TO user_profile")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS daily_entries_new (
                    dateKey TEXT NOT NULL PRIMARY KEY,
                    moodScore INTEGER NOT NULL,
                    energyScore INTEGER NOT NULL,
                    calmScore INTEGER NOT NULL,
                    moodTags TEXT NOT NULL,
                    sleepHours REAL NOT NULL,
                    sleepQuality INTEGER NOT NULL,
                    exerciseMinutes INTEGER NOT NULL,
                    exerciseType TEXT NOT NULL,
                    stepsCount INTEGER NOT NULL,
                    waterGlasses INTEGER NOT NULL,
                    readingMinutes INTEGER NOT NULL,
                    bookTitle TEXT NOT NULL,
                    screenTimeMinutes INTEGER NOT NULL,
                    focusMinutes INTEGER NOT NULL,
                    spendingAmount REAL NOT NULL,
                    spendingNote TEXT NOT NULL,
                    expenses TEXT NOT NULL,
                    completedHabitIds TEXT NOT NULL,
                    takenMedicineIds TEXT NOT NULL,
                    promptQuestion TEXT NOT NULL,
                    journalText TEXT NOT NULL,
                    gratitudeText TEXT NOT NULL,
                    highlightText TEXT NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO daily_entries_new (
                    dateKey, moodScore, energyScore, calmScore, moodTags,
                    sleepHours, sleepQuality, exerciseMinutes, exerciseType,
                    stepsCount, waterGlasses, readingMinutes, bookTitle,
                    screenTimeMinutes, focusMinutes, spendingAmount, spendingNote,
                    expenses, completedHabitIds, takenMedicineIds,
                    promptQuestion, journalText, gratitudeText, highlightText,
                    createdAtMillis, updatedAtMillis
                )
                SELECT
                    dateKey, moodScore, energyScore, calmScore, moodTags,
                    sleepHours, sleepQuality, exerciseMinutes, exerciseType,
                    stepsCount, waterGlasses, readingMinutes, bookTitle,
                    screenTimeMinutes, focusMinutes, 0.0, '',
                    '[]', completedHabitIds, takenMedicineIds,
                    promptQuestion, journalText, gratitudeText, highlightText,
                    createdAtMillis, updatedAtMillis
                FROM daily_entries
                """.trimIndent()
            )
            db.execSQL("DROP TABLE daily_entries")
            db.execSQL("ALTER TABLE daily_entries_new RENAME TO daily_entries")
        }

        private fun migrate2To3(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "goalProgress", "TEXT NOT NULL DEFAULT '{}'")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS goals (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    category TEXT NOT NULL,
                    priority TEXT NOT NULL,
                    recurrence TEXT NOT NULL,
                    intervalDays INTEGER NOT NULL,
                    daysOfWeek TEXT NOT NULL,
                    daysOfMonth TEXT NOT NULL,
                    includeLastDayOfMonth INTEGER NOT NULL,
                    monthsOfYear TEXT NOT NULL,
                    trackingType TEXT NOT NULL,
                    targetValue REAL NOT NULL,
                    stepValue REAL NOT NULL,
                    unit TEXT NOT NULL,
                    startDateKey TEXT NOT NULL,
                    active INTEGER NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        private fun migrate3To4(db: SQLiteDatabase) {
            safeAddColumn(db, "user_profile", "averageCycleLengthDays", "INTEGER NOT NULL DEFAULT 28")
            safeAddColumn(db, "user_profile", "trackCycleEnabled", "INTEGER NOT NULL DEFAULT 1")

            safeAddColumn(db, "daily_entries", "restingHeartRate", "INTEGER NOT NULL DEFAULT 0")
            safeAddColumn(db, "daily_entries", "periodFlow", "TEXT NOT NULL DEFAULT 'NONE'")
            safeAddColumn(db, "daily_entries", "cycleDay", "INTEGER NOT NULL DEFAULT 0")
            safeAddColumn(db, "daily_entries", "cyclePhase", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "cycleSymptoms", "TEXT NOT NULL DEFAULT '[]'")
            safeAddColumn(db, "daily_entries", "healthSyncSources", "TEXT NOT NULL DEFAULT '[]'")

            safeAddColumn(db, "daily_entries", "loggedTimeText", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "locationName", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "weatherCondition", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "weatherCode", "INTEGER NOT NULL DEFAULT -1")
            safeAddColumn(db, "daily_entries", "temperatureC", "REAL NOT NULL DEFAULT -999.0")
            safeAddColumn(db, "daily_entries", "humidityPercent", "INTEGER NOT NULL DEFAULT -1")
            safeAddColumn(db, "daily_entries", "sunriseTime", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "sunsetTime", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "daylightMinutes", "INTEGER NOT NULL DEFAULT 0")
            safeAddColumn(db, "daily_entries", "moonPhaseName", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "moonIlluminationPercent", "INTEGER NOT NULL DEFAULT -1")
        }

        private fun migrate4To5(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "diaryTitle", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "diaryText", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "inkStrokesJson", "TEXT NOT NULL DEFAULT ''")
        }

        private fun migrate5To6(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "precipitationChancePercent", "INTEGER NOT NULL DEFAULT -1")
            safeAddColumn(db, "medicines", "frequency", "TEXT NOT NULL DEFAULT 'DAILY'")
            safeAddColumn(db, "medicines", "intervalDays", "INTEGER NOT NULL DEFAULT 2")
            safeAddColumn(db, "medicines", "daysOfWeek", "TEXT NOT NULL DEFAULT '[]'")
            safeAddColumn(db, "medicines", "dayOfMonth", "INTEGER NOT NULL DEFAULT 1")
            safeAddColumn(db, "medicines", "startDateKey", "TEXT NOT NULL DEFAULT ''")
        }

        private fun migrate6To7(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "photoPath", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "photoCaption", "TEXT NOT NULL DEFAULT ''")
        }

        private fun migrate7To8(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "dailyTodos", "TEXT NOT NULL DEFAULT '[]'")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS life_list_items (
                    id TEXT NOT NULL PRIMARY KEY,
                    category TEXT NOT NULL,
                    title TEXT NOT NULL,
                    subtitle TEXT NOT NULL DEFAULT '',
                    status TEXT NOT NULL DEFAULT 'WISHLIST',
                    progressPercent INTEGER NOT NULL DEFAULT 0,
                    rating INTEGER NOT NULL DEFAULT 0,
                    note TEXT NOT NULL DEFAULT '',
                    targetDateKey TEXT NOT NULL DEFAULT '',
                    completedDateKey TEXT NOT NULL DEFAULT '',
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS celebrations (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    type TEXT NOT NULL,
                    dateKey TEXT NOT NULL,
                    repeatsYearly INTEGER NOT NULL DEFAULT 0,
                    isAchieved INTEGER NOT NULL DEFAULT 0,
                    note TEXT NOT NULL DEFAULT '',
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        private fun migrate8To9(db: SQLiteDatabase) {
            safeAddColumn(db, "user_profile", "gender", "TEXT NOT NULL DEFAULT 'UNSPECIFIED'")
            safeAddColumn(db, "user_profile", "averagePeriodLengthDays", "INTEGER NOT NULL DEFAULT 5")
        }

        private fun migrate9To10(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "voiceMemos", "TEXT NOT NULL DEFAULT '[]'")
        }

        private fun migrate10To11(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "moodEmoji", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "moodLabel", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "diaryBgColorHex", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "diaryTextColorHex", "TEXT NOT NULL DEFAULT ''")
        }

        private fun migrate11To12(db: SQLiteDatabase) {
            safeAddColumn(db, "daily_entries", "computerScreenTimeMinutes", "INTEGER NOT NULL DEFAULT 0")
            safeAddColumn(db, "daily_entries", "computerScreenCategory", "TEXT NOT NULL DEFAULT ''")
            safeAddColumn(db, "daily_entries", "visitedPlaces", "TEXT NOT NULL DEFAULT '[]'")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS finance_accounts (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    institution TEXT NOT NULL DEFAULT '',
                    type TEXT NOT NULL DEFAULT 'BANK',
                    balance REAL NOT NULL DEFAULT 0.0,
                    creditLimit REAL NOT NULL DEFAULT 0.0,
                    lastFourDigits TEXT NOT NULL DEFAULT '',
                    createdAtMillis INTEGER NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        private fun migrate12To13(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS life_modules (
                    moduleKey TEXT NOT NULL PRIMARY KEY,
                    payloadJson TEXT NOT NULL,
                    updatedAtMillis INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        private fun safeAddColumn(db: SQLiteDatabase, table: String, column: String, spec: String) {
            var exists = false
            db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIdx >= 0 && c.getString(nameIdx) == column) {
                        exists = true
                        break
                    }
                }
            }
            if (!exists) {
                db.execSQL("ALTER TABLE $table ADD COLUMN $column $spec")
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private class SqliteDayleafDao(private val helper: DayleafSqliteOpenHelper) : DayleafDao {
        private val converters = DayleafTypeConverters()

        private val profileChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val entriesChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val habitsChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val medicinesChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val goalsChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val lifeListChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val lifeModulesChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val celebrationsChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        private val financeAccountsChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        // --- Profile ---

        override fun observeProfile(): Flow<UserProfileEntity?> =
            profileChanges
                .onStart { emit(Unit) }
                .mapLatest { readProfileSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getProfileOnce(): UserProfileEntity? = withContext(Dispatchers.IO) {
            readProfileSync()
        }

        override suspend fun upsertProfile(profile: UserProfileEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "user_profile",
                null,
                profileToValues(profile),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            profileChanges.tryEmit(Unit)
            Unit
        }

        private fun readProfileSync(): UserProfileEntity? {
            helper.readableDatabase.rawQuery(
                "SELECT * FROM user_profile WHERE id = ? LIMIT 1",
                arrayOf("local_profile")
            ).use { cursor ->
                if (!cursor.moveToFirst()) return null
                return cursorToProfile(cursor)
            }
        }

        // --- Daily Entries ---

        override fun observeEntries(): Flow<List<DailyEntryEntity>> =
            entriesChanges
                .onStart { emit(Unit) }
                .mapLatest { readAllEntriesSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getAllEntriesOnce(): List<DailyEntryEntity> = withContext(Dispatchers.IO) {
            readAllEntriesSync()
        }

        override suspend fun getEntryByDateKeyOnce(dateKey: String): DailyEntryEntity? = withContext(Dispatchers.IO) {
            helper.readableDatabase.rawQuery(
                "SELECT * FROM daily_entries WHERE dateKey = ? LIMIT 1",
                arrayOf(dateKey)
            ).use { cursor ->
                if (!cursor.moveToFirst()) null else cursorToEntry(cursor)
            }
        }

        override suspend fun upsertEntry(entry: DailyEntryEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "daily_entries",
                null,
                entryToValues(entry),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            entriesChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun upsertEntries(entries: List<DailyEntryEntity>) = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                entries.forEach { entry ->
                    db.insertWithOnConflict(
                        "daily_entries",
                        null,
                        entryToValues(entry),
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            entriesChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun deleteEntryByDateKey(dateKey: String) = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("daily_entries", "dateKey = ?", arrayOf(dateKey))
            entriesChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun clearAllEntries() = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("daily_entries", null, null)
            entriesChanges.tryEmit(Unit)
            Unit
        }

        private fun readAllEntriesSync(): List<DailyEntryEntity> {
            val list = mutableListOf<DailyEntryEntity>()
            helper.readableDatabase.rawQuery(
                "SELECT * FROM daily_entries ORDER BY dateKey DESC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursorToEntry(cursor))
                }
            }
            return list
        }

        // --- Habits ---

        override fun observeHabits(): Flow<List<HabitEntity>> =
            habitsChanges
                .onStart { emit(Unit) }
                .mapLatest { readAllHabitsSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getAllHabitsOnce(): List<HabitEntity> = withContext(Dispatchers.IO) {
            readAllHabitsSync()
        }

        override suspend fun upsertHabit(habit: HabitEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "habits",
                null,
                habitToValues(habit),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            habitsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun upsertHabits(habits: List<HabitEntity>) = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                habits.forEach { habit ->
                    db.insertWithOnConflict("habits", null, habitToValues(habit), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            habitsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun deleteHabitById(habitId: String) = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("habits", "id = ?", arrayOf(habitId))
            habitsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun clearAllHabits() = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("habits", null, null)
            habitsChanges.tryEmit(Unit)
            Unit
        }

        private fun readAllHabitsSync(): List<HabitEntity> {
            val list = mutableListOf<HabitEntity>()
            helper.readableDatabase.rawQuery(
                "SELECT * FROM habits ORDER BY sortOrder ASC, createdAtMillis ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursorToHabit(cursor))
                }
            }
            return list
        }

        // --- Medicines ---

        override fun observeMedicines(): Flow<List<MedicineEntity>> =
            medicinesChanges
                .onStart { emit(Unit) }
                .mapLatest { readAllMedicinesSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getAllMedicinesOnce(): List<MedicineEntity> = withContext(Dispatchers.IO) {
            readAllMedicinesSync()
        }

        override suspend fun upsertMedicine(medicine: MedicineEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "medicines",
                null,
                medicineToValues(medicine),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            medicinesChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun upsertMedicines(medicines: List<MedicineEntity>) = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                medicines.forEach { med ->
                    db.insertWithOnConflict("medicines", null, medicineToValues(med), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            medicinesChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun deleteMedicineById(medicineId: String) = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("medicines", "id = ?", arrayOf(medicineId))
            medicinesChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun clearAllMedicines() = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("medicines", null, null)
            medicinesChanges.tryEmit(Unit)
            Unit
        }

        private fun readAllMedicinesSync(): List<MedicineEntity> {
            val list = mutableListOf<MedicineEntity>()
            helper.readableDatabase.rawQuery(
                "SELECT * FROM medicines ORDER BY createdAtMillis ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursorToMedicine(cursor))
                }
            }
            return list
        }

        // --- Goals ---

        override fun observeGoals(): Flow<List<GoalEntity>> =
            goalsChanges
                .onStart { emit(Unit) }
                .mapLatest { readAllGoalsSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getAllGoalsOnce(): List<GoalEntity> = withContext(Dispatchers.IO) {
            readAllGoalsSync()
        }

        override suspend fun upsertGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "goals",
                null,
                goalToValues(goal),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            goalsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun upsertGoals(goals: List<GoalEntity>) = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                goals.forEach { goal ->
                    db.insertWithOnConflict("goals", null, goalToValues(goal), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            goalsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun deleteGoalById(goalId: String) = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("goals", "id = ?", arrayOf(goalId))
            goalsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun clearAllGoals() = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("goals", null, null)
            goalsChanges.tryEmit(Unit)
            Unit
        }

        private fun readAllGoalsSync(): List<GoalEntity> {
            val list = mutableListOf<GoalEntity>()
            helper.readableDatabase.rawQuery(
                "SELECT * FROM goals ORDER BY createdAtMillis ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursorToGoal(cursor))
                }
            }
            return list
        }

        // --- Life List Items ---

        override fun observeLifeListItems(): Flow<List<LifeListItemEntity>> =
            lifeListChanges
                .onStart { emit(Unit) }
                .mapLatest { readAllLifeListItemsSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getAllLifeListItemsOnce(): List<LifeListItemEntity> = withContext(Dispatchers.IO) {
            readAllLifeListItemsSync()
        }

        override suspend fun upsertLifeListItem(item: LifeListItemEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "life_list_items",
                null,
                lifeListItemToValues(item),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            lifeListChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun deleteLifeListItemById(itemId: String) = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("life_list_items", "id = ?", arrayOf(itemId))
            lifeListChanges.tryEmit(Unit)
            Unit
        }

        private fun readAllLifeListItemsSync(): List<LifeListItemEntity> {
            val list = mutableListOf<LifeListItemEntity>()
            helper.readableDatabase.rawQuery(
                "SELECT * FROM life_list_items ORDER BY updatedAtMillis DESC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursorToLifeListItem(cursor))
                }
            }
            return list
        }

        // --- Celebrations ---

        override fun observeCelebrations(): Flow<List<CelebrationEntity>> =
            celebrationsChanges
                .onStart { emit(Unit) }
                .mapLatest { readAllCelebrationsSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getAllCelebrationsOnce(): List<CelebrationEntity> = withContext(Dispatchers.IO) {
            readAllCelebrationsSync()
        }

        override suspend fun upsertCelebration(milestone: CelebrationEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "celebrations",
                null,
                celebrationToValues(milestone),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            celebrationsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun deleteCelebrationById(milestoneId: String) = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("celebrations", "id = ?", arrayOf(milestoneId))
            celebrationsChanges.tryEmit(Unit)
            Unit
        }

        private fun readAllCelebrationsSync(): List<CelebrationEntity> {
            val list = mutableListOf<CelebrationEntity>()
            helper.readableDatabase.rawQuery(
                "SELECT * FROM celebrations ORDER BY dateKey ASC, createdAtMillis ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursorToCelebration(cursor))
                }
            }
            return list
        }

        // --- Finance Accounts ---

        override fun observeFinanceAccounts(): Flow<List<FinanceAccountEntity>> =
            financeAccountsChanges
                .onStart { emit(Unit) }
                .mapLatest { readAllFinanceAccountsSync() }
                .flowOn(Dispatchers.IO)

        override suspend fun getAllFinanceAccountsOnce(): List<FinanceAccountEntity> = withContext(Dispatchers.IO) {
            readAllFinanceAccountsSync()
        }

        override suspend fun upsertFinanceAccount(account: FinanceAccountEntity) = withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "finance_accounts",
                null,
                financeAccountToValues(account),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            financeAccountsChanges.tryEmit(Unit)
            Unit
        }

        override suspend fun deleteFinanceAccountById(accountId: String) = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("finance_accounts", "id = ?", arrayOf(accountId))
            financeAccountsChanges.tryEmit(Unit)
            Unit
        }

        private fun readAllFinanceAccountsSync(): List<FinanceAccountEntity> {
            val list = mutableListOf<FinanceAccountEntity>()
            helper.readableDatabase.rawQuery(
                "SELECT * FROM finance_accounts ORDER BY updatedAtMillis DESC, createdAtMillis ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursorToFinanceAccount(cursor))
                }
            }
            return list
        }

        // --- Life Modules (Time Capsules, People, Trips, Focus, Renewals) ---

        override fun observeLifeModuleJson(moduleKey: String): Flow<String?> =
            lifeModulesChanges
                .onStart { emit(Unit) }
                .mapLatest { readLifeModuleJsonSync(moduleKey) }
                .flowOn(Dispatchers.IO)

        override suspend fun getLifeModuleJsonOnce(moduleKey: String): String? = withContext(Dispatchers.IO) {
            readLifeModuleJsonSync(moduleKey)
        }

        override suspend fun upsertLifeModuleJson(moduleKey: String, payloadJson: String) = withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put("moduleKey", moduleKey)
                put("payloadJson", payloadJson)
                put("updatedAtMillis", System.currentTimeMillis())
            }
            helper.writableDatabase.insertWithOnConflict(
                "life_modules",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
            lifeModulesChanges.tryEmit(Unit)
            Unit
        }

        private fun readLifeModuleJsonSync(moduleKey: String): String? {
            helper.readableDatabase.rawQuery(
                "SELECT payloadJson FROM life_modules WHERE moduleKey = ? LIMIT 1",
                arrayOf(moduleKey)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    return cursor.str("payloadJson")
                }
            }
            return null
        }

        // --- Atomic Replace All ---

        override suspend fun replaceAllData(
            profile: UserProfileEntity,
            entries: List<DailyEntryEntity>,
            habits: List<HabitEntity>,
            medicines: List<MedicineEntity>,
            goals: List<GoalEntity>,
            lifeListItems: List<LifeListItemEntity>,
            celebrations: List<CelebrationEntity>,
            financeAccounts: List<FinanceAccountEntity>,
            lifeExtensionsJson: String?
        ) = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                db.insertWithOnConflict("user_profile", null, profileToValues(profile), SQLiteDatabase.CONFLICT_REPLACE)
                db.delete("daily_entries", null, null)
                entries.forEach {
                    db.insertWithOnConflict("daily_entries", null, entryToValues(it), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.delete("habits", null, null)
                habits.forEach {
                    db.insertWithOnConflict("habits", null, habitToValues(it), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.delete("medicines", null, null)
                medicines.forEach {
                    db.insertWithOnConflict("medicines", null, medicineToValues(it), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.delete("goals", null, null)
                goals.forEach {
                    db.insertWithOnConflict("goals", null, goalToValues(it), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.delete("life_list_items", null, null)
                lifeListItems.forEach {
                    db.insertWithOnConflict("life_list_items", null, lifeListItemToValues(it), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.delete("celebrations", null, null)
                celebrations.forEach {
                    db.insertWithOnConflict("celebrations", null, celebrationToValues(it), SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.delete("finance_accounts", null, null)
                financeAccounts.forEach {
                    db.insertWithOnConflict("finance_accounts", null, financeAccountToValues(it), SQLiteDatabase.CONFLICT_REPLACE)
                }
                if (lifeExtensionsJson != null) {
                    val values = ContentValues().apply {
                        put("moduleKey", com.example.data.LifeExtensionsBundle.MODULE_KEY)
                        put("payloadJson", lifeExtensionsJson)
                        put("updatedAtMillis", System.currentTimeMillis())
                    }
                    db.insertWithOnConflict("life_modules", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            profileChanges.tryEmit(Unit)
            entriesChanges.tryEmit(Unit)
            habitsChanges.tryEmit(Unit)
            medicinesChanges.tryEmit(Unit)
            goalsChanges.tryEmit(Unit)
            lifeListChanges.tryEmit(Unit)
            celebrationsChanges.tryEmit(Unit)
            financeAccountsChanges.tryEmit(Unit)
            lifeModulesChanges.tryEmit(Unit)
            Unit
        }

        // --- ContentValues & Cursor Mappers ---

        private fun profileToValues(p: UserProfileEntity): ContentValues = ContentValues().apply {
            put("id", p.id)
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
            put("trackCycleEnabled", if (p.trackCycleEnabled) 1 else 0)
            put("createdAtMillis", p.createdAtMillis)
            put("updatedAtMillis", p.updatedAtMillis)
        }

        private fun cursorToProfile(c: Cursor): UserProfileEntity = UserProfileEntity(
            id = c.str("id", "local_profile"),
            displayName = c.str("displayName"),
            gender = c.str("gender", UserGender.UNSPECIFIED.name),
            sleepGoalHours = c.dbl("sleepGoalHours", 8.0),
            stepsGoal = c.lng("stepsGoal", 8000L),
            readingGoalMinutes = c.lng("readingGoalMinutes", 30L),
            screenTimeLimitMinutes = c.lng("screenTimeLimitMinutes", 180L),
            waterGoalGlasses = c.lng("waterGoalGlasses", 8L),
            monthlySpendingBudget = c.dbl("monthlySpendingBudget", 15000.0),
            currencySymbol = c.str("currencySymbol", "₹"),
            averageCycleLengthDays = c.intVal("averageCycleLengthDays", 28),
            averagePeriodLengthDays = c.intVal("averagePeriodLengthDays", 5),
            trackCycleEnabled = c.intVal("trackCycleEnabled", 0) != 0,
            createdAtMillis = c.lng("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = c.lng("updatedAtMillis", System.currentTimeMillis())
        )

        private fun entryToValues(e: DailyEntryEntity): ContentValues = ContentValues().apply {
            put("dateKey", e.dateKey)
            put("moodScore", e.moodScore)
            put("moodEmoji", e.moodEmoji)
            put("moodLabel", e.moodLabel)
            put("energyScore", e.energyScore)
            put("calmScore", e.calmScore)
            put("moodTags", converters.fromStringList(e.moodTags))
            put("sleepHours", e.sleepHours)
            put("sleepQuality", e.sleepQuality)
            put("exerciseMinutes", e.exerciseMinutes)
            put("exerciseType", e.exerciseType)
            put("stepsCount", e.stepsCount)
            put("restingHeartRate", e.restingHeartRate)
            put("periodFlow", e.periodFlow)
            put("cycleDay", e.cycleDay)
            put("cyclePhase", e.cyclePhase)
            put("cycleSymptoms", converters.fromStringList(e.cycleSymptoms))
            put("healthSyncSources", converters.fromStringList(e.healthSyncSources))
            put("waterGlasses", e.waterGlasses)
            put("readingMinutes", e.readingMinutes)
            put("bookTitle", e.bookTitle)
            put("screenTimeMinutes", e.screenTimeMinutes)
            put("computerScreenTimeMinutes", e.computerScreenTimeMinutes)
            put("computerScreenCategory", e.computerScreenCategory)
            put("focusMinutes", e.focusMinutes)
            put("spendingAmount", e.spendingAmount)
            put("spendingNote", e.spendingNote)
            put("expenses", converters.fromExpenseList(e.expenses))
            put("visitedPlaces", converters.fromVisitedPlaceList(e.visitedPlaces))
            put("completedHabitIds", converters.fromStringList(e.completedHabitIds))
            put("takenMedicineIds", converters.fromStringList(e.takenMedicineIds))
            put("goalProgress", converters.fromDoubleMap(e.goalProgress))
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
            put("dailyTodos", converters.fromTodoList(e.dailyTodos))
            put("voiceMemos", converters.fromVoiceMemoList(e.voiceMemos))
            put("createdAtMillis", e.createdAtMillis)
            put("updatedAtMillis", e.updatedAtMillis)
        }

        private fun cursorToEntry(c: Cursor): DailyEntryEntity = DailyEntryEntity(
            dateKey = c.str("dateKey"),
            moodScore = c.lng("moodScore"),
            moodEmoji = c.str("moodEmoji"),
            moodLabel = c.str("moodLabel"),
            energyScore = c.lng("energyScore"),
            calmScore = c.lng("calmScore"),
            moodTags = converters.toStringList(c.str("moodTags")),
            sleepHours = c.dbl("sleepHours"),
            sleepQuality = c.lng("sleepQuality"),
            exerciseMinutes = c.lng("exerciseMinutes"),
            exerciseType = c.str("exerciseType"),
            stepsCount = c.lng("stepsCount"),
            restingHeartRate = c.lng("restingHeartRate"),
            periodFlow = c.str("periodFlow", PeriodFlow.NONE.name),
            cycleDay = c.intVal("cycleDay"),
            cyclePhase = c.str("cyclePhase"),
            cycleSymptoms = converters.toStringList(c.str("cycleSymptoms")),
            healthSyncSources = converters.toStringList(c.str("healthSyncSources")),
            waterGlasses = c.lng("waterGlasses"),
            readingMinutes = c.lng("readingMinutes"),
            bookTitle = c.str("bookTitle"),
            screenTimeMinutes = c.lng("screenTimeMinutes"),
            computerScreenTimeMinutes = c.lng("computerScreenTimeMinutes"),
            computerScreenCategory = c.str("computerScreenCategory"),
            focusMinutes = c.lng("focusMinutes"),
            spendingAmount = c.dbl("spendingAmount"),
            spendingNote = c.str("spendingNote"),
            expenses = converters.toExpenseList(c.str("expenses")),
            visitedPlaces = converters.toVisitedPlaceList(c.str("visitedPlaces")),
            completedHabitIds = converters.toStringList(c.str("completedHabitIds")),
            takenMedicineIds = converters.toStringList(c.str("takenMedicineIds")),
            goalProgress = converters.toDoubleMap(c.str("goalProgress")),
            loggedTimeText = c.str("loggedTimeText"),
            locationName = c.str("locationName"),
            weatherCondition = c.str("weatherCondition"),
            weatherCode = c.intVal("weatherCode", -1),
            temperatureC = c.dbl("temperatureC", DailyEntry.NO_TEMPERATURE),
            humidityPercent = c.intVal("humidityPercent", -1),
            precipitationChancePercent = c.intVal("precipitationChancePercent", -1),
            sunriseTime = c.str("sunriseTime"),
            sunsetTime = c.str("sunsetTime"),
            daylightMinutes = c.intVal("daylightMinutes"),
            moonPhaseName = c.str("moonPhaseName"),
            moonIlluminationPercent = c.intVal("moonIlluminationPercent", -1),
            promptQuestion = c.str("promptQuestion"),
            journalText = c.str("journalText"),
            gratitudeText = c.str("gratitudeText"),
            highlightText = c.str("highlightText"),
            diaryTitle = c.str("diaryTitle"),
            diaryText = c.str("diaryText"),
            diaryBgColorHex = c.str("diaryBgColorHex"),
            diaryTextColorHex = c.str("diaryTextColorHex"),
            inkStrokesJson = c.str("inkStrokesJson"),
            photoPath = c.str("photoPath"),
            photoCaption = c.str("photoCaption"),
            dailyTodos = converters.toTodoList(c.str("dailyTodos")),
            voiceMemos = converters.toVoiceMemoList(c.str("voiceMemos")),
            createdAtMillis = c.lng("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = c.lng("updatedAtMillis", System.currentTimeMillis())
        )

        private fun habitToValues(h: HabitEntity): ContentValues = ContentValues().apply {
            put("id", h.id)
            put("name", h.name)
            put("category", h.category)
            put("cue", h.cue)
            put("active", if (h.active) 1 else 0)
            put("sortOrder", h.sortOrder)
            put("createdAtMillis", h.createdAtMillis)
            put("updatedAtMillis", h.updatedAtMillis)
        }

        private fun cursorToHabit(c: Cursor): HabitEntity = HabitEntity(
            id = c.str("id"),
            name = c.str("name"),
            category = c.str("category"),
            cue = c.str("cue"),
            active = c.intVal("active", 1) != 0,
            sortOrder = c.lng("sortOrder"),
            createdAtMillis = c.lng("createdAtMillis"),
            updatedAtMillis = c.lng("updatedAtMillis")
        )

        private fun medicineToValues(m: MedicineEntity): ContentValues = ContentValues().apply {
            put("id", m.id)
            put("name", m.name)
            put("dosage", m.dosage)
            put("timeOfDay", m.timeOfDay)
            put("frequency", m.frequency)
            put("intervalDays", m.intervalDays)
            put("daysOfWeek", converters.fromIntList(m.daysOfWeek))
            put("dayOfMonth", m.dayOfMonth)
            put("startDateKey", m.startDateKey)
            put("active", if (m.active) 1 else 0)
            put("createdAtMillis", m.createdAtMillis)
            put("updatedAtMillis", m.updatedAtMillis)
        }

        private fun cursorToMedicine(c: Cursor): MedicineEntity = MedicineEntity(
            id = c.str("id"),
            name = c.str("name"),
            dosage = c.str("dosage"),
            timeOfDay = c.str("timeOfDay"),
            frequency = c.str("frequency", MedicineFrequency.DAILY.name),
            intervalDays = c.intVal("intervalDays", 2),
            daysOfWeek = converters.toIntList(c.str("daysOfWeek")),
            dayOfMonth = c.intVal("dayOfMonth", 1),
            startDateKey = c.str("startDateKey"),
            active = c.intVal("active", 1) != 0,
            createdAtMillis = c.lng("createdAtMillis"),
            updatedAtMillis = c.lng("updatedAtMillis")
        )

        private fun goalToValues(g: GoalEntity): ContentValues = ContentValues().apply {
            put("id", g.id)
            put("title", g.title)
            put("description", g.description)
            put("category", g.category)
            put("priority", g.priority)
            put("recurrence", g.recurrence)
            put("intervalDays", g.intervalDays)
            put("daysOfWeek", converters.fromIntList(g.daysOfWeek))
            put("daysOfMonth", converters.fromIntList(g.daysOfMonth))
            put("includeLastDayOfMonth", if (g.includeLastDayOfMonth) 1 else 0)
            put("monthsOfYear", converters.fromIntList(g.monthsOfYear))
            put("trackingType", g.trackingType)
            put("targetValue", g.targetValue)
            put("stepValue", g.stepValue)
            put("unit", g.unit)
            put("startDateKey", g.startDateKey)
            put("active", if (g.active) 1 else 0)
            put("createdAtMillis", g.createdAtMillis)
            put("updatedAtMillis", g.updatedAtMillis)
        }

        private fun cursorToGoal(c: Cursor): GoalEntity = GoalEntity(
            id = c.str("id"),
            title = c.str("title"),
            description = c.str("description"),
            category = c.str("category"),
            priority = c.str("priority"),
            recurrence = c.str("recurrence"),
            intervalDays = c.intVal("intervalDays", 1),
            daysOfWeek = converters.toIntList(c.str("daysOfWeek")),
            daysOfMonth = converters.toIntList(c.str("daysOfMonth")),
            includeLastDayOfMonth = c.intVal("includeLastDayOfMonth", 0) != 0,
            monthsOfYear = converters.toIntList(c.str("monthsOfYear")),
            trackingType = c.str("trackingType"),
            targetValue = c.dbl("targetValue", 1.0),
            stepValue = c.dbl("stepValue", 1.0),
            unit = c.str("unit"),
            startDateKey = c.str("startDateKey"),
            active = c.intVal("active", 1) != 0,
            createdAtMillis = c.lng("createdAtMillis"),
            updatedAtMillis = c.lng("updatedAtMillis")
        )

        private fun lifeListItemToValues(item: LifeListItemEntity): ContentValues = ContentValues().apply {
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

        private fun cursorToLifeListItem(c: Cursor): LifeListItemEntity = LifeListItemEntity(
            id = c.str("id"),
            category = c.str("category"),
            title = c.str("title"),
            subtitle = c.str("subtitle"),
            status = c.str("status"),
            progressPercent = c.intVal("progressPercent"),
            rating = c.intVal("rating"),
            note = c.str("note"),
            targetDateKey = c.str("targetDateKey"),
            completedDateKey = c.str("completedDateKey"),
            createdAtMillis = c.lng("createdAtMillis"),
            updatedAtMillis = c.lng("updatedAtMillis")
        )

        private fun celebrationToValues(m: CelebrationEntity): ContentValues = ContentValues().apply {
            put("id", m.id)
            put("title", m.title)
            put("type", m.type)
            put("dateKey", m.dateKey)
            put("repeatsYearly", if (m.repeatsYearly) 1 else 0)
            put("isAchieved", if (m.isAchieved) 1 else 0)
            put("note", m.note)
            put("createdAtMillis", m.createdAtMillis)
            put("updatedAtMillis", m.updatedAtMillis)
        }

        private fun cursorToCelebration(c: Cursor): CelebrationEntity = CelebrationEntity(
            id = c.str("id"),
            title = c.str("title"),
            type = c.str("type"),
            dateKey = c.str("dateKey"),
            repeatsYearly = c.intVal("repeatsYearly") != 0,
            isAchieved = c.intVal("isAchieved") != 0,
            note = c.str("note"),
            createdAtMillis = c.lng("createdAtMillis"),
            updatedAtMillis = c.lng("updatedAtMillis")
        )

        private fun financeAccountToValues(a: FinanceAccountEntity): ContentValues = ContentValues().apply {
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

        private fun cursorToFinanceAccount(c: Cursor): FinanceAccountEntity = FinanceAccountEntity(
            id = c.str("id"),
            name = c.str("name"),
            institution = c.str("institution"),
            type = c.str("type", "BANK"),
            balance = c.dbl("balance"),
            creditLimit = c.dbl("creditLimit"),
            lastFourDigits = c.str("lastFourDigits"),
            createdAtMillis = c.lng("createdAtMillis"),
            updatedAtMillis = c.lng("updatedAtMillis")
        )

        private fun Cursor.str(column: String, default: String = ""): String {
            val idx = getColumnIndex(column)
            return if (idx >= 0 && !isNull(idx)) getString(idx) else default
        }

        private fun Cursor.intVal(column: String, default: Int = 0): Int {
            val idx = getColumnIndex(column)
            return if (idx >= 0 && !isNull(idx)) getInt(idx) else default
        }

        private fun Cursor.lng(column: String, default: Long = 0L): Long {
            val idx = getColumnIndex(column)
            return if (idx >= 0 && !isNull(idx)) getLong(idx) else default
        }

        private fun Cursor.dbl(column: String, default: Double = 0.0): Double {
            val idx = getColumnIndex(column)
            return if (idx >= 0 && !isNull(idx)) getDouble(idx) else default
        }
    }
}
