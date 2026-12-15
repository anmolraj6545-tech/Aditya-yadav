package com.example.model

enum class JungleBiome(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockCost: Int,
    val skyR: Float,
    val skyG: Float,
    val skyB: Float,
    val pathR: Float,
    val pathG: Float,
    val pathB: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float
) {
    EMERALD_RUINS(
        id = "emerald_ruins",
        title = "Emerald Ruins",
        subtitle = "Mossy temple stone paths & blazing torches",
        unlockCost = 0,
        skyR = 0.05f, skyG = 0.16f, skyB = 0.12f,
        pathR = 0.36f, pathG = 0.40f, pathB = 0.34f,
        accentR = 0.14f, accentG = 0.56f, accentB = 0.30f
    ),
    CANOPY_BRIDGES(
        id = "canopy_bridges",
        title = "Canopy Bridges",
        subtitle = "Suspended golden-hour wooden rope bridges",
        unlockCost = 300,
        skyR = 0.18f, skyG = 0.12f, skyB = 0.08f,
        pathR = 0.48f, pathG = 0.31f, pathB = 0.16f,
        accentR = 0.85f, accentG = 0.56f, accentB = 0.20f
    ),
    WATERFALL_GORGE(
        id = "waterfall_gorge",
        title = "Waterfall Gorge",
        subtitle = "Cascading azure falls & sacred river slate",
        unlockCost = 550,
        skyR = 0.04f, skyG = 0.15f, skyB = 0.22f,
        pathR = 0.24f, pathG = 0.34f, pathB = 0.42f,
        accentR = 0.18f, accentG = 0.72f, accentB = 0.88f
    );

    companion object {
        fun fromId(id: String): JungleBiome = entries.find { it.id == id } ?: EMERALD_RUINS
    }
}

enum class ExplorerCharacter(
    val id: String,
    val displayName: String,
    val role: String,
    val perkDescription: String,
    val unlockCost: Int,
    val primaryR: Float,
    val primaryG: Float,
    val primaryB: Float,
    val secondaryR: Float,
    val secondaryG: Float,
    val secondaryB: Float,
    val skinR: Float,
    val skinG: Float,
    val skinB: Float,
    val coinBonusMultiplier: Float = 1f,
    val startingShield: Boolean = false
) {
    KAELEN(
        id = "kaelen",
        displayName = "Kaelen",
        role = "Jungle Explorer",
        perkDescription = "Balanced adventurer with nimble lane agility",
        unlockCost = 0,
        primaryR = 0.18f, primaryG = 0.54f, primaryB = 0.34f,
        secondaryR = 0.78f, secondaryG = 0.58f, secondaryB = 0.28f,
        skinR = 0.86f, skinG = 0.68f, skinB = 0.52f
    ),
    ZARA(
        id = "zara",
        displayName = "Zara",
        role = "Temple Acrobat",
        perkDescription = "+15% bonus coins on every temple run",
        unlockCost = 250,
        primaryR = 0.82f, primaryG = 0.22f, primaryB = 0.26f,
        secondaryR = 0.96f, secondaryG = 0.76f, secondaryB = 0.22f,
        skinR = 0.76f, skinG = 0.54f, skinB = 0.40f,
        coinBonusMultiplier = 1.15f
    ),
    THORNE(
        id = "thorne",
        displayName = "Thorne",
        role = "Shadow Hunter",
        perkDescription = "Starts each run with a protective Spirit Shield",
        unlockCost = 600,
        primaryR = 0.14f, primaryG = 0.18f, primaryB = 0.24f,
        secondaryR = 0.18f, secondaryG = 0.86f, secondaryB = 0.78f,
        skinR = 0.72f, skinG = 0.56f, skinB = 0.46f,
        startingShield = true
    ),
    AURELIA(
        id = "aurelia",
        displayName = "Aurelia",
        role = "Sun Priestess",
        perkDescription = "+30% bonus coins & radiant golden aura",
        unlockCost = 1200,
        primaryR = 0.94f, primaryG = 0.90f, primaryB = 0.78f,
        secondaryR = 1.0f, secondaryG = 0.78f, secondaryB = 0.18f,
        skinR = 0.82f, skinG = 0.62f, skinB = 0.48f,
        coinBonusMultiplier = 1.30f
    );

    companion object {
        fun fromId(id: String): ExplorerCharacter = entries.find { it.id == id } ?: KAELEN
    }
}

enum class PowerUpType(
    val displayName: String,
    val description: String,
    val baseDurationSec: Float
) {
    MAGNET("Coin Magnet", "Automatically pulls nearby gold coins", 8f),
    SHIELD("Spirit Shield", "Absorbs one obstacle collision safely", 12f),
    SPEED_BOOST("Blaze Boost", "Surges forward with invincible speed", 5.5f),
    COIN_MULTIPLIER("2x Relic", "Doubles all coins collected", 10f)
}

enum class GraphicsQuality(val label: String, val shadowsEnabled: Boolean, val particleScale: Float) {
    HIGH("High (Shadows + FX)", true, 1.0f),
    BATTERY_SAVER("Battery Saver", false, 0.4f)
}

enum class GamePhase {
    LOADING,
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class NavTab {
    HOME,
    CHARACTERS,
    SHOP,
    ACHIEVEMENTS
}

data class ActivePowerUpsHud(
    val magnetRemaining: Float = 0f,
    val magnetTotal: Float = 8f,
    val shieldRemaining: Float = 0f,
    val shieldTotal: Float = 12f,
    val boostRemaining: Float = 0f,
    val boostTotal: Float = 5.5f,
    val multiplierRemaining: Float = 0f,
    val multiplierTotal: Float = 10f
)

data class HudSnapshot(
    val score: Int = 0,
    val distanceMeters: Int = 0,
    val runCoins: Int = 0,
    val speedKmh: Int = 50,
    val activeBiome: JungleBiome = JungleBiome.EMERALD_RUINS,
    val powerUps: ActivePowerUpsHud = ActivePowerUpsHud(),
    val showSwipeHint: Boolean = true,
    val stumbledWarning: Boolean = false
)

data class RunSummary(
    val score: Int,
    val distanceMeters: Int,
    val coinsEarned: Int,
    val isNewHighScore: Boolean,
    val obstacleDodgeCount: Int,
    val unlockedAchievementTitles: List<String> = emptyList()
)

data class DailyRewardTier(
    val day: Int,
    val coinReward: Int,
    val label: String
)

val DAILY_REWARD_TIERS = listOf(
    DailyRewardTier(1, 50, "Day 1"),
    DailyRewardTier(2, 85, "Day 2"),
    DailyRewardTier(3, 120, "Day 3"),
    DailyRewardTier(4, 175, "Day 4"),
    DailyRewardTier(5, 240, "Day 5"),
    DailyRewardTier(6, 320, "Day 6"),
    DailyRewardTier(7, 500, "Day 7 Jackpot")
)
