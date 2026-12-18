package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ProcessedAttachment(
    val fileName: String,
    val mimeType: String,
    val extractedText: String,
    val previewBase64DataUrl: String?,
)

object OcrAndPdfHelper {

    fun queryDisplayName(context: Context, uri: Uri): String {
        var name = "upload_${System.currentTimeMillis()}"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx) ?: name
            }
        }
        return name
    }

    suspend fun processImageUri(context: Context, uri: Uri): Result<ProcessedAttachment> = withContext(Dispatchers.IO) {
        try {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val name = queryDisplayName(context, uri)
            val bitmap = decodeScaledBitmap(context, uri, maxDim = 1280)
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to decode image file."))
            val ocrText = runMlKitOcr(bitmap)
            val base64Url = bitmapToDataUrl(bitmap)
            Result.success(ProcessedAttachment(name, mime, ocrText, base64Url))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun processPdfUri(context: Context, uri: Uri, maxPages: Int = 5): Result<ProcessedAttachment> = withContext(Dispatchers.IO) {
        try {
            val mime = context.contentResolver.getType(uri) ?: "application/pdf"
            val name = queryDisplayName(context, uri)
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to open PDF file."))

            val pageTexts = StringBuilder()
            var firstPageDataUrl: String? = null

            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val pagesToRead = renderer.pageCount.coerceAtMost(maxPages)
                    for (i in 0 until pagesToRead) {
                        renderer.openPage(i).use { page ->
                            val scale = 2
                            val bmp = Bitmap.createBitmap(
                                (page.width * scale).coerceAtMost(1400),
                                (page.height * scale).coerceAtMost(1900),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            if (i == 0) {
                                firstPageDataUrl = bitmapToDataUrl(bmp)
                            }
                            val text = runMlKitOcr(bmp)
                            if (text.isNotBlank()) {
                                pageTexts.append("--- Page ${i + 1} ---\n").append(text).append("\n\n")
                            }
                            bmp.recycle()
                        }
                    }
                    if (renderer.pageCount > maxPages) {
                        pageTexts.append("[Note: Extracted first $maxPages of ${renderer.pageCount} pages for mobile speed.]")
                    }
                }
            }
            Result.success(ProcessedAttachment(name, mime, pageTexts.toString().trim(), firstPageDataUrl))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun runMlKitOcr(bitmap: Bitmap): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        val latinText = try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image).await().text.trim()
        } catch (_: Exception) {
            ""
        }
        val devanagariText = try {
            val devRecognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
            devRecognizer.process(image).await().text.trim()
        } catch (_: Exception) {
            ""
        }
        return when {
            devanagariText.any { it in '\u0900'..'\u097F' } && latinText.isNotBlank() && devanagariText != latinText ->
                "$latinText\n$devanagariText"
            devanagariText.any { it in '\u0900'..'\u097F' } -> devanagariText
            else -> latinText
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun bitmapToDataUrl(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 78, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    suspend fun exportTextToPdfFile(
        context: Context,
        title: String,
        body: String,
        fileNamePrefix: String,
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 44
            val contentWidth = pageWidth - margin * 2

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 18f
                isFakeBoldText = true
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 12f
            }

            val fullText = "$title\n\n$body"
            val layout = StaticLayout.Builder.obtain(fullText, 0, fullText.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.15f)
                .build()

            var currentLine = 0
            var pageNum = 1
            while (currentLine < layout.lineCount) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                val page = doc.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                if (pageNum == 1) {
                    canvas.drawText("StudySprint Export", margin.toFloat(), 28f, titlePaint)
                }

                val topOffset = if (pageNum == 1) 48f else margin.toFloat()
                val maxBottom = pageHeight - margin
                val startTop = layout.getLineTop(currentLine)
                var endLine = currentLine
                while (endLine < layout.lineCount) {
                    val lineBottom = layout.getLineBottom(endLine) - startTop + topOffset
                    if (lineBottom > maxBottom && endLine > currentLine) break
                    endLine++
                }

                canvas.save()
                canvas.translate(margin.toFloat(), topOffset - startTop)
                canvas.clipRect(0, startTop, contentWidth, layout.getLineBottom(endLine - 1))
                layout.draw(canvas)
                canvas.restore()

                doc.finishPage(page)
                currentLine = endLine
                pageNum++
            }

            val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
            val file = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printTextDocument(context: Context, jobName: String, title: String, body: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    val doc = PdfDocument()
                    val pageWidth = 595
                    val pageHeight = 842
                    val margin = 44
                    val contentWidth = pageWidth - margin * 2
                    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.BLACK
                        textSize = 12f
                    }
                    val full = "$title\n\n$body"
                    val layout = StaticLayout.Builder.obtain(full, 0, full.length, bodyPaint, contentWidth)
                        .setLineSpacing(4f, 1.15f)
                        .build()

                    var currentLine = 0
                    var pageNum = 1
                    while (currentLine < layout.lineCount) {
                        if (cancellationSignal?.isCanceled == true) {
                            doc.close()
                            callback.onWriteCancelled()
                            return
                        }
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                        val startTop = layout.getLineTop(currentLine)
                        var endLine = currentLine
                        while (endLine < layout.lineCount) {
                            val lineBottom = layout.getLineBottom(endLine) - startTop + margin
                            if (lineBottom > pageHeight - margin && endLine > currentLine) break
                            endLine++
                        }
                        page.canvas.save()
                        page.canvas.translate(margin.toFloat(), (margin - startTop).toFloat())
                        page.canvas.clipRect(0, startTop, contentWidth, layout.getLineBottom(endLine - 1))
                        layout.draw(page.canvas)
                        page.canvas.restore()
                        doc.finishPage(page)
                        currentLine = endLine
                        pageNum++
                    }
                    FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    doc.close()
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
