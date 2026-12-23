package com.fitnesstracker.app.data.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.fitnesstracker.app.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class CaptureTarget(
    val relativePath: String,
    val file: File,
    val contentUri: Uri
)

/**
 * Manages app-private progress photos stored under `filesDir/progress_photos/`.
 * Photos written here are never indexed by the device's public MediaStore / Gallery.
 */
@Singleton
class PhotoStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val photosDir: File
        get() = File(context.filesDir, PHOTOS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    private val authority: String
        get() = "${context.packageName}.fileprovider"

    /**
     * Creates a private target file and matching FileProvider URI for camera capture.
     */
    fun createTempCaptureTarget(): CaptureTarget {
        val fileName = "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
        val relativePath = "$PHOTOS_DIR_NAME/$fileName"
        val file = File(photosDir, fileName)
        val contentUri = FileProvider.getUriForFile(context, authority, file)
        return CaptureTarget(
            relativePath = relativePath,
            file = file,
            contentUri = contentUri
        )
    }

    /**
     * Copies an image from a content URI (e.g., PickVisualMedia) into app-private storage.
     * Returns the stored relative path on success, or null if reading fails.
     */
    suspend fun copyFromUri(sourceUri: Uri): String? = withContext(ioDispatcher) {
        val extension = resolveExtension(sourceUri)
        val fileName = "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$extension"
        val relativePath = "$PHOTOS_DIR_NAME/$fileName"
        val destination = File(photosDir, fileName)

        try {
            val input = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
            input.use { inStream ->
                FileOutputStream(destination).use { outStream ->
                    inStream.copyTo(outStream)
                }
            }
            if (destination.length() > 0L) {
                relativePath
            } else {
                destination.delete()
                null
            }
        } catch (_: Exception) {
            if (destination.exists()) {
                destination.delete()
            }
            null
        }
    }

    /**
     * Resolves a stored relative path into an app-private File, rejecting path traversal.
     */
    fun resolveFile(relativePath: String): File? {
        if (relativePath.isBlank()) return null
        val rootCanonical = context.filesDir.canonicalFile
        val target = File(context.filesDir, relativePath).canonicalFile
        return if (target.path.startsWith(rootCanonical.path + File.separator)) {
            target
        } else {
            null
        }
    }

    /**
     * Deletes the underlying file safely without throwing.
     */
    suspend fun deleteFile(relativePath: String): Boolean = withContext(ioDispatcher) {
        try {
            val file = resolveFile(relativePath) ?: return@withContext false
            if (file.exists()) file.delete() else false
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveExtension(uri: Uri): String {
        val mime = context.contentResolver.getType(uri)?.lowercase() ?: return "jpg"
        return when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("heic") -> "heic"
            else -> "jpg"
        }
    }

    companion object {
        const val PHOTOS_DIR_NAME = "progress_photos"
    }
}
