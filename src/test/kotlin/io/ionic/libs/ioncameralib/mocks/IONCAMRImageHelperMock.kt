package io.ionic.libs.ioncameralib.mocks

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import io.ionic.libs.ioncameralib.helper.IONCAMRImageHelperInterface
import io.ionic.libs.ioncameralib.model.IONCAMRError
import org.mockito.Mockito
import java.io.File
import java.io.InputStream

class IONCAMRImageHelperMock : IONCAMRImageHelperInterface {

    var processPicSuccess = false
    var compressImageSuccess = false
    var areOptionsZero = false
    var outWidth = 10
    var outHeight = 10
    var bitmapToBase64Success = false
    var writeBitmapToFileByNameError = false
    var intentUris: List<Uri> = listOf()
    var bitmap: Bitmap? = Mockito.mock(Bitmap::class.java).apply {
        Mockito.lenient().`when`(this.width).thenReturn(1080)
        Mockito.lenient().`when`(this.height).thenReturn(1080)
    }
    var isBitmapNull = false
    /** Bitmap returned when decoding a stream. Null by default, as decoding isn't simulated. */
    var decodedStreamBitmap: Bitmap? = null
    /** Bitmap returned when scaling. Null by default, as scaling isn't simulated. */
    var scaledBitmap: Bitmap? = null
    /** Bitmaps returned by consecutive scalings, before falling back to `scaledBitmap`. */
    val scaledBitmapResults = mutableListOf<Bitmap?>()
    val scaledBitmapSizes = mutableListOf<Pair<Int, Int>>()
    val writtenBitmapFiles = mutableListOf<WrittenBitmapFile>()

    data class WrittenBitmapFile(val fileName: String?, val encodingType: Int, val quality: Int)

    override fun getBitmapForInputStream(fileStream: InputStream?): Bitmap? {
        return if (isBitmapNull) {
            null
        } else {
            bitmap
        }
    }

    override fun downsizeBitmapIfNeeded(bitmap: Bitmap, resolution: Int): Bitmap {
        // does nothing in mock
        return bitmap
    }

    override fun compressBitmap(bitmap: Bitmap, quality: Int): Bitmap {
        // does nothing in mock
        return bitmap
    }

    override fun compressImage(
        activity: Activity?,
        uri: Uri?,
        bitmap: Bitmap?,
        compressFormat: Bitmap.CompressFormat,
        mQuality: Int,
        onError: (IONCAMRError) -> Unit
    ) {
        if(!compressImageSuccess){
            onError(IONCAMRError.PROCESS_IMAGE_ERROR)
        }
    }

    override fun processPicture(
        bitmap: Bitmap?,
        encodingType: Int,
        mQuality: Int,
        onSuccess: (String) -> Unit,
        onError: (IONCAMRError) -> Unit
    ) {
        if(processPicSuccess){
            onSuccess("myImage")
        }
        else{
            onError(IONCAMRError.PROCESS_IMAGE_ERROR)
        }
    }

    override fun decodeStream(fileStream: InputStream?, options: BitmapFactory.Options): Bitmap? {
        return decodedStreamBitmap
    }

    override fun decodeFile(resultImagePath: String?): Bitmap? {
        return if (isBitmapNull) {
            null
        } else {
            bitmap
        }
    }

    override fun bitmapToBase64(
        result: Bitmap?,
        resolution: Int,
        quality: Int,
        onSuccess: (String) -> Unit,
        onError: (IONCAMRError) -> Unit
    ) {
        if (bitmapToBase64Success) onSuccess(SAMPLE_BASE64_THUMBNAIL) else onError(IONCAMRError.EDIT_IMAGE_ERROR)
    }

    override fun base64toBitmap(imageByteArray: ByteArray): Bitmap? {
        return null
    }

    override fun writeBitmapToFile(imageBitmap: Bitmap?, inputFile: File?) {
        // do nothing
    }

    override fun getScaledBitmap(
        unscaledBitmap: Bitmap?,
        scaledWidth: Int,
        scaledHeight: Int
    ): Bitmap? {
        scaledBitmapSizes.add(Pair(scaledWidth, scaledHeight))
        return if (scaledBitmapResults.isNotEmpty()) scaledBitmapResults.removeAt(0) else scaledBitmap
    }

    override fun transformBitmapWithMatrix(bitmap: Bitmap?, transformMatrix: Matrix?): Bitmap? {
        if (isBitmapNull) {
            return null
        }
        return bitmap
    }

    override fun writeBitmapToFileByName(
        bitmap: Bitmap?,
        fileName: String?,
        encodingType: Int,
        quality: Int
    ) {
        if(writeBitmapToFileByNameError){
            throw Exception()
        }
        writtenBitmapFiles.add(WrittenBitmapFile(fileName, encodingType, quality))
    }

    override fun recycleBitmap(bitmap: Bitmap?) {
        // do nothing
    }

    override fun areOptionsZero(options: BitmapFactory.Options): Boolean {
        return areOptionsZero
    }

    override fun getOutWidth(options: BitmapFactory.Options): Int {
        return outWidth
    }

    override fun getOutHeight(options: BitmapFactory.Options): Int {
        return outHeight
    }

    override fun getResultUriFromIntent(intent: Intent): List<Uri> {
        return intentUris
    }

    companion object {
        const val SAMPLE_BASE64_THUMBNAIL = "base64"
    }

}