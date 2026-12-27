package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import com.example.data.EnhanceParams
import com.example.data.MergeCardPair
import com.example.data.MergeLayout
import com.example.data.PointNorm
import com.example.data.QuadNorm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ImageProcessor {

    suspend fun decodeUri(context: Context, uri: Uri, maxDim: Int = 1800): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: return@withContext null

                val rotation = readExifRotation(context, uri)
                if (rotation != 0) rotateBitmap(raw, rotation) else raw
            } catch (_: Exception) {
                null
            }
        }

    suspend fun decodeFile(path: String, maxDim: Int = 1800): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val file = File(path)
                if (!file.exists()) return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(path, opts)
            } catch (_: Exception) {
                null
            }
        }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun rotateBitmap(source: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return source
        val m = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    }

    fun flipHorizontal(source: Bitmap): Bitmap {
        val m = Matrix().apply { postScale(-1f, 1f, source.width / 2f, source.height / 2f) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
    }

    /**
     * Real on-device document corner detector using gradient magnitude projection
     * and border-contrasted bounding scan on a downsampled copy.
     */
    suspend fun detectDocumentCorners(bitmap: Bitmap): QuadNorm = withContext(Dispatchers.Default) {
        val targetW = 160
        val scale = targetW.toFloat() / max(1, bitmap.width)
        val targetH = max(40, (bitmap.height * scale).roundToInt())
        val small = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)

        val pixels = IntArray(targetW * targetH)
        small.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        val lum = FloatArray(targetW * targetH) { i ->
            val p = pixels[i]
            0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)
        }

        // Sample average border brightness to distinguish document vs desk/surface
        var borderSum = 0f
        var borderCount = 0
        for (x in 0 until targetW) {
            borderSum += lum[x] + lum[(targetH - 1) * targetW + x]
            borderCount += 2
        }
        for (y in 0 until targetH) {
            borderSum += lum[y * targetW] + lum[y * targetW + (targetW - 1)]
            borderCount += 2
        }
        val bgLum = borderSum / max(1, borderCount)

        // Build binary foreground mask combining color difference from border and edge gradients
        var minX = targetW
        var minY = targetH
        var maxX = 0
        var maxY = 0
        val rowLeft = IntArray(targetH) { targetW }
        val rowRight = IntArray(targetH) { -1 }

        for (y in 2 until targetH - 2) {
            for (x in 2 until targetW - 2) {
                val idx = y * targetW + x
                val gx = abs(lum[idx + 1] - lum[idx - 1])
                val gy = abs(lum[idx + targetW] - lum[idx - targetW])
                val grad = gx + gy
                val diffBg = abs(lum[idx] - bgLum)
                if (diffBg > 28f || grad > 42f) {
                    if (x < rowLeft[y]) rowLeft[y] = x
                    if (x > rowRight[y]) rowRight[y] = x
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX - minX < targetW * 0.25f || maxY - minY < targetH * 0.25f) {
            return@withContext QuadNorm(
                topLeft = PointNorm(0.06f, 0.08f),
                topRight = PointNorm(0.94f, 0.08f),
                bottomRight = PointNorm(0.94f, 0.92f),
                bottomLeft = PointNorm(0.06f, 0.92f),
            )
        }

        // Estimate corners from extreme diagonal projections inside foreground
        var tlScore = Float.MAX_VALUE
        var trScore = -Float.MAX_VALUE
        var brScore = -Float.MAX_VALUE
        var blScore = Float.MAX_VALUE
        var tl = PointNorm(minX.toFloat() / targetW, minY.toFloat() / targetH)
        var tr = PointNorm(maxX.toFloat() / targetW, minY.toFloat() / targetH)
        var br = PointNorm(maxX.toFloat() / targetW, maxY.toFloat() / targetH)
        var bl = PointNorm(minX.toFloat() / targetW, maxY.toFloat() / targetH)

        for (y in minY..maxY) {
            val l = rowLeft[y]
            val r = rowRight[y]
            if (l < targetW) {
                val sTL = l + y
                if (sTL < tlScore) {
                    tlScore = sTL.toFloat()
                    tl = PointNorm((l.toFloat() / targetW).coerceIn(0.01f, 0.48f), (y.toFloat() / targetH).coerceIn(0.01f, 0.48f))
                }
                val sBL = l - y
                if (sBL < blScore) {
                    blScore = sBL.toFloat()
                    bl = PointNorm((l.toFloat() / targetW).coerceIn(0.01f, 0.48f), (y.toFloat() / targetH).coerceIn(0.52f, 0.99f))
                }
            }
            if (r >= 0) {
                val sTR = r - y
                if (sTR > trScore) {
                    trScore = sTR.toFloat()
                    tr = PointNorm((r.toFloat() / targetW).coerceIn(0.52f, 0.99f), (y.toFloat() / targetH).coerceIn(0.01f, 0.48f))
                }
                val sBR = r + y
                if (sBR > brScore) {
                    brScore = sBR.toFloat()
                    br = PointNorm((r.toFloat() / targetW).coerceIn(0.52f, 0.99f), (y.toFloat() / targetH).coerceIn(0.52f, 0.99f))
                }
            }
        }
        QuadNorm(tl, tr, br, bl)
    }

    /**
     * Real homography perspective correction using Matrix.setPolyToPoly onto the target aspect ratio.
     */
    suspend fun warpPerspective(
        source: Bitmap,
        quad: QuadNorm,
        targetAspect: Float = 85.6f / 54.0f,
        maxLongEdge: Int = 1600,
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val src = floatArrayOf(
            quad.topLeft.x * w, quad.topLeft.y * h,
            quad.topRight.x * w, quad.topRight.y * h,
            quad.bottomRight.x * w, quad.bottomRight.y * h,
            quad.bottomLeft.x * w, quad.bottomLeft.y * h,
        )

        val outW: Int
        val outH: Int
        if (targetAspect >= 1f) {
            outW = maxLongEdge.coerceAtMost(max(source.width, 1000))
            outH = max(200, (outW / targetAspect).roundToInt())
        } else {
            outH = maxLongEdge.coerceAtMost(max(source.height, 1000))
            outW = max(200, (outH * targetAspect).roundToInt())
        }

        val dst = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat(),
        )

        val matrix = Matrix()
        matrix.setPolyToPoly(src, 0, dst, 0, 4)

        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        result
    }

    /**
     * Full enhancement pipeline: rotation, flip, color matrix (brightness, contrast,
     * saturation, warmth, B&W scan), text clarity stretch, denoise, sharpen, and bg removal.
     */
    suspend fun applyEnhancements(
        source: Bitmap,
        params: EnhanceParams,
        protectCenterFace: Boolean = false,
    ): Bitmap = withContext(Dispatchers.Default) {
        var working = source
        if (params.rotationDeg % 360 != 0) {
            working = rotateBitmap(working, params.rotationDeg)
        }
        if (params.flipHorizontal) {
            working = flipHorizontal(working)
        }
        if (params.removeBg) {
            working = removeBackground(
                source = working,
                replacementColor = params.bgColorInt,
                tolerance = params.bgTolerance,
                protectCenterFace = protectCenterFace,
            )
        }
        if (params.denoise > 0.05f) {
            working = applyBoxSmooth(working, params.denoise.coerceIn(0f, 1f))
        }

        // Apply ColorMatrix adjustments (brightness, contrast, saturation, warmth, B&W)
        val cm = ColorMatrix()
        if (params.bwScanMode) {
            cm.setSaturation(0f)
        } else if (abs(params.saturation - 1f) > 0.01f) {
            cm.setSaturation(params.saturation)
        }

        val c = if (params.bwScanMode) params.contrast * 1.38f else if (params.textClarity) params.contrast * 1.24f else params.contrast
        val b = (if (params.textClarity) params.brightness + 16f else params.brightness) + (1f - c) * 127.5f
        val rWarm = params.warmth * 0.6f
        val bWarm = -params.warmth * 0.6f

        val adjustMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, b + rWarm,
                0f, c, 0f, 0f, b,
                0f, 0f, c, 0f, b + bWarm,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        cm.postConcat(adjustMatrix)

        val out = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(working, 0f, 0f, paint)

        var finalBitmap = out
        if (params.sharpness > 0.05f) {
            finalBitmap = applySharpen(finalBitmap, params.sharpness.coerceIn(0f, 1f))
        }
        finalBitmap
    }

    /**
     * Border-sampled Euclidean color distance background replacement with smooth feathering
     * and optional central oval face-identity protection for ID photos.
     */
    fun removeBackground(
        source: Bitmap,
        replacementColor: Int = Color.WHITE,
        tolerance: Float = 0.22f,
        protectCenterFace: Boolean = true,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample average RGB from top + upper side borders
        var sr = 0L
        var sg = 0L
        var sb = 0L
        var count = 0L
        val sampleStep = max(1, w / 40)
        for (x in 0 until w step sampleStep) {
            val top = pixels[x]
            sr += Color.red(top); sg += Color.green(top); sb += Color.blue(top); count++
            val top2 = pixels[min(h - 1, h / 12) * w + x]
            sr += Color.red(top2); sg += Color.green(top2); sb += Color.blue(top2); count++
        }
        for (y in 0 until (h * 0.65f).toInt() step max(1, h / 40)) {
            val left = pixels[y * w]
            val right = pixels[y * w + (w - 1)]
            sr += Color.red(left) + Color.red(right)
            sg += Color.green(left) + Color.green(right)
            sb += Color.blue(left) + Color.blue(right)
            count += 2
        }
        val br = (sr / max(1L, count)).toFloat()
        val bg = (sg / max(1L, count)).toFloat()
        val bb = (sb / max(1L, count)).toFloat()

        val maxDist = 441.67f
        val hardThresh = tolerance * maxDist
        val softThresh = hardThresh * 1.45f
        val rr = Color.red(replacementColor)
        val rg = Color.green(replacementColor)
        val rb = Color.blue(replacementColor)

        val cx = w * 0.5f
        val cy = h * 0.44f
        val rx = w * 0.28f
        val ry = h * 0.34f

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                if (protectCenterFace) {
                    val nx = (x - cx) / rx
                    val ny = (y - cy) / ry
                    if (nx * nx + ny * ny < 0.85f) continue
                }
                val p = pixels[rowOff + x]
                val pr = Color.red(p)
                val pg = Color.green(p)
                val pb = Color.blue(p)
                val dist = sqrt(
                    (pr - br) * (pr - br) + (pg - bg) * (pg - bg) + (pb - bb) * (pb - bb)
                )
                if (dist <= hardThresh) {
                    pixels[rowOff + x] = replacementColor
                } else if (dist < softThresh) {
                    val t = ((dist - hardThresh) / max(1f, softThresh - hardThresh)).coerceIn(0f, 1f)
                    val nr = (rr * (1f - t) + pr * t).roundToInt().coerceIn(0, 255)
                    val ng = (rg * (1f - t) + pg * t).roundToInt().coerceIn(0, 255)
                    val nb = (rb * (1f - t) + pb * t).roundToInt().coerceIn(0, 255)
                    pixels[rowOff + x] = Color.rgb(nr, ng, nb)
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun applySharpen(source: Bitmap, strength: Float): Bitmap {
        val w = source.width
        val h = source.height
        if (w * h > 1_800_000) return source
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        System.arraycopy(src, 0, dst, 0, src.size)
        val amt = strength * 1.1f
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                val c = src[i]
                val up = src[i - w]
                val dn = src[i + w]
                val lt = src[i - 1]
                val rt = src[i + 1]
                val r = (Color.red(c) * (1 + 4 * amt) - amt * (Color.red(up) + Color.red(dn) + Color.red(lt) + Color.red(rt))).roundToInt().coerceIn(0, 255)
                val g = (Color.green(c) * (1 + 4 * amt) - amt * (Color.green(up) + Color.green(dn) + Color.green(lt) + Color.green(rt))).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(c) * (1 + 4 * amt) - amt * (Color.blue(up) + Color.blue(dn) + Color.blue(lt) + Color.blue(rt))).roundToInt().coerceIn(0, 255)
                dst[i] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(dst, 0, w, 0, 0, w, h) }
    }

    private fun applyBoxSmooth(source: Bitmap, strength: Float): Bitmap {
        val w = source.width
        val h = source.height
        if (w * h > 1_800_000) return source
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        System.arraycopy(src, 0, dst, 0, src.size)
        val blend = strength * 0.55f
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                val c = src[i]
                val ar = (Color.red(src[i - 1]) + Color.red(src[i + 1]) + Color.red(src[i - w]) + Color.red(src[i + w])) / 4f
                val ag = (Color.green(src[i - 1]) + Color.green(src[i + 1]) + Color.green(src[i - w]) + Color.green(src[i + w])) / 4f
                val ab = (Color.blue(src[i - 1]) + Color.blue(src[i + 1]) + Color.blue(src[i - w]) + Color.blue(src[i + w])) / 4f
                val r = (Color.red(c) * (1f - blend) + ar * blend).roundToInt().coerceIn(0, 255)
                val g = (Color.green(c) * (1f - blend) + ag * blend).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(c) * (1f - blend) + ab * blend).roundToInt().coerceIn(0, 255)
                dst[i] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(dst, 0, w, 0, 0, w, h) }
    }

    fun cropCenterAspect(source: Bitmap, targetAspect: Float, zoom: Float = 1f, panX: Float = 0f, panY: Float = 0f): Bitmap {
        val sw = source.width.toFloat()
        val sh = source.height.toFloat()
        val srcAspect = sw / max(1f, sh)
        val baseW: Float
        val baseH: Float
        if (srcAspect > targetAspect) {
            baseH = sh
            baseW = sh * targetAspect
        } else {
            baseW = sw
            baseH = sw / targetAspect
        }
        val cropW = (baseW / zoom.coerceIn(1f, 3f)).coerceIn(20f, sw)
        val cropH = (baseH / zoom.coerceIn(1f, 3f)).coerceIn(20f, sh)
        val maxDx = (sw - cropW) / 2f
        val maxDy = (sh - cropH) / 2f
        val left = (sw / 2f - cropW / 2f - panX * maxDx).coerceIn(0f, sw - cropW)
        val top = (sh / 2f - cropH / 2f - panY * maxDy).coerceIn(0f, sh - cropH)
        return Bitmap.createBitmap(source, left.roundToInt(), top.roundToInt(), cropW.roundToInt(), cropH.roundToInt())
    }

    suspend fun renderMergeComposite(
        pairs: List<MergeCardPair>,
        layout: MergeLayout,
        gapPx: Float = 36f,
        cardScale: Float = 1.0f,
        showCutLines: Boolean = true,
        canvasWidth: Int = 1654,
        canvasHeight: Int = 2339,
    ): Bitmap = withContext(Dispatchers.Default) {
        val sheet = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
        }

        val mmToPx = canvasWidth / 210f
        var cursorY = 14f * mmToPx
        for (pair in pairs) {
            val front = pair.frontPath?.let { decodeFile(it, 1200) }
            val back = pair.backPath?.let { decodeFile(it, 1200) }
            val cardW = pair.docType.widthMm * mmToPx * cardScale.coerceIn(0.6f, 1.4f)
            val cardH = pair.docType.heightMm * mmToPx * cardScale.coerceIn(0.6f, 1.4f)
            val dx = pair.offsetXFraction * canvasWidth * 0.35f
            val dy = pair.offsetYFraction * canvasHeight * 0.35f

            if (layout == MergeLayout.HORIZONTAL) {
                val totalW = if (front != null && back != null) cardW * 2 + gapPx else cardW
                val startX = (canvasWidth - totalW) / 2f + dx
                val topY = cursorY + dy
                if (front != null) {
                    val rect = RectF(startX, topY, startX + cardW, topY + cardH)
                    canvas.drawBitmap(front, null, rect, imgPaint)
                    if (showCutLines) canvas.drawRect(rect, borderPaint)
                }
                if (back != null) {
                    val bx = if (front != null) startX + cardW + gapPx else startX
                    val rect = RectF(bx, topY, bx + cardW, topY + cardH)
                    canvas.drawBitmap(back, null, rect, imgPaint)
                    if (showCutLines) canvas.drawRect(rect, borderPaint)
                }
                cursorY += cardH + gapPx * 1.4f
            } else {
                val startX = (canvasWidth - cardW) / 2f + dx
                var topY = cursorY + dy
                if (front != null) {
                    val rect = RectF(startX, topY, startX + cardW, topY + cardH)
                    canvas.drawBitmap(front, null, rect, imgPaint)
                    if (showCutLines) canvas.drawRect(rect, borderPaint)
                    topY += cardH + gapPx
                }
                if (back != null) {
                    val rect = RectF(startX, topY, startX + cardW, topY + cardH)
                    canvas.drawBitmap(back, null, rect, imgPaint)
                    if (showCutLines) canvas.drawRect(rect, borderPaint)
                    topY += cardH + gapPx
                }
                cursorY = topY + gapPx * 0.5f
            }
        }
        sheet
    }

    suspend fun renderIdPhotoSheet(
        photo: Bitmap,
        photoWidthMm: Float,
        photoHeightMm: Float,
        copies: Int,
        paperWidthMm: Float = 150f,
        paperHeightMm: Float = 100f,
        gapMm: Float = 4f,
        dpi: Int = 300,
    ): Bitmap = withContext(Dispatchers.Default) {
        val pxPerMm = dpi / 25.4f
        val sheetW = (paperWidthMm * pxPerMm).roundToInt().coerceIn(400, 2600)
        val sheetH = (paperHeightMm * pxPerMm).roundToInt().coerceIn(400, 3200)
        val sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)

        val scaleX = sheetW / paperWidthMm
        val scaleY = sheetH / paperHeightMm
        val itemW = photoWidthMm * scaleX
        val itemH = photoHeightMm * scaleY
        val gapX = gapMm * scaleX
        val gapY = gapMm * scaleY
        val margin = 5f * scaleX

        val cols = max(1, ((sheetW - margin * 2 + gapX) / (itemW + gapX)).toInt())
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }

        val usedCols = min(cols, copies)
        val totalGridW = usedCols * itemW + (usedCols - 1) * gapX
        val startX = (sheetW - totalGridW) / 2f
        val startY = margin

        for (i in 0 until copies) {
            val r = i / cols
            val c = i % cols
            val left = startX + c * (itemW + gapX)
            val top = startY + r * (itemH + gapY)
            if (top + itemH > sheetH - margin * 0.4f) break
            val rect = RectF(left, top, left + itemW, top + itemH)
            canvas.drawBitmap(photo, null, rect, imgPaint)
            canvas.drawRect(rect, borderPaint)
        }
        sheet
    }

    suspend fun saveBitmapToInternal(
        dir: File,
        bitmap: Bitmap,
        prefix: String = "doc",
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        quality: Int = 92,
    ): String = withContext(Dispatchers.IO) {
        if (!dir.exists()) dir.mkdirs()
        val ext = if (format == Bitmap.CompressFormat.PNG) "png" else "jpg"
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}_${(100..999).random()}.$ext")
        FileOutputStream(file).use { out ->
            bitmap.compress(format, quality, out)
        }
        file.absolutePath
    }
}
