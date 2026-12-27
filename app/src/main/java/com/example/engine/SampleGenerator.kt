package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.DocType
import com.example.data.DocumentSide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Generates clean synthetic DEMO cards & portrait avatars strictly for safe testing
 * without real personal data (as required by project spec).
 */
object SampleGenerator {

    suspend fun createDemoDocument(
        docType: DocType,
        side: DocumentSide = DocumentSide.FRONT,
        withDeskBorder: Boolean = false,
    ): Bitmap = withContext(Dispatchers.Default) {
        val cardW = 920
        val cardH = (cardW / (docType.widthMm / docType.heightMm)).toInt().coerceIn(500, 760)
        val pad = if (withDeskBorder) 110 else 0
        val totalW = cardW + pad * 2
        val totalH = cardH + pad * 2

        val bmp = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        if (withDeskBorder) {
            canvas.drawColor(Color.rgb(30, 41, 59))
            // Subtle wood/desk lines
            val linePaint = Paint().apply {
                color = Color.rgb(44, 58, 79)
                strokeWidth = 3f
            }
            for (y in 0 until totalH step 36) {
                canvas.drawLine(0f, y.toFloat(), totalW.toFloat(), y.toFloat(), linePaint)
            }
            canvas.save()
            canvas.rotate(-2.2f, totalW / 2f, totalH / 2f)
            canvas.translate(pad.toFloat(), pad.toFloat())
        }

        // Card base gradient
        val cardRect = RectF(0f, 0f, cardW.toFloat(), cardH.toFloat())
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, cardW.toFloat(), cardH.toFloat(),
                when (docType) {
                    DocType.NATIONAL_ID -> intArrayOf(Color.rgb(245, 250, 255), Color.rgb(224, 240, 252))
                    DocType.RESIDENCE_CARD -> intArrayOf(Color.rgb(242, 252, 246), Color.rgb(220, 245, 232))
                    DocType.CIVIL_ID -> intArrayOf(Color.rgb(255, 250, 240), Color.rgb(249, 236, 212))
                    DocType.CITIZENSHIP -> intArrayOf(Color.rgb(250, 248, 255), Color.rgb(235, 229, 252))
                    DocType.PASSPORT -> intArrayOf(Color.rgb(240, 244, 250), Color.rgb(218, 229, 244))
                    DocType.OTHER -> intArrayOf(Color.WHITE, Color.rgb(238, 242, 247))
                },
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 28f, 28f, basePaint)

        // Header band
        val headerColor = when (docType) {
            DocType.NATIONAL_ID -> Color.rgb(11, 31, 58)
            DocType.RESIDENCE_CARD -> Color.rgb(15, 84, 62)
            DocType.CIVIL_ID -> Color.rgb(120, 53, 15)
            DocType.CITIZENSHIP -> Color.rgb(67, 56, 130)
            DocType.PASSPORT -> Color.rgb(17, 24, 39)
            DocType.OTHER -> Color.rgb(14, 116, 144)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerColor }
        canvas.drawRoundRect(RectF(0f, 0f, cardW.toFloat(), 96f), 28f, 28f, headerPaint)
        canvas.drawRect(0f, 60f, cardW.toFloat(), 96f, headerPaint)

        // Title text
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sideText = if (side == DocumentSide.BACK) " (الظهر - نموذج تجريبي)" else " (الوجه - نموذج تجريبي)"
        canvas.drawText(docType.titleAr + sideText, cardW / 2f, 60f, titlePaint)

        // Watermark
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, 15, 23, 42)
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.save()
        canvas.rotate(-14f, cardW / 2f, cardH / 2f)
        canvas.drawText("نموذج تجريبي — DEMO", cardW / 2f, cardH / 2f + 22f, wmPaint)
        canvas.restore()

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 24f
            textAlign = Paint.Align.RIGHT
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        if (side == DocumentSide.BACK) {
            // Draw simulated MRZ & barcode lines for back side
            val mrzPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 26f
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.LEFT
            }
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 23, 42) }
            var bx = 90f
            val widths = intArrayOf(6, 3, 9, 3, 6, 12, 4, 8, 3, 6, 10, 4, 5, 8, 4, 12, 6, 3, 7, 4, 9, 3, 6, 8, 5, 4, 11, 3, 6)
            for (i in widths.indices) {
                val bw = widths[i].toFloat() * 2.2f
                if (i % 2 == 0) canvas.drawRect(bx, 155f, bx + bw, 235f, barPaint)
                bx += bw + 7f
                if (bx > cardW - 100f) break
            }
            canvas.drawText("الجهة المصدرة: مكتب تجريبي للمحاكاة", cardW - 60f, 305f, valPaint)
            canvas.drawText("العنوان التجريبي: بغداد - نموذج عرض فقط", cardW - 60f, 355f, labelPaint)
            canvas.drawRect(40f, cardH - 130f, cardW - 40f, cardH - 34f, Paint().apply { color = Color.argb(24, 11, 31, 58) })
            canvas.drawText("IDIRQ0000000000DEMO<<<<<<<<<<<", 60f, cardH - 86f, mrzPaint)
            canvas.drawText("9001010M3001010IRQ<<<<<<<<<<04", 60f, cardH - 50f, mrzPaint)
        } else {
            // Photo box on left
            val photoRect = RectF(56f, 140f, 260f, 410f)
            canvas.drawRoundRect(photoRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(218, 232, 245) })
            drawSilhouette(canvas, photoRect, Color.rgb(51, 65, 85))

            // Chip graphic
            val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(217, 179, 98) }
            canvas.drawRoundRect(RectF(296f, 160f, 376f, 224f), 12f, 12f, chipPaint)

            // Sample fields (right-aligned Arabic)
            val rx = cardW - 56f
            canvas.drawText("الاسم الكامل (تجريبي)", rx, 170f, labelPaint)
            canvas.drawText("أحمد محمد علي النموذجي", rx, 212f, valPaint)
            canvas.drawText("الرقم التعريفي التجريبي", rx, 275f, labelPaint)
            canvas.drawText("0000 - 1234 - 5678", rx, 316f, valPaint)
            canvas.drawText("تاريخ الإصدار / النفاذ", rx, 378f, labelPaint)
            canvas.drawText("2025/01/01 — 2035/01/01", rx, 418f, valPaint)
        }

        // Border stroke
        canvas.drawRoundRect(
            RectF(2f, 2f, cardW - 2f, cardH - 2f),
            28f,
            28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(148, 163, 184)
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
        )

        if (withDeskBorder) {
            canvas.restore()
        }
        bmp
    }

    suspend fun createDemoIdPortrait(): Bitmap = withContext(Dispatchers.Default) {
        val w = 700
        val h = 900
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Slightly tinted studio wall so background removal is immediately demonstrable
        canvas.drawColor(Color.rgb(209, 224, 238))
        val grad = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(201, 219, 235), Color.rgb(225, 235, 245), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), grad)

        // Shoulders (dark navy suit jacket)
        val suitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 38, 63) }
        val shoulders = Path().apply {
            moveTo(70f, h.toFloat())
            quadTo(110f, 640f, 285f, 610f)
            lineTo(415f, 610f)
            quadTo(590f, 640f, 630f, h.toFloat())
            close()
        }
        canvas.drawPath(shoulders, suitPaint)

        // White collar shirt
        val shirt = Path().apply {
            moveTo(295f, 608f)
            lineTo(350f, 770f)
            lineTo(405f, 608f)
            close()
        }
        canvas.drawPath(shirt, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        // Sky-blue tie
        val tie = Path().apply {
            moveTo(338f, 625f)
            lineTo(362f, 625f)
            lineTo(374f, 800f)
            lineTo(350f, 840f)
            lineTo(326f, 800f)
            close()
        }
        canvas.drawPath(tie, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 165, 233) })

        // Neck & head
        val skinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 185, 152) }
        canvas.drawRect(306f, 520f, 394f, 640f, skinPaint)
        canvas.drawOval(RectF(230f, 200f, 470f, 540f), skinPaint)

        // Hair cap
        val hairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 35, 45) }
        canvas.drawArc(RectF(224f, 185f, 476f, 420f), 180f, 180f, true, hairPaint)

        // Subtle demo badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 11, 31, 58)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("نموذج صورة شخصية", w / 2f, h - 30f, badgePaint)
        bmp
    }

    private fun drawSilhouette(canvas: Canvas, rect: RectF, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val cx = rect.centerX()
        val headR = rect.width() * 0.2f
        canvas.drawCircle(cx, rect.top + rect.height() * 0.36f, headR, paint)
        canvas.drawArc(
            RectF(rect.left + rect.width() * 0.14f, rect.top + rect.height() * 0.58f, rect.right - rect.width() * 0.14f, rect.bottom + rect.height() * 0.24f),
            180f, 180f, true, paint
        )
    }
}
