package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DAILY_REWARD_TIERS
import com.example.model.GraphicsQuality
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.IvorySand
import com.example.ui.theme.JungleCardBorder
import com.example.ui.theme.JungleObsidian
import com.example.ui.theme.JungleSurface
import com.example.ui.theme.JungleSurfaceVariant
import com.example.ui.theme.MutedMoss
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TorchCrimson

@Composable
fun DailyRewardsDialog(
    currentStreak: Int,
    isClaimable: Boolean,
    lastClaimedCoins: Int?,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JungleSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = TempleGold)
                Text("Temple Daily Gifts", style = MaterialTheme.typography.headlineMedium, color = TempleGold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (lastClaimedCoins != null) {
                        "Claimed +$lastClaimedCoins Gold Coins! Return tomorrow to grow your streak."
                    } else if (isClaimable) {
                        "Your daily jungle chest is ready to open!"
                    } else {
                        "Today's chest already claimed. Streak: Day $currentStreak / 7."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (lastClaimedCoins != null) EmeraldGlow else IvorySand
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(240.dp)
                ) {
                    items(DAILY_REWARD_TIERS) { tier ->
                        val claimed = tier.day <= currentStreak && !isClaimable || (isClaimable && tier.day <= currentStreak)
                        val isNext = isClaimable && tier.day == (currentStreak % 7) + 1
                        Surface(
                            color = when {
                                isNext -> TempleGold.copy(alpha = 0.18f)
                                claimed -> EmeraldGlow.copy(alpha = 0.10f)
                                else -> JungleSurfaceVariant
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                when {
                                    isNext -> TempleGold
                                    claimed -> EmeraldGlow.copy(alpha = 0.5f)
                                    else -> JungleCardBorder
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(tier.label, style = MaterialTheme.typography.labelSmall, color = MutedMoss)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (claimed && !isNext) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TempleGold, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text("${tier.coinReward}", style = MaterialTheme.typography.titleMedium, color = IvorySand)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isClaimable) {
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = JungleObsidian),
                    modifier = Modifier.testTag("claim_daily_reward_button")
                ) {
                    Text("CLAIM GIFT", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("CLOSE", color = TempleGold)
                }
            }
        },
        dismissButton = {
            if (isClaimable) {
                TextButton(onClick = onDismiss) {
                    Text("LATER", color = MutedMoss)
                }
            }
        }
    )
}

@Composable
fun SettingsDialog(
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    graphicsQuality: GraphicsQuality,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JungleSurface,
        title = {
            Text("Temple Settings", style = MaterialTheme.typography.headlineMedium, color = TempleGold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Sound Effects", style = MaterialTheme.typography.titleMedium, color = IvorySand)
                        Text("Footsteps, coins, jump & impacts", style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        modifier = Modifier.testTag("settings_sound_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Jungle Music", style = MaterialTheme.typography.titleMedium, color = IvorySand)
                        Text("Tribal marimba soundtrack", style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
                    }
                    Switch(
                        checked = musicEnabled,
                        onCheckedChange = { onToggleMusic() },
                        modifier = Modifier.testTag("settings_music_switch")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Graphics & Battery", style = MaterialTheme.typography.titleMedium, color = IvorySand)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GraphicsQuality.entries.forEach { quality ->
                            val selected = quality == graphicsQuality
                            OutlinedButton(
                                onClick = { onSelectGraphicsQuality(quality) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quality_${quality.name}"),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) EmeraldGlow.copy(alpha = 0.2f) else JungleSurfaceVariant
                                )
                            ) {
                                Text(
                                    text = if (quality == GraphicsQuality.HIGH) "High 60FPS" else "Eco Saver",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) EmeraldGlow else IvorySand
                                )
                            }
                        }
                    }
                }

                if (!confirmReset) {
                    TextButton(
                        onClick = { confirmReset = true },
                        modifier = Modifier.testTag("settings_reset_trigger")
                    ) {
                        Text("Reset Local Progress", color = TorchCrimson)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TorchCrimson.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .border(1.dp, TorchCrimson.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Erase scores & unlocks?", style = MaterialTheme.typography.bodyMedium, color = IvorySand)
                        Button(
                            onClick = onResetProgress,
                            colors = ButtonDefaults.buttonColors(containerColor = TorchCrimson, contentColor = IvorySand),
                            modifier = Modifier.testTag("settings_reset_confirm")
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = JungleObsidian)
            ) {
                Text("DONE", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
