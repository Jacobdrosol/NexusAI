package org.nexusai.mobile.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.nexusai.mobile.ChatAttachment
import org.nexusai.mobile.PendingAttachment

const val MAX_ATTACHMENTS = 8
const val MAX_ATTACHMENT_BYTES = 10L * 1024L * 1024L
const val MAX_TOTAL_ATTACHMENT_BYTES = 25L * 1024L * 1024L

fun readAttachment(context: Context, uri: Uri): Result<PendingAttachment> {
    val resolver = context.contentResolver
    val name = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Attachment"
    val mime = resolver.getType(uri)?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
    val declaredSize = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }
    }.getOrNull() ?: 0L
    if (declaredSize > MAX_ATTACHMENT_BYTES) {
        return Result.failure(IllegalArgumentException("$name is larger than ${formatBytes(MAX_ATTACHMENT_BYTES)}."))
    }
    val bytes = runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(chunk)
                if (read <= 0) break
                total += read
                if (total > MAX_ATTACHMENT_BYTES) {
                    throw IllegalArgumentException("$name is larger than ${formatBytes(MAX_ATTACHMENT_BYTES)}.")
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: throw IllegalArgumentException("Could not read $name.")
    }.getOrElse { return Result.failure(it) }
    val lower = name.lowercase()
    val kind = when {
        mime.startsWith("image/") -> "image"
        mime.startsWith("text/") || lower.endsWith(".md") || lower.endsWith(".json") || lower.endsWith(".csv") -> "text"
        mime == "application/pdf" || lower.endsWith(".pdf") || lower.endsWith(".docx") -> "document"
        else -> "binary"
    }
    return Result.success(
        PendingAttachment(
            name = name,
            mimeType = mime,
            sizeBytes = bytes.size.toLong(),
            kind = kind,
            bytes = bytes,
        ),
    )
}

fun decodeAttachmentImage(dataUrl: String, maxDimension: Int = 1200): ImageBitmap? {    val marker = ";base64,"
    if (!dataUrl.startsWith("data:image/") || !dataUrl.contains(marker)) return null
    val payload = dataUrl.substringAfter(marker)
    val bytes = runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull() ?: return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDimension || bounds.outHeight / (sample * 2) >= maxDimension) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    val bitmap: Bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    return bitmap.asImageBitmap()
}

fun attachmentTextPreview(dataUrl: String, maxChars: Int = 4000): String? {
    val marker = ";base64,"
    if (!dataUrl.startsWith("data:text/") || !dataUrl.contains(marker)) return null
    val payload = dataUrl.substringAfter(marker)
    val bytes = runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull() ?: return null
    return String(bytes, Charsets.UTF_8).take(maxChars)
}

fun PendingAttachment.toChatAttachment(): ChatAttachment = ChatAttachment(
    name = name,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    dataUrl = "data:$mimeType;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP),
    kind = kind,
)

