package io.ionic.libs.ioncameralib

import android.app.Activity
import android.net.Uri
import io.ionic.libs.ioncameralib.helper.IONCAMRFileHelper
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import java.io.File

@RunWith(MockitoJUnitRunner::class)
class FileHelperTests {

    private val mockActivity = Mockito.mock(Activity::class.java)
    private val mUri = Mockito.mock(Uri::class.java)
    private val sut = IONCAMRFileHelper()

    private lateinit var picture: File

    @Before
    fun setUp() {
        picture = File.createTempFile("picture", ".jpg").apply { writeBytes(ByteArray(PICTURE_SIZE)) }
    }

    @After
    fun tearDown() {
        picture.delete()
    }

    @Test
    fun givenFileUriWhenGettingFileSizeThenReturnsTheFileLength() {
        // Arrange
        Mockito.`when`(mUri.scheme).thenReturn("file")
        Mockito.`when`(mUri.path).thenReturn(picture.absolutePath)

        // Act
        val size = sut.getFileSizeFromUri(mockActivity, mUri)

        // Assert
        Assert.assertEquals(PICTURE_SIZE.toLong(), size)
    }

    @Test
    fun givenUriWithoutSchemeWhenGettingFileSizeThenReturnsTheFileLength() {
        // Arrange
        Mockito.`when`(mUri.scheme).thenReturn(null)
        Mockito.`when`(mUri.path).thenReturn(picture.absolutePath)

        // Act
        val size = sut.getFileSizeFromUri(mockActivity, mUri)

        // Assert
        Assert.assertEquals(PICTURE_SIZE.toLong(), size)
    }

    companion object {
        private const val PICTURE_SIZE = 1234
    }
}
