package com.example.utils

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlin.math.max

data class LoadedDocumentMedia(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val bitmaps: List<Bitmap>
)

object DocumentProcessor {

    fun createTempCameraUri(context: Context): Uri {
        val file = File(context.cacheDir, "samajh_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareText(context: Context, title: String, content: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n\n$content")
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share via"))
    }

    suspend fun loadUriAsBitmaps(
        context: Context,
        uri: Uri,
        maxFileSizeMb: Int = 15,
        maxPdfPages: Int = 5
    ): Result<LoadedDocumentMedia> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: guessMimeFromUri(uri)
            val (fileName, fileSize) = queryFileMeta(resolver, uri)
            val maxBytes = maxFileSizeMb.toLong() * 1024L * 1024L
            if (fileSize > maxBytes && fileSize > 0L) {
                return@withContext Result.failure(
                    IllegalArgumentException("File exceeds ${maxFileSizeMb}MB limit (${fileSize / (1024 * 1024)}MB).")
                )
            }

            if (mimeType.contains("pdf", ignoreCase = true) || fileName.endsWith(".pdf", ignoreCase = true)) {
                val pfd = resolver.openFileDescriptor(uri, "r")
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open PDF file."))
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val totalPages = renderer.pageCount
                        if (totalPages <= 0) {
                            return@withContext Result.failure(IllegalStateException("Selected PDF has no pages."))
                        }
                        val pagesToRender = minOf(totalPages, maxPdfPages)
                        val bitmaps = mutableListOf<Bitmap>()
                        for (index in 0 until pagesToRender) {
                            renderer.openPage(index).use { page ->
                                val scale = 1280f / max(page.width, page.height).coerceAtLeast(1)
                                val targetW = (page.width * scale).toInt().coerceIn(480, 1280)
                                val targetH = (page.height * scale).toInt().coerceIn(480, 1600)
                                val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                Canvas(bitmap).drawColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmaps.add(bitmap)
                            }
                        }
                        Result.success(
                            LoadedDocumentMedia(
                                fileName = fileName,
                                mimeType = "application/pdf",
                                sizeBytes = fileSize,
                                pageCount = totalPages,
                                bitmaps = bitmaps
                            )
                        )
                    }
                }
            } else if (mimeType.startsWith("image/", ignoreCase = true)) {
                val bitmap = decodeScaledBitmap(resolver, uri, maxDimension = 1440)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to decode selected image."))
                Result.success(
                    LoadedDocumentMedia(
                        fileName = fileName,
                        mimeType = mimeType,
                        sizeBytes = fileSize,
                        pageCount = 1,
                        bitmaps = listOf(bitmap)
                    )
                )
            } else {
                Result.failure(IllegalArgumentException("Unsupported file type: $mimeType. Please select a PDF or Image."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeScaledBitmap(resolver: ContentResolver, uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream: InputStream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origW = boundsOptions.outWidth
        val origH = boundsOptions.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > maxDimension || origH / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    }

    private fun queryFileMeta(resolver: ContentResolver, uri: Uri): Pair<String, Long> {
        var name = "document"
        var size = 0L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    suspend fun encodeReceiptImageToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bitmap = decodeScaledBitmap(resolver, uri, maxDimension = 760)
                ?: return@withContext Result.failure(IllegalStateException("Could not read receipt image from gallery."))

            var quality = 72
            var bytes: ByteArray
            do {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                bytes = baos.toByteArray()
                quality -= 12
            } while (bytes.size > 240_000 && quality >= 24)

            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > 420_000) {
                return@withContext Result.failure(IllegalArgumentException("Receipt image is too large. Please pick a smaller screenshot."))
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun guessMimeFromUri(uri: Uri): String {
        val path = uri.toString().lowercase()
        return when {
            path.endsWith(".pdf") -> "application/pdf"
            path.endsWith(".png") -> "image/png"
            else -> "image/jpeg"
        }
    }
}
