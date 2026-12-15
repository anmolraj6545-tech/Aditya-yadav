package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.JungleAudioEngine
import com.example.data.AchievementEntity
import com.example.data.GamePreferences
import com.example.data.GameRepository
import com.example.data.JungleDatabase
import com.example.data.PlayerPrefsState
import com.example.data.RunRecordEntity
import com.example.data.UnlockEntity
import com.example.data.UpgradeEntity
import com.example.engine.GameEventListener
import com.example.engine.GameWorldState
import com.example.engine.JungleGLRenderer
import com.example.model.ExplorerCharacter
import com.example.model.GamePhase
import com.example.model.GraphicsQuality
import com.example.model.HudSnapshot
import com.example.model.JungleBiome
import com.example.model.NavTab
import com.example.model.PowerUpType
import com.example.model.RunSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val phase: GamePhase = GamePhase.LOADING,
    val loadingProgress: Float = 0f,
    val currentTab: NavTab = NavTab.HOME,
    val prefs: PlayerPrefsState = PlayerPrefsState(),
    val achievements: List<AchievementEntity> = emptyList(),
    val unlockedCharacterIds: Set<String> = setOf(ExplorerCharacter.KAELEN.id),
    val unlockedBiomeIds: Set<String> = setOf(JungleBiome.EMERALD_RUINS.id),
    val upgradeLevels: Map<PowerUpType, Int> = PowerUpType.entries.associateWith { 1 },
    val topRuns: List<RunRecordEntity> = emptyList(),
    val isDailyClaimable: Boolean = false,
    val showDailyDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val lastDailyRewardClaimed: Int? = null,
    val runSummary: RunSummary? = null,
    val hud: HudSnapshot = HudSnapshot(),
    val statusBanner: String? = null
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(
        dao = JungleDatabase.getInstance(application).jungleDao(),
        prefs = GamePreferences(application)
    )

    val audioEngine = JungleAudioEngine()
    val worldState = GameWorldState()
    val renderer = JungleGLRenderer(worldState)

    private val _phase = MutableStateFlow(GamePhase.LOADING)
    private val _loadingProgress = MutableStateFlow(0f)
    private val _currentTab = MutableStateFlow(NavTab.HOME)
    private val _showDailyDialog = MutableStateFlow(false)
    private val _showSettingsDialog = MutableStateFlow(false)
    private val _lastDailyClaimed = MutableStateFlow<Int?>(null)
    private val _runSummary = MutableStateFlow<RunSummary?>(null)
    private val _hud = MutableStateFlow(HudSnapshot())
    private val _statusBanner = MutableStateFlow<String?>(null)

    private data class PersistentBundle(
        val prefs: PlayerPrefsState,
        val achievements: List<AchievementEntity>,
        val unlocks: List<UnlockEntity>,
        val upgrades: List<UpgradeEntity>,
        val topRuns: List<RunRecordEntity>
    )

    private val persistentFlow = combine(
        repository.prefsFlow,
        repository.achievementsFlow,
        repository.unlocksFlow,
        repository.upgradesFlow,
        repository.topRunsFlow
    ) { prefs, achievements, unlocks, upgrades, topRuns ->
        PersistentBundle(prefs, achievements, unlocks, upgrades, topRuns)
    }

    val uiState: StateFlow<MainUiState> = combine(
        _phase,
        _loadingProgress,
        _currentTab,
        persistentFlow,
        combine(_showDailyDialog, _showSettingsDialog, _lastDailyClaimed, _runSummary, _hud) { d, s, lc, rs, h ->
            arrayOf(d, s, lc, rs, h)
        }
    ) { phase, loading, tab, bundle, overlays ->
        val showDaily = overlays[0] as Boolean
        val showSettings = overlays[1] as Boolean
        val lastClaimed = overlays[2] as Int?
        val runSum = overlays[3] as RunSummary?
        val hudSnap = overlays[4] as HudSnapshot

        val unlockedChars = bundle.unlocks
            .filter { it.itemType == "CHARACTER" && it.isUnlocked }
            .map { it.itemId }
            .toSet()
            .ifEmpty { setOf(ExplorerCharacter.KAELEN.id) }

        val unlockedBiomes = bundle.unlocks
            .filter { it.itemType == "BIOME" && it.isUnlocked }
            .map { it.itemId }
            .toSet()
            .ifEmpty { setOf(JungleBiome.EMERALD_RUINS.id) }

        val upgradeMap = PowerUpType.entries.associateWith { type ->
            bundle.upgrades.find { it.powerUpName == type.name }?.level ?: 1
        }

        // Sync renderer & audio settings
        audioEngine.soundEnabled = bundle.prefs.soundEnabled
        audioEngine.musicEnabled = bundle.prefs.musicEnabled
        renderer.shadowsEnabled = bundle.prefs.graphicsQuality.shadowsEnabled
        worldState.particleScale = bundle.prefs.graphicsQuality.particleScale

        MainUiState(
            phase = phase,
            loadingProgress = loading,
            currentTab = tab,
            prefs = bundle.prefs,
            achievements = bundle.achievements,
            unlockedCharacterIds = unlockedChars,
            unlockedBiomeIds = unlockedBiomes,
            upgradeLevels = upgradeMap,
            topRuns = bundle.topRuns,
            isDailyClaimable = repository.isDailyRewardClaimable(bundle.prefs),
            showDailyDialog = showDaily,
            showSettingsDialog = showSettings,
            lastDailyRewardClaimed = lastClaimed,
            runSummary = runSum,
            hud = hudSnap,
            statusBanner = _statusBanner.value
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        setupWorldListener()
        viewModelScope.launch {
            repository.ensureSeeded()
            // Smooth loading sequence
            for (step in 1..20) {
                _loadingProgress.value = step / 20f
                delay(75L)
            }
            _phase.value = GamePhase.MENU
            audioEngine.setMusicActive(true)
        }
        // Poll HUD at ~20 Hz while actively playing
        viewModelScope.launch {
            while (true) {
                if (_phase.value == GamePhase.PLAYING) {
                    val snap = synchronized(worldState) { worldState.snapshotHud() }
                    _hud.value = snap
                }
                delay(50L)
            }
        }
    }

    private fun setupWorldListener() {
        worldState.eventListener = object : GameEventListener {
            override fun onFootstep() {
                audioEngine.playFootstep()
            }

            override fun onJump() {
                audioEngine.playJump()
            }

            override fun onSlide() {
                audioEngine.playSlide()
            }

            override fun onCoinCollected(isMultiplierActive: Boolean) {
                audioEngine.playCoin(isMultiplierActive)
            }

            override fun onPowerUpCollected(type: PowerUpType) {
                audioEngine.playPowerUp()
            }

            override fun onShieldAbsorbed() {
                audioEngine.playShieldAbsorb()
            }

            override fun onCollisionGameOver() {
                audioEngine.playCollision()
                viewModelScope.launch {
                    delay(350L)
                    audioEngine.playGameOver()
                    finalizeRun()
                }
            }
        }
    }

    private suspend fun finalizeRun() {
        val state = uiState.value
        val score: Int
        val dist: Int
        val coins: Int
        val dodged: Int
        val shields: Int
        val character: ExplorerCharacter
        val biome: JungleBiome

        synchronized(worldState) {
            score = worldState.score.toInt()
            dist = worldState.playerDistance.toInt()
            coins = worldState.computeFinalCoinsEarned()
            dodged = worldState.obstacleDodgedCount
            shields = worldState.shieldSaves
            character = worldState.selectedCharacter
            biome = worldState.baseBiome
        }

        val (isNewBest, newlyUnlockedTitles) = repository.recordCompletedRun(
            score = score,
            distanceMeters = dist,
            coinsEarned = coins,
            dodgedCount = dodged,
            shieldSaves = shields,
            character = character,
            biome = biome
        )

        _runSummary.value = RunSummary(
            score = score,
            distanceMeters = dist,
            coinsEarned = coins,
            isNewHighScore = isNewBest,
            obstacleDodgeCount = dodged,
            unlockedAchievementTitles = newlyUnlockedTitles
        )
        _phase.value = GamePhase.GAME_OVER
    }

    fun selectTab(tab: NavTab) {
        _currentTab.value = tab
    }

    fun startGame() {
        val state = uiState.value
        val character = ExplorerCharacter.fromId(state.prefs.selectedCharacterId)
        val biome = JungleBiome.fromId(state.prefs.selectedBiomeId)
        val levels = state.upgradeLevels

        synchronized(worldState) {
            worldState.startNewRun(
                character = character,
                biome = biome,
                magnetLv = levels[PowerUpType.MAGNET] ?: 1,
                shieldLv = levels[PowerUpType.SHIELD] ?: 1,
                boostLv = levels[PowerUpType.SPEED_BOOST] ?: 1,
                multiplierLv = levels[PowerUpType.COIN_MULTIPLIER] ?: 1
            )
            _hud.value = worldState.snapshotHud()
        }
        _runSummary.value = null
        _phase.value = GamePhase.PLAYING
        audioEngine.setMusicActive(true)
    }

    fun pauseGame() {
        if (_phase.value != GamePhase.PLAYING) return
        synchronized(worldState) { worldState.isPaused = true }
        _phase.value = GamePhase.PAUSED
    }

    fun resumeGame() {
        if (_phase.value != GamePhase.PAUSED) return
        synchronized(worldState) { worldState.isPaused = false }
        _phase.value = GamePhase.PLAYING
    }

    fun returnToMainMenu() {
        val state = uiState.value
        synchronized(worldState) {
            worldState.selectedCharacter = ExplorerCharacter.fromId(state.prefs.selectedCharacterId)
            worldState.baseBiome = JungleBiome.fromId(state.prefs.selectedBiomeId)
            worldState.resetForPreview()
        }
        _runSummary.value = null
        _phase.value = GamePhase.MENU
    }

    fun onSwipeLeft() = synchronized(worldState) { worldState.swipeLeft() }
    fun onSwipeRight() = synchronized(worldState) { worldState.swipeRight() }
    fun onSwipeUp() = synchronized(worldState) { worldState.swipeUp() }
    fun onSwipeDown() = synchronized(worldState) { worldState.swipeDown() }

    fun onCharacterClicked(character: ExplorerCharacter) {
        viewModelScope.launch {
            val ok = repository.unlockAndSelectCharacter(character)
            if (ok) {
                synchronized(worldState) { worldState.selectedCharacter = character }
                showTransientBanner("${character.displayName} equipped!")
            } else {
                showTransientBanner("Need ${character.unlockCost} coins to unlock ${character.displayName}")
            }
        }
    }

    fun onBiomeClicked(biome: JungleBiome) {
        viewModelScope.launch {
            val ok = repository.unlockAndSelectBiome(biome)
            if (ok) {
                synchronized(worldState) {
                    worldState.baseBiome = biome
                    worldState.activeBiome = biome
                }
                showTransientBanner("${biome.title} selected!")
            } else {
                showTransientBanner("Need ${biome.unlockCost} coins to unlock ${biome.title}")
            }
        }
    }

    fun onUpgradeClicked(type: PowerUpType) {
        viewModelScope.launch {
            val ok = repository.upgradePowerUp(type)
            if (ok) {
                audioEngine.playPowerUp()
                showTransientBanner("${type.displayName} upgraded!")
            } else {
                showTransientBanner("Not enough coins or max level reached")
            }
        }
    }

    fun onClaimAchievement(achievement: AchievementEntity) {
        viewModelScope.launch {
            if (repository.claimAchievement(achievement)) {
                audioEngine.playCoin(true)
                showTransientBanner("+${achievement.rewardCoins} coins claimed!")
            }
        }
    }

    fun openDailyDialog() {
        _lastDailyClaimed.value = null
        _showDailyDialog.value = true
    }

    fun closeDailyDialog() {
        _showDailyDialog.value = false
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val reward = repository.claimDailyReward()
            if (reward != null) {
                audioEngine.playPowerUp()
                _lastDailyClaimed.value = reward
            }
        }
    }

    fun openSettingsDialog() {
        _showSettingsDialog.value = true
    }

    fun closeSettingsDialog() {
        _showSettingsDialog.value = false
    }

    fun toggleSound() {
        val next = !uiState.value.prefs.soundEnabled
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun toggleMusic() {
        val next = !uiState.value.prefs.musicEnabled
        viewModelScope.launch { repository.setMusicEnabled(next) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch { repository.setGraphicsQuality(quality) }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetProgress()
            _showSettingsDialog.value = false
            showTransientBanner("Progress reset")
        }
    }

    fun onAppPaused() {
        if (_phase.value == GamePhase.PLAYING) {
            pauseGame()
        }
        audioEngine.setMusicActive(false)
    }

    fun onAppResumed() {
        if (_phase.value != GamePhase.LOADING) {
            audioEngine.setMusicActive(true)
        }
    }

    private fun showTransientBanner(message: String) {
        viewModelScope.launch {
            _statusBanner.value = message
            delay(2200L)
            if (_statusBanner.value == message) _statusBanner.value = null
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
