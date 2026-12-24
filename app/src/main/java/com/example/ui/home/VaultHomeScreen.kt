package com.example.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LevelProgress
import com.example.data.model.PlayerProfile
import com.example.data.model.UiState
import com.example.game.engine.EscapeLevelGenerator
import com.example.game.model.WingId
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.BurnishedGoldContainer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSolved
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateMutedText
import com.example.viewmodel.LevelFilter

@Composable
fun VaultHomeScreen(
    profileState: UiState<PlayerProfile>,
    levelProgressMap: Map<Int, LevelProgress>,
    selectedWing: WingId,
    levelFilter: LevelFilter,
    canClaimDaily: Boolean,
    bannerMessage: String?,
    onClearBanner: () -> Unit,
    onSelectWing: (WingId) -> Unit,
    onSelectFilter: (LevelFilter) -> Unit,
    onClaimDaily: () -> Unit,
    onEnterLevel: (Int) -> Unit,
    onSignOut: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            snackbarHostState.showSnackbar(bannerMessage)
            onClearBanner()
        }
    }

    Scaffold(
        containerColor = ObsidianDeep,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when (profileState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BurnishedGold)
                        Spacer(Modifier.height(12.dp))
                        Text("Unlocking your Vault Ledger...", color = SlateMutedText)
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Vault Sync Interrupted",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrimsonAlert,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(profileState.message, color = SlateMutedText)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onSignOut) { Text("Sign Out & Retry") }
                    }
                }
            }

            is UiState.Success -> {
                val profile = profileState.data
                val highestUnlocked = profile.highestUnlockedLevel.toInt().coerceIn(1, 200)
                val activeLevel = profile.currentLevel.toInt().coerceIn(1, highestUnlocked)

                val wingLevels = remember(selectedWing, levelFilter, levelProgressMap) {
                    selectedWing.levelRange.toList().filter { num ->
                        val completed = levelProgressMap[num]?.completed == true
                        when (levelFilter) {
                            LevelFilter.ALL -> true
                            LevelFilter.UNSOLVED -> !completed
                            LevelFilter.COMPLETED -> completed
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Top Header Bar
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name).uppercase(),
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = BurnishedGoldBright,
                                    )
                                    Text(
                                        text = "Detective ${profile.displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMutedText,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    // Hint Token Pill
                                    Surface(
                                        color = BurnishedGoldContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Lightbulb,
                                                contentDescription = "Hint tokens",
                                                tint = AmberGlow,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${profile.hintTokens}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = BurnishedGoldBright,
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { showProfileDialog = true },
                                        modifier = Modifier.testTag("profile_menu_button"),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianSurfaceHigh)
                                                .border(1.dp, BurnishedGold, CircleShape),
                                        ) {
                                            Icon(
                                                Icons.Default.Person,
                                                contentDescription = "Detective profile and sign out",
                                                tint = BurnishedGoldBright,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Hero Continue Vault Card
                        item {
                            val nextLevelObj = remember(activeLevel) { EscapeLevelGenerator.getLevel(activeLevel) }
                            val savedCheckpoint = levelProgressMap[activeLevel]?.unlockedStageIndex?.toInt() ?: 0

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Image(
                                        painter = painterResource(id = nextLevelObj.wing.bannerRes),
                                        contentDescription = nextLevelObj.roomTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        ObsidianDeep.copy(alpha = 0.48f),
                                                        ObsidianDeep.copy(alpha = 0.90f),
                                                    ),
                                                ),
                                            ),
                                    )
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "WING ${nextLevelObj.wing.index + 1} • ${nextLevelObj.wing.difficultyLabel.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BurnishedGoldBright,
                                            )
                                            Text(
                                                text = "${nextLevelObj.stages.size} STAGES",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberGlow,
                                            )
                                        }
                                        Text(
                                            text = nextLevelObj.roomTitle,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = ParchmentText,
                                        )
                                        Text(
                                            text = nextLevelObj.roomLore,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        // Campaign progress bar
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = "Escaped: ${profile.totalCompletedLevels} / 200",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ParchmentText,
                                                )
                                                Text(
                                                    text = "★ ${profile.totalStars} / 600",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BurnishedGoldBright,
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { (profile.totalCompletedLevels.toFloat() / 200f).coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                color = BurnishedGold,
                                                trackColor = ObsidianSurfaceHigh,
                                            )
                                        }

                                        Button(
                                            onClick = { onEnterLevel(activeLevel) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("continue_vault_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = BurnishedGold,
                                                contentColor = ObsidianDeep,
                                            ),
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            val label = if (savedCheckpoint > 0 && levelProgressMap[activeLevel]?.completed != true) {
                                                "Resume Vault #$activeLevel (Stage ${savedCheckpoint + 1})"
                                            } else {
                                                "${stringResource(R.string.home_continue_vault)} #$activeLevel"
                                            }
                                            Text(label, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }

                        // Daily Cipher Supply Card
                        item {
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (canClaimDaily) EmeraldSolved.copy(alpha = 0.7f) else ObsidianOutline,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (canClaimDaily) EmeraldContainer else ObsidianSurfaceHigh),
                                        ) {
                                            Icon(
                                                Icons.Default.CardGiftcard,
                                                contentDescription = null,
                                                tint = if (canClaimDaily) EmeraldSolved else SlateMutedText,
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = stringResource(R.string.home_daily_supply),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = ParchmentText,
                                            )
                                            Text(
                                                text = "Day ${profile.dailyStreak} streak • Free hint tokens every day",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateMutedText,
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = onClaimDaily,
                                        enabled = canClaimDaily,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("claim_daily_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldSolved,
                                            contentColor = ObsidianDeep,
                                        ),
                                    ) {
                                        Text(
                                            text = if (canClaimDaily) {
                                                stringResource(R.string.home_claim_tokens)
                                            } else {
                                                stringResource(R.string.home_claimed)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }

                        // 8-Wing Atlas Selector Header
                        item {
                            Text(
                                text = "VAULT ATLAS • 8 WINGS (200 ROOMS)",
                                style = MaterialTheme.typography.labelMedium,
                                color = BurnishedGold,
                            )
                        }

                        item {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(WingId.entries) { wing ->
                                    val isSelected = wing == selectedWing
                                    val completedInWing = wing.levelRange.count { levelProgressMap[it]?.completed == true }
                                    val wingUnlocked = highestUnlocked >= wing.levelRange.first
                                    WingCard(
                                        wing = wing,
                                        selected = isSelected,
                                        completedCount = completedInWing,
                                        unlocked = wingUnlocked,
                                        onClick = { onSelectWing(wing) },
                                    )
                                }
                            }
                        }

                        // Selected Wing Banner + Filter Chips
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedWing.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = ParchmentText,
                                        )
                                        Text(
                                            text = selectedWing.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMutedText,
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LevelFilter.entries.forEach { filter ->
                                        val label = when (filter) {
                                            LevelFilter.ALL -> "All (${selectedWing.levelRange.first}–${selectedWing.levelRange.last})"
                                            LevelFilter.UNSOLVED -> "Unsolved"
                                            LevelFilter.COMPLETED -> "Escaped"
                                        }
                                        FilterChip(
                                            selected = levelFilter == filter,
                                            onClick = { onSelectFilter(filter) },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = BurnishedGoldContainer,
                                                selectedLabelColor = BurnishedGoldBright,
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("filter_${filter.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        }

                        // 25-Level Grid for Selected Wing (chunked into 5-column rows)
                        if (wingLevels.isEmpty()) {
                            item {
                                Surface(
                                    color = ObsidianCard,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "No chambers match this filter in ${selectedWing.title}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateMutedText,
                                        modifier = Modifier.padding(18.dp),
                                    )
                                }
                            }
                        } else {
                            items(wingLevels.chunked(5)) { rowLevels ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    rowLevels.forEach { levelNum ->
                                        val record = levelProgressMap[levelNum]
                                        val isUnlocked = levelNum <= highestUnlocked
                                        val isBoss = EscapeLevelGenerator.isBossLevel(levelNum)
                                        val stageCount = EscapeLevelGenerator.getStageCountForLevel(levelNum)
                                        LevelTile(
                                            levelNumber = levelNum,
                                            stageCount = stageCount,
                                            stars = record?.stars?.toInt() ?: 0,
                                            completed = record?.completed == true,
                                            unlocked = isUnlocked,
                                            isBoss = isBoss,
                                            isCurrent = levelNum == activeLevel,
                                            onClick = {
                                                if (isUnlocked) {
                                                    onEnterLevel(levelNum)
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(5 - rowLevels.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }

                if (showProfileDialog) {
                    AlertDialog(
                        onDismissRequest = { showProfileDialog = false },
                        containerColor = ObsidianSurface,
                        title = {
                            Text(
                                text = "Detective Dossier",
                                style = MaterialTheme.typography.headlineMedium,
                                color = BurnishedGoldBright,
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Agent: ${profile.displayName}", color = ParchmentText)
                                Text("Vaults Escaped: ${profile.totalCompletedLevels} / 200", color = SlateMutedText)
                                Text("Total Stars: ${profile.totalStars} / 600", color = SlateMutedText)
                                Text("Hint Tokens: ${profile.hintTokens}", color = SlateMutedText)
                                Text("Daily Streak: ${profile.dailyStreak} days", color = SlateMutedText)
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showProfileDialog = false
                                    onSignOut()
                                },
                                modifier = Modifier.testTag("sign_out_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonAlert)
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out", color = CrimsonAlert)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showProfileDialog = false }) {
                                Text("Close", color = BurnishedGold)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WingCard(
    wing: WingId,
    selected: Boolean,
    completedCount: Int,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) BurnishedGold else ObsidianOutline,
        ),
        modifier = Modifier
            .width(172.dp)
            .height(112.dp)
            .testTag("wing_card_${wing.index}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = wing.bannerRes),
                contentDescription = wing.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianDeep.copy(alpha = 0.45f),
                                ObsidianDeep.copy(alpha = 0.90f),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${wing.levelRange.first}–${wing.levelRange.last}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = wing.accentColor,
                    )
                    if (!unlocked) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "Locked wing",
                            tint = SlateMutedText,
                            modifier = Modifier.size(14.dp),
                        )
                    } else if (completedCount == 25) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Completed wing",
                            tint = EmeraldSolved,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = wing.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = ParchmentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$completedCount/25 • ${wing.difficultyLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMutedText,
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelTile(
    levelNumber: Int,
    stageCount: Int,
    stars: Int,
    completed: Boolean,
    unlocked: Boolean,
    isBoss: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isCurrent -> BurnishedGoldContainer
        completed -> EmeraldContainer.copy(alpha = 0.65f)
        unlocked -> ObsidianCard
        else -> ObsidianSurface.copy(alpha = 0.55f)
    }
    val borderColor = when {
        isCurrent -> BurnishedGoldBright
        isBoss && unlocked -> AmberGlow
        completed -> EmeraldSolved.copy(alpha = 0.65f)
        unlocked -> ObsidianOutline
        else -> ObsidianOutline.copy(alpha = 0.35f)
    }

    Surface(
        onClick = onClick,
        enabled = unlocked,
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isCurrent || isBoss) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(74.dp)
            .testTag("level_tile_$levelNumber"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp),
        ) {
            if (!unlocked) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = "Vault $levelNumber locked",
                    tint = SlateMutedText.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$levelNumber",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    color = SlateMutedText.copy(alpha = 0.6f),
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isBoss) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = "Boss Vault",
                            tint = AmberGlow,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    Text(
                        text = "$levelNumber",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) BurnishedGoldBright else ParchmentText,
                    )
                }
                Text(
                    text = "${stageCount}stg",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = SlateMutedText,
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = if (s <= stars) Icons.Default.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (s <= stars) BurnishedGoldBright else SlateMutedText.copy(alpha = 0.35f),
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
        }
    }
}
