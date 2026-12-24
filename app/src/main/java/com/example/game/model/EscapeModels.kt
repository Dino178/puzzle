package com.example.game.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CopperWarm
import com.example.ui.theme.CyanHolo
import com.example.ui.theme.EmeraldSolved
import com.example.ui.theme.UltravioletClue

enum class WingId(
    val index: Int,
    val title: String,
    val subtitle: String,
    val levelRange: IntRange,
    val difficultyLabel: String,
    val accentColor: Color,
    @DrawableRes val bannerRes: Int,
) {
    CLOCKMAKER_ANNEX(
        index = 0,
        title = "Clockmaker's Annex",
        subtitle = "Brass pendulums, hidden drawers, and inaugural vault seals",
        levelRange = 1..25,
        difficultyLabel = "Adept",
        accentColor = BurnishedGold,
        bannerRes = R.drawable.img_wing_clockwork_1798086316601,
    ),
    CARTOGRAPHER_STUDY(
        index = 1,
        title = "Cartographer's Study",
        subtitle = "UV star charts, compass relays, and layered map ciphers",
        levelRange = 26..50,
        difficultyLabel = "Challenging",
        accentColor = AmberGlow,
        bannerRes = R.drawable.img_wing_clockwork_1798086316601,
    ),
    ALCHEMIST_CELLAR(
        index = 2,
        title = "Alchemist's Cellar",
        subtitle = "Pressurized manifolds, transmutation dials, and three-lock crypts",
        levelRange = 51..75,
        difficultyLabel = "Hard",
        accentColor = EmeraldSolved,
        bannerRes = R.drawable.img_wing_alchemist_1798086317273,
    ),
    OBSIDIAN_ARCHIVE(
        index = 3,
        title = "Obsidian Archive",
        subtitle = "Encrypted ledgers, blacklight frescoes, and chained tool locks",
        levelRange = 76..100,
        difficultyLabel = "Very Hard",
        accentColor = UltravioletClue,
        bannerRes = R.drawable.img_wing_alchemist_1798086317273,
    ),
    IRON_SUBVAULT(
        index = 4,
        title = "Iron Sub-Vault",
        subtitle = "4x4 relay matrices, hexadecimal safes, and four-stage corridors",
        levelRange = 101..125,
        difficultyLabel = "Expert",
        accentColor = CopperWarm,
        bannerRes = R.drawable.img_wing_cyber_1798086315051,
    ),
    MIRROR_CATACOMBS(
        index = 5,
        title = "Mirror Catacombs",
        subtitle = "Reflected alphabets, twin harmonic valves, and multi-chamber traps",
        levelRange = 126..150,
        difficultyLabel = "Master",
        accentColor = CyanHolo,
        bannerRes = R.drawable.img_wing_alchemist_1798086317273,
    ),
    MONOLITH_CORE(
        index = 6,
        title = "Monolith Core",
        subtitle = "Five-stage obsidian chambers with hybrid logic and cryptographic cores",
        levelRange = 151..175,
        difficultyLabel = "Grandmaster",
        accentColor = CyanHolo,
        bannerRes = R.drawable.img_wing_cyber_1798086315051,
    ),
    SOVEREIGN_SANCTUM(
        index = 7,
        title = "Sovereign Sanctum",
        subtitle = "The deepest 25 vaults — marathon six-lock gauntlets of pure deduction",
        levelRange = 176..200,
        difficultyLabel = "Mythic",
        accentColor = BurnishedGold,
        bannerRes = R.drawable.img_vault_hero_1798086314994,
    );

    companion object {
        fun forLevel(levelNumber: Int): WingId =
            entries.firstOrNull { levelNumber in it.levelRange } ?: CLOCKMAKER_ANNEX
    }
}

enum class HotspotKind {
    DESK,
    PAINTING,
    CLOCK,
    BOOKSHELF,
    FLOOR_GRATE,
    BREAKER_BOX,
    ALCHEMIST_BENCH,
    PEDESTAL,
    TERMINAL,
    VAULT_DOOR,
}

enum class ItemIconKind {
    UV_TORCH,
    BRASS_KEY,
    CIPHER_LENS,
    COPPER_FUSE,
    LEDGER_PAGE,
    PRISM_SHARD,
    MAGNET_CARD,
}

data class InventoryItem(
    val id: String,
    val name: String,
    val description: String,
    val iconKind: ItemIconKind,
)

data class RoomHotspot(
    val id: String,
    val label: String,
    val kind: HotspotKind,
    val normalizedX: Float, // 0.12f .. 0.88f
    val normalizedY: Float, // 0.18f .. 0.82f
    val inspectText: String,
    val clueBanner: String? = null,
    val grantsItem: InventoryItem? = null,
    val requiredItemId: String? = null,
    val lockedMessage: String? = null,
    val revealedAfterItemText: String? = null,
    val revealedAfterItemClue: String? = null,
    val isUltravioletClue: Boolean = false,
    val isStageLock: Boolean = false,
)

data class ProgressiveHints(
    val tier1Nudge: String,
    val tier2Method: String,
    val tier3Solution: String,
)

sealed interface StagePuzzle {
    val title: String
    val prompt: String
    val hints: ProgressiveHints

    data class KeypadPuzzle(
        override val title: String,
        override val prompt: String,
        val expectedCode: String,
        val codeLength: Int,
        override val hints: ProgressiveHints,
    ) : StagePuzzle

    data class DialLockPuzzle(
        override val title: String,
        override val prompt: String,
        val wheelOptions: List<List<String>>,
        val expectedIndices: List<Int>,
        override val hints: ProgressiveHints,
    ) : StagePuzzle

    data class CircuitGridPuzzle(
        override val title: String,
        override val prompt: String,
        val gridSize: Int, // 3 or 4
        val initialLitMask: List<Boolean>,
        val solutionTaps: List<Int>, // guaranteed minimal taps to solve
        override val hints: ProgressiveHints,
    ) : StagePuzzle

    data class SequenceLockPuzzle(
        override val title: String,
        override val prompt: String,
        val symbols: List<String>,
        val labels: List<String>,
        val expectedOrderIndices: List<Int>,
        override val hints: ProgressiveHints,
    ) : StagePuzzle

    data class FrequencySliderPuzzle(
        override val title: String,
        override val prompt: String,
        val sliderLabels: List<String>,
        val minVal: Int,
        val maxVal: Int,
        val expectedValues: List<Int>,
        override val hints: ProgressiveHints,
    ) : StagePuzzle

    data class CipherTerminalPuzzle(
        override val title: String,
        override val prompt: String,
        val cipherText: String,
        val expectedWord: String,
        override val hints: ProgressiveHints,
    ) : StagePuzzle
}

data class EscapeStage(
    val stageIndex: Int,
    val stageTitle: String,
    val objectiveSummary: String,
    val hotspots: List<RoomHotspot>,
    val puzzle: StagePuzzle,
    val completionNarration: String,
)

data class EscapeRoomLevel(
    val levelNumber: Int,
    val wing: WingId,
    val roomTitle: String,
    val roomLore: String,
    val isBossVault: Boolean,
    val parTimeSec: Int,
    val stages: List<EscapeStage>,
)
