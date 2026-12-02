package io.ionic.libs.ioncameralib.imageeditor

import org.junit.Assert.assertEquals
import org.junit.Test

class IONCAMRImageEditStateTests {

    private enum class Op { ROTATE_LEFT, FLIP }

    private fun rotateLeft(grid: List<List<Int>>): List<List<Int>> {
        val height = grid.size
        val width = grid[0].size
        return List(width) { row -> List(height) { column -> grid[column][width - 1 - row] } }
    }

    private fun flip(grid: List<List<Int>>): List<List<Int>> = grid.map { it.reversed() }

    // asymmetric on purpose: every orientation of it is different
    private val original = listOf(
        listOf(1, 2, 3),
        listOf(4, 5, 6)
    )

    private fun applyOperations(operations: List<Op>) = operations.fold(original) { grid, op ->
        when (op) {
            Op.ROTATE_LEFT -> rotateLeft(grid)
            Op.FLIP -> flip(grid)
        }
    }

    private fun applyState(state: IONCAMRImageEditState): List<List<Int>> {
        var grid = original
        if (state.isFlipped) grid = flip(grid)
        repeat(state.quarterTurns) { grid = rotateLeft(grid) }
        return grid
    }

    private fun stateAfter(operations: List<Op>) = operations.fold(IONCAMRImageEditState()) { state, op ->
        when (op) {
            Op.ROTATE_LEFT -> state.rotatedLeft()
            Op.FLIP -> state.flipped()
        }
    }

    @Test
    fun givenAnyOperationSequenceWhenReplayingTheStateThenTheImageIsTheSameAsApplyingEveryOperation() {
        for (length in 0..8) {
            for (bits in 0 until (1 shl length)) {
                val operations = List(length) { if ((bits shr it) and 1 == 0) Op.ROTATE_LEFT else Op.FLIP }
                assertEquals(
                    "sequence $operations",
                    applyOperations(operations),
                    applyState(stateAfter(operations))
                )
            }
        }
    }

    @Test
    fun givenFourRotationsWhenRotatingLeftThenStateIsUnchanged() {
        val state = (1..4).fold(IONCAMRImageEditState()) { current, _ -> current.rotatedLeft() }
        assertEquals(IONCAMRImageEditState(), state)
    }

    @Test
    fun givenTwoFlipsWhenFlippingThenStateIsUnchanged() {
        assertEquals(IONCAMRImageEditState(), IONCAMRImageEditState().flipped().flipped())
    }

    @Test
    fun givenRotationBeforeFlipWhenFlippingThenTheRotationDirectionIsReversed() {
        val state = IONCAMRImageEditState().rotatedLeft().flipped()
        assertEquals(IONCAMRImageEditState(quarterTurns = 3, isFlipped = true), state)
    }
}
