package io.ionic.libs.ioncameralib.imageeditor

import android.graphics.Bitmap

/**
 * The net result of the rotate-left and flip operations applied to the image being edited.
 *
 * Rotating and flipping compose into one of eight orientations, so there is no need to keep
 * every operation. The edited image is always:
 * `rotateLeft` applied [quarterTurns] times to (the original image, flipped if [isFlipped]).
 */
data class IONCAMRImageEditState(
    val quarterTurns: Int = 0,
    val isFlipped: Boolean = false
) {
    init {
        require(quarterTurns in 0..3) { "quarterTurns must be between 0 and 3" }
    }

    /** The state after rotating the current image 90° to the left. */
    fun rotatedLeft() = copy(quarterTurns = (quarterTurns + 1) % 4)

    /**
     * The state after flipping the current image horizontally.
     * A mirror reverses the direction of the rotations done before it, hence the negated turns.
     */
    fun flipped() = IONCAMRImageEditState(
        quarterTurns = (4 - quarterTurns) % 4,
        isFlipped = !isFlipped
    )

    /**
     * Applies this state to an image that has none of the operations applied yet.
     * Flipping first and rotating after keeps the replay at most one flip and three rotations.
     */
    suspend fun applyTo(image: Bitmap, controller: IONCAMRImageEditorControllerInterface): Bitmap {
        var result = image
        if (isFlipped) result = controller.flip(result)
        repeat(quarterTurns) { result = controller.rotateLeft(result) }
        return result
    }
}
