package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GamePhase
import com.example.model.HudSnapshot
import com.example.model.RunSummary
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.IvorySand
import com.example.ui.theme.JungleCardBorder
import com.example.ui.theme.JungleObsidian
import com.example.ui.theme.JungleSurface
import com.example.ui.theme.JungleSurfaceVariant
import com.example.ui.theme.MutedMoss
import com.example.ui.theme.MysticViolet
import com.example.ui.theme.SunAmber
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TorchCrimson
import com.example.ui.theme.WaterfallCyan

@Composable
fun GamePlayHudOverlay(
    hud: HudSnapshot,
    soundEnabled: Boolean,
    onPauseClick: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top HUD row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Score + Distance + Biome tag
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = JungleObsidian.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JungleCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.hud_score),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMoss
                            )
                            Text(
                                text = hud.score.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                color = IvorySand,
                                modifier = Modifier.testTag("hud_score_text")
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.hud_distance),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMoss
                            )
                            Text(
                                text = "${hud.distanceMeters}m",
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldGlow
                            )
                        }
                    }
                }

                // Coins + Biome pill
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = JungleObsidian.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TempleGold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                tint = TempleGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = hud.runCoins.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = TempleGold,
                                modifier = Modifier.testTag("hud_coins_text")
                            )
                        }
                    }

                    Surface(
                        color = JungleObsidian.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = hud.activeBiome.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedMoss,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Right: Sound quick toggle + Pause button
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(JungleObsidian.copy(alpha = 0.72f))
                        .border(1.dp, JungleCardBorder, CircleShape)
                        .testTag("hud_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = if (soundEnabled) IvorySand else MutedMoss
                    )
                }

                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(JungleObsidian.copy(alpha = 0.78f))
                        .border(1.dp, TempleGold.copy(alpha = 0.65f), CircleShape)
                        .testTag("hud_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = stringResource(R.string.cd_pause_button),
                        tint = TempleGold
                    )
                }
            }
        }

        // Active Power-Up Timers on Left Edge
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(top = 48.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val pu = hud.powerUps
            if (pu.magnetRemaining > 0f) {
                PowerUpPill(Icons.Default.TouchApp, "Magnet", pu.magnetRemaining, pu.magnetTotal, WaterfallCyan)
            }
            if (pu.shieldRemaining > 0f) {
                PowerUpPill(Icons.Default.Shield, "Shield", pu.shieldRemaining, pu.shieldTotal, EmeraldGlow)
            }
            if (pu.boostRemaining > 0f) {
                PowerUpPill(Icons.Default.Bolt, "Boost", pu.boostRemaining, pu.boostTotal, SunAmber)
            }
            if (pu.multiplierRemaining > 0f) {
                PowerUpPill(Icons.Default.Stars, "2x Coins", pu.multiplierRemaining, pu.multiplierTotal, MysticViolet)
            }
        }

        // Swipe tutorial hint at start of run
        AnimatedVisibility(
            visible = hud.showSwipeHint,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
        ) {
            Surface(
                color = JungleObsidian.copy(alpha = 0.78f),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, TempleGold.copy(alpha = 0.4f))
            ) {
                Text(
                    text = stringResource(R.string.hud_swipe_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = IvorySand,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        // Shield impact warning flash
        AnimatedVisibility(
            visible = hud.stumbledWarning,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 74.dp)
        ) {
            Surface(
                color = EmeraldGlow.copy(alpha = 0.22f),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldGlow)
            ) {
                Text(
                    text = "SHIELD SAVED YOU!",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldGlow,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun PowerUpPill(
    icon: ImageVector,
    label: String,
    remaining: Float,
    total: Float,
    accent: Color
) {
    val fraction = (remaining / total.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
    Surface(
        color = JungleObsidian.copy(alpha = 0.78f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .width(126.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = IvorySand)
                }
                Text("${remaining.toInt() + 1}s", style = MaterialTheme.typography.labelSmall, color = accent)
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = JungleSurfaceVariant
            )
        }
    }
}

@Composable
fun PauseOverlay(
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JungleObsidian.copy(alpha = 0.76f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .background(JungleSurface, RoundedCornerShape(24.dp))
                .border(1.5.dp, TempleGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.pause_title),
                style = MaterialTheme.typography.headlineLarge,
                color = TempleGold
            )
            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pause_resume_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = JungleObsidian)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.pause_resume), style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_restart_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = TempleGold)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.pause_restart), color = IvorySand)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_sound_button")
                ) {
                    Text(if (soundEnabled) "SFX: ON" else "SFX: OFF", color = if (soundEnabled) EmeraldGlow else MutedMoss)
                }
                OutlinedButton(
                    onClick = onToggleMusic,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_music_button")
                ) {
                    Text(if (musicEnabled) "Music: ON" else "Music: OFF", color = if (musicEnabled) EmeraldGlow else MutedMoss)
                }
            }

            OutlinedButton(
                onClick = onMainMenu,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_main_menu_button")
            ) {
                Icon(Icons.Default.Home, contentDescription = null, tint = MutedMoss)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.pause_main_menu), color = MutedMoss)
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    summary: RunSummary,
    bestScore: Int,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        JungleObsidian.copy(alpha = 0.80f),
                        JungleObsidian.copy(alpha = 0.94f)
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .background(JungleSurface, RoundedCornerShape(28.dp))
                .border(1.5.dp, TempleGold.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (summary.isNewHighScore) {
                Surface(
                    color = TempleGold,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = JungleObsidian, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.game_over_new_best),
                            style = MaterialTheme.typography.labelLarge,
                            color = JungleObsidian
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(
                text = stringResource(R.string.game_over_title),
                style = MaterialTheme.typography.headlineLarge,
                color = if (summary.isNewHighScore) TempleGold else TorchCrimson,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(label = "SCORE", value = summary.score.toString(), accent = IvorySand, modifier = Modifier.weight(1f))
                StatCard(label = "DISTANCE", value = "${summary.distanceMeters}m", accent = EmeraldGlow, modifier = Modifier.weight(1f))
                StatCard(label = "COINS", value = "+${summary.coinsEarned}", accent = TempleGold, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "ALL-TIME BEST: $bestScore  •  DODGED: ${summary.obstacleDodgeCount}",
                style = MaterialTheme.typography.labelMedium,
                color = MutedMoss
            )

            if (summary.unlockedAchievementTitles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = EmeraldGlow.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("RELIC UNLOCKED!", style = MaterialTheme.typography.labelLarge, color = EmeraldGlow)
                        summary.unlockedAchievementTitles.forEach { title ->
                            Text(title, style = MaterialTheme.typography.bodyMedium, color = IvorySand)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("game_over_restart_button"),
                colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = JungleObsidian)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.game_over_restart), style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onMainMenu,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("game_over_menu_button")
            ) {
                Icon(Icons.Default.Home, contentDescription = null, tint = IvorySand)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.game_over_menu), color = IvorySand)
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(JungleSurfaceVariant, RoundedCornerShape(16.dp))
            .border(1.dp, JungleCardBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedMoss)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
    }
}
