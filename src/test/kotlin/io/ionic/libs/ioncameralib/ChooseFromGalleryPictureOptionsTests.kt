package io.ionic.libs.ioncameralib

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.media.ExifInterface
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
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import java.io.File
import java.nio.file.Files

/**
 * Covers the `targetWidth`, `targetHeight` and `quality` options of Choose from Gallery.
 */
@RunWith(MockitoJUnitRunner::class)
class ChooseFromGalleryPictureOptionsTests {

    private val mIntent = Mockito.mock(Intent::class.java)
    private val mockActivity = Mockito.mock(Activity::class.java)
    private val mUri = Mockito.mock(Uri::class.java)
    private val mSecondUri = Mockito.mock(Uri::class.java)
    private val mBitmap = Mockito.mock(Bitmap::class.java)

    private lateinit var exifHelperMock: IONExifHelperMock
    private lateinit var fileHelperMock: IONCAMRFileHelperMock
    private lateinit var imgHelperMock: IONCAMRImageHelperMock
    private lateinit var mediaHelperMock: IONCAMRMediaHelperMock
    private lateinit var sut: IONCAMRGalleryManager

    /** Root of the files the tests create, deleted after each test. */
    private lateinit var testDirectory: File
    /** The app's temporary directory, where the library stores the files it creates. */
    private lateinit var temporaryDirectory: File

    /** The file created by `IONCAMRFileHelperMock.createCaptureFile`, where the processed picture is stored. */
    private val processedPicturePath = File("somePath", "myFile").absolutePath

    @Before
    fun setUp() {
        testDirectory = Files.createTempDirectory("gallery_picture_options").toFile()
        temporaryDirectory = File(testDirectory, "cache").apply { mkdirs() }

        exifHelperMock = IONExifHelperMock().apply {
            testOrientation = ExifInterface.ORIENTATION_NORMAL
        }
        fileHelperMock = IONCAMRFileHelperMock().apply {
            fileLocationNotNull = true
            fileExists = true
            mimeType = IONCAMRMediaType.PICTURE.mimeType
            mUri = this@ChooseFromGalleryPictureOptionsTests.mUri
            tempDirectoryPath = temporaryDirectory.absolutePath
        }
        imgHelperMock = IONCAMRImageHelperMock().apply {
            bitmapToBase64Success = true
            intentUris = listOf(mUri)
            decodedStreamBitmap = mBitmap
            scaledBitmap = mBitmap
        }
        mediaHelperMock = IONCAMRMediaHelperMock()
        sut = IONCAMRGalleryManager(
            exif = exifHelperMock,
            fileHelper = fileHelperMock,
            mediaHelper = mediaHelperMock,
            imageHelper = imgHelperMock
        )
    }

    @After
    fun tearDown() {
        testDirectory.deleteRecursively()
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
    fun givenTargetSizeWhenOnlyOneDimensionIsBiggerThenScalesItDownKeepingTheAspectRatio() {
        // Arrange
        imgHelperMock.outWidth = 1000
        imgHelperMock.outHeight = 4000
        val parameters = IONCAMRGalleryParameters(targetWidth = 2000, targetHeight = 2000)

        // Act
        chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(listOf(Pair(500, 2000)), imgHelperMock.scaledBitmapSizes)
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
    fun givenTargetSizeWhenPictureHasExactlyTheTargetSizeThenKeepsItsSizeAndStoresItAsJpeg() {
        // Arrange
        imgHelperMock.outWidth = 1920
        imgHelperMock.outHeight = 1080
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1080)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertEquals(listOf(Pair(1920, 1080)), imgHelperMock.scaledBitmapSizes)
        Assert.assertEquals(
            listOf(IONCAMRImageHelperMock.WrittenBitmapFile(processedPicturePath, JPEG, 100)),
            imgHelperMock.writtenBitmapFiles
        )
    }

    @Test
    fun givenTargetSizeWhenPictureIsRotatedThenFitsItByItsDisplayedOrientation() {
        // Arrange
        exifHelperMock.testOrientation = ExifInterface.ORIENTATION_ROTATE_90
        imgHelperMock.outWidth = 1920 // stored as landscape, displayed as a 1080x1920 portrait
        imgHelperMock.outHeight = 1080
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1080)

        // Act
        chooseFromGallery(parameters)

        // Assert
        // scaled as stored (1080x607), so the picture is 607x1080 once rotated
        Assert.assertEquals(listOf(Pair(1080, 607)), imgHelperMock.scaledBitmapSizes)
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
    fun givenQualityAboveTheMaximumWhenChoosingPictureThenReturnsTheOriginalFile() {
        // Arrange
        val parameters = IONCAMRGalleryParameters(quality = 150)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(IONCAMRFileHelperMock.FILE_LOCATION, result.first().uri)
        Assert.assertTrue(imgHelperMock.writtenBitmapFiles.isEmpty())
    }

    @Test
    fun givenQualityBelowTheMinimumWhenChoosingPictureThenStoresItWithTheMinimumQuality() {
        // Arrange
        val parameters = IONCAMRGalleryParameters(quality = -5)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertEquals(0, imgHelperMock.writtenBitmapFiles.single().quality)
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
    fun givenTargetSizeAndMetadataWhenChoosingPictureThenBuildsTheMetadataFromTheProcessedPicture() {
        // Arrange
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGallery(parameters, includeMetadata = true)

        // Assert
        Assert.assertNotNull(result.first().metadata)
        Assert.assertEquals(listOf(processedPicturePath), fileHelperMock.fileExtensionRequests)
        Assert.assertEquals(listOf(processedPicturePath), mediaHelperMock.imageResolutionRequests)
    }

    @Test
    fun givenTargetSizeWhenChoosingSeveralPicturesThenProcessesAllOfThem() {
        // Arrange
        imgHelperMock.intentUris = listOf(mUri, mSecondUri)
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(listOf(processedPicturePath, processedPicturePath), result.map { it.uri })
        Assert.assertEquals(2, imgHelperMock.writtenBitmapFiles.size)
    }

    @Test
    fun givenTargetSizeWhenOneOfSeveralPicturesCantBeScaledThenReturnsGenericError() {
        // Arrange
        imgHelperMock.intentUris = listOf(mUri, mSecondUri)
        imgHelperMock.scaledBitmapResults.addAll(listOf(mBitmap, null))
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)
        var error: IONCAMRError? = null

        // Act
        runBlocking {
            sut.onChooseFromGalleryResult(
                mockActivity, RESULT_OK, mIntent, false,
                { Assert.fail("Unexpected success: $it") },
                { error = it },
                parameters
            )
        }

        // Assert
        Assert.assertEquals(IONCAMRError.GENERIC_CHOOSE_MULTIMEDIA_ERROR, error)
        Assert.assertEquals(1, imgHelperMock.writtenBitmapFiles.size)
    }

    @Test
    fun givenTargetSizeWhenChoosingAPictureAndAVideoThenOnlyProcessesThePicture() {
        // Arrange
        val picturePath = "picture.jpg"
        val videoPath = "video.mp4"
        imgHelperMock.intentUris = listOf(mUri, mSecondUri)
        fileHelperMock.realPathByUri = mapOf(mUri to picturePath, mSecondUri to videoPath)
        fileHelperMock.mimeTypeByPath = mapOf(videoPath to IONCAMRMediaType.VIDEO.mimeType)
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(
            listOf(
                Pair(IONCAMRMediaType.PICTURE.type, processedPicturePath),
                Pair(IONCAMRMediaType.VIDEO.type, videoPath)
            ),
            result.map { Pair(it.type, it.uri) }
        )
        Assert.assertEquals(1, imgHelperMock.writtenBitmapFiles.size)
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
        val temporaryCopy = File(temporaryDirectory, "gallery_copy.jpg").apply { createNewFile() }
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
        val originalPicture = File(testDirectory, "gallery_original.jpg").apply { createNewFile() }
        fileHelperMock.realPath = originalPicture.absolutePath
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGallery(parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertTrue(originalPicture.exists())
    }

    @Test
    fun givenTargetSizeWhenEditedPictureIsReturnedThenProcessesItAndDeletesTheEditorOutput() {
        // Arrange
        val editedPicture = File(temporaryDirectory, "edited.jpg").apply { createNewFile() }
        imgHelperMock.outWidth = 3000
        imgHelperMock.outHeight = 4000
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920, quality = 70)

        // Act
        val result = chooseFromGalleryWithEdit(editedPicture.absolutePath, parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertEquals(listOf(Pair(1440, 1920)), imgHelperMock.scaledBitmapSizes)
        Assert.assertEquals(70, imgHelperMock.writtenBitmapFiles.single().quality)
        Assert.assertFalse(editedPicture.exists())
    }

    @Test
    fun givenTargetSizeWhenEditedPictureIsOutsideTheTemporaryDirectoryThenKeepsIt() {
        // Arrange
        // e.g. an external editor that changed the picked picture in place
        val editedPicture = File(testDirectory, "picked_and_edited.jpg").apply { createNewFile() }
        val parameters = IONCAMRGalleryParameters(targetWidth = 1920, targetHeight = 1920)

        // Act
        val result = chooseFromGalleryWithEdit(editedPicture.absolutePath, parameters)

        // Assert
        Assert.assertEquals(processedPicturePath, result.first().uri)
        Assert.assertTrue(editedPicture.exists())
    }

    @Test
    fun givenNoParametersWhenEditedPictureIsReturnedThenReturnsAndKeepsTheEditorOutput() {
        // Arrange
        val editedPicture = File(temporaryDirectory, "edited.jpg").apply { createNewFile() }

        // Act
        val result = chooseFromGalleryWithEdit(editedPicture.absolutePath, null)

        // Assert
        Assert.assertEquals(editedPicture.absolutePath, result.first().uri)
        Assert.assertTrue(editedPicture.exists())
        Assert.assertTrue(imgHelperMock.writtenBitmapFiles.isEmpty())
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

    private fun chooseFromGallery(
        parameters: IONCAMRGalleryParameters?,
        includeMetadata: Boolean = false
    ): List<IONCAMRMediaResult> {
        var result: List<IONCAMRMediaResult>? = null
        runBlocking {
            sut.onChooseFromGalleryResult(
                mockActivity, RESULT_OK, mIntent, includeMetadata,
                { result = it },
                { Assert.fail("Unexpected error: $it") },
                parameters
            )
        }
        return result ?: throw AssertionError("No result returned")
    }

    private fun chooseFromGalleryWithEdit(
        editedPicturePath: String,
        parameters: IONCAMRGalleryParameters?
    ): List<IONCAMRMediaResult> {
        Mockito.`when`(mIntent.getStringExtra(Mockito.anyString())).thenReturn(editedPicturePath)
        var result: List<IONCAMRMediaResult>? = null
        runBlocking {
            sut.onChooseFromGalleryEditResult(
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
