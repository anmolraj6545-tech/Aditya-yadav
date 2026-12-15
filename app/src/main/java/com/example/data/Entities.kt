package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "run_records")
data class RunRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val score: Int,
    val distanceMeters: Int,
    val coinsEarned: Int,
    val characterId: String,
    val biomeId: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val target: Int,
    val rewardCoins: Int,
    val isClaimed: Boolean = false
)

@Entity(tableName = "unlocks")
data class UnlockEntity(
    @PrimaryKey val itemKey: String,
    val itemType: String, // "CHARACTER" or "BIOME"
    val itemId: String,
    val isUnlocked: Boolean
)

@Entity(tableName = "upgrades")
data class UpgradeEntity(
    @PrimaryKey val powerUpName: String,
    val level: Int
)
