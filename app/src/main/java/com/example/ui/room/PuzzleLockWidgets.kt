package com.example.ui.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.EscapeLevelGenerator
import com.example.game.model.StagePuzzle
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.CrimsonAlert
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
import com.example.viewmodel.DiscoveredClue

@Composable
fun DiscoveredCluesStrip(
    clues: List<DiscoveredClue>,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(true) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianDeep,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ObsidianOutline),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (clues.isEmpty()) "No Room Clues Collected Yet" else "Room Clues (${clues.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (clues.isEmpty()) SlateMutedText else BurnishedGold,
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse clues" else "Expand clues",
                    tint = SlateMutedText,
                )
            }
            AnimatedVisibility(visible = expanded) {
                if (clues.isEmpty()) {
                    Text(
                        text = "Close this lock and tap glowing objects around the room to gather clues and tools first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedText,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        clues.forEach { clue ->
                            val bg = if (clue.isUltraviolet) UltravioletContainer else ObsidianSurfaceHigh
                            val accent = if (clue.isUltraviolet) UltravioletClue else BurnishedGoldBright
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = clue.sourceLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = clue.clueText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = ParchmentText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 1. BRASS NUMERIC KEYPAD LOCK
// -----------------------------------------------------------------------------
@Composable
fun KeypadLockWidget(
    puzzle: StagePuzzle.KeypadPuzzle,
    onSubmit: (String) -> Unit,
) {
    var input by remember(puzzle) { mutableStateOf("") }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // LED Readout slots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianDeep, RoundedCornerShape(14.dp))
                .border(1.5.dp, BurnishedGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(vertical = 14.dp, horizontal = 10.dp),
        ) {
            repeat(puzzle.codeLength) { index ->
                val ch = input.getOrNull(index)?.toString() ?: "·"
                val filled = index < input.length
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .background(
                            if (filled) ObsidianSurfaceHigh else ObsidianSurface,
                            RoundedCornerShape(10.dp),
                        )
                        .border(
                            1.dp,
                            if (filled) BurnishedGold else ObsidianOutline,
                            RoundedCornerShape(10.dp),
                        ),
                ) {
                    Text(
                        text = ch,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (filled) BurnishedGoldBright else SlateMutedText,
                    )
                }
            }
        }

        // Tactile 3x4 keypad (every key >= 52.dp height)
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("CLR", "0", "DEL"),
        )
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                row.forEach { key ->
                    val isAction = key == "CLR" || key == "DEL"
                    Surface(
                        onClick = {
                            when (key) {
                                "CLR" -> input = ""
                                "DEL" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                else -> if (input.length < puzzle.codeLength) input += key
                            }
                        },
                        color = if (isAction) ObsidianSurfaceHigh else ObsidianCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isAction) ObsidianOutline else BurnishedGold.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("keypad_btn_$key"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "DEL") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete digit",
                                    tint = SlateMutedText,
                                )
                            } else {
                                Text(
                                    text = key,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = if (isAction) 13.sp else 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAction) SlateMutedText else ParchmentText,
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onSubmit(input) },
            enabled = input.length == puzzle.codeLength,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("unlock_keypad_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = BurnishedGold,
                contentColor = ObsidianDeep,
            ),
        ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("ENGAGE CODE", style = MaterialTheme.typography.labelLarge)
        }
    }
}

// -----------------------------------------------------------------------------
// 2. ROTATING BRASS CIPHER DIALS
// -----------------------------------------------------------------------------
@Composable
fun DialLockWidget(
    puzzle: StagePuzzle.DialLockPuzzle,
    onSubmit: (List<Int>) -> Unit,
) {
    val indices = remember(puzzle) {
        mutableStateListOf<Int>().apply {
            repeat(puzzle.wheelOptions.size) { add(0) }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianDeep, RoundedCornerShape(16.dp))
                .border(1.5.dp, BurnishedGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .padding(12.dp),
        ) {
            puzzle.wheelOptions.forEachIndexed { wheelIdx, options ->
                val cur = indices[wheelIdx]
                val prev = (cur - 1 + options.size) % options.size
                val next = (cur + 1) % options.size

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "W${wheelIdx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMutedText,
                    )
                    IconButton(
                        onClick = { indices[wheelIdx] = prev },
                        modifier = Modifier.testTag("dial_up_$wheelIdx"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Rotate wheel ${wheelIdx + 1} up",
                            tint = BurnishedGold,
                        )
                    }
                    // Tumbler drum window
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(ObsidianSurface, ObsidianSurfaceHigh, ObsidianSurface),
                                ),
                                RoundedCornerShape(12.dp),
                            )
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(12.dp))
                            .padding(vertical = 8.dp),
                    ) {
                        Text(
                            text = options[prev],
                            fontSize = 12.sp,
                            color = SlateMutedText.copy(alpha = 0.45f),
                        )
                        Text(
                            text = options[cur],
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = BurnishedGoldBright,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        Text(
                            text = options[next],
                            fontSize = 12.sp,
                            color = SlateMutedText.copy(alpha = 0.45f),
                        )
                    }
                    IconButton(
                        onClick = { indices[wheelIdx] = next },
                        modifier = Modifier.testTag("dial_down_$wheelIdx"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Rotate wheel ${wheelIdx + 1} down",
                            tint = BurnishedGold,
                        )
                    }
                }
            }
        }

        Button(
            onClick = { onSubmit(indices.toList()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("unlock_dial_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = BurnishedGold,
                contentColor = ObsidianDeep,
            ),
        ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("TEST ALIGNMENT", style = MaterialTheme.typography.labelLarge)
        }
    }
}

// -----------------------------------------------------------------------------
// 3. LIGHTS-OUT POWER RELAY MATRIX (3x3 or 4x4)
// -----------------------------------------------------------------------------
@Composable
fun CircuitGridLockWidget(
    puzzle: StagePuzzle.CircuitGridPuzzle,
    onSolved: (List<Boolean>) -> Unit,
) {
    val cells = remember(puzzle) {
        mutableStateListOf<Boolean>().apply { addAll(puzzle.initialLitMask) }
    }
    var tapCount by remember(puzzle) { mutableStateOf(0) }
    val litCount = cells.count { it }
    val total = puzzle.gridSize * puzzle.gridSize

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "ENERGIZED: $litCount / $total   •   TAPS: $tapCount",
                style = MaterialTheme.typography.labelMedium,
                color = if (litCount == total) EmeraldSolved else CyanHolo,
            )
            OutlinedButton(
                onClick = {
                    cells.clear()
                    cells.addAll(puzzle.initialLitMask)
                    tapCount = 0
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("circuit_reset_button"),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset")
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianDeep, RoundedCornerShape(16.dp))
                .border(1.5.dp, ObsidianOutline, RoundedCornerShape(16.dp))
                .padding(12.dp),
        ) {
            for (r in 0 until puzzle.gridSize) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    for (c in 0 until puzzle.gridSize) {
                        val idx = r * puzzle.gridSize + c
                        val isLit = cells[idx]
                        val bgColor by animateColorAsState(
                            targetValue = if (isLit) EmeraldContainer else ObsidianCard,
                            animationSpec = tween(180),
                            label = "relayBg",
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isLit) EmeraldSolved else ObsidianOutline,
                            animationSpec = tween(180),
                            label = "relayBorder",
                        )
                        Surface(
                            onClick = {
                                val nextBoard = cells.toMutableList()
                                EscapeLevelGenerator.toggleCross(nextBoard, puzzle.gridSize, idx)
                                cells.clear()
                                cells.addAll(nextBoard)
                                tapCount++
                                if (nextBoard.all { it }) {
                                    onSolved(nextBoard)
                                }
                            },
                            color = bgColor,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (isLit) 2.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .heightIn(min = 56.dp)
                                .testTag("circuit_cell_${r}_$c"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isLit) 16.dp else 10.dp)
                                            .clip(CircleShape)
                                            .background(if (isLit) EmeraldSolved else SlateMutedText.copy(alpha = 0.35f)),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "R${r + 1}C${c + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLit) EmeraldSolved else SlateMutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 4. ORDERED RUNE SEQUENCE CONDUIT
// -----------------------------------------------------------------------------
@Composable
fun SequenceLockWidget(
    puzzle: StagePuzzle.SequenceLockPuzzle,
    onSubmit: (List<Int>) -> Unit,
) {
    val selectedOrder = remember(puzzle) { mutableStateListOf<Int>() }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Current chosen chain preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianDeep, RoundedCornerShape(12.dp))
                .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val previewText = if (selectedOrder.isEmpty()) {
                "Tap plates in deduced order (1..${puzzle.symbols.size})"
            } else {
                selectedOrder.joinToString(" → ") { puzzle.labels[it] }
            }
            Text(
                text = previewText,
                style = MaterialTheme.typography.labelMedium,
                color = if (selectedOrder.isEmpty()) SlateMutedText else BurnishedGoldBright,
                modifier = Modifier.weight(1f),
            )
            if (selectedOrder.isNotEmpty()) {
                OutlinedButton(
                    onClick = { selectedOrder.clear() },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sequence_clear_button"),
                ) {
                    Text("Clear")
                }
            }
        }

        // 2-column grid of engraved plates
        val rows = puzzle.symbols.indices.chunked(2)
        rows.forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                pair.forEach { idx ->
                    val pos = selectedOrder.indexOf(idx)
                    val isPicked = pos >= 0
                    Surface(
                        onClick = {
                            if (isPicked) {
                                selectedOrder.remove(idx)
                            } else {
                                selectedOrder.add(idx)
                            }
                        },
                        color = if (isPicked) BurnishedGold.copy(alpha = 0.16f) else ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            if (isPicked) 2.dp else 1.dp,
                            if (isPicked) BurnishedGold else ObsidianOutline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .testTag("sequence_plate_$idx"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = puzzle.symbols[idx],
                                    fontSize = 22.sp,
                                    color = if (isPicked) BurnishedGoldBright else ParchmentText,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = puzzle.labels[idx],
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ParchmentText,
                                )
                            }
                            if (isPicked) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(BurnishedGold),
                                ) {
                                    Text(
                                        text = "${pos + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ObsidianDeep,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        Button(
            onClick = { onSubmit(selectedOrder.toList()) },
            enabled = selectedOrder.size == puzzle.symbols.size,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("unlock_sequence_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = BurnishedGold,
                contentColor = ObsidianDeep,
            ),
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("ACTIVATE SEQUENCE", style = MaterialTheme.typography.labelLarge)
        }
    }
}

// -----------------------------------------------------------------------------
// 5. PRESSURE / FREQUENCY HARMONIC SLIDERS
// -----------------------------------------------------------------------------
@Composable
fun FrequencySliderLockWidget(
    puzzle: StagePuzzle.FrequencySliderPuzzle,
    onSubmit: (List<Int>) -> Unit,
) {
    val values = remember(puzzle) {
        mutableStateListOf<Int>().apply {
            repeat(puzzle.sliderLabels.size) { add(5) }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        puzzle.sliderLabels.forEachIndexed { idx, label ->
            val v = values[idx]
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedGold,
                        )
                        Spacer(Modifier.height(6.dp))
                        // Visual bar meter
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            for (step in puzzle.minVal..puzzle.maxVal) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (step <= v) AmberGlow else ObsidianSurfaceHigh,
                                        ),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    IconButton(
                        onClick = { if (v > puzzle.minVal) values[idx] = v - 1 },
                        modifier = Modifier.testTag("slider_minus_$idx"),
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease $label", tint = ParchmentText)
                    }
                    Text(
                        text = "$v",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BurnishedGoldBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(28.dp),
                    )
                    IconButton(
                        onClick = { if (v < puzzle.maxVal) values[idx] = v + 1 },
                        modifier = Modifier.testTag("slider_plus_$idx"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase $label", tint = ParchmentText)
                    }
                }
            }
        }

        Button(
            onClick = { onSubmit(values.toList()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("unlock_frequency_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = BurnishedGold,
                contentColor = ObsidianDeep,
            ),
        ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("EQUALIZE MANIFOLD", style = MaterialTheme.typography.labelLarge)
        }
    }
}

// -----------------------------------------------------------------------------
// 6. CRYPTOGRAPHIC CIPHER TERMINAL (Built-in tactile keyboard)
// -----------------------------------------------------------------------------
@Composable
fun CipherTerminalLockWidget(
    puzzle: StagePuzzle.CipherTerminalPuzzle,
    onSubmit: (String) -> Unit,
) {
    var typed by remember(puzzle) { mutableStateOf("") }
    val targetLen = puzzle.expectedWord.length

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Ciphertext display + decoded slots
        Surface(
            color = ObsidianDeep,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, CyanHolo.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(12.dp),
            ) {
                Text(
                    text = "INTERCEPTED CIPHER: ${puzzle.cipherText}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanHolo,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(targetLen) { idx ->
                        val ch = typed.getOrNull(idx)?.toString() ?: "_"
                        val filled = idx < typed.length
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 36.dp, height = 44.dp)
                                .background(ObsidianSurfaceHigh, RoundedCornerShape(8.dp))
                                .border(
                                    1.dp,
                                    if (filled) BurnishedGold else ObsidianOutline,
                                    RoundedCornerShape(8.dp),
                                ),
                        ) {
                            Text(
                                text = ch,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (filled) BurnishedGoldBright else SlateMutedText,
                            )
                        }
                    }
                }
            }
        }

        // Compact tactile QWERTY keyboard (48.dp height per row for clean touch targets)
        val keyRows = listOf(
            "QWERTYUIOP".toList(),
            "ASDFGHJKL".toList(),
            "ZXCVBNM".toList(),
        )
        keyRows.forEachIndexed { rowIdx, letters ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                letters.forEach { letter ->
                    Surface(
                        onClick = {
                            if (typed.length < targetLen) {
                                typed += letter
                            }
                        },
                        color = ObsidianCard,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("term_key_$letter"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letter.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentText,
                            )
                        }
                    }
                }
                if (rowIdx == 2) {
                    Surface(
                        onClick = { if (typed.isNotEmpty()) typed = typed.dropLast(1) },
                        color = ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1.6f)
                            .height(48.dp)
                            .testTag("term_key_del"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = ParchmentText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilledTonalButton(
                onClick = { typed = "" },
                modifier = Modifier
                    .height(52.dp)
                    .testTag("term_clear_button"),
            ) {
                Text("Clear")
            }
            Button(
                onClick = { onSubmit(typed) },
                enabled = typed.length == targetLen,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("unlock_cipher_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurnishedGold,
                    contentColor = ObsidianDeep,
                ),
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("AUTHENTICATE", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
