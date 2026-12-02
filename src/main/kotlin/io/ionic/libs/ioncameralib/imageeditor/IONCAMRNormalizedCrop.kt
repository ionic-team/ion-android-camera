package io.ionic.libs.ioncameralib.imageeditor

import kotlin.math.roundToInt

/** A rectangle in pixels. */
data class IONCAMRPixelFrame(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
}

/**
 * A crop rectangle as fractions (0..1) of the frame that limits it (the image on screen).
 * Unlike pixels, it stays valid when the limits change, e.g. after a screen rotation.
 */
data class IONCAMRNormalizedCrop(val left: Float, val top: Float, val right: Float, val bottom: Float) {

    /**
     * Converts back to pixels inside [limits], keeping at least [minWidth] x [minHeight] pixels
     * (never more than the limits themselves) and staying inside the limits.
     */
    fun toPixelFrame(limits: IONCAMRPixelFrame, minWidth: Int, minHeight: Int): IONCAMRPixelFrame {
        val (left, right) = fitAxis(
            start = limits.left + (this.left * limits.width).roundToInt(),
            end = limits.left + (this.right * limits.width).roundToInt(),
            limitStart = limits.left,
            limitEnd = limits.right,
            minSize = minWidth
        )
        val (top, bottom) = fitAxis(
            start = limits.top + (this.top * limits.height).roundToInt(),
            end = limits.top + (this.bottom * limits.height).roundToInt(),
            limitStart = limits.top,
            limitEnd = limits.bottom,
            minSize = minHeight
        )
        return IONCAMRPixelFrame(left, top, right, bottom)
    }

    companion object {
        /** Returns null if [limits] has no area, as there is nothing to be relative to. */
        fun fromPixelFrame(frame: IONCAMRPixelFrame, limits: IONCAMRPixelFrame): IONCAMRNormalizedCrop? {
            if (limits.width <= 0 || limits.height <= 0) return null
            return IONCAMRNormalizedCrop(
                left = (frame.left - limits.left).toFloat() / limits.width,
                top = (frame.top - limits.top).toFloat() / limits.height,
                right = (frame.right - limits.left).toFloat() / limits.width,
                bottom = (frame.bottom - limits.top).toFloat() / limits.height
            )
        }

        /** Grows the range around its center up to [minSize] if needed, then moves it inside the limits. */
        private fun fitAxis(start: Int, end: Int, limitStart: Int, limitEnd: Int, minSize: Int): Pair<Int, Int> {
            val size = (end - start).coerceAtLeast(minSize).coerceAtMost(limitEnd - limitStart)
            val center = (start + end) / 2
            val fittedStart = (center - size / 2).coerceIn(limitStart, limitEnd - size)
            return fittedStart to fittedStart + size
        }
    }
}
