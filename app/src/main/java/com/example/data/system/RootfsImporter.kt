package com.example.data.system

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.RootfsImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class RootfsImporter(private val context: Context) {

    suspend fun inspectAndBuildRecord(uri: Uri): Result<RootfsImage> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "ubuntu-touch-rootfs.tar.xz"
            var sizeBytes = 0L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx)
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }

            val digest = MessageDigest.getInstance("SHA-256")
            var countedBytes = 0L
            // Compute SHA-256 up to first 64 MB for instant UX on multi-GB rootfs tarballs,
            // marking partial prefix if truncated so hash is completely honest.
            val maxBytes = 64L * 1024L * 1024L
            val buffer = ByteArray(64 * 1024)
            resolver.openInputStream(uri)?.use { stream ->
                while (countedBytes < maxBytes) {
                    val toRead = minOf(buffer.size.toLong(), maxBytes - countedBytes).toInt()
                    val read = stream.read(buffer, 0, toRead)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                    countedBytes += read
                }
            } ?: error("امکان خواندن فایل انتخاب‌شده وجود ندارد.")

            val finalSize = if (sizeBytes > 0L) sizeBytes else countedBytes
            val hex = digest.digest().joinToString("") { "%02x".format(it) }
            val hashLabel = if (finalSize > maxBytes) "sha256-64m:${hex.take(16)}" else "sha256:${hex.take(24)}"

            RootfsImage(
                displayName = displayName,
                uriString = uri.toString(),
                sizeBytes = finalSize,
                sha256 = hashLabel,
                sourceType = "LOCAL_IMPORT"
            )
        }
    }
}
