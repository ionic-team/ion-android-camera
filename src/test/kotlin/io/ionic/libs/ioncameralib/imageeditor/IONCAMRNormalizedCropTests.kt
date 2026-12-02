package io.ionic.libs.ioncameralib.imageeditor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class IONCAMRNormalizedCropTests {

    private val portraitLimits = IONCAMRPixelFrame(left = 0, top = 100, right = 1080, bottom = 1500)
    private val landscapeLimits = IONCAMRPixelFrame(left = 400, top = 0, right = 1500, bottom = 733)

    private fun roundTrip(frame: IONCAMRPixelFrame, from: IONCAMRPixelFrame, to: IONCAMRPixelFrame, minWidth: Int, minHeight: Int): IONCAMRPixelFrame {
        val normalized = IONCAMRNormalizedCrop.fromPixelFrame(frame, from)
        assertNotNull(normalized)
        return normalized!!.toPixelFrame(to, minWidth, minHeight)
    }

    @Test
    fun givenCropWhenRestoredOnTheSameLimitsThenItIsTheSameWithinOnePixel() {
        val frame = IONCAMRPixelFrame(left = 123, top = 333, right = 877, bottom = 1011)

        val restored = roundTrip(frame, portraitLimits, portraitLimits, minWidth = 100, minHeight = 100)

        assertTrue(abs(frame.left - restored.left) <= 1)
        assertTrue(abs(frame.top - restored.top) <= 1)
        assertTrue(abs(frame.right - restored.right) <= 1)
        assertTrue(abs(frame.bottom - restored.bottom) <= 1)
    }

    @Test
    fun givenCropWhenRotatingBackAndForthManyTimesThenItDoesNotShrink() {
        var frame = IONCAMRPixelFrame(left = 123, top = 333, right = 877, bottom = 1011)
        var limits = portraitLimits

        repeat(20) {
            val inLandscape = roundTrip(frame, limits, landscapeLimits, minWidth = 50, minHeight = 50)
            frame = roundTrip(inLandscape, landscapeLimits, portraitLimits, minWidth = 50, minHeight = 50)
            limits = portraitLimits
        }

        assertTrue("width ${frame.width}", abs(754 - frame.width) <= 3)
        assertTrue("height ${frame.height}", abs(678 - frame.height) <= 3)
    }

    @Test
    fun givenFullImageCropWhenRestoredOnOtherLimitsThenItCoversTheNewLimits() {
        val restored = roundTrip(portraitLimits, portraitLimits, landscapeLimits, minWidth = 50, minHeight = 50)

        assertEquals(landscapeLimits, restored)
    }

    @Test
    fun givenMinimumHeightCropWhenRestoredOnLimitsWithALargerMinimumThenItGrowsToTheMinimum() {
        // 366px tall in portrait is ~203px in landscape, but landscape needs at least 286px
        val minimum = IONCAMRPixelFrame(left = 100, top = 600, right = 900, bottom = 966)
        val restored = roundTrip(minimum, portraitLimits, landscapeLimits, minWidth = 286, minHeight = 286)

        assertTrue("height ${restored.height}", restored.height >= 286)
        assertTrue("width ${restored.width}", restored.width >= 286)
    }

    @Test
    fun givenSmallCropAtTheEdgeWhenGrowingToTheMinimumThenItStaysInsideTheLimits() {
        val nearBottomRight = IONCAMRPixelFrame(left = 1070, top = 1490, right = 1080, bottom = 1500)
        val restored = roundTrip(nearBottomRight, portraitLimits, portraitLimits, minWidth = 286, minHeight = 286)

        assertEquals(286, restored.width)
        assertEquals(286, restored.height)
        assertTrue(restored.left >= portraitLimits.left && restored.right <= portraitLimits.right)
        assertTrue(restored.top >= portraitLimits.top && restored.bottom <= portraitLimits.bottom)
    }

    @Test
    fun givenMinimumLargerThanTheLimitsWhenRestoringThenItIsCappedToTheLimits() {
        val tinyLimits = IONCAMRPixelFrame(left = 0, top = 0, right = 200, bottom = 150)
        val restored = IONCAMRNormalizedCrop(0.4f, 0.4f, 0.6f, 0.6f).toPixelFrame(tinyLimits, minWidth = 286, minHeight = 286)

        assertEquals(tinyLimits, restored)
    }

    @Test
    fun givenLimitsWithoutAreaWhenNormalizingThenThereIsNothingToStore() {
        val frame = IONCAMRPixelFrame(0, 0, 10, 10)

        assertNull(IONCAMRNormalizedCrop.fromPixelFrame(frame, IONCAMRPixelFrame(0, 0, 0, 0)))
    }
}
