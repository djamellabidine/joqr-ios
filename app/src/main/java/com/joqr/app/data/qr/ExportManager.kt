// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.joqr.app.R
import com.joqr.app.domain.model.QrRenderRequest
import com.joqr.app.domain.model.QrStyle
import com.joqr.app.domain.usecase.BatchEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject

enum class ExportFormat(val label: String, val mime: String, val extension: String) {
    PNG("PNG", "image/png", "png"),
    JPG("JPG", "image/jpeg", "jpg"),
    SVG("SVG", "image/svg+xml", "svg"),
    PDF("PDF", "application/pdf", "pdf")
}

class ExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val engine: QrRenderEngine,
    private val svgExporter: SvgExporter
) {
    fun renderBitmap(request: QrRenderRequest, sizePx: Int, logoBitmap: Bitmap?): Bitmap =
        engine.render(request, sizePx, logoBitmap)

    fun opaqueBitmap(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap
        val opaque = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(opaque)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        return opaque
    }

    fun bytesFor(format: ExportFormat, request: QrRenderRequest, sizePx: Int, logoBitmap: Bitmap?): ByteArray {
        return when (format) {
            ExportFormat.PNG, ExportFormat.JPG -> {
                val rendered = engine.render(request, sizePx, logoBitmap)
                val bitmap = if (format == ExportFormat.JPG) opaqueBitmap(rendered) else rendered
                try {
                    ByteArrayOutputStream().also {
                        bitmap.compress(
                            if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                            96,
                            it
                        )
                    }.toByteArray()
                } finally {
                    if (bitmap !== rendered) bitmap.recycle()
                    rendered.recycle()
                }
            }
            ExportFormat.SVG -> svgExporter.export(request, sizePx, logoBitmap).toByteArray(Charsets.UTF_8)
            ExportFormat.PDF -> {
                val geometry = engine.geometryFor(request, sizePx)
                val document = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(sizePx, sizePx, 1).create()
                val page = document.startPage(pageInfo)
                page.canvas.drawStyledQr(
                    QrDrawSpec(
                        style = request.style,
                        logo = logoBitmap,
                        logoPixelWidth = logoBitmap?.width ?: 0,
                        logoPixelHeight = logoBitmap?.height ?: 0
                    ),
                    geometry
                )
                document.finishPage(page)
                ByteArrayOutputStream().also {
                    document.writeTo(it)
                    document.close()
                }.toByteArray()
            }
        }
    }

    fun copyQrToClipboard(request: QrRenderRequest, sizePx: Int, logoBitmap: Bitmap?): Boolean = runCatching {
        val dir = File(context.cacheDir, "shared").also { it.mkdirs() }
        val file = File(dir, "joqr_clipboard.png")
        FileOutputStream(file).use { it.write(bytesFor(ExportFormat.PNG, request, sizePx, logoBitmap)) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, "JoQR Code", uri))
        true
    }.getOrDefault(false)

    fun saveToGallery(format: ExportFormat, request: QrRenderRequest, sizePx: Int, logoBitmap: Bitmap?, name: String): Uri? {
        val bytes = bytesFor(format, request, sizePx, logoBitmap)
        return writeBytesToDownloads(
            bytes = bytes,
            fileName = "${sanitize(name)}.${format.extension}",
            mimeType = format.mime
        )
    }

    fun exportBatchZip(
        entries: List<BatchEntry>,
        style: QrStyle,
        format: ExportFormat,
        sizePx: Int,
        logoBitmap: Bitmap?
    ): Pair<Uri?, Int> {
        var successCount = 0
        val seenEntries = mutableSetOf<String>()
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                entries.forEach { entry ->
                    runCatching {
                        val request = QrRenderRequest(entry.payload, style)
                        val bytes = bytesFor(format, request, sizePx, logoBitmap)
                        var entryName = "${sanitize(entry.name)}.${format.extension}"
                        if (!seenEntries.add(entryName.lowercase())) {
                            entryName = "${sanitize(entry.name)}_${successCount + 1}.${format.extension}"
                            seenEntries.add(entryName.lowercase())
                        }
                        zos.putNextEntry(ZipEntry(entryName))
                        zos.write(bytes)
                        zos.closeEntry()
                        successCount++
                    }
                }
            }
            baos.toByteArray()
        }
        if (successCount == 0) return null to 0
        val uri = writeBytesToDownloads(
            bytes = zipBytes,
            fileName = "joqr_batch_${System.currentTimeMillis()}.zip",
            mimeType = "application/zip"
        )
        return uri to successCount
    }

    fun shareIntent(format: ExportFormat, request: QrRenderRequest, sizePx: Int, logoBitmap: Bitmap?, name: String): Intent {
        val dir = File(context.cacheDir, "shared").also { it.mkdirs() }
        val file = File(dir, "${sanitize(name)}.${format.extension}")
        FileOutputStream(file).use { it.write(bytesFor(format, request, sizePx, logoBitmap)) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun saveThumbnail(bitmap: Bitmap, id: Long): String {
        val dir = File(context.filesDir, "thumbnails").also { it.mkdirs() }
        val file = File(dir, "$id.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 82, it) }
        return file.absolutePath
    }

    fun deleteThumbnail(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private fun writeBytesToDownloads(bytes: ByteArray, fileName: String, mimeType: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.SIZE, bytes.size)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/JoQR")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val uri = context.contentResolver.insert(collection, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        return uri
    }

    private fun sanitize(name: String) = name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "joqr" }
}
