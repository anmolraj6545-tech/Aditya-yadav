package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ExplorerCharacter
import com.example.model.GraphicsQuality
import com.example.model.JungleBiome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.jungleDataStore: DataStore<Preferences> by preferencesDataStore(name = "jungle_prefs")

data class PlayerPrefsState(
    val highScore: Int = 0,
    val totalCoins: Int = 100,
    val totalRuns: Int = 0,
    val totalDistance: Int = 0,
    val totalDodged: Int = 0,
    val totalShieldSaves: Int = 0,
    val selectedCharacterId: String = ExplorerCharacter.KAELEN.id,
    val selectedBiomeId: String = JungleBiome.EMERALD_RUINS.id,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val dailyStreak: Int = 0,
    val lastClaimEpochDay: Long = -1L
)

class GamePreferences(private val context: Context) {
    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val TOTAL_COINS = intPreferencesKey("total_coins")
        val TOTAL_RUNS = intPreferencesKey("total_runs")
        val TOTAL_DISTANCE = intPreferencesKey("total_distance")
        val TOTAL_DODGED = intPreferencesKey("total_dodged")
        val TOTAL_SHIELD_SAVES = intPreferencesKey("total_shield_saves")
        val SELECTED_CHARACTER = stringPreferencesKey("selected_character")
        val SELECTED_BIOME = stringPreferencesKey("selected_biome")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val LAST_CLAIM_DAY = longPreferencesKey("last_claim_day")
    }

    val stateFlow: Flow<PlayerPrefsState> = context.jungleDataStore.data.map { prefs ->
        val qualityStr = prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.HIGH.name
        val quality = GraphicsQuality.entries.find { it.name == qualityStr } ?: GraphicsQuality.HIGH
        PlayerPrefsState(
            highScore = prefs[Keys.HIGH_SCORE] ?: 0,
            totalCoins = prefs[Keys.TOTAL_COINS] ?: 100,
            totalRuns = prefs[Keys.TOTAL_RUNS] ?: 0,
            totalDistance = prefs[Keys.TOTAL_DISTANCE] ?: 0,
            totalDodged = prefs[Keys.TOTAL_DODGED] ?: 0,
            totalShieldSaves = prefs[Keys.TOTAL_SHIELD_SAVES] ?: 0,
            selectedCharacterId = prefs[Keys.SELECTED_CHARACTER] ?: ExplorerCharacter.KAELEN.id,
            selectedBiomeId = prefs[Keys.SELECTED_BIOME] ?: JungleBiome.EMERALD_RUINS.id,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            graphicsQuality = quality,
            dailyStreak = prefs[Keys.DAILY_STREAK] ?: 0,
            lastClaimEpochDay = prefs[Keys.LAST_CLAIM_DAY] ?: -1L
        )
    }

    suspend fun getSnapshot(): PlayerPrefsState = stateFlow.first()

    suspend fun addCoins(delta: Int) {
        context.jungleDataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_COINS] ?: 100
            prefs[Keys.TOTAL_COINS] = (current + delta).coerceAtLeast(0)
        }
    }

    suspend fun recordRunTotals(
        score: Int,
        distance: Int,
        coinsEarned: Int,
        dodged: Int,
        shieldSaves: Int
    ): Boolean {
        var isNewBest = false
        context.jungleDataStore.edit { prefs ->
            val prevHigh = prefs[Keys.HIGH_SCORE] ?: 0
            if (score > prevHigh) {
                prefs[Keys.HIGH_SCORE] = score
                isNewBest = true
            }
            prefs[Keys.TOTAL_COINS] = (prefs[Keys.TOTAL_COINS] ?: 100) + coinsEarned
            prefs[Keys.TOTAL_RUNS] = (prefs[Keys.TOTAL_RUNS] ?: 0) + 1
            prefs[Keys.TOTAL_DISTANCE] = (prefs[Keys.TOTAL_DISTANCE] ?: 0) + distance
            prefs[Keys.TOTAL_DODGED] = (prefs[Keys.TOTAL_DODGED] ?: 0) + dodged
            prefs[Keys.TOTAL_SHIELD_SAVES] = (prefs[Keys.TOTAL_SHIELD_SAVES] ?: 0) + shieldSaves
        }
        return isNewBest
    }

    suspend fun setSelectedCharacter(id: String) {
        context.jungleDataStore.edit { it[Keys.SELECTED_CHARACTER] = id }
    }

    suspend fun setSelectedBiome(id: String) {
        context.jungleDataStore.edit { it[Keys.SELECTED_BIOME] = id }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.jungleDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.jungleDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.jungleDataStore.edit { it[Keys.GRAPHICS_QUALITY] = quality.name }
    }

    suspend fun updateDailyReward(newStreak: Int, epochDay: Long, rewardCoins: Int) {
        context.jungleDataStore.edit { prefs ->
            prefs[Keys.DAILY_STREAK] = newStreak
            prefs[Keys.LAST_CLAIM_DAY] = epochDay
            prefs[Keys.TOTAL_COINS] = (prefs[Keys.TOTAL_COINS] ?: 100) + rewardCoins
        }
    }

    suspend fun resetAll() {
        context.jungleDataStore.edit { it.clear() }
    }
}
