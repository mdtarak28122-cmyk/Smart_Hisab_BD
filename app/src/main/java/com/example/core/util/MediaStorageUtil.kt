package com.example.core.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Safely copies zero-permission Photo Picker URIs into confined internal storage
 * so shop logos, owner photos, signatures, and customer photos remain persistent offline.
 */
object MediaStorageUtil {
    private const val MEDIA_DIR_NAME = "shop_media"
    private const val MAX_IMAGE_BYTES = 6L * 1024L * 1024L // 6 MB cap

    suspend fun copyImageToInternalStorage(
        context: Context,
        sourceUri: Uri,
        prefix: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "").take(20).ifEmpty { "img" }
            val mediaDir = File(context.filesDir, MEDIA_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(mediaDir, "${safePrefix}_${UUID.randomUUID().toString().take(12)}.jpg")
            val baseCanonical = mediaDir.canonicalPath + File.separator
            require(destFile.canonicalPath.startsWith(baseCanonical)) { "Invalid storage path" }

            var totalBytes = 0L
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Cannot read selected image")
            input.use { inStream ->
                FileOutputStream(destFile).use { outStream ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = inStream.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > MAX_IMAGE_BYTES) {
                            destFile.delete()
                            throw IllegalArgumentException("Image exceeds 6 MB limit")
                        }
                        outStream.write(buffer, 0, read)
                    }
                    outStream.flush()
                }
            }
            destFile.absolutePath
        }
    }

    fun deleteMediaFileIfInternal(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val mediaDir = File(context.filesDir, MEDIA_DIR_NAME)
            val target = File(path)
            if (target.canonicalPath.startsWith(mediaDir.canonicalPath + File.separator) && target.exists()) {
                target.delete()
            }
        }
    }
}
