package com.example.data

import android.content.Context
import com.example.data.backup.BackupMediaBundler
import com.example.data.backup.BackupPreviewSummary
import com.example.data.backup.BackupSerializer
import com.example.data.local.DayleafDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LifeTrackerRepository(
    private val dao: DayleafDao
) {
    fun observeUserProfile(): Flow<UserProfile> =
        dao.observeProfile().map { entity -> entity?.toDomain() ?: UserProfile() }

    fun observeEntries(): Flow<List<DailyEntry>> =
        dao.observeEntries().map { list -> list.map { it.toDomain() } }

    fun observeHabits(): Flow<List<HabitItem>> =
        dao.observeHabits().map { list -> list.map { it.toDomain() } }

    fun observeMedicines(): Flow<List<MedicineItem>> =
        dao.observeMedicines().map { list ->
            list.map { it.toDomain() }
                .sortedBy { MedicineTimeOfDay.fromRaw(it.timeOfDay).ordinal }
        }

    fun observeGoals(): Flow<List<GoalItem>> =
        dao.observeGoals().map { list -> list.map { it.toDomain() } }

    fun observeLifeListItems(): Flow<List<LifeListItem>> =
        dao.observeLifeListItems().map { list -> list.map { it.toDomain() } }

    fun observeCelebrations(): Flow<List<CelebrationMilestone>> =
        dao.observeCelebrations().map { list -> list.map { it.toDomain() } }

    fun observeFinanceAccounts(): Flow<List<FinanceAccount>> =
        dao.observeFinanceAccounts().map { list -> list.map { it.toDomain() } }

    fun observeLifeExtensions(): Flow<LifeExtensionsBundle> =
        dao.observeLifeModuleJson(LifeExtensionsBundle.MODULE_KEY).map { raw ->
            LifeExtensionsBundle.decodeString(raw)
        }

    suspend fun saveLifeExtensions(bundle: LifeExtensionsBundle): Result<Unit> = runSafe {
        val json = LifeExtensionsBundle.encode(bundle).toString()
        dao.upsertLifeModuleJson(LifeExtensionsBundle.MODULE_KEY, json)
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> = runSafe {
        val existing = dao.getProfileOnce()
        val now = System.currentTimeMillis()
        val updated = profile.copy(
            id = "local_profile",
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        dao.upsertProfile(updated.toEntity())
    }

    suspend fun saveDailyEntry(entry: DailyEntry): Result<Unit> = runSafe {
        val dateKey = entry.dateKey.trim()
        require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) {
            "Invalid dateKey format: $dateKey"
        }
        val now = System.currentTimeMillis()
        val normalized = entry.copy(
            id = dateKey,
            dateKey = dateKey,
            createdAtMillis = if (entry.createdAtMillis > 0L) entry.createdAtMillis else now,
            updatedAtMillis = now
        )
        dao.upsertEntry(normalized.toEntity())
    }

    suspend fun deleteDailyEntry(dateKey: String): Result<Unit> = runSafe {
        dao.deleteEntryByDateKey(dateKey.trim())
    }

    suspend fun addHabit(
        name: String,
        category: HabitCategory,
        cue: String,
        sortOrder: Long
    ): Result<Unit> = runSafe {
        val cleanName = name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Habit name cannot be empty" }
        val now = System.currentTimeMillis()
        val item = HabitItem(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            category = category.name,
            cue = cue.trim().take(80),
            active = true,
            sortOrder = sortOrder.coerceIn(0L, 1000L),
            createdAtMillis = now,
            updatedAtMillis = now
        )
        dao.upsertHabit(item.toEntity())
    }

    suspend fun updateHabit(
        habitId: String,
        name: String,
        category: HabitCategory,
        cue: String,
        active: Boolean,
        sortOrder: Long,
        createdAtMillis: Long
    ): Result<Unit> = runSafe {
        val cleanName = name.trim().take(60)
        require(habitId.isNotBlank() && cleanName.isNotEmpty()) { "Invalid habit update input" }
        val item = HabitItem(
            id = habitId,
            name = cleanName,
            category = category.name,
            cue = cue.trim().take(80),
            active = active,
            sortOrder = sortOrder.coerceIn(0L, 1000L),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertHabit(item.toEntity())
    }

    suspend fun deleteHabit(habitId: String): Result<Unit> = runSafe {
        dao.deleteHabitById(habitId)
    }

    suspend fun saveMedicine(medicine: MedicineItem): Result<Unit> = runSafe {
        val cleanName = medicine.name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Medicine name cannot be empty" }
        val now = System.currentTimeMillis()
        val normalized = medicine.copy(
            id = medicine.id.ifBlank { UUID.randomUUID().toString() },
            name = cleanName,
            dosage = medicine.dosage.trim().take(60),
            intervalDays = medicine.intervalDays.coerceIn(1, 90),
            dayOfMonth = medicine.dayOfMonth.coerceIn(1, 31),
            startDateKey = medicine.startDateKey.ifBlank { DateUtils.todayKey() },
            createdAtMillis = if (medicine.createdAtMillis > 0L) medicine.createdAtMillis else now,
            updatedAtMillis = now
        )
        dao.upsertMedicine(normalized.toEntity())
    }

    suspend fun addMedicine(
        name: String,
        dosage: String,
        timeOfDay: MedicineTimeOfDay
    ): Result<Unit> = saveMedicine(
        MedicineItem(
            id = UUID.randomUUID().toString(),
            name = name,
            dosage = dosage,
            timeOfDay = timeOfDay.name,
            frequency = MedicineFrequency.DAILY.name,
            active = true,
            startDateKey = DateUtils.todayKey()
        )
    )

    suspend fun deleteMedicine(medicineId: String): Result<Unit> = runSafe {
        dao.deleteMedicineById(medicineId)
    }

    suspend fun saveGoal(goal: GoalItem): Result<Unit> = runSafe {
        val cleanTitle = goal.title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Goal title cannot be empty" }
        val now = System.currentTimeMillis()
        val normalized = goal.copy(
            id = goal.id.ifBlank { UUID.randomUUID().toString() },
            title = cleanTitle,
            createdAtMillis = if (goal.createdAtMillis > 0L) goal.createdAtMillis else now,
            updatedAtMillis = now
        )
        dao.upsertGoal(normalized.toEntity())
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> = runSafe {
        dao.deleteGoalById(goalId)
    }

    suspend fun saveLifeListItem(item: LifeListItem): Result<Unit> = runSafe {
        val cleanTitle = item.title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Item title cannot be empty" }
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            id = item.id.ifBlank { UUID.randomUUID().toString() },
            title = cleanTitle,
            createdAtMillis = if (item.createdAtMillis > 0L) item.createdAtMillis else now,
            updatedAtMillis = now
        )
        dao.upsertLifeListItem(normalized.toEntity())
    }

    suspend fun deleteLifeListItem(itemId: String): Result<Unit> = runSafe {
        dao.deleteLifeListItemById(itemId)
    }

    suspend fun saveCelebration(milestone: CelebrationMilestone): Result<Unit> = runSafe {
        val cleanTitle = milestone.title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Celebration title cannot be empty" }
        val now = System.currentTimeMillis()
        val normalized = milestone.copy(
            id = milestone.id.ifBlank { UUID.randomUUID().toString() },
            title = cleanTitle,
            dateKey = milestone.dateKey.trim().ifBlank { DateUtils.todayKey() },
            createdAtMillis = if (milestone.createdAtMillis > 0L) milestone.createdAtMillis else now,
            updatedAtMillis = now
        )
        dao.upsertCelebration(normalized.toEntity())
    }

    suspend fun deleteCelebration(milestoneId: String): Result<Unit> = runSafe {
        dao.deleteCelebrationById(milestoneId)
    }

    suspend fun saveFinanceAccount(account: FinanceAccount): Result<Unit> = runSafe {
        val cleanName = account.name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Account name cannot be empty" }
        val now = System.currentTimeMillis()
        val normalized = account.copy(
            id = account.id.ifBlank { UUID.randomUUID().toString() },
            name = cleanName,
            createdAtMillis = if (account.createdAtMillis > 0L) account.createdAtMillis else now,
            updatedAtMillis = now
        )
        dao.upsertFinanceAccount(normalized.toEntity())
    }

    suspend fun deleteFinanceAccount(accountId: String): Result<Unit> = runSafe {
        dao.deleteFinanceAccountById(accountId)
    }

    suspend fun exportSnapshotJson(): Result<String> = runSafe {
        val profile = dao.getProfileOnce()?.toDomain() ?: UserProfile()
        val entries = dao.getAllEntriesOnce().map { it.toDomain() }
        val habits = dao.getAllHabitsOnce().map { it.toDomain() }
        val medicines = dao.getAllMedicinesOnce().map { it.toDomain() }
        val goals = dao.getAllGoalsOnce().map { it.toDomain() }
        val lifeListItems = dao.getAllLifeListItemsOnce().map { it.toDomain() }
        val celebrations = dao.getAllCelebrationsOnce().map { it.toDomain() }
        val financeAccounts = dao.getAllFinanceAccountsOnce().map { it.toDomain() }
        val lifeExtensions = LifeExtensionsBundle.decodeString(
            dao.getLifeModuleJsonOnce(LifeExtensionsBundle.MODULE_KEY)
        )
        BackupSerializer.encode(
            DayleafSnapshot(
                schemaVersion = 13,
                exportedAtMillis = System.currentTimeMillis(),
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
        )
    }

    suspend fun exportSnapshotJsonWithMedia(context: Context): Result<Pair<String, Int>> = runSafe {
        val baseJson = exportSnapshotJson().getOrThrow()
        val entries = dao.getAllEntriesOnce().map { it.toDomain() }
        val (bundledJson, report) = BackupMediaBundler.attachMediaToBackupJson(
            context = context,
            rawBackupJson = baseJson,
            entries = entries
        )
        require(bundledJson.toByteArray(Charsets.UTF_8).size <= BackupSerializer.MAX_JSON_BYTES) {
            "Combined backup with photos & voice memos exceeds 64 MB."
        }
        bundledJson to report.bundledCount
    }

    fun inspectBackupJson(rawJson: String): Result<BackupPreviewSummary> = runCatching {
        BackupSerializer.inspect(rawJson)
    }

    suspend fun importSnapshotJson(rawJson: String, context: Context? = null): Result<Int> = runSafe {
        val snapshot = BackupSerializer.decode(rawJson)
        if (context != null) {
            // Save an automatic safety copy of current user data before replacing anything
            exportSnapshotJson().onSuccess { currentJson ->
                BackupMediaBundler.savePreRestoreSafetyCopy(context, currentJson)
            }
            // Extract bundled photos and voice memos safely back into internal storage
            BackupMediaBundler.extractMediaFromBackupJson(context, rawJson)
        }
        val extJson = LifeExtensionsBundle.encode(snapshot.lifeExtensions).toString()
        dao.replaceAllData(
            profile = snapshot.profile.toEntity(),
            entries = snapshot.entries.map { it.toEntity() },
            habits = snapshot.habits.map { it.toEntity() },
            medicines = snapshot.medicines.map { it.toEntity() },
            goals = snapshot.goals.map { it.toEntity() },
            lifeListItems = snapshot.lifeListItems.map { it.toEntity() },
            celebrations = snapshot.celebrations.map { it.toEntity() },
            financeAccounts = snapshot.financeAccounts.map { it.toEntity() },
            lifeExtensionsJson = extJson
        )
        snapshot.entries.size
    }

    private suspend inline fun <T> runSafe(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
