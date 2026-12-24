package com.example.ui.room

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.DetectiveNote
import com.example.game.model.RoomHotspot
import com.example.game.model.StagePuzzle
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.BurnishedGoldContainer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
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
import com.example.viewmodel.VictorySummary

@Composable
fun HotspotInspectionDialog(
    hotspot: RoomHotspot,
    session: ActiveRoomSession,
    onApplyTool: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isUnlocked = hotspot.requiredItemId == null || hotspot.id in session.unlockedHotspotIds
    val hasRequiredTool = hotspot.requiredItemId != null &&
        session.collectedItems.any { it.id == hotspot.requiredItemId }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                1.5.dp,
                if (hotspot.isUltravioletClue && isUnlocked) UltravioletClue else BurnishedGold.copy(alpha = 0.6f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = hotspot.label,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BurnishedGoldBright,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_hotspot_dialog"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close inspection", tint = SlateMutedText)
                    }
                }

                // Body narration
                val bodyText = if (hotspot.requiredItemId != null && isUnlocked) {
                    hotspot.revealedAfterItemText ?: hotspot.inspectText
                } else {
                    hotspot.inspectText
                }
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentText,
                )

                // Collected item badge
                hotspot.grantsItem?.let { item ->
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldSolved),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSolved)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "ACQUIRED: ${item.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldSolved,
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentText,
                                )
                            }
                        }
                    }
                }

                // Visible or unlocked clue box
                val activeClue = if (hotspot.requiredItemId != null) {
                    if (isUnlocked) hotspot.revealedAfterItemClue else null
                } else {
                    hotspot.clueBanner
                }

                if (activeClue != null) {
                    val accent = if (hotspot.isUltravioletClue) UltravioletClue else BurnishedGoldBright
                    val bg = if (hotspot.isUltravioletClue) UltravioletContainer else ObsidianDeep
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (hotspot.isUltravioletClue) "HIDDEN ULTRAVIOLET READING" else "RECORDED CLUE",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = activeClue,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentText,
                                lineHeight = 22.sp,
                            )
                        }
                    }
                } else if (hotspot.requiredItemId != null && !isUnlocked) {
                    Surface(
                        color = ObsidianDeep,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = hotspot.lockedMessage ?: "Requires an inventory tool.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmberGlow,
                                )
                            }
                            if (hasRequiredTool) {
                                Button(
                                    onClick = onApplyTool,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("use_tool_hotspot_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = UltravioletClue,
                                        contentColor = ObsidianDeep,
                                    ),
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Use Collected Tool Here", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("done_inspecting_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedGold,
                        contentColor = ObsidianDeep,
                    ),
                ) {
                    Text("Back to Chamber", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun StageLockDialog(
    session: ActiveRoomSession,
    onDismiss: () -> Unit,
    onOpenHint: () -> Unit,
    onSubmitKeypad: (String) -> Unit,
    onSubmitDial: (List<Int>) -> Unit,
    onSubmitCircuit: (List<Boolean>) -> Unit,
    onSubmitSequence: (List<Int>) -> Unit,
    onSubmitFrequency: (List<Int>) -> Unit,
    onSubmitCipher: (String) -> Unit,
) {
    val puzzle = session.currentStage.puzzle

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 14.dp, vertical = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STAGE ${session.currentStageIndex + 1} OF ${session.level.stages.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                        )
                        Text(
                            text = puzzle.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ParchmentText,
                        )
                    }
                    IconButton(
                        onClick = onOpenHint,
                        modifier = Modifier.testTag("lock_hint_button"),
                    ) {
                        Icon(Icons.Default.Lightbulb, contentDescription = "Open hints", tint = AmberGlow)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_lock_dialog"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close lock", tint = SlateMutedText)
                    }
                }

                Text(
                    text = puzzle.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMutedText,
                )

                DiscoveredCluesStrip(clues = session.discoveredClues)

                if (session.lockErrorMessage != null) {
                    Surface(
                        color = CrimsonContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonAlert),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = session.lockErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAlert,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }

                when (puzzle) {
                    is StagePuzzle.KeypadPuzzle -> KeypadLockWidget(puzzle, onSubmitKeypad)
                    is StagePuzzle.DialLockPuzzle -> DialLockWidget(puzzle, onSubmitDial)
                    is StagePuzzle.CircuitGridPuzzle -> CircuitGridLockWidget(puzzle, onSubmitCircuit)
                    is StagePuzzle.SequenceLockPuzzle -> SequenceLockWidget(puzzle, onSubmitSequence)
                    is StagePuzzle.FrequencySliderPuzzle -> FrequencySliderLockWidget(puzzle, onSubmitFrequency)
                    is StagePuzzle.CipherTerminalPuzzle -> CipherTerminalLockWidget(puzzle, onSubmitCipher)
                }
            }
        }
    }
}

@Composable
fun ProgressiveHintDialog(
    session: ActiveRoomSession,
    hintTokens: Long,
    onRevealNextTier: () -> Unit,
    onDismiss: () -> Unit,
) {
    val hints = session.currentStage.puzzle.hints
    val tier = session.revealedHintTier
    val nextCost = if (tier == 2) 2 else 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, AmberGlow.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 18.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, tint = AmberGlow)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.room_hints_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = ParchmentText,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_hint_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close hints", tint = SlateMutedText)
                    }
                }

                Surface(
                    color = BurnishedGoldContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Available Hint Tokens",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BurnishedGoldBright,
                        )
                        Text(
                            text = "$hintTokens TOKENS",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = AmberGlow,
                        )
                    }
                }

                HintTierCard(
                    tierTitle = "Tier 1 • Directional Nudge",
                    costLabel = "1 Token",
                    revealed = tier >= 1,
                    hintText = hints.tier1Nudge,
                )
                HintTierCard(
                    tierTitle = "Tier 2 • Deduction Method",
                    costLabel = "1 Token",
                    revealed = tier >= 2,
                    hintText = hints.tier2Method,
                )
                HintTierCard(
                    tierTitle = "Tier 3 • Exact Solution",
                    costLabel = "2 Tokens",
                    revealed = tier >= 3,
                    hintText = hints.tier3Solution,
                )

                if (tier < 3) {
                    Button(
                        onClick = onRevealNextTier,
                        enabled = hintTokens >= nextCost,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("reveal_hint_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGlow,
                            contentColor = ObsidianDeep,
                        ),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Reveal Tier ${tier + 1} Hint ($nextCost Token${if (nextCost > 1) "s" else ""})",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HintTierCard(
    tierTitle: String,
    costLabel: String,
    revealed: Boolean,
    hintText: String,
) {
    Surface(
        color = if (revealed) ObsidianCard else ObsidianDeep,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (revealed) BurnishedGold else ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = tierTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (revealed) BurnishedGoldBright else SlateMutedText,
                )
                Text(
                    text = if (revealed) "UNLOCKED" else costLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (revealed) EmeraldSolved else SlateMutedText,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (revealed) hintText else "Locked — tap Reveal below to decode this stage clue.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (revealed) ParchmentText else SlateMutedText.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
fun DetectiveJournalDialog(
    levelNumber: Int,
    notes: List<DetectiveNote>,
    onAddNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var draftText by remember { mutableStateOf("") }
    val levelNotes = remember(notes, levelNumber) {
        notes.filter { it.levelNumber.toInt() == levelNumber }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, CyanHolo.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.room_journal_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ParchmentText,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_journal_dialog")) {
                        Icon(Icons.Default.Close, contentDescription = "Close journal", tint = SlateMutedText)
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = ObsidianDeep,
                    contentColor = BurnishedGold,
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(12.dp)),
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Vault #$levelNumber Notes") },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Cipher Field Guide") },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (selectedTab == 0) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { if (it.length <= 500) draftText = it },
                            label = { Text("Jot down codes, shifts, or equations...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journal_note_input"),
                            minLines = 2,
                            maxLines = 4,
                        )
                        Button(
                            onClick = {
                                if (draftText.isNotBlank()) {
                                    onAddNote(draftText)
                                    draftText = ""
                                }
                            },
                            enabled = draftText.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_note_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BurnishedGold,
                                contentColor = ObsidianDeep,
                            ),
                        ) {
                            Text("Save Note to Cloud", style = MaterialTheme.typography.labelLarge)
                        }

                        if (levelNotes.isEmpty()) {
                            Text(
                                text = "No notes for Vault #$levelNumber yet. Your scratchpad syncs automatically across devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMutedText,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        } else {
                            levelNotes.forEach { note ->
                                Surface(
                                    color = ObsidianCard,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ObsidianOutline),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = note.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ParchmentText,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onDeleteNote(note.id) },
                                            modifier = Modifier.testTag("delete_note_${note.id}"),
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete note",
                                                tint = SlateMutedText,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Built-in Cipher Field Guide!
                        FieldGuideCard(
                            title = "A–Z Alphabet Index & Atbash Mirror",
                            lines = listOf(
                                "A(1)↔Z(26)  B(2)↔Y(25)  C(3)↔X(24)  D(4)↔W(23)",
                                "E(5)↔V(22)  F(6)↔U(21)  G(7)↔T(20)  H(8)↔S(19)",
                                "I(9)↔R(18)  J(10)↔Q(17) K(11)↔P(16) L(12)↔O(15)",
                                "M(13)↔N(14)",
                            ),
                        )
                        FieldGuideCard(
                            title = "Roman Numerals (I – XV)",
                            lines = listOf(
                                "I=1  II=2  III=3  IV=4  V=5  VI=6  VII=7",
                                "VIII=8  IX=9  X=10  XI=11  XII=12  XIII=13",
                            ),
                        )
                        FieldGuideCard(
                            title = "4-Bit Binary Nibbles (8-4-2-1)",
                            lines = listOf(
                                "0001=1  0010=2  0011=3  0100=4  0101=5",
                                "0110=6  0111=7  1000=8  1001=9  1010=10",
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldGuideCard(title: String, lines: List<String>) {
    Surface(
        color = ObsidianDeep,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CyanHolo,
            )
            Spacer(Modifier.height(6.dp))
            lines.forEach { line ->
                Text(
                    text = line,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = ParchmentText,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
fun VictoryCelebrationDialog(
    summary: VictorySummary,
    onNextLevel: () -> Unit,
    onReturnAtlas: () -> Unit,
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(2.dp, BurnishedGold),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 20.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(BurnishedGoldContainer)
                        .border(2.dp, BurnishedGold, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.victory_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = BurnishedGoldBright,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = summary.roomTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentText,
                    textAlign = TextAlign.Center,
                )

                // Star Row
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 1..3) {
                        val earned = i <= summary.starsEarned
                        Icon(
                            imageVector = if (earned) Icons.Default.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Star $i",
                            tint = if (earned) BurnishedGoldBright else SlateMutedText,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }

                HorizontalDivider(color = ObsidianOutline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatColumn("TIME", formatTimer(summary.elapsedSec))
                    StatColumn("PAR", formatTimer(summary.parTimeSec))
                    StatColumn("HINTS", "${summary.hintsUsed}")
                }

                if (summary.bonusHintTokens > 0) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldSolved),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "+${summary.bonusHintTokens} Bonus Hint Token${if (summary.bonusHintTokens > 1) "s" else ""} Awarded!",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldSolved,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                if (summary.hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("victory_next_level_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = ObsidianDeep,
                        ),
                    ) {
                        Text(
                            text = "${stringResource(R.string.victory_next_vault)} #${summary.levelNumber + 1}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onReturnAtlas,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("victory_atlas_button"),
                ) {
                    Text(stringResource(R.string.victory_return_atlas))
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMutedText,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = ParchmentText,
        )
    }
}

fun formatTimer(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
