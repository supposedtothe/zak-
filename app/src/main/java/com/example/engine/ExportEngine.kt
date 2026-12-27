package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.PrintItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ExportEngine {

    private const val MM_TO_PT = 72f / 25.4f

    /**
     * Generates a real multi-page print-ready PDF using exact PostScript point scaling
     * from millimeter dimensions (1 inch = 72 pt = 25.4 mm).
     */
    suspend fun generatePdfFromPrintItems(
        outputFile: File,
        items: List<PrintItem>,
        paperWidthMm: Float,
        paperHeightMm: Float,
        copies: Int = 1,
        dpi: Int = 300,
    ): File = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        val pageW = (paperWidthMm * MM_TO_PT).roundToInt().coerceAtLeast(144)
        val pageH = (paperHeightMm * MM_TO_PT).roundToInt().coerceAtLeast(144)
        val pageCount = max(1, (items.maxOfOrNull { it.pageIndex } ?: 0) + 1)

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 192, 208)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        }
        val maxDecode = when {
            dpi >= 600 -> 2400
            dpi >= 300 -> 1600
            else -> 1000
        }

        val decodedCache = mutableMapOf<String, Bitmap?>()
        repeat(copies.coerceIn(1, 20)) {
            for (pIdx in 0 until pageCount) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pIdx + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val pageItems = items.filter { it.pageIndex == pIdx }
                for (item in pageItems) {
                    val bmp = decodedCache.getOrPut(item.imagePath) {
                        ImageProcessor.decodeFile(item.imagePath, maxDecode)
                    } ?: continue

                    val left = item.xMm * MM_TO_PT
                    val top = item.yMm * MM_TO_PT
                    val right = (item.xMm + item.widthMm) * MM_TO_PT
                    val bottom = (item.yMm + item.heightMm) * MM_TO_PT
                    val rect = RectF(left, top, right, bottom)

                    canvas.save()
                    if (item.rotationDeg % 360 != 0) {
                        canvas.rotate(item.rotationDeg.toFloat(), rect.centerX(), rect.centerY())
                    }
                    canvas.drawBitmap(bmp, null, rect, imgPaint)
                    if (item.showBorder) {
                        canvas.drawRect(rect, borderPaint)
                    }
                    canvas.restore()
                }
                pdf.finishPage(page)
            }
        }

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { out -> pdf.writeTo(out) }
        pdf.close()
        outputFile
    }

    suspend fun renderPrintPageToBitmap(
        items: List<PrintItem>,
        pageIndex: Int,
        paperWidthMm: Float,
        paperHeightMm: Float,
        dpi: Int = 200,
    ): Bitmap = withContext(Dispatchers.Default) {
        val pxPerMm = (dpi / 25.4f).coerceIn(4f, 12f)
        val w = (paperWidthMm * pxPerMm).roundToInt().coerceIn(400, 2600)
        val h = (paperHeightMm * pxPerMm).roundToInt().coerceIn(400, 3400)
        val sheet = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)

        val sx = w / paperWidthMm
        val sy = h / paperHeightMm
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(160, 174, 192)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }

        for (item in items.filter { it.pageIndex == pageIndex }) {
            val bmp = ImageProcessor.decodeFile(item.imagePath, 1600) ?: continue
            val rect = RectF(
                item.xMm * sx,
                item.yMm * sy,
                (item.xMm + item.widthMm) * sx,
                (item.yMm + item.heightMm) * sy,
            )
            canvas.save()
            if (item.rotationDeg % 360 != 0) {
                canvas.rotate(item.rotationDeg.toFloat(), rect.centerX(), rect.centerY())
            }
            canvas.drawBitmap(bmp, null, rect, imgPaint)
            if (item.showBorder) canvas.drawRect(rect, borderPaint)
            canvas.restore()
        }
        sheet
    }

    /**
     * Zero-permission MediaStore save on Android 10+ (scoped storage).
     */
    suspend fun saveImageToGallery(
        context: Context,
        bitmap: Bitmap,
        displayName: String,
        asPng: Boolean = false,
        quality: Int = 92,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val mime = if (asPng) "image/png" else "image/jpeg"
            val ext = if (asPng) "png" else "jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.$ext")
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ZAK_DOC_PRO")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(
                    if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                    quality,
                    out,
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            "$displayName.$ext"
        } catch (_: Exception) {
            null
        }
    }

    suspend fun savePdfToDownloads(
        context: Context,
        sourcePdf: File,
        displayName: String,
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "$displayName.pdf")
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ZAK_DOC_PRO")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourcePdf).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "$displayName.pdf"
            } else {
                sourcePdf.name
            }
        } catch (_: Exception) {
            null
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor ?: return).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    /**
     * Real shelf/row bin-packing auto-arrange algorithm using exact mm dimensions.
     */
    fun autoArrangeItems(
        items: List<PrintItem>,
        paperWidthMm: Float,
        paperHeightMm: Float,
        marginMm: Float,
        gapMm: Float,
    ): List<PrintItem> {
        val usableW = (paperWidthMm - marginMm * 2f).coerceAtLeast(20f)
        val usableH = (paperHeightMm - marginMm * 2f).coerceAtLeast(20f)

        var page = 0
        var cx = marginMm
        var cy = marginMm
        var rowH = 0f

        return items.map { item ->
            val w = item.widthMm.coerceAtMost(usableW)
            val h = item.heightMm.coerceAtMost(usableH)
            if (cx + w > paperWidthMm - marginMm + 0.1f && cx > marginMm + 0.1f) {
                cx = marginMm
                cy += rowH + gapMm
                rowH = 0f
            }
            if (cy + h > paperHeightMm - marginMm + 0.1f && cy > marginMm + 0.1f) {
                page += 1
                cx = marginMm
                cy = marginMm
                rowH = 0f
            }
            val placed = item.copy(
                pageIndex = page,
                xMm = cx,
                yMm = cy,
                widthMm = w,
                heightMm = h,
            )
            cx += w + gapMm
            rowH = max(rowH, h)
            placed
        }
    }
}
