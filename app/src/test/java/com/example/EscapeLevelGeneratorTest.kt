package com.example

import com.example.game.engine.EscapeLevelGenerator
import com.example.game.model.StagePuzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EscapeLevelGeneratorTest {

    @Test
    fun all200LevelsGenerateAndAreMathematicallySolvable() {
        for (levelNum in 1..200) {
            val level = EscapeLevelGenerator.getLevel(levelNum)
            assertEquals(levelNum, level.levelNumber)
            assertTrue("Level $levelNum must have at least 2 stages", level.stages.size >= 2)

            level.stages.forEach { stage ->
                assertTrue(stage.hotspots.any { it.isStageLock })
                assertTrue(stage.puzzle.hints.tier1Nudge.isNotBlank())
                assertTrue(stage.puzzle.hints.tier2Method.isNotBlank())
                assertTrue(stage.puzzle.hints.tier3Solution.isNotBlank())

                when (val puzzle = stage.puzzle) {
                    is StagePuzzle.KeypadPuzzle -> {
                        assertEquals(puzzle.codeLength, puzzle.expectedCode.length)
                        assertTrue(puzzle.expectedCode.all { it.isDigit() })
                    }
                    is StagePuzzle.DialLockPuzzle -> {
                        assertEquals(puzzle.wheelOptions.size, puzzle.expectedIndices.size)
                        puzzle.expectedIndices.forEachIndexed { i, target ->
                            assertTrue(target in puzzle.wheelOptions[i].indices)
                        }
                    }
                    is StagePuzzle.CircuitGridPuzzle -> {
                        val board = puzzle.initialLitMask.toMutableList()
                        for (tap in puzzle.solutionTaps) {
                            EscapeLevelGenerator.toggleCross(board, puzzle.gridSize, tap)
                        }
                        assertTrue(
                            "Level $levelNum stage ${stage.stageIndex} circuit solutionTaps must light all cells",
                            board.all { it },
                        )
                    }
                    is StagePuzzle.SequenceLockPuzzle -> {
                        assertEquals(puzzle.symbols.size, puzzle.expectedOrderIndices.size)
                        assertEquals(puzzle.symbols.indices.toSet(), puzzle.expectedOrderIndices.toSet())
                    }
                    is StagePuzzle.FrequencySliderPuzzle -> {
                        assertEquals(puzzle.sliderLabels.size, puzzle.expectedValues.size)
                        puzzle.expectedValues.forEach { v ->
                            assertTrue(v in puzzle.minVal..puzzle.maxVal)
                        }
                    }
                    is StagePuzzle.CipherTerminalPuzzle -> {
                        assertTrue(puzzle.expectedWord.length >= 4)
                        assertTrue(puzzle.cipherText.length == puzzle.expectedWord.length)
                    }
                }
            }
        }

        // Verify progressive length scaling
        assertEquals(2, EscapeLevelGenerator.getLevel(1).stages.size)
        assertTrue(EscapeLevelGenerator.getLevel(50).stages.size >= 4)
        assertTrue(EscapeLevelGenerator.getLevel(100).stages.size >= 5)
        assertEquals(6, EscapeLevelGenerator.getLevel(200).stages.size)
    }
}
