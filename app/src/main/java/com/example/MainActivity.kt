package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.GamePhase
import com.example.model.NavTab
import com.example.ui.DailyRewardsDialog
import com.example.ui.GameOverOverlay
import com.example.ui.GamePlayHudOverlay
import com.example.ui.JungleGameSurface
import com.example.ui.LoadingScreen
import com.example.ui.MainMenuOverlay
import com.example.ui.PauseOverlay
import com.example.ui.SettingsDialog
import com.example.ui.theme.JungleEscapeTheme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            JungleEscapeTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                BackHandler(enabled = state.phase != GamePhase.LOADING) {
                    when (state.phase) {
                        GamePhase.PLAYING -> viewModel.pauseGame()
                        GamePhase.PAUSED -> viewModel.resumeGame()
                        GamePhase.GAME_OVER -> viewModel.returnToMainMenu()
                        GamePhase.MENU -> {
                            if (state.currentTab != NavTab.HOME) {
                                viewModel.selectTab(NavTab.HOME)
                            } else {
                                finish()
                            }
                        }
                        GamePhase.LOADING -> Unit
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Live 3D OpenGL ES Engine runs continuously behind menu preview & gameplay
                    if (state.phase != GamePhase.LOADING) {
                        JungleGameSurface(
                            renderer = viewModel.renderer,
                            gesturesEnabled = state.phase == GamePhase.PLAYING,
                            onSwipeLeft = viewModel::onSwipeLeft,
                            onSwipeRight = viewModel::onSwipeRight,
                            onSwipeUp = viewModel::onSwipeUp,
                            onSwipeDown = viewModel::onSwipeDown,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    when (state.phase) {
                        GamePhase.LOADING -> LoadingScreen(progress = state.loadingProgress)
                        GamePhase.MENU -> MainMenuOverlay(
                            state = state,
                            onSelectTab = viewModel::selectTab,
                            onPlayClick = viewModel::startGame,
                            onOpenDaily = viewModel::openDailyDialog,
                            onOpenSettings = viewModel::openSettingsDialog,
                            onToggleSound = viewModel::toggleSound,
                            onCharacterClick = viewModel::onCharacterClicked,
                            onBiomeClick = viewModel::onBiomeClicked,
                            onUpgradeClick = viewModel::onUpgradeClicked,
                            onClaimAchievement = viewModel::onClaimAchievement
                        )
                        GamePhase.PLAYING -> GamePlayHudOverlay(
                            hud = state.hud,
                            soundEnabled = state.prefs.soundEnabled,
                            onPauseClick = viewModel::pauseGame,
                            onToggleSound = viewModel::toggleSound
                        )
                        GamePhase.PAUSED -> {
                            GamePlayHudOverlay(
                                hud = state.hud,
                                soundEnabled = state.prefs.soundEnabled,
                                onPauseClick = viewModel::pauseGame,
                                onToggleSound = viewModel::toggleSound
                            )
                            PauseOverlay(
                                soundEnabled = state.prefs.soundEnabled,
                                musicEnabled = state.prefs.musicEnabled,
                                onResume = viewModel::resumeGame,
                                onRestart = viewModel::startGame,
                                onToggleSound = viewModel::toggleSound,
                                onToggleMusic = viewModel::toggleMusic,
                                onMainMenu = viewModel::returnToMainMenu
                            )
                        }
                        GamePhase.GAME_OVER -> {
                            state.runSummary?.let { summary ->
                                GameOverOverlay(
                                    summary = summary,
                                    bestScore = state.prefs.highScore,
                                    onRestart = viewModel::startGame,
                                    onMainMenu = viewModel::returnToMainMenu
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = state.showDailyDialog,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        DailyRewardsDialog(
                            currentStreak = state.prefs.dailyStreak,
                            isClaimable = state.isDailyClaimable,
                            lastClaimedCoins = state.lastDailyRewardClaimed,
                            onClaim = viewModel::claimDailyReward,
                            onDismiss = viewModel::closeDailyDialog
                        )
                    }

                    AnimatedVisibility(
                        visible = state.showSettingsDialog,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        SettingsDialog(
                            soundEnabled = state.prefs.soundEnabled,
                            musicEnabled = state.prefs.musicEnabled,
                            graphicsQuality = state.prefs.graphicsQuality,
                            onToggleSound = viewModel::toggleSound,
                            onToggleMusic = viewModel::toggleMusic,
                            onSelectGraphicsQuality = viewModel::setGraphicsQuality,
                            onResetProgress = viewModel::resetProgress,
                            onDismiss = viewModel::closeSettingsDialog
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}
