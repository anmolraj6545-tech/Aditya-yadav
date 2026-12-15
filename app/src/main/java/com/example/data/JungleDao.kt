package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JungleDao {
    @Query("SELECT * FROM run_records ORDER BY score DESC LIMIT 10")
    fun observeTopRuns(): Flow<List<RunRecordEntity>>

    @Insert
    suspend fun insertRun(run: RunRecordEntity)

    @Query("DELETE FROM run_records")
    suspend fun clearRuns()

    @Query("SELECT * FROM achievements")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAchievementsOnce(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(item: AchievementEntity)

    @Query("SELECT * FROM unlocks")
    fun observeUnlocks(): Flow<List<UnlockEntity>>

    @Query("SELECT * FROM unlocks")
    suspend fun getUnlocksOnce(): List<UnlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlocks(items: List<UnlockEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnlock(item: UnlockEntity)

    @Query("SELECT * FROM upgrades")
    fun observeUpgrades(): Flow<List<UpgradeEntity>>

    @Query("SELECT * FROM upgrades")
    suspend fun getUpgradesOnce(): List<UpgradeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUpgrades(items: List<UpgradeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUpgrade(item: UpgradeEntity)
}
