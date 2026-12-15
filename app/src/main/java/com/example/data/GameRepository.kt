package com.example.data

import com.example.model.DAILY_REWARD_TIERS
import com.example.model.ExplorerCharacter
import com.example.model.GraphicsQuality
import com.example.model.JungleBiome
import com.example.model.PowerUpType
import kotlinx.coroutines.flow.Flow

class GameRepository(
    private val dao: JungleDao,
    private val prefs: GamePreferences
) {
    val prefsFlow: Flow<PlayerPrefsState> = prefs.stateFlow
    val achievementsFlow: Flow<List<AchievementEntity>> = dao.observeAchievements()
    val unlocksFlow: Flow<List<UnlockEntity>> = dao.observeUnlocks()
    val upgradesFlow: Flow<List<UpgradeEntity>> = dao.observeUpgrades()
    val topRunsFlow: Flow<List<RunRecordEntity>> = dao.observeTopRuns()

    suspend fun ensureSeeded() {
        if (dao.getAchievementsOnce().isEmpty()) {
            dao.upsertAchievements(defaultAchievements())
        }
        if (dao.getUnlocksOnce().isEmpty()) {
            dao.upsertUnlocks(defaultUnlocks())
        }
        if (dao.getUpgradesOnce().isEmpty()) {
            dao.upsertUpgrades(
                PowerUpType.entries.map { UpgradeEntity(powerUpName = it.name, level = 1) }
            )
        }
    }

    suspend fun recordCompletedRun(
        score: Int,
        distanceMeters: Int,
        coinsEarned: Int,
        dodgedCount: Int,
        shieldSaves: Int,
        character: ExplorerCharacter,
        biome: JungleBiome
    ): Pair<Boolean, List<String>> {
        val isNewBest = prefs.recordRunTotals(
            score = score,
            distance = distanceMeters,
            coinsEarned = coinsEarned,
            dodged = dodgedCount,
            shieldSaves = shieldSaves
        )
        dao.insertRun(
            RunRecordEntity(
                score = score,
                distanceMeters = distanceMeters,
                coinsEarned = coinsEarned,
                characterId = character.id,
                biomeId = biome.id
            )
        )

        val updatedSnap = prefs.getSnapshot()
        val unlocks = dao.getUnlocksOnce()
        val unlockedCharsCount = unlocks.count { it.itemType == "CHARACTER" && it.isUnlocked }
        val newlyCompleted = mutableListOf<String>()

        val currentAchievements = dao.getAchievementsOnce()
        val nextAchievements = currentAchievements.map { ach ->
            val newProg = when (ach.id) {
                "first_escape" -> updatedSnap.totalRuns.coerceAtMost(ach.target)
                "distance_250" -> maxOf(ach.progress, distanceMeters).coerceAtMost(ach.target)
                "distance_1000" -> updatedSnap.totalDistance.coerceAtMost(ach.target)
                "coins_500" -> (ach.progress + coinsEarned).coerceAtMost(ach.target)
                "dodge_50" -> updatedSnap.totalDodged.coerceAtMost(ach.target)
                "score_2500" -> maxOf(ach.progress, score).coerceAtMost(ach.target)
                "shield_saver" -> updatedSnap.totalShieldSaves.coerceAtMost(ach.target)
                "unlock_friend" -> unlockedCharsCount.coerceAtMost(ach.target)
                else -> ach.progress
            }
            if (ach.progress < ach.target && newProg >= ach.target) {
                newlyCompleted.add(ach.title)
            }
            ach.copy(progress = newProg)
        }
        dao.upsertAchievements(nextAchievements)
        return isNewBest to newlyCompleted
    }

    suspend fun unlockAndSelectCharacter(character: ExplorerCharacter): Boolean {
        val snap = prefs.getSnapshot()
        val key = "CHAR_${character.id}"
        val existing = dao.getUnlocksOnce().find { it.itemKey == key }
        if (existing?.isUnlocked == true) {
            prefs.setSelectedCharacter(character.id)
            return true
        }
        if (snap.totalCoins < character.unlockCost) return false
        prefs.addCoins(-character.unlockCost)
        dao.upsertUnlock(UnlockEntity(key, "CHARACTER", character.id, true))
        prefs.setSelectedCharacter(character.id)

        // Update Explorer Guild achievement
        val unlockedCharsCount = dao.getUnlocksOnce().count { it.itemType == "CHARACTER" && it.isUnlocked }
        val guild = dao.getAchievementsOnce().find { it.id == "unlock_friend" }
        if (guild != null) {
            dao.upsertAchievement(guild.copy(progress = unlockedCharsCount.coerceAtMost(guild.target)))
        }
        return true
    }

    suspend fun unlockAndSelectBiome(biome: JungleBiome): Boolean {
        val snap = prefs.getSnapshot()
        val key = "BIOME_${biome.id}"
        val existing = dao.getUnlocksOnce().find { it.itemKey == key }
        if (existing?.isUnlocked == true) {
            prefs.setSelectedBiome(biome.id)
            return true
        }
        if (snap.totalCoins < biome.unlockCost) return false
        prefs.addCoins(-biome.unlockCost)
        dao.upsertUnlock(UnlockEntity(key, "BIOME", biome.id, true))
        prefs.setSelectedBiome(biome.id)
        return true
    }

    suspend fun upgradePowerUp(type: PowerUpType): Boolean {
        val current = dao.getUpgradesOnce().find { it.powerUpName == type.name }?.level ?: 1
        if (current >= 5) return false
        val cost = upgradeCostForLevel(current)
        val snap = prefs.getSnapshot()
        if (snap.totalCoins < cost) return false
        prefs.addCoins(-cost)
        dao.upsertUpgrade(UpgradeEntity(type.name, current + 1))
        return true
    }

    suspend fun claimAchievement(achievement: AchievementEntity): Boolean {
        if (achievement.isClaimed || achievement.progress < achievement.target) return false
        dao.upsertAchievement(achievement.copy(isClaimed = true))
        prefs.addCoins(achievement.rewardCoins)
        return true
    }

    fun isDailyRewardClaimable(prefsState: PlayerPrefsState): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        return prefsState.lastClaimEpochDay < today
    }

    suspend fun claimDailyReward(): Int? {
        val snap = prefs.getSnapshot()
        val today = System.currentTimeMillis() / 86_400_000L
        if (snap.lastClaimEpochDay >= today) return null

        val nextStreak = if (snap.lastClaimEpochDay == today - 1L) {
            (snap.dailyStreak % DAILY_REWARD_TIERS.size) + 1
        } else if (snap.lastClaimEpochDay == -1L) {
            1
        } else {
            1
        }
        val reward = DAILY_REWARD_TIERS[nextStreak - 1].coinReward
        prefs.updateDailyReward(nextStreak, today, reward)
        return reward
    }

    suspend fun setSoundEnabled(enabled: Boolean) = prefs.setSoundEnabled(enabled)
    suspend fun setMusicEnabled(enabled: Boolean) = prefs.setMusicEnabled(enabled)
    suspend fun setGraphicsQuality(quality: GraphicsQuality) = prefs.setGraphicsQuality(quality)

    suspend fun resetProgress() {
        prefs.resetAll()
        dao.clearRuns()
        dao.upsertAchievements(defaultAchievements())
        dao.upsertUnlocks(defaultUnlocks())
        dao.upsertUpgrades(PowerUpType.entries.map { UpgradeEntity(it.name, 1) })
    }

    companion object {
        fun upgradeCostForLevel(currentLevel: Int): Int = currentLevel * 120

        private fun defaultAchievements(): List<AchievementEntity> = listOf(
            AchievementEntity("first_escape", "Jungle Initiate", "Complete your first temple run", 0, 1, 40),
            AchievementEntity("distance_250", "Canopy Sprinter", "Run 250m in a single escape", 0, 250, 75),
            AchievementEntity("distance_1000", "Temple Marathoner", "Reach 1,000m cumulative distance", 0, 1000, 150),
            AchievementEntity("coins_500", "Gold Seeker", "Collect 500 coins across runs", 0, 500, 120),
            AchievementEntity("dodge_50", "Shadow Reflex", "Dodge 50 ancient obstacles", 0, 50, 100),
            AchievementEntity("score_2500", "Relic Guardian", "Score 2,500 points in one run", 0, 2500, 160),
            AchievementEntity("shield_saver", "Spirit Protected", "Absorb 3 hits with Spirit Shield", 0, 3, 110),
            AchievementEntity("unlock_friend", "Explorer Guild", "Unlock 2 different explorers", 1, 2, 200)
        )

        private fun defaultUnlocks(): List<UnlockEntity> {
            val charUnlocks = ExplorerCharacter.entries.map {
                UnlockEntity("CHAR_${it.id}", "CHARACTER", it.id, it.unlockCost == 0)
            }
            val biomeUnlocks = JungleBiome.entries.map {
                UnlockEntity("BIOME_${it.id}", "BIOME", it.id, it.unlockCost == 0)
            }
            return charUnlocks + biomeUnlocks
        }
    }
}
