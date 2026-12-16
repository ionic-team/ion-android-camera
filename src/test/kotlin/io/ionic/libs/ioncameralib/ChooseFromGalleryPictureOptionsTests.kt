package io.ionic.libs.ioncameralib

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import io.ionic.libs.ioncameralib.manager.IONCAMRGalleryManager
import io.ionic.libs.ioncameralib.mocks.IONCAMRFileHelperMock
import io.ionic.libs.ioncameralib.mocks.IONCAMRImageHelperMock
import io.ionic.libs.ioncameralib.mocks.IONCAMRMediaHelperMock
import io.ionic.libs.ioncameralib.mocks.IONExifHelperMock
import io.ionic.libs.ioncameralib.model.IONCAMRError
import io.ionic.libs.ioncameralib.model.IONCAMRGalleryParameters
import io.ionic.libs.ioncameralib.model.IONCAMRMediaResult
import io.ionic.libs.ioncameralib.model.IONCAMRMediaType
import kotlinx.coroutines.runBlocking
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import java.io.File

/**
 * Covers the `targetWidth`, `targetHeight` and `quality` options of Choose from Gallery.
 */
@RunWith(MockitoJUnitRunner::class)
class ChooseFromGalleryPictureOptionsTests {

    private val mIntent = Mockito.mock(Intent::class.java)
    private val mockActivity = Mockito.mock(Activity::class.java)
    private val mUri = Mockito.mock(Uri::class.java)
    private val mBitmap = Mockito.mock(Bitmap::class.java)

    private lateinit var fileHelperMock: IONCAMRFileHelperMock
    private lateinit var imgHelperMock: IONCAMRImageHelperMock
    private lateinit var sut: IONCAMRGalleryManager

    /** The file created by `IONCAMRFileHelperMock.createCaptureFile`, where the processed picture is stored. */
    private val processedPicturePath = File("somePath", "myFile").absolutePath

    @Before
    fun setUp() {
        fileHelperMock = IONCAMRFileHelperMock().apply {
            fileLocationNotNull = true
            fileExists = true
            mimeType = IONCAMRMediaType.PICTURE.mimeType
            mUri = this@ChooseFromGalleryPictureOptionsTests.mUri
        }
        imgHelperMock = IONCAMRImageHelperMock().apply {
            bitmapToBase64Success = true
            intentUris = listOf(mUri)
            decodedStreamBitmap = mBitmap
            scaledBitmap = mBitmap
        }
        sut = IONCAMRGalleryManager(
            exif = IONExifHelperMock(),
            fileHelper = fileHelperMock,
            mediaHelper = IONCAMRMediaHelperMock(),
            imageHelper = imgHelperMock
        )
    }

    @Test
    fun givenTargetSizeWhenPictureIsBiggerThenReturnsItScaledDownAsJpegInANewFile() {
        // Arrange
        imgHelperMock.outWidth = 4000
        imgHelperMock.outHeight = 3000
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920, quality = 80)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertEquals(IONCAMRImageHelperMock.SAMPLE_BASE64_THUMBNAIL, result.first().thumbnail)
        Assert.assertEquals(listOf(Pair(1920, 1440)), imgHelperMock.scaledBitmapSizes)
        Assert.assertEquals(
            listOf(IONCAMRImageHelperMock.WrittenBitmapFile(processedPicturePath, JPEG, 80)),
            imgHelperMock.writtenBitmapFiles
        )
    }

    @Test
    fun givenTargetSizeWhenPictureAlreadyFitsThenDoesNotScaleItUp() {
        // Arrange
        imgHelperMock.outWidth = 800
        imgHelperMock.outHeight = 600
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertEquals(listOf(Pair(800, 600)), imgHelperMock.scaledBitmapSizes)
        Assert.assertEquals(100, imgHelperMock.writtenBitmapFiles.single().quality)
    }

    @Test
    fun givenOnlyQualityWhenChoosingPictureThenReturnsItReEncodedWithItsOriginalDimensions() {
        // Arrange
        imgHelperMock.outWidth = 4000
        imgHelperMock.outHeight = 3000
        val parameters = IONCAMRGalleryParameters(quality = 50)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertEquals(listOf(Pair(4000, 3000)), imgHelperMock.scaledBitmapSizes)
        Assert.assertEquals(
            listOf(IONCAMRImageHelperMock.WrittenBitmapFile(processedPicturePath, JPEG, 50)),
            imgHelperMock.writtenBitmapFiles
        )
    }

    @Test
    fun givenDefaultParametersWhenChoosingPictureThenReturnsTheOriginalFile() {
        // Arrange
        val parameters = IONCAMRGalleryParameters()

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(IONCAMRFileHelperMock.FILE_LOCATION, result.first().uri)
        Assert.assertTrue(imgHelperMock.scaledBitmapSizes.isEmpty())
        Assert.assertTrue(imgHelperMock.writtenBitmapFiles.isEmpty())
    }

    @Test
    fun givenNoParametersWhenChoosingPictureThenReturnsTheOriginalFile() {
        // Arrange
        val parameters: IONCAMRGalleryParameters? = null

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(IONCAMRFileHelperMock.FILE_LOCATION, result.first().uri)
        Assert.assertTrue(imgHelperMock.writtenBitmapFiles.isEmpty())
    }

    @Test
    fun givenTargetSizeWhenPictureCantBeScaledThenReturnsGenericError() {
        // Arrange
        imgHelperMock.scaledBitmap = null
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)
        var error: IONCAMRError? = null

        // Act
        runBlocking {
            sut.onChooseFromGalleryResult(
                mockActivity, RESULT_OK, mIntent, false,
                { Assert.fail() },
                { error = it },
                parameters
            )
        }

        // Assert
        Assert.assertEquals(IONCAMRError.GENERIC_CHOOSE_MULTIMEDIA_ERROR, error)
        Assert.assertTrue(imgHelperMock.writtenBitmapFiles.isEmpty())
    }

    @Test
    fun givenTargetSizeWhenPictureIsATemporaryCopyThenDeletesTheCopyOnceProcessed() {
        // Arrange
        val temporaryCopy = File.createTempFile("gallery_copy", ".jpg")
        fileHelperMock.fileLocationNotNull = false // not in the local filesystem, so the picture gets copied
        fileHelperMock.inputStreamUriFilePath = temporaryCopy.absolutePath
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertFalse(temporaryCopy.exists())
    }

    @Test
    fun givenTargetSizeWhenPictureIsInTheLocalFilesystemThenLeavesTheOriginalFileUntouched() {
        // Arrange
        val originalPicture = File.createTempFile("gallery_original", ".jpg")
        fileHelperMock.realPath = originalPicture.absolutePath
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertTrue(originalPicture.exists())
        originalPicture.delete()
    }

    @Test
    fun givenTargetSizeWhenEditedPictureIsReturnedThenProcessesTheEditedPicture() {
        // Arrange
        Mockito.`when`(mIntent.getStringExtra(Mockito.anyString())).thenReturn("editedPicturePath")
        imgHelperMock.outWidth = 3000
        imgHelperMock.outHeight = 4000
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920, quality = 70)
        var result: List<IONCAMRMediaResult>? = null

        // Act
        runBlocking {
            sut.onChooseFromGalleryEditResult(
                mockActivity, RESULT_OK, mIntent, false,
                { result = it },
                { Assert.fail() },
                parameters
            )
        }

        // Assert
        Assert.assertEquals(processedPicturePath, result?.first()?.uri)
        Assert.assertEquals(listOf(Pair(1440, 1920)), imgHelperMock.scaledBitmapSizes)
        Assert.assertEquals(70, imgHelperMock.writtenBitmapFiles.single().quality)
    }

    @Test
    fun givenGalleryParametersThenOnlyAppliesThemWhenATargetSizeOrALowerQualityIsSet() {
        // Arrange & Act & Assert
        Assert.assertFalse(IONCAMRGalleryParameters().appliesToPictures)
        Assert.assertFalse(IONCAMRGalleryParameters(targetWidth = 1920).appliesToPictures)
        Assert.assertFalse(IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 0).appliesToPictures)
        Assert.assertTrue(IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1080).appliesToPictures)
        Assert.assertTrue(IONCAMRGalleryParameters(quality = 99).appliesToPictures)
    }

    private fun chooseFromGallery(parameters: IONCAMRGalleryParameters?): List<IONCAMRMediaResult> {
        var result: List<IONCAMRMediaResult>? = null
        runBlocking {
            sut.onChooseFromGalleryResult(
                mockActivity, RESULT_OK, mIntent, false,
                { result = it },
                { Assert.fail("Unexpected error: $it") },
                parameters
            )
        }
        return result ?: throw AssertionError("No result returned")
    }

    companion object {
        private const val RESULT_OK = -1
        private const val JPEG = 0
    }
}
