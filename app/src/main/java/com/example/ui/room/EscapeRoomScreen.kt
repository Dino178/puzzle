package com.example.ui.room

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DetectiveNote
import com.example.game.model.HotspotKind
import com.example.game.model.InventoryItem
import com.example.game.model.ItemIconKind
import com.example.game.model.RoomHotspot
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.BurnishedGoldContainer
import com.example.ui.theme.CyanHolo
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
import com.example.ui.theme.UltravioletClue
import com.example.ui.theme.UltravioletContainer
import com.example.viewmodel.ActiveRoomSession
import kotlin.math.roundToInt

@Composable
fun EscapeRoomScreen(
    session: ActiveRoomSession,
    hintTokens: Long,
    notes: List<DetectiveNote>,
    onExitRoom: () -> Unit,
    onHotspotTap: (RoomHotspot) -> Unit,
    onApplyToolToActiveHotspot: () -> Unit,
    onSelectInventoryItem: (String) -> Unit,
    onDismissHotspot: () -> Unit,
    onOpenLock: () -> Unit,
    onDismissLock: () -> Unit,
    onOpenHints: () -> Unit,
    onDismissHints: () -> Unit,
    onRevealNextHint: () -> Unit,
    onOpenJournal: () -> Unit,
    onDismissJournal: () -> Unit,
    onAddNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onDismissStageBanner: () -> Unit,
    onSubmitKeypad: (String) -> Unit,
    onSubmitDial: (List<Int>) -> Unit,
    onSubmitCircuit: (List<Boolean>) -> Unit,
    onSubmitSequence: (List<Int>) -> Unit,
    onSubmitFrequency: (List<Int>) -> Unit,
    onSubmitCipher: (String) -> Unit,
    onNextLevel: () -> Unit,
) {
    BackHandler {
        when {
            session.showLockDialog -> onDismissLock()
            session.activeHotspotId != null -> onDismissHotspot()
            session.showHintSheet -> onDismissHints()
            session.showJournalSheet -> onDismissJournal()
            else -> onExitRoom()
        }
    }

    val stage = session.currentStage
    val wing = session.level.wing

    Scaffold(
        containerColor = ObsidianDeep,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onExitRoom,
                        modifier = Modifier.testTag("room_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Return to Vault Atlas",
                            tint = ParchmentText,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VAULT #${session.level.levelNumber} • ${wing.title.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = wing.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = session.level.roomTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Live Timer pill
                    Surface(
                        color = ObsidianDeep,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                Icons.Default.AccessTime,
                                contentDescription = "Elapsed time",
                                tint = SlateMutedText,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = formatTimer(session.elapsedSeconds),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = ParchmentText,
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenJournal,
                        modifier = Modifier.testTag("room_journal_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Open Detective Journal and Field Guide",
                            tint = CyanHolo,
                        )
                    }

                    // Hint button with token badge (48dp touch target)
                    Box(contentAlignment = Alignment.TopEnd) {
                        IconButton(
                            onClick = onOpenHints,
                            modifier = Modifier.testTag("room_hint_button"),
                        ) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = "Open hints ($hintTokens tokens available)",
                                tint = AmberGlow,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(top = 4.dp, end = 4.dp)
                                .background(BurnishedGold, RoundedCornerShape(8.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "$hintTokens",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianDeep,
                            )
                        }
                    }
                }

                // Multi-stage progress stepper bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "STAGE ${session.currentStageIndex + 1}/${session.level.stages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGoldBright,
                    )
                    session.level.stages.indices.forEach { idx ->
                        val color = when {
                            idx < session.currentStageIndex -> EmeraldSolved
                            idx == session.currentStageIndex -> BurnishedGold
                            else -> ObsidianOutline
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color),
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Inventory & Stage Lock Dock (respects bottom gesture insets!)
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Inventory strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "TOOLS:",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMutedText,
                        )
                        if (session.collectedItems.isEmpty()) {
                            Text(
                                text = stringResource(R.string.room_inventory_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMutedText,
                            )
                        } else {
                            session.collectedItems.forEach { item ->
                                val equipped = session.equippedItemId == item.id
                                InventoryChip(
                                    item = item,
                                    equipped = equipped,
                                    onClick = { onSelectInventoryItem(item.id) },
                                )
                            }
                        }
                    }

                    // Primary quick-access action row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = ObsidianDeep,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .height(48.dp)
                                .weight(0.42f),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = "Clues: ${session.discoveredClues.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (session.discoveredClues.isNotEmpty()) BurnishedGoldBright else SlateMutedText,
                                )
                            }
                        }
                        Button(
                            onClick = onOpenLock,
                            modifier = Modifier
                                .weight(0.58f)
                                .height(48.dp)
                                .testTag("open_stage_lock_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BurnishedGold,
                                contentColor = ObsidianDeep,
                            ),
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.room_open_lock),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
            ) {
                // Stage Objective Ribbon
                Surface(
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = stage.stageTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stage.objectiveSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentText,
                        )
                    }
                }

                // Stage transition / collection toast banner
                AnimatedVisibility(visible = session.stageBannerMessage != null) {
                    session.stageBannerMessage?.let { msg ->
                        Surface(
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldSolved),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clickable { onDismissStageBanner() },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = EmeraldSolved,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentText,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // INTERACTIVE CHAMBER SCENE VIEWPORT
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.5.dp, BurnishedGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                ) {
                    val sceneW = constraints.maxWidth.toFloat()
                    val sceneH = constraints.maxHeight.toFloat()

                    // Illustrated atmospheric chamber backdrop
                    Image(
                        painter = painterResource(id = wing.bannerRes),
                        contentDescription = "${wing.title} escape chamber",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Dark vignette + tactical architectural grid overlay
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianDeep.copy(alpha = 0.55f),
                                    ObsidianDeep.copy(alpha = 0.30f),
                                    ObsidianDeep.copy(alpha = 0.72f),
                                ),
                            ),
                        )
                        val gridColor = BurnishedGold.copy(alpha = 0.08f)
                        val cols = 6
                        val rows = 8
                        for (i in 1 until cols) {
                            val x = size.width * i / cols
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        }
                        for (j in 1 until rows) {
                            val y = size.height * j / rows
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        }
                    }

                    // Pulse animation for interactive hotspots
                    val infiniteTransition = rememberInfiniteTransition(label = "hotspotPulse")
                    val pulseAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 0.9f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1400),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "pulseAlpha",
                    )

                    // Interactive Hotspots positioned via normalized coordinates
                    stage.hotspots.forEach { hotspot ->
                        val isInspected = hotspot.id in session.inspectedHotspotIds
                        val isUnlocked = hotspot.requiredItemId == null || hotspot.id in session.unlockedHotspotIds
                        val needsTool = hotspot.requiredItemId != null && !isUnlocked

                        val px = (hotspot.normalizedX * sceneW).roundToInt()
                        val py = (hotspot.normalizedY * sceneH).roundToInt()

                        HotspotNode(
                            hotspot = hotspot,
                            isInspected = isInspected,
                            needsTool = needsTool,
                            pulseAlpha = pulseAlpha,
                            onClick = { onHotspotTap(hotspot) },
                            modifier = Modifier.offset {
                                IntOffset(
                                    x = (px - 68.dp.roundToPx()).coerceIn(8, (sceneW - 136.dp.toPx()).toInt().coerceAtLeast(8)),
                                    y = (py - 34.dp.roundToPx()).coerceIn(8, (sceneH - 84.dp.toPx()).toInt().coerceAtLeast(8)),
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    // Active Hotspot Inspection Dialog
    session.activeHotspot?.let { hotspot ->
        HotspotInspectionDialog(
            hotspot = hotspot,
            session = session,
            onApplyTool = onApplyToolToActiveHotspot,
            onDismiss = onDismissHotspot,
        )
    }

    // Stage Lock Dialog
    if (session.showLockDialog) {
        StageLockDialog(
            session = session,
            onDismiss = onDismissLock,
            onOpenHint = onOpenHints,
            onSubmitKeypad = onSubmitKeypad,
            onSubmitDial = onSubmitDial,
            onSubmitCircuit = onSubmitCircuit,
            onSubmitSequence = onSubmitSequence,
            onSubmitFrequency = onSubmitFrequency,
            onSubmitCipher = onSubmitCipher,
        )
    }

    // Progressive Hint Dialog
    if (session.showHintSheet) {
        ProgressiveHintDialog(
            session = session,
            hintTokens = hintTokens,
            onRevealNextTier = onRevealNextHint,
            onDismiss = onDismissHints,
        )
    }

    // Detective Journal & Field Guide Dialog
    if (session.showJournalSheet) {
        DetectiveJournalDialog(
            levelNumber = session.level.levelNumber,
            notes = notes,
            onAddNote = onAddNote,
            onDeleteNote = onDeleteNote,
            onDismiss = onDismissJournal,
        )
    }

    // Victory Dialog
    session.victorySummary?.let { summary ->
        VictoryCelebrationDialog(
            summary = summary,
            onNextLevel = onNextLevel,
            onReturnAtlas = onExitRoom,
        )
    }
}

@Composable
private fun HotspotNode(
    hotspot: RoomHotspot,
    isInspected: Boolean,
    needsTool: Boolean,
    pulseAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        hotspot.isStageLock -> BurnishedGoldBright
        needsTool -> UltravioletClue
        isInspected -> EmeraldSolved
        else -> CyanHolo
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(136.dp)
            .clickable(onClick = onClick)
            .testTag("hotspot_${hotspot.id}"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Pulsing aura ring
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .alpha(if (isInspected && !hotspot.isStageLock && !needsTool) 0.25f else pulseAlpha)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.5.dp, accent, CircleShape),
            )
            // Core interactive 48dp target circle
            Surface(
                color = ObsidianDeep.copy(alpha = 0.92f),
                shape = CircleShape,
                border = BorderStroke(2.dp, accent),
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = hotspotIcon(hotspot.kind),
                        contentDescription = hotspot.label,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Surface(
            color = ObsidianDeep.copy(alpha = 0.88f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        ) {
            Text(
                text = hotspot.label,
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun InventoryChip(
    item: InventoryItem,
    equipped: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (equipped) UltravioletContainer else ObsidianCard
    val border = if (equipped) UltravioletClue else ObsidianOutline
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (equipped) 2.dp else 1.dp, border),
        modifier = Modifier
            .height(48.dp)
            .testTag("inventory_item_${item.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(
                imageVector = itemIcon(item.iconKind),
                contentDescription = item.name,
                tint = if (equipped) UltravioletClue else BurnishedGold,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (equipped) "${item.name} • READY" else item.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (equipped) ParchmentText else SlateMutedText,
            )
        }
    }
}

private fun hotspotIcon(kind: HotspotKind): ImageVector = when (kind) {
    HotspotKind.DESK -> Icons.Default.Inventory2
    HotspotKind.PAINTING -> Icons.Default.Image
    HotspotKind.CLOCK -> Icons.Default.AccessTime
    HotspotKind.BOOKSHELF -> Icons.Default.MenuBook
    HotspotKind.FLOOR_GRATE -> Icons.Default.GridView
    HotspotKind.BREAKER_BOX -> Icons.Default.ElectricalServices
    HotspotKind.ALCHEMIST_BENCH -> Icons.Default.Science
    HotspotKind.PEDESTAL -> Icons.Default.Diamond
    HotspotKind.TERMINAL -> Icons.Default.Terminal
    HotspotKind.VAULT_DOOR -> Icons.Default.VpnKey
}

private fun itemIcon(kind: ItemIconKind): ImageVector = when (kind) {
    ItemIconKind.UV_TORCH -> Icons.Default.FlashlightOn
    ItemIconKind.BRASS_KEY -> Icons.Default.Key
    ItemIconKind.CIPHER_LENS -> Icons.Default.Search
    ItemIconKind.COPPER_FUSE -> Icons.Default.ElectricalServices
    ItemIconKind.LEDGER_PAGE -> Icons.Default.Description
    ItemIconKind.PRISM_SHARD -> Icons.Default.Diamond
    ItemIconKind.MAGNET_CARD -> Icons.Default.CreditCard
}
