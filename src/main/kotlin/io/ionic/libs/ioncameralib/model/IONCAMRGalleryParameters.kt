package io.ionic.libs.ioncameralib.model

/**
 * Picture options of Choose from Gallery.
 * @param targetWidth  Maximum width of the returned pictures. Only applied along a positive `targetHeight`.
 * @param targetHeight  Maximum height of the returned pictures. Only applied along a positive `targetWidth`.
 * @param quality  JPEG quality of the returned pictures, from 0 to 100. 100 keeps the original
 *                 picture, unless a target size is set.
 */
data class IONCAMRGalleryParameters(
    val targetWidth: Int = 0,
    val targetHeight: Int = 0,
    val quality: Int = DEFAULT_QUALITY
) {
    /**
     * Whether pictures are scaled down to fit within `targetWidth` x `targetHeight`.
     */
    val hasTargetSize: Boolean
        get() = targetWidth > 0 && targetHeight > 0

    /**
     * Whether the picked pictures need to be resized or re-encoded, instead of returning the
     * original file.
     */
    val appliesToPictures: Boolean
        get() = hasTargetSize || quality < DEFAULT_QUALITY

    companion object {
        const val DEFAULT_QUALITY = 100
    }
}
