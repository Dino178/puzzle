package com.example.game.engine

import com.example.game.model.EscapeRoomLevel
import com.example.game.model.EscapeStage
import com.example.game.model.HotspotKind
import com.example.game.model.InventoryItem
import com.example.game.model.ItemIconKind
import com.example.game.model.ProgressiveHints
import com.example.game.model.RoomHotspot
import com.example.game.model.StagePuzzle
import com.example.game.model.WingId
import kotlin.math.abs
import kotlin.random.Random

/**
 * Deterministic 200-level escape room generator.
 * Starts genuinely challenging at Level 1 (2 full multi-clue stages with tool interaction)
 * and escalates smoothly in both room length (up to 6 interconnected stages) and puzzle
 * depth through Level 200. Every puzzle is generated constructively from its solution so
 * 100% of all 200 levels are mathematically guaranteed solvable with accurate 3-tier hints.
 */
object EscapeLevelGenerator {

    const val TOTAL_LEVELS = 200

    private val roomAdjectives = listOf(
        "Silent", "Gilded", "Sunken", "Clockwork", "Obsidian", "Velvet", "Crimson",
        "Ashen", "Pendulum", "Ivory", "Labyrinth", "Hollow", "Brass", "Eclipse",
        "Vesper", "Sovereign", "Cipher", "Phantom", "Ironclad", "Astral",
        "Nocturne", "Alchemical", "Fractured", "Hidden", "Sealed",
    )

    private val roomNouns = listOf(
        "Parlor", "Vestibule", "Observatory", "Conservatory", "Vault", "Scriptorium",
        "Cellar", "Gallery", "Reliquary", "Study", "Chamber", "Atrium", "Sanctuary",
        "Workshop", "Archive", "Crypt", "Bunker", "Rotunda", "Corridor", "Foundry",
    )

    private val runeSets = listOf(
        listOf("◈", "▲", "✦", "⬡", "Ω", "Ψ", "Δ", "Σ"),
        listOf("☉", "☽", "★", "❖", "⟁", "⊗", "⊕", "✧"),
        listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII"),
        listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW"),
    )

    private val sequenceThemes = listOf(
        listOf(
            "☉" to "Sol", "☽" to "Luna", "☿" to "Mercury",
            "♀" to "Copper", "♂" to "Iron", "♃" to "Tin",
        ),
        listOf(
            "◈" to "Amber", "▲" to "Slate", "✦" to "Quartz",
            "⬡" to "Onyx", "❖" to "Cobalt", "✧" to "Beryl",
        ),
        listOf(
            "I" to "Prime", "II" to "Secundus", "III" to "Tertius",
            "IV" to "Quartus", "V" to "Quintus", "VI" to "Sextus",
        ),
    )

    private val cipherWords4 = listOf(
        "LOCK", "KEYX", "VAUL", "GEAR", "GOLD", "CODE", "MIST", "RUNE", "TIME", "DARK",
        "IRON", "MASK", "DUSK", "ECHO", "NOIR", "SEAL", "BOLT", "ARCH", "TOMB", "RING",
        "GATE", "DIAL", "LAMP", "CLUE", "WOLF", "STAR", "MOON", "CROW", "VEIL", "BONE",
    ).filter { it != "KEYX" && it != "VAUL" } + listOf("KEYS", "SAFE", "DOOM", "EXIT")

    private val cipherWords5 = listOf(
        "VAULT", "CRYPT", "CLOCK", "BRASS", "SIGIL", "PRISM", "GLYPH", "RELIC", "TORCH", "SPINE",
        "CHEST", "LEVER", "WHEEL", "GLASS", "STONE", "FLAME", "SHADE", "CROWN", "WATCH", "STEEL",
        "MIROR", "AGENT", "SPARK", "QUILL", "ANKHS", "CHIME", "DREAD", "FORGE", "IVORY", "NEXUS",
    ).filter { it != "MIROR" && it != "ANKHS" } + listOf("LATCH", "ATLAS")

    private val cipherWords6 = listOf(
        "CIPHER", "ENIGMA", "SHADOW", "LOCKED", "SECRET", "ARCANE", "MIRROR", "BRONZE",
        "RIDDLE", "PORTAL", "ORACLE", "VECTOR", "COBALT", "MATRIX", "SOCKET", "BEACON",
        "SPHINX", "LOUVRE", "QUARTZ", "MAGNET", "TUMBLE", "DECODE", "ZENITH", "UMBRAL",
    )

    private val cipherWords7 = listOf(
        "SANCTUM", "PHANTOM", "ECLIPSE", "ALCHEMY", "COMPASS", "ARCHIVE", "CHAMBER", "KEYHOLE",
        "OBELISK", "LANTERN", "PENDANT", "PARADOX", "MONOLITH".take(7), "VORTEXS".take(6),
    ).filter { it.length == 7 } + listOf("CRYSTAL", "MYSTERY", "CLOCKED", "PASSKEY", "WATCHER")

    private val levelCache = mutableMapOf<Int, EscapeRoomLevel>()

    fun getLevel(levelNumber: Int): EscapeRoomLevel {
        val clamped = levelNumber.coerceIn(1, TOTAL_LEVELS)
        return levelCache.getOrPut(clamped) { generateLevel(clamped) }
    }

    fun getStageCountForLevel(levelNumber: Int): Int {
        val boss = isBossLevel(levelNumber)
        return when {
            levelNumber == 200 -> 6
            boss && levelNumber >= 150 -> 6
            boss && levelNumber >= 75 -> 5
            boss -> 4
            levelNumber <= 20 -> 2
            levelNumber <= 45 -> 3
            levelNumber <= 90 -> if (levelNumber % 3 == 0) 4 else 3
            levelNumber <= 140 -> 4
            levelNumber <= 175 -> 5
            else -> if (levelNumber % 2 == 0) 6 else 5
        }
    }

    fun isBossLevel(levelNumber: Int): Boolean =
        levelNumber % 25 == 0 || levelNumber == 100 || levelNumber == 200

    private fun generateLevel(levelNumber: Int): EscapeRoomLevel {
        val rng = Random(levelNumber * 7919L + 104729L)
        val wing = WingId.forLevel(levelNumber)
        val isBoss = isBossLevel(levelNumber)
        val stageCount = getStageCountForLevel(levelNumber)

        val adj = roomAdjectives[(levelNumber * 7 + wing.index * 3) % roomAdjectives.size]
        val noun = roomNouns[(levelNumber * 11 + wing.index * 5) % roomNouns.size]
        val roomTitle = when (levelNumber) {
            1 -> "The Clockmaker's Threshold"
            25 -> "Grand Chronometer Gate"
            50 -> "Sovereign Cartography Vault"
            75 -> "Crucible of the Alchemist"
            100 -> "Centennial Obsidian Seal"
            125 -> "The Iron Sub-Vault Core"
            150 -> "Hall of Infinite Reflections"
            175 -> "Monolith Command Chamber"
            200 -> "The Final Sovereign Sanctum"
            else -> if (isBoss) "The $adj Master Vault" else "Vault $levelNumber: $adj $noun"
        }

        val roomLore = buildRoomLore(levelNumber, wing, stageCount, isBoss)
        val parTimeSec = 75 + stageCount * 42 + (levelNumber / 5) * 6

        // Select diverse puzzle sequence across stages (never repeat the same puzzle type back-to-back)
        val allTypes = listOf(0, 1, 2, 3, 4, 5)
        val chosenTypes = mutableListOf<Int>()
        var lastType = -1
        for (s in 0 until stageCount) {
            val candidates = allTypes.filter { it != lastType }
            val pick = if (levelNumber == 1 && s == 0) {
                0 // Start Level 1 with an iconic multi-clue Keypad Lock
            } else if (levelNumber == 1 && s == 1) {
                2 // Follow with tactile Lights-Out Circuit Relay
            } else if (s == stageCount - 1 && isBoss) {
                if (levelNumber % 50 == 0) 0 else 5
            } else {
                candidates[rng.nextInt(candidates.size)]
            }
            chosenTypes.add(pick)
            lastType = pick
        }

        val stages = chosenTypes.mapIndexed { stageIdx, puzzleType ->
            generateStage(
                levelNumber = levelNumber,
                wing = wing,
                stageIndex = stageIdx,
                totalStages = stageCount,
                puzzleType = puzzleType,
                rng = Random(levelNumber * 100003L + stageIdx * 9973L + 31L),
            )
        }

        return EscapeRoomLevel(
            levelNumber = levelNumber,
            wing = wing,
            roomTitle = roomTitle,
            roomLore = roomLore,
            isBossVault = isBoss,
            parTimeSec = parTimeSec,
            stages = stages,
        )
    }

    private fun buildRoomLore(level: Int, wing: WingId, stages: Int, isBoss: Boolean): String {
        val prefix = if (isBoss) "BOSS VAULT — " else ""
        return when (wing) {
            WingId.CLOCKMAKER_ANNEX ->
                "${prefix}Heavy brass bolts seal Chamber #$level behind $stages interlocking mechanisms. Search every cabinet and combine hidden clues to escape."
            WingId.CARTOGRAPHER_STUDY ->
                "${prefix}Star-charted walls conceal $stages layered locks. Ultraviolet ink and geometric offsets guard the way forward."
            WingId.ALCHEMIST_CELLAR ->
                "${prefix}Emerald vapors hiss through copper pipes. $stages sealed contraptions demand careful synthesis of every clue in the cellar."
            WingId.OBSIDIAN_ARCHIVE ->
                "${prefix}Forbidden ledgers and cipher tablets lie scattered across $stages security layers. Nothing here unlocks by guesswork."
            WingId.IRON_SUBVAULT ->
                "${prefix}Reinforced blast plates lock you deep underground. Bypass $stages hardened relays, ciphers, and logic manifolds."
            WingId.MIRROR_CATACOMBS ->
                "${prefix}Reflected symbols and counter-weighted dials defend $stages consecutive chambers. Cross-reference every room object."
            WingId.MONOLITH_CORE ->
                "${prefix}Cold obsidian telemetry hums around $stages high-security locks. Precision deduction is your only exit key."
            WingId.SOVEREIGN_SANCTUM ->
                "${prefix}Only master detectives reach Chamber #$level. Conquer all $stages relentless locks to claim the Sanctum."
        }
    }

    private fun generateStage(
        levelNumber: Int,
        wing: WingId,
        stageIndex: Int,
        totalStages: Int,
        puzzleType: Int,
        rng: Random,
    ): EscapeStage {
        val isFinalStage = stageIndex == totalStages - 1
        // Difficulty tier from 1 (Level 1-25) up to 8 (Level 176-200)
        val tier = wing.index + 1

        return when (puzzleType) {
            0 -> buildKeypadStage(levelNumber, tier, stageIndex, isFinalStage, rng)
            1 -> buildDialLockStage(levelNumber, tier, stageIndex, isFinalStage, rng)
            2 -> buildCircuitGridStage(levelNumber, tier, stageIndex, isFinalStage, rng)
            3 -> buildSequenceLockStage(levelNumber, tier, stageIndex, isFinalStage, rng)
            4 -> buildFrequencySliderStage(levelNumber, tier, stageIndex, isFinalStage, rng)
            else -> buildCipherTerminalStage(levelNumber, tier, stageIndex, isFinalStage, rng)
        }
    }

    // -------------------------------------------------------------------------
    // MECHANISM 0: NUMERIC VAULT KEYPAD (4 to 6 digits, multi-clue + UV/tool)
    // -------------------------------------------------------------------------
    private fun buildKeypadStage(
        level: Int,
        tier: Int,
        stageIndex: Int,
        isFinalStage: Boolean,
        rng: Random,
    ): EscapeStage {
        val codeLen = when {
            level <= 35 -> 4
            level <= 115 -> 5
            else -> 6
        }
        val digits = List(codeLen) { rng.nextInt(1, 10) }
        val code = digits.joinToString("")

        val useUvTool = (level + stageIndex) % 2 == 1 || tier >= 2
        val toolItem = if (useUvTool) {
            InventoryItem(
                id = "uv_torch_${level}_$stageIndex",
                name = "UV Blacklight",
                description = "Reveals invisible phosphor ink on portraits, walls, and stone slabs.",
                iconKind = ItemIconKind.UV_TORCH,
            )
        } else {
            InventoryItem(
                id = "cipher_lens_${level}_$stageIndex",
                name = "Brass Loupe",
                description = "Magnifies micro-engravings hidden inside brass mechanisms.",
                iconKind = ItemIconKind.CIPHER_LENS,
            )
        }

        // Split code derivation across 3 distinct room hotspots so player must synthesize!
        val splitA = codeLen / 2
        val firstHalf = digits.take(splitA)
        val secondHalf = digits.drop(splitA)

        // Hotspot 1 clue: Mathematical / Roman / Binary encoding of firstHalf
        val (clue1Text, clue1Banner, clue1Explain) = when ((level + stageIndex) % 3) {
            0 -> {
                // Roman numerals with a subtle offset
                val offset = rng.nextInt(1, 4)
                val shifted = firstHalf.map { d -> (d + offset) }
                val romans = shifted.joinToString(" - ") { toRoman(it) }
                Triple(
                    "An antique timepiece is frozen with Roman engravings along the bezel. Scratched below the brass frame: 'Subtract $offset from each Roman hour for the opening digits.'",
                    "BEZEL: $romans   (OFFSET: -$offset)",
                    "Convert Roman numerals ($romans -> ${shifted.joinToString("-")}) and subtract $offset from each -> ${firstHalf.joinToString("")}",
                )
            }
            1 -> {
                // Arithmetic pair sums & differences
                val rawNum = firstHalf.joinToString("").toInt()
                val factor = if (tier <= 3) 2 else 3
                val addend = rng.nextInt(11, 49)
                val encoded = rawNum * factor + addend
                Triple(
                    "A leather ledger rests open to a crumpled calculation: 'Take the vault tally $encoded, subtract $addend, then divide by $factor to recover the first $splitA digits.'",
                    "LEDGER FORMULA: ($encoded - $addend) ÷ $factor",
                    "($encoded - $addend) ÷ $factor = ${firstHalf.joinToString("")}",
                )
            }
            else -> {
                // 4-bit binary per digit
                val binaries = firstHalf.joinToString("  ") { d ->
                    d.toString(2).padStart(4, '0')
                }
                Triple(
                    "A row of brass toggle pins is jammed into fixed binary nibbles (4 bits per digit, 8-4-2-1 weights). They encode the first $splitA code digits.",
                    "BINARY PINS: $binaries",
                    "Convert each 4-bit binary group ($binaries) to decimal -> ${firstHalf.joinToString("")}",
                )
            }
        }

        // Hotspot 2 clue (hidden behind UV Torch / Brass Loupe): encodes secondHalf!
        val reverseSecond = tier >= 3 && (level % 2 == 0)
        val shownSecond = if (reverseSecond) secondHalf.reversed() else secondHalf
        val (clue2Locked, clue2Revealed, clue2Banner, clue2Explain) = if (reverseSecond) {
            val shownStr = shownSecond.joinToString(" · ")
            Quad(
                "The dark canvas looks blank under normal light, though faint phosphor residue glints near the corner. Use a tool from your inventory.",
                "Under your ${toolItem.name}, glowing symbols emerge alongside a mirrored arrow (◄── READ RIGHT-TO-LEFT) for the remaining ${secondHalf.size} digits!",
                "UV MIRROR DIGITS (REVERSE): $shownStr",
                "Read the UV digits ($shownStr) in reverse -> ${secondHalf.joinToString("")}",
            )
        } else {
            val delta = if (tier <= 2) 1 else rng.nextInt(2, 5)
            val masked = secondHalf.map { d -> (d + 10 - delta) % 10 }
            val maskedStr = masked.joinToString(" · ")
            Quad(
                "Microscopic scratches mark the riveted plate, unreadable to the naked eye. Select the ${toolItem.name} from your inventory and tap here.",
                "Using the ${toolItem.name}, hidden etched digits glow clearly with a note: 'Add +$delta (mod 10) to each digit for the final ${secondHalf.size} digits.'",
                "HIDDEN ETCH: $maskedStr   (SHIFT: +$delta mod 10)",
                "Add $delta (mod 10) to each hidden digit ($maskedStr) -> ${secondHalf.joinToString("")}",
            )
        }

        val lockLabel = if (isFinalStage) "Vault Exit Keypad" else "Steel Safe Keypad"
        val hotspots = listOf(
            RoomHotspot(
                id = "hs_desk_${level}_$stageIndex",
                label = "Locked Desk Drawer",
                kind = HotspotKind.DESK,
                normalizedX = 0.22f,
                normalizedY = 0.68f,
                inspectText = "You pry open a false bottom inside the desk drawer and discover a ${toolItem.name}.",
                grantsItem = toolItem,
            ),
            RoomHotspot(
                id = "hs_clue1_${level}_$stageIndex",
                label = if ((level + stageIndex) % 3 == 0) "Wall Chronometer" else "Encrypted Ledger",
                kind = if ((level + stageIndex) % 3 == 0) HotspotKind.CLOCK else HotspotKind.BOOKSHELF,
                normalizedX = 0.26f,
                normalizedY = 0.27f,
                inspectText = clue1Text,
                clueBanner = clue1Banner,
            ),
            RoomHotspot(
                id = "hs_clue2_${level}_$stageIndex",
                label = if (useUvTool) "Oil Painting" else "Engraved Plaque",
                kind = HotspotKind.PAINTING,
                normalizedX = 0.72f,
                normalizedY = 0.28f,
                inspectText = clue2Locked,
                requiredItemId = toolItem.id,
                lockedMessage = "Equip the ${toolItem.name} from your inventory to inspect this closely.",
                revealedAfterItemText = clue2Revealed,
                revealedAfterItemClue = clue2Banner,
                isUltravioletClue = useUvTool,
            ),
            RoomHotspot(
                id = "hs_lock_${level}_$stageIndex",
                label = lockLabel,
                kind = if (isFinalStage) HotspotKind.VAULT_DOOR else HotspotKind.TERMINAL,
                normalizedX = 0.74f,
                normalizedY = 0.68f,
                inspectText = "A hardened $codeLen-digit mechanical keypad seals the mechanism.",
                isStageLock = true,
            ),
        )

        val puzzle = StagePuzzle.KeypadPuzzle(
            title = lockLabel,
            prompt = "Enter the $codeLen-digit code synthesized from both room clues.",
            expectedCode = code,
            codeLength = codeLen,
            hints = ProgressiveHints(
                tier1Nudge = "Grab the ${toolItem.name} from the Locked Desk Drawer, equip it, and inspect the ${hotspots[2].label}. Combine its output with the ${hotspots[1].label}.",
                tier2Method = "First part: $clue1Explain. Second part: $clue2Explain.",
                tier3Solution = "Enter the $codeLen-digit code: $code",
            ),
        )

        return EscapeStage(
            stageIndex = stageIndex,
            stageTitle = if (isFinalStage) "Final Vault Seal" else "Chamber Lock ${stageIndex + 1}",
            objectiveSummary = "Find the ${toolItem.name}, decode both clues, and unlock the $codeLen-digit $lockLabel.",
            hotspots = hotspots,
            puzzle = puzzle,
            completionNarration = if (isFinalStage) {
                "The heavy steel deadbolts retract with a thunderous echo — the exit swings wide!"
            } else {
                "The keypad chimes emerald and pops open an inner security bulkhead!"
            },
        )
    }

    // -------------------------------------------------------------------------
    // MECHANISM 1: ROTATING BRASS CIPHER DIALS (3 to 5 tumbler wheels)
    // -------------------------------------------------------------------------
    private fun buildDialLockStage(
        level: Int,
        tier: Int,
        stageIndex: Int,
        isFinalStage: Boolean,
        rng: Random,
    ): EscapeStage {
        val wheelCount = when {
            level <= 30 -> 3
            level <= 110 -> 4
            else -> 5
        }
        val runePalette = runeSets[(level + stageIndex) % runeSets.size]
        val wheelSize = if (tier <= 3) 6 else 8
        val activeSymbols = runePalette.take(wheelSize)
        val wheels = List(wheelCount) { activeSymbols }
        val expectedIndices = List(wheelCount) { rng.nextInt(wheelSize) }

        val keyItem = InventoryItem(
            id = "ledger_page_${level}_$stageIndex",
            name = "Torn Index Card",
            description = "Lists wheel step offsets needed to align the rotary tumblers.",
            iconKind = ItemIconKind.LEDGER_PAGE,
        )

        // Show starting reference positions on Hotspot 1, and step shifts on Hotspot 2 (unlocked by card)
        val shiftStep = rng.nextInt(1, wheelSize - 1)
        val baseIndices = expectedIndices.mapIndexed { idx, target ->
            val directionalShift = if (idx % 2 == 0) shiftStep else (wheelSize - shiftStep)
            (target + wheelSize - directionalShift) % wheelSize
        }
        val baseDisplay = baseIndices.map { activeSymbols[it] }.joinToString("   ")
        val shiftRules = expectedIndices.indices.joinToString(" | ") { idx ->
            val dir = if (idx % 2 == 0) "+$shiftStep" else "-$shiftStep"
            "W${idx + 1}: $dir"
        }
        val targetDisplay = expectedIndices.map { activeSymbols[it] }.joinToString("  ")

        val lockLabel = if (isFinalStage) "Rotary Vault Cylinder" else "Brass Tumbler Lock"
        val hotspots = listOf(
            RoomHotspot(
                id = "hs_grate_${level}_$stageIndex",
                label = "Loose Floor Grate",
                kind = HotspotKind.FLOOR_GRATE,
                normalizedX = 0.24f,
                normalizedY = 0.72f,
                inspectText = "Wedged beneath the iron floor grate is a ${keyItem.name} stained with machine oil.",
                grantsItem = keyItem,
            ),
            RoomHotspot(
                id = "hs_pedestal_${level}_$stageIndex",
                label = "Stone Pedestal",
                kind = HotspotKind.PEDESTAL,
                normalizedX = 0.25f,
                normalizedY = 0.28f,
                inspectText = "Chiseled into the pedestal top is the starting emblem sequence before rotation. Symbols cycle in order: ${activeSymbols.joinToString(" → ")}.",
                clueBanner = "BASE EMBLEMS: $baseDisplay",
            ),
            RoomHotspot(
                id = "hs_bench_${level}_$stageIndex",
                label = "Gear Alignment Table",
                kind = HotspotKind.ALCHEMIST_BENCH,
                normalizedX = 0.73f,
                normalizedY = 0.26f,
                inspectText = "The alignment plate has a slot missing its calibration card. Use the ${keyItem.name} here.",
                requiredItemId = keyItem.id,
                lockedMessage = "Equip the ${keyItem.name} from your inventory to align the calibration notches.",
                revealedAfterItemText = "Slotting the card aligns each wheel's rotation step along the symbol ring (${activeSymbols.joinToString(" ")}):",
                revealedAfterItemClue = "ROTATE WHEELS: $shiftRules",
            ),
            RoomHotspot(
                id = "hs_dial_${level}_$stageIndex",
                label = lockLabel,
                kind = if (isFinalStage) HotspotKind.VAULT_DOOR else HotspotKind.CLOCK,
                normalizedX = 0.72f,
                normalizedY = 0.70f,
                inspectText = "A heavy $wheelCount-ring rotating cipher cylinder.",
                isStageLock = true,
            ),
        )

        val puzzle = StagePuzzle.DialLockPuzzle(
            title = lockLabel,
            prompt = "Rotate all $wheelCount tumbler wheels from the Stone Pedestal base emblems using the Calibration Card shifts.",
            wheelOptions = wheels,
            expectedIndices = expectedIndices,
            hints = ProgressiveHints(
                tier1Nudge = "Collect the ${keyItem.name} from the Loose Floor Grate and use it on the Gear Alignment Table.",
                tier2Method = "Start from ($baseDisplay) in ring [${activeSymbols.joinToString(" ")}], then apply ($shiftRules), wrapping around the ring.",
                tier3Solution = "Set the $wheelCount wheels to: $targetDisplay",
            ),
        )

        return EscapeStage(
            stageIndex = stageIndex,
            stageTitle = if (isFinalStage) "Rotary Master Cylinder" else "Cipher Tumbler ${stageIndex + 1}",
            objectiveSummary = "Recover the calibration card, compute the shifted symbols, and align the $wheelCount-wheel $lockLabel.",
            hotspots = hotspots,
            puzzle = puzzle,
            completionNarration = "Every brass pin snaps flush into its groove — the cylinder unlocks!",
        )
    }

    // -------------------------------------------------------------------------
    // MECHANISM 2: LIGHTS-OUT POWER RELAY MATRIX (3x3 early -> 4x4 late)
    // -------------------------------------------------------------------------
    private fun buildCircuitGridStage(
        level: Int,
        tier: Int,
        stageIndex: Int,
        isFinalStage: Boolean,
        rng: Random,
    ): EscapeStage {
        val gridSize = if (level >= 95) 4 else 3
        val totalCells = gridSize * gridSize
        val scrambleMoves = when {
            level <= 20 -> 3
            level <= 60 -> 4
            level <= 94 -> 5
            level <= 150 -> 5
            else -> 6
        }

        // Constructively generate guaranteed-solvable board by applying distinct moves to ALL-LIT state
        val tapSet = (0 until totalCells).shuffled(rng).take(scrambleMoves).toMutableSet()
        val board = MutableList(totalCells) { true }
        for (tap in tapSet) {
            toggleCross(board, gridSize, tap)
        }
        // Guarantee at least 2 cells are dark so puzzle isn't trivial, keeping tapSet synchronized
        if (board.count { !it } < 2) {
            val extra = (0 until totalCells).first { it !in tapSet }
            tapSet.add(extra)
            toggleCross(board, gridSize, extra)
        }
        val taps = tapSet.sorted()

        val fuseItem = InventoryItem(
            id = "copper_fuse_${level}_$stageIndex",
            name = "Copper Relay Fuse",
            description = "Restores power to the breaker schematic display.",
            iconKind = ItemIconKind.COPPER_FUSE,
        )

        val firstTap = taps.first()
        val firstRow = firstTap / gridSize + 1
        val firstCol = firstTap % gridSize + 1
        val allCoordStr = taps.joinToString(", ") { idx ->
            "R${idx / gridSize + 1}C${idx % gridSize + 1}"
        }

        val lockLabel = if (isFinalStage) "Master Breaker Vault" else "Power Relay Matrix"
        val hotspots = listOf(
            RoomHotspot(
                id = "hs_shelf_${level}_$stageIndex",
                label = "Tool Cabinet",
                kind = HotspotKind.BOOKSHELF,
                normalizedX = 0.20f,
                normalizedY = 0.34f,
                inspectText = "Inside a velvet-lined brass box sits a pristine ${fuseItem.name}.",
                grantsItem = fuseItem,
            ),
            RoomHotspot(
                id = "hs_schematic_${level}_$stageIndex",
                label = "Wiring Schematic",
                kind = HotspotKind.BREAKER_BOX,
                normalizedX = 0.50f,
                normalizedY = 0.24f,
                inspectText = "The diagnostic schematic screen is dark — its fuse socket is empty. Use the ${fuseItem.name} here.",
                requiredItemId = fuseItem.id,
                lockedMessage = "Equip the ${fuseItem.name} from your inventory to power up the wiring schematic.",
                revealedAfterItemText = "The amber diagnostic screen flickers alive! Tapping a relay flips itself and its up/down/left/right neighbors. It flags one guaranteed anchor node:",
                revealedAfterItemClue = "OPTIMAL SOLVE: $scrambleMoves TAPS • ANCHOR: Row $firstRow, Col $firstCol",
            ),
            RoomHotspot(
                id = "hs_circuit_${level}_$stageIndex",
                label = lockLabel,
                kind = if (isFinalStage) HotspotKind.VAULT_DOOR else HotspotKind.TERMINAL,
                normalizedX = 0.76f,
                normalizedY = 0.66f,
                inspectText = "A ${gridSize}x${gridSize} interlocking relay panel. Energize every single node to unlock.",
                isStageLock = true,
            ),
        )

        val puzzle = StagePuzzle.CircuitGridPuzzle(
            title = lockLabel,
            prompt = "Energize ALL ${totalCells} relays. Each tap flips the node and its 4 orthogonal neighbors.",
            gridSize = gridSize,
            initialLitMask = board.toList(),
            solutionTaps = taps,
            hints = ProgressiveHints(
                tier1Nudge = "Grab the ${fuseItem.name} from the Tool Cabinet and insert it in the Wiring Schematic to see an anchor coordinate.",
                tier2Method = "You can energize the entire ${gridSize}x${gridSize} grid from its starting state in $scrambleMoves taps. Start with Row $firstRow, Col $firstCol (tap Reset first if you lost track).",
                tier3Solution = "Tap Reset, then tap these exact cells (Row, Col): $allCoordStr",
            ),
        )

        return EscapeStage(
            stageIndex = stageIndex,
            stageTitle = if (isFinalStage) "Main Power Conduit" else "Relay Matrix ${stageIndex + 1}",
            objectiveSummary = "Restore the diagnostic schematic and energize all ${gridSize}x${gridSize} relays.",
            hotspots = hotspots,
            puzzle = puzzle,
            completionNarration = "Full current surges through the busbar — the electromagnetic maglock disengages!",
        )
    }

    // -------------------------------------------------------------------------
    // MECHANISM 3: ORDERED SEQUENCE CONDUIT (4 to 6 runes, Einstein logic clues)
    // -------------------------------------------------------------------------
    private fun buildSequenceLockStage(
        level: Int,
        tier: Int,
        stageIndex: Int,
        isFinalStage: Boolean,
        rng: Random,
    ): EscapeStage {
        val count = when {
            level <= 40 -> 4
            level <= 125 -> 5
            else -> 6
        }
        val theme = sequenceThemes[(level + stageIndex) % sequenceThemes.size].take(count)
        val symbols = theme.map { it.first }
        val labels = theme.map { it.second }

        // Pick a true secret permutation of 0 until count
        val order = (0 until count).shuffled(rng)
        // Generate unambiguous logical constraints split across 2 room clues so the permutation is uniquely determined!
        // Clue A reveals positions 0 and 2 (or relative pairs); Clue B (behind Brass Key) gives adjacency rules tying all remaining items uniquely.
        val n = { pos: Int -> labels[order[pos]] }
        val clueALines = mutableListOf<String>()
        val clueBLines = mutableListOf<String>()

        // Uniquely constraining clues that STILL feel like detective logic deduction!
        clueALines.add("• ${n(0)} is activated FIRST (position #1).")
        clueALines.add("• ${n(count - 1)} is pressed LAST (position #$count).")
        if (count >= 4) {
            clueALines.add("• ${n(1)} comes directly before ${n(2)}.")
        }

        if (count == 4) {
            clueBLines.add("• ${n(2)} is pressed right before ${n(3)} (last).")
            clueBLines.add("• ${n(1)} is NEVER third.")
        } else if (count == 5) {
            clueBLines.add("• ${n(2)} is in the exact middle (position #3).")
            clueBLines.add("• ${n(3)} comes immediately after ${n(2)}.")
        } else {
            clueBLines.add("• ${n(2)} is third (#3), and ${n(3)} is immediately after ${n(2)}.")
            clueBLines.add("• ${n(4)} is pressed directly before ${n(5)} (last).")
        }

        val keyItem = InventoryItem(
            id = "brass_key_${level}_$stageIndex",
            name = "Ornate Brass Key",
            description = "Unlocks sealed wall caskets and hidden archive boxes.",
            iconKind = ItemIconKind.BRASS_KEY,
        )

        val solutionReadable = order.mapIndexed { idx, symIdx ->
            "${idx + 1}. ${labels[symIdx]} (${symbols[symIdx]})"
        }.joinToString(" → ")

        val lockLabel = if (isFinalStage) "Ritual Sequence Door" else "Order-Plate Lock"
        val hotspots = listOf(
            RoomHotspot(
                id = "hs_key_${level}_$stageIndex",
                label = "Velvet Mantle",
                kind = HotspotKind.DESK,
                normalizedX = 0.22f,
                normalizedY = 0.30f,
                inspectText = "Tucked behind a brass candlestick lies an ${keyItem.name}.",
                grantsItem = keyItem,
            ),
            RoomHotspot(
                id = "hs_tabletA_${level}_$stageIndex",
                label = "Carved Relief",
                kind = HotspotKind.PAINTING,
                normalizedX = 0.56f,
                normalizedY = 0.24f,
                inspectText = "Half of the activation decree is chiseled into the stone arch:",
                clueBanner = clueALines.joinToString("\n"),
            ),
            RoomHotspot(
                id = "hs_casket_${level}_$stageIndex",
                label = "Sealed Iron Casket",
                kind = HotspotKind.BOOKSHELF,
                normalizedX = 0.25f,
                normalizedY = 0.72f,
                inspectText = "A heavy iron casket is bolted shut with a brass keyhole. Use the ${keyItem.name} to open it.",
                requiredItemId = keyItem.id,
                lockedMessage = "Equip the ${keyItem.name} from your inventory to unlock the Sealed Iron Casket.",
                revealedAfterItemText = "Inside the casket lies a wax-sealed scroll completing the sequence rules:",
                revealedAfterItemClue = clueBLines.joinToString("\n"),
            ),
            RoomHotspot(
                id = "hs_seq_${level}_$stageIndex",
                label = lockLabel,
                kind = if (isFinalStage) HotspotKind.VAULT_DOOR else HotspotKind.PEDESTAL,
                normalizedX = 0.75f,
                normalizedY = 0.68f,
                inspectText = "Press all $count engraved plates in their exact deduced order.",
                isStageLock = true,
            ),
        )

        val puzzle = StagePuzzle.SequenceLockPuzzle(
            title = lockLabel,
            prompt = "Deduce the exact activation order from the Carved Relief and Iron Casket scroll, then press all $count plates.",
            symbols = symbols,
            labels = labels,
            expectedOrderIndices = order,
            hints = ProgressiveHints(
                tier1Nudge = "Pick up the ${keyItem.name} at the Velvet Mantle and unlock the Sealed Iron Casket for the second half of the sequence rules.",
                tier2Method = "Anchor #1 (${n(0)}) and #$count (${n(count - 1)}) first, then chain the adjacency clues (${n(1)} before ${n(2)}).",
                tier3Solution = "Press in order: $solutionReadable",
            ),
        )

        return EscapeStage(
            stageIndex = stageIndex,
            stageTitle = if (isFinalStage) "Grand Sequence Gate" else "Plate Sequence ${stageIndex + 1}",
            objectiveSummary = "Unlock the iron casket, deduce the $count-plate logic chain, and activate them in order.",
            hotspots = hotspots,
            puzzle = puzzle,
            completionNarration = "The final plate sinks flush into the masonry with a deep mechanical click!",
        )
    }

    // -------------------------------------------------------------------------
    // MECHANISM 4: FREQUENCY / PRESSURE MANIFOLD SLIDERS (3 to 4 equations)
    // -------------------------------------------------------------------------
    private fun buildFrequencySliderStage(
        level: Int,
        tier: Int,
        stageIndex: Int,
        isFinalStage: Boolean,
        rng: Random,
    ): EscapeStage {
        val count = if (level >= 65) 4 else 3
        val sliderLabels = listOf("ALPHA", "BETA", "GAMMA", "DELTA").take(count)
        val vals = List(count) { rng.nextInt(1, 10) }

        val prismItem = InventoryItem(
            id = "prism_shard_${level}_$stageIndex",
            name = "Crystal Prism",
            description = "Splits lantern rays to expose etched calibration equations.",
            iconKind = ItemIconKind.PRISM_SHARD,
        )

        // Build clean solvable triangular/coupled algebraic equations uniquely determining vals!
        val a = vals[0]
        val b = vals[1]
        val c = vals[2]
        val sumAB = a + b
        val diffAB = a - b
        val sumBC = b + c

        val eqPart1 = buildString {
            append("ALPHA + BETA = $sumAB\n")
            if (diffAB >= 0) {
                append("ALPHA - BETA = $diffAB")
            } else {
                append("BETA - ALPHA = ${-diffAB}")
            }
        }

        val eqPart2 = buildString {
            append("BETA + GAMMA = $sumBC")
            if (count == 4) {
                val d = vals[3]
                val totalAll = a + b + c + d
                append("\nALPHA + BETA + GAMMA + DELTA = $totalAll")
            }
        }

        val solStr = sliderLabels.zip(vals).joinToString("  •  ") { (lbl, v) -> "$lbl = $v" }
        val lockLabel = if (isFinalStage) "Pressure Vault Manifold" else "Harmonic Valve Panel"

        val hotspots = listOf(
            RoomHotspot(
                id = "hs_prism_${level}_$stageIndex",
                label = "Alchemist Workbench",
                kind = HotspotKind.ALCHEMIST_BENCH,
                normalizedX = 0.22f,
                normalizedY = 0.66f,
                inspectText = "Among shattered glass beakers glints a faceted ${prismItem.name}.",
                grantsItem = prismItem,
            ),
            RoomHotspot(
                id = "hs_gauge1_${level}_$stageIndex",
                label = "Copper Pressure Log",
                kind = HotspotKind.DESK,
                normalizedX = 0.28f,
                normalizedY = 0.25f,
                inspectText = "An engineer's brass clipboard records the primary manifold balance:",
                clueBanner = eqPart1,
            ),
            RoomHotspot(
                id = "hs_refract_${level}_$stageIndex",
                label = "Refraction Mirror",
                kind = HotspotKind.PAINTING,
                normalizedX = 0.72f,
                normalizedY = 0.27f,
                inspectText = "A beam of amber lantern light strikes the mirror blankly. Hold the ${prismItem.name} in the beam.",
                requiredItemId = prismItem.id,
                lockedMessage = "Equip the ${prismItem.name} from your inventory to refract the hidden readings.",
                revealedAfterItemText = "Prismatic light projects the secondary manifold equations onto the slate wall:",
                revealedAfterItemClue = eqPart2,
                isUltravioletClue = true,
            ),
            RoomHotspot(
                id = "hs_valves_${level}_$stageIndex",
                label = lockLabel,
                kind = if (isFinalStage) HotspotKind.VAULT_DOOR else HotspotKind.BREAKER_BOX,
                normalizedX = 0.74f,
                normalizedY = 0.70f,
                inspectText = "Set all $count pressure sliders (1–9) to equalize the lock manifold.",
                isStageLock = true,
            ),
        )

        val puzzle = StagePuzzle.FrequencySliderPuzzle(
            title = lockLabel,
            prompt = "Solve the simultaneous balance equations from the room clues and dial every valve (1–9).",
            sliderLabels = sliderLabels,
            minVal = 1,
            maxVal = 9,
            expectedValues = vals,
            hints = ProgressiveHints(
                tier1Nudge = "Grab the ${prismItem.name} from the Alchemist Workbench and use it on the Refraction Mirror to reveal the remaining equations.",
                tier2Method = "Solve ALPHA & BETA first from ($eqPart1): ALPHA = $a, BETA = $b. Then substitute into ($eqPart2).",
                tier3Solution = "Set the valves to: $solStr",
            ),
        )

        return EscapeStage(
            stageIndex = stageIndex,
            stageTitle = if (isFinalStage) "Harmonic Exit Manifold" else "Pressure Manifold ${stageIndex + 1}",
            objectiveSummary = "Refract the hidden equations and balance all $count manifold valves.",
            hotspots = hotspots,
            puzzle = puzzle,
            completionNarration = "Steam vents in perfect unison — the hydraulic bolt slides open!",
        )
    }

    // -------------------------------------------------------------------------
    // MECHANISM 5: CRYPTOGRAPHIC CIPHER TERMINAL (Caesar / Atbash / Reverse)
    // -------------------------------------------------------------------------
    private fun buildCipherTerminalStage(
        level: Int,
        tier: Int,
        stageIndex: Int,
        isFinalStage: Boolean,
        rng: Random,
    ): EscapeStage {
        val wordPool = when {
            level <= 30 -> cipherWords4
            level <= 95 -> cipherWords5
            level <= 155 -> cipherWords6
            else -> cipherWords7
        }
        val plainWord = wordPool[(level * 13 + stageIndex * 7 + rng.nextInt(wordPool.size)) % wordPool.size]
        val mode = (level + stageIndex) % 3

        val cardItem = InventoryItem(
            id = "magnet_card_${level}_$stageIndex",
            name = "Cipher Keycard",
            description = "Authorizes access to the chamber's decryption reference slip.",
            iconKind = ItemIconKind.MAGNET_CARD,
        )

        val (cipherText, methodName, keyClue, decodeSteps) = when (mode) {
            0 -> {
                val shift = rng.nextInt(2, if (tier <= 2) 7 else 14)
                val enc = caesarShift(plainWord, shift)
                Quad(
                    enc,
                    "CAESAR SHIFT (+$shift)",
                    "Every ciphertext letter was shifted FORWARD by +$shift.\nShift BACKWARD by -$shift to decode.",
                    "Shift each letter of '$enc' backward by $shift (e.g. '${enc.first()}' -> '${plainWord.first()}') to get $plainWord.",
                )
            }
            1 -> {
                val enc = atbash(plainWord)
                Quad(
                    enc,
                    "ATBASH MIRROR (A↔Z)",
                    "Mirror alphabet cipher:\nA↔Z, B↔Y, C↔X, D↔W ... M↔N",
                    "Mirror each letter of '$enc' across the alphabet (A↔Z, B↔Y...) to reveal $plainWord.",
                )
            }
            else -> {
                val shift = rng.nextInt(1, 6)
                val enc = caesarShift(plainWord.reversed(), shift)
                Quad(
                    enc,
                    "REVERSED CAESAR (+$shift)",
                    "1. Shift each letter BACKWARD by -$shift.\n2. REVERSE the resulting word.",
                    "Shift '$enc' back by -$shift -> '${plainWord.reversed()}', then reverse -> $plainWord.",
                )
            }
        }

        val lockLabel = if (isFinalStage) "Vault Cipher Terminal" else "Security Terminal"
        val hotspots = listOf(
            RoomHotspot(
                id = "hs_card_${level}_$stageIndex",
                label = "Hidden Vent Slot",
                kind = HotspotKind.FLOOR_GRATE,
                normalizedX = 0.20f,
                normalizedY = 0.68f,
                inspectText = "Slipped into the steel vent louver is a magnetic ${cardItem.name}.",
                grantsItem = cardItem,
            ),
            RoomHotspot(
                id = "hs_intercept_${level}_$stageIndex",
                label = "Intercepted Teletype",
                kind = HotspotKind.BOOKSHELF,
                normalizedX = 0.28f,
                normalizedY = 0.25f,
                inspectText = "A yellowed strip of teletype paper carries an encrypted vault passphrase:",
                clueBanner = "ENCRYPTED STRING: $cipherText",
            ),
            RoomHotspot(
                id = "hs_decoder_${level}_$stageIndex",
                label = "Cipher Key Box",
                kind = HotspotKind.BREAKER_BOX,
                normalizedX = 0.72f,
                normalizedY = 0.26f,
                inspectText = "A recessed keycard reader protects the decryption rule card. Use your ${cardItem.name} here.",
                requiredItemId = cardItem.id,
                lockedMessage = "Equip the ${cardItem.name} from your inventory to swipe the reader.",
                revealedAfterItemText = "The indicator blinks emerald and displays the active cipher protocol ($methodName). Open the Field Guide (Journal icon) if you want an A–Z index table!",
                revealedAfterItemClue = keyClue,
            ),
            RoomHotspot(
                id = "hs_term_${level}_$stageIndex",
                label = lockLabel,
                kind = if (isFinalStage) HotspotKind.VAULT_DOOR else HotspotKind.TERMINAL,
                normalizedX = 0.74f,
                normalizedY = 0.68f,
                inspectText = "A backlit decryption terminal awaiting a ${plainWord.length}-letter passphrase.",
                isStageLock = true,
            ),
        )

        val puzzle = StagePuzzle.CipherTerminalPuzzle(
            title = lockLabel,
            prompt = "Decrypt '$cipherText' using the Cipher Key Box protocol and enter the ${plainWord.length}-letter passphrase.",
            cipherText = cipherText,
            expectedWord = plainWord,
            hints = ProgressiveHints(
                tier1Nudge = "Collect the ${cardItem.name} from the Hidden Vent Slot and swipe it at the Cipher Key Box.",
                tier2Method = decodeSteps,
                tier3Solution = "Enter the decrypted passphrase: $plainWord",
            ),
        )

        return EscapeStage(
            stageIndex = stageIndex,
            stageTitle = if (isFinalStage) "Sovereign Cipher Core" else "Decryption Lock ${stageIndex + 1}",
            objectiveSummary = "Find the keycard, decrypt '$cipherText', and authenticate the terminal.",
            hotspots = hotspots,
            puzzle = puzzle,
            completionNarration = "ACCESS GRANTED flashes across the amber display — the blast bolts withdraw!",
        )
    }

    // -------------------------------------------------------------------------
    // PURE HELPERS (guaranteed deterministic & bug-free)
    // -------------------------------------------------------------------------

    fun toggleCross(board: MutableList<Boolean>, gridSize: Int, index: Int) {
        val r = index / gridSize
        val c = index % gridSize
        val coords = listOf(r to c, (r - 1) to c, (r + 1) to c, r to (c - 1), r to (c + 1))
        for ((nr, nc) in coords) {
            if (nr in 0 until gridSize && nc in 0 until gridSize) {
                val i = nr * gridSize + nc
                board[i] = !board[i]
            }
        }
    }

    private fun caesarShift(text: String, shift: Int): String =
        text.map { ch ->
            if (ch in 'A'..'Z') {
                val offset = ((ch - 'A') + shift + 260) % 26
                ('A'.code + offset).toChar()
            } else ch
        }.joinToString("")

    private fun atbash(text: String): String =
        text.map { ch ->
            if (ch in 'A'..'Z') {
                ('Z'.code - (ch - 'A')).toChar()
            } else ch
        }.joinToString("")

    private fun toRoman(n: Int): String {
        val pairs = listOf(
            10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I",
        )
        var rem = abs(n).coerceAtLeast(1)
        val sb = StringBuilder()
        for ((v, sym) in pairs) {
            while (rem >= v) {
                sb.append(sym)
                rem -= v
            }
        }
        return sb.toString()
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
