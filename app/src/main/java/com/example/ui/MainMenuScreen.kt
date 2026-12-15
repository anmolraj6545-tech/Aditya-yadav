package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AchievementEntity
import com.example.data.GameRepository
import com.example.model.ExplorerCharacter
import com.example.model.JungleBiome
import com.example.model.NavTab
import com.example.model.PowerUpType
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
import com.example.ui.theme.WaterfallCyan
import com.example.viewmodel.MainUiState

@Composable
fun MainMenuOverlay(
    state: MainUiState,
    onSelectTab: (NavTab) -> Unit,
    onPlayClick: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSound: () -> Unit,
    onCharacterClick: (ExplorerCharacter) -> Unit,
    onBiomeClick: (JungleBiome) -> Unit,
    onUpgradeClick: (PowerUpType) -> Unit,
    onClaimAchievement: (AchievementEntity) -> Unit
) {
    val claimableAchievementsCount = state.achievements.count { !it.isClaimed && it.progress >= it.target }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle gradient scrim over live 3D background preview when on Home, deeper scrim on sub-tabs
        val bgAlpha = if (state.currentTab == NavTab.HOME) 0.42f else 0.86f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            JungleObsidian.copy(alpha = bgAlpha + 0.25f),
                            JungleObsidian.copy(alpha = bgAlpha * 0.7f),
                            JungleObsidian.copy(alpha = (bgAlpha + 0.40f).coerceAtMost(0.95f))
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                MenuTopBar(
                    coins = state.prefs.totalCoins,
                    highScore = state.prefs.highScore,
                    soundEnabled = state.prefs.soundEnabled,
                    isDailyClaimable = state.isDailyClaimable,
                    onToggleSound = onToggleSound,
                    onOpenDaily = onOpenDaily,
                    onOpenSettings = onOpenSettings
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = JungleSurface.copy(alpha = 0.96f),
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    val navItems = listOf(
                        Triple(NavTab.HOME, "Temple", Pair(Icons.Filled.Home, Icons.Outlined.Home)),
                        Triple(NavTab.CHARACTERS, "Explorers", Pair(Icons.Filled.Person, Icons.Outlined.Person)),
                        Triple(NavTab.SHOP, "Shop", Pair(Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag)),
                        Triple(NavTab.ACHIEVEMENTS, "Relics", Pair(Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents))
                    )
                    navItems.forEach { (tab, label, icons) ->
                        val selected = state.currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            icon = {
                                val iconVec = if (selected) icons.first else icons.second
                                if (tab == NavTab.ACHIEVEMENTS && claimableAchievementsCount > 0) {
                                    BadgedBox(badge = {
                                        Badge(containerColor = EmeraldGlow, contentColor = JungleObsidian) {
                                            Text(claimableAchievementsCount.toString())
                                        }
                                    }) {
                                        Icon(iconVec, contentDescription = label)
                                    }
                                } else {
                                    Icon(iconVec, contentDescription = label)
                                }
                            },
                            label = {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = JungleObsidian,
                                selectedTextColor = TempleGold,
                                indicatorColor = TempleGold,
                                unselectedIconColor = MutedMoss,
                                unselectedTextColor = MutedMoss
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                ) {
                    when (state.currentTab) {
                        NavTab.HOME -> HomeTabContent(
                            state = state,
                            onPlayClick = onPlayClick,
                            onOpenShop = { onSelectTab(NavTab.SHOP) },
                            onOpenCharacters = { onSelectTab(NavTab.CHARACTERS) }
                        )
                        NavTab.CHARACTERS -> CharactersTabContent(
                            state = state,
                            onCharacterClick = onCharacterClick
                        )
                        NavTab.SHOP -> ShopTabContent(
                            state = state,
                            onUpgradeClick = onUpgradeClick,
                            onBiomeClick = onBiomeClick
                        )
                        NavTab.ACHIEVEMENTS -> AchievementsTabContent(
                            achievements = state.achievements,
                            onClaim = onClaimAchievement
                        )
                    }

                    // Transient status toast banner
                    AnimatedVisibility(
                        visible = state.statusBanner != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    ) {
                        Surface(
                            color = JungleSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TempleGold)
                        ) {
                            Text(
                                text = state.statusBanner.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = TempleGold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTopBar(
    coins: Int,
    highScore: Int,
    soundEnabled: Boolean,
    isDailyClaimable: Boolean,
    onToggleSound: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = JungleSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, TempleGold.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TempleGold, modifier = Modifier.size(18.dp))
                    Text(coins.toString(), style = MaterialTheme.typography.labelMedium, color = TempleGold, modifier = Modifier.testTag("menu_coins_balance"))
                }
            }

            Surface(
                color = JungleSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, JungleCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(18.dp))
                    Text("BEST $highScore", style = MaterialTheme.typography.labelMedium, color = IvorySand, modifier = Modifier.testTag("menu_high_score"))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
                onClick = onOpenDaily,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(JungleSurface.copy(alpha = 0.88f))
                    .border(1.dp, if (isDailyClaimable) TempleGold else JungleCardBorder, CircleShape)
                    .testTag("menu_daily_button")
            ) {
                BadgedBox(badge = {
                    if (isDailyClaimable) {
                        Badge(containerColor = EmeraldGlow)
                    }
                }) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = stringResource(R.string.menu_daily), tint = TempleGold)
                }
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(JungleSurface.copy(alpha = 0.88f))
                    .border(1.dp, JungleCardBorder, CircleShape)
                    .testTag("menu_sound_button")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = stringResource(R.string.cd_sound_toggle),
                    tint = if (soundEnabled) IvorySand else MutedMoss
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(JungleSurface.copy(alpha = 0.88f))
                    .border(1.dp, JungleCardBorder, CircleShape)
                    .testTag("menu_settings_button")
            ) {
                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.cd_settings_button), tint = IvorySand)
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    state: MainUiState,
    onPlayClick: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenCharacters: () -> Unit
) {
    val activeChar = ExplorerCharacter.fromId(state.prefs.selectedCharacterId)
    val activeBiome = JungleBiome.fromId(state.prefs.selectedBiomeId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Brand Logo Header
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_temple_emblem_1797171442720),
                    contentDescription = stringResource(R.string.cd_game_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, TempleGold, CircleShape)
                )
                Column {
                    Text(
                        text = "JUNGLE ESCAPE",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TempleGold
                    )
                    Text(
                        text = "3D ANCIENT TEMPLE RUNNER",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldGlow
                    )
                }
            }
        }

        // Bottom Hero Controls Dock (leaves middle open for the live 3D runner preview!)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = JungleSurface.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JungleCardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenCharacters() }
                        .testTag("home_character_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(activeChar.primaryR, activeChar.primaryG, activeChar.primaryB))
                                .border(1.5.dp, Color(activeChar.secondaryR, activeChar.secondaryG, activeChar.secondaryB), CircleShape)
                        )
                        Column {
                            Text("EXPLORER", style = MaterialTheme.typography.labelSmall, color = MutedMoss)
                            Text(activeChar.displayName, style = MaterialTheme.typography.titleMedium, color = IvorySand, maxLines = 1)
                        }
                    }
                }

                Surface(
                    color = JungleSurface.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JungleCardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenShop() }
                        .testTag("home_biome_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Forest, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(28.dp))
                        Column {
                            Text("REALM", style = MaterialTheme.typography.labelSmall, color = MutedMoss)
                            Text(activeBiome.title, style = MaterialTheme.typography.titleMedium, color = IvorySand, maxLines = 1)
                        }
                    }
                }
            }

            if (state.topRuns.isNotEmpty()) {
                val best = state.topRuns.first()
                Surface(
                    color = JungleSurface.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TOP RUN: ${best.score} pts • ${best.distanceMeters}m", style = MaterialTheme.typography.labelMedium, color = MutedMoss)
                        Text("TOTAL RUNS: ${state.prefs.totalRuns}", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow)
                    }
                }
            }

            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("play_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = JungleObsidian)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.cd_play_button), modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.menu_play), style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

@Composable
private fun CharactersTabContent(
    state: MainUiState,
    onCharacterClick: (ExplorerCharacter) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Choose Your Explorer", style = MaterialTheme.typography.headlineMedium, color = TempleGold)
            Text("Each adventurer brings unique temple skills and custom 3D gear.", style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
        }
        items(ExplorerCharacter.entries) { character ->
            val unlocked = character.id in state.unlockedCharacterIds
            val selected = character.id == state.prefs.selectedCharacterId
            Card(
                colors = CardDefaults.cardColors(containerColor = JungleSurface),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    if (selected) TempleGold else JungleCardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCharacterClick(character) }
                    .testTag("character_card_${character.id}")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(character.primaryR, character.primaryG, character.primaryB))
                            .border(2.dp, Color(character.secondaryR, character.secondaryG, character.secondaryB), CircleShape)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = IvorySand, modifier = Modifier.size(30.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(character.displayName, style = MaterialTheme.typography.titleLarge, color = IvorySand)
                        Text(character.role, style = MaterialTheme.typography.labelMedium, color = EmeraldGlow)
                        Spacer(Modifier.height(4.dp))
                        Text(character.perkDescription, style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
                    }

                    when {
                        selected -> Surface(color = TempleGold, shape = RoundedCornerShape(12.dp)) {
                            Text("EQUIPPED", style = MaterialTheme.typography.labelSmall, color = JungleObsidian, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                        unlocked -> Surface(color = JungleSurfaceVariant, shape = RoundedCornerShape(12.dp)) {
                            Text("SELECT", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                        else -> Surface(color = TempleGold.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, TempleGold)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = TempleGold, modifier = Modifier.size(14.dp))
                                Text("${character.unlockCost}", style = MaterialTheme.typography.labelMedium, color = TempleGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTabContent(
    state: MainUiState,
    onUpgradeClick: (PowerUpType) -> Unit,
    onBiomeClick: (JungleBiome) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Power-Up Upgrades", style = MaterialTheme.typography.headlineMedium, color = TempleGold)
            Text("Extend power-up durations inside the 3D jungle.", style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
        }

        items(PowerUpType.entries) { type ->
            val level = state.upgradeLevels[type] ?: 1
            val isMax = level >= 5
            val cost = GameRepository.upgradeCostForLevel(level)
            val accent = when (type) {
                PowerUpType.MAGNET -> WaterfallCyan
                PowerUpType.SHIELD -> EmeraldGlow
                PowerUpType.SPEED_BOOST -> SunAmber
                PowerUpType.COIN_MULTIPLIER -> MysticViolet
            }
            val icon = when (type) {
                PowerUpType.MAGNET -> Icons.Default.TouchApp
                PowerUpType.SHIELD -> Icons.Default.Shield
                PowerUpType.SPEED_BOOST -> Icons.Default.Bolt
                PowerUpType.COIN_MULTIPLIER -> Icons.Default.Stars
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = JungleSurface),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, JungleCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.16f))
                    ) {
                        Icon(icon, contentDescription = null, tint = accent)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("${type.displayName} (Lv $level/5)", style = MaterialTheme.typography.titleMedium, color = IvorySand)
                        Text(type.description, style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { level / 5f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = JungleSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { onUpgradeClick(type) },
                        enabled = !isMax && state.prefs.totalCoins >= cost,
                        colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = JungleObsidian),
                        modifier = Modifier.testTag("upgrade_${type.name.lowercase()}")
                    ) {
                        Text(if (isMax) "MAX" else "$cost", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("3D Jungle Realms", style = MaterialTheme.typography.headlineMedium, color = TempleGold)
            Text("Start your escape in a different 3D jungle biome.", style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
        }

        items(JungleBiome.entries) { biome ->
            val unlocked = biome.id in state.unlockedBiomeIds
            val selected = biome.id == state.prefs.selectedBiomeId
            Card(
                colors = CardDefaults.cardColors(containerColor = JungleSurface),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    if (selected) EmeraldGlow else JungleCardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onBiomeClick(biome) }
                    .testTag("biome_card_${biome.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(biome.accentR, biome.accentG, biome.accentB).copy(alpha = 0.28f))
                    ) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = IvorySand)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(biome.title, style = MaterialTheme.typography.titleMedium, color = IvorySand)
                        Text(biome.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
                    }
                    when {
                        selected -> Text("ACTIVE", style = MaterialTheme.typography.labelMedium, color = EmeraldGlow)
                        unlocked -> Text("SELECT", style = MaterialTheme.typography.labelMedium, color = TempleGold)
                        else -> Text("${biome.unlockCost} COINS", style = MaterialTheme.typography.labelMedium, color = TempleGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsTabContent(
    achievements: List<AchievementEntity>,
    onClaim: (AchievementEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Ancient Relics & Trophies", style = MaterialTheme.typography.headlineMedium, color = TempleGold)
            Text("Complete jungle challenges to claim bonus gold.", style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
        }

        items(achievements, key = { it.id }) { ach ->
            val completed = ach.progress >= ach.target
            val frac = (ach.progress.toFloat() / ach.target.coerceAtLeast(1)).coerceIn(0f, 1f)
            Card(
                colors = CardDefaults.cardColors(containerColor = JungleSurface),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (completed && !ach.isClaimed) EmeraldGlow else JungleCardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (ach.isClaimed) Icons.Default.CheckCircle else Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = when {
                            ach.isClaimed -> EmeraldGlow
                            completed -> TempleGold
                            else -> MutedMoss
                        },
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ach.title, style = MaterialTheme.typography.titleMedium, color = IvorySand)
                        Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = MutedMoss)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (completed) EmeraldGlow else TempleGold,
                            trackColor = JungleSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("${ach.progress} / ${ach.target}", style = MaterialTheme.typography.labelSmall, color = MutedMoss)
                    }

                    when {
                        ach.isClaimed -> Text("CLAIMED", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow)
                        completed -> Button(
                            onClick = { onClaim(ach) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = JungleObsidian),
                            modifier = Modifier.testTag("claim_ach_${ach.id}")
                        ) {
                            Text("+${ach.rewardCoins}", style = MaterialTheme.typography.labelMedium)
                        }
                        else -> Text("+${ach.rewardCoins}", style = MaterialTheme.typography.labelMedium, color = TempleGold)
                    }
                }
            }
        }
    }
}
