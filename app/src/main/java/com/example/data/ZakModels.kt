package com.example.data

import androidx.compose.ui.graphics.Color

enum class ProjectType(val titleAr: String, val badgeAr: String) {
    DOCUMENT("تجهيز مستمسك", "مستمسكات"),
    MERGE("دمج وجه وظهر", "دمج"),
    FAMILY("ملف عائلة", "عائلة"),
    ID_PHOTO("صور شخصية", "صور"),
    PRINT("استوديو الطباعة", "طباعة"),
    ENHANCE("تحسين صورة", "تحسين"),
}

enum class DocType(
    val titleAr: String,
    val shortAr: String,
    val widthMm: Float,
    val heightMm: Float,
) {
    NATIONAL_ID("البطاقة الوطنية الموحدة", "وطنية", 85.6f, 54.0f),
    RESIDENCE_CARD("بطاقة السكن", "سكن", 105.0f, 74.0f),
    CIVIL_ID("هوية الأحوال المدنية", "أحوال", 100.0f, 70.0f),
    CITIZENSHIP("شهادة الجنسية العراقية", "جنسية", 210.0f, 148.0f),
    PASSPORT("جواز السفر العراقي", "جواز", 125.0f, 88.0f),
    OTHER("مستند رسمي آخر", "مستند", 148.0f, 105.0f),
}

enum class DocumentSide(val titleAr: String) {
    SINGLE("صفحة كاملة"),
    FRONT("الوجه الأمامي"),
    BACK("الوجه الخلفي"),
}

enum class PaperSize(
    val titleAr: String,
    val widthMm: Float,
    val heightMm: Float,
) {
    A4("A4 (21×29.7 سم)", 210f, 297f),
    A5("A5 (14.8×21 سم)", 148f, 210f),
    A3("A3 (29.7×42 سم)", 297f, 420f),
    PHOTO_10X15("10×15 سم (صور)", 100f, 150f),
    CUSTOM("مقاس مخصص", 210f, 297f),
}

enum class PageOrientation(val titleAr: String) {
    PORTRAIT("عمودي"),
    LANDSCAPE("أفقي"),
}

enum class ExportFormat(val titleAr: String, val extension: String, val mimeType: String) {
    PDF("PDF للطباعة", "pdf", "application/pdf"),
    JPG("JPG صورة", "jpg", "image/jpeg"),
    PNG("PNG عالية الدقة", "png", "image/png"),
}

enum class MergeLayout(val titleAr: String) {
    VERTICAL("ترتيب عمودي"),
    HORIZONTAL("ترتيب أفقي"),
}

enum class IdPhotoPreset(
    val titleAr: String,
    val widthMm: Float,
    val heightMm: Float,
) {
    SIZE_35X45("3.5 × 4.5 سم", 35f, 45f),
    SIZE_40X60("4 × 6 سم", 40f, 60f),
    SIZE_30X40("3 × 4 سم", 30f, 40f),
    CUSTOM("مقاس مخصص", 35f, 45f),
}

enum class IdBgOption(val titleAr: String, val colorInt: Int) {
    ORIGINAL("الأصلية", 0),
    WHITE("أبيض نقي", android.graphics.Color.WHITE),
    SKY_LIGHT("أزرق سماوي", android.graphics.Color.rgb(218, 238, 252)),
    BLUE_OFFICIAL("أزرق رسمي", android.graphics.Color.rgb(179, 216, 245)),
    GRAY_SOFT("رمادي فاتح", android.graphics.Color.rgb(235, 239, 244)),
}

data class PointNorm(val x: Float, val y: Float)

data class QuadNorm(
    val topLeft: PointNorm = PointNorm(0.06f, 0.06f),
    val topRight: PointNorm = PointNorm(0.94f, 0.06f),
    val bottomRight: PointNorm = PointNorm(0.94f, 0.94f),
    val bottomLeft: PointNorm = PointNorm(0.06f, 0.94f),
)

data class EnhanceParams(
    val brightness: Float = 0f,      // -100..100
    val contrast: Float = 1.0f,      // 0.5..2.0
    val saturation: Float = 1.0f,    // 0.0..2.0
    val warmth: Float = 0f,        // -50..50
    val sharpness: Float = 0f,       // 0..1.0
    val denoise: Float = 0f,         // 0..1.0
    val textClarity: Boolean = false,
    val bwScanMode: Boolean = false,
    val removeBg: Boolean = false,
    val bgColorInt: Int = android.graphics.Color.WHITE,
    val bgTolerance: Float = 0.22f,
    val rotationDeg: Int = 0,
    val flipHorizontal: Boolean = false,
) {
    fun isDefault(): Boolean =
        brightness == 0f &&
            contrast == 1.0f &&
            saturation == 1.0f &&
            warmth == 0f &&
            sharpness == 0f &&
            denoise == 0f &&
            !textClarity &&
            !bwScanMode &&
            !removeBg &&
            rotationDeg == 0 &&
            !flipHorizontal
}

data class PrintItem(
    val id: String,
    val label: String,
    val imagePath: String,
    val pageIndex: Int = 0,
    val xMm: Float = 10f,
    val yMm: Float = 10f,
    val widthMm: Float = 85.6f,
    val heightMm: Float = 54.0f,
    val rotationDeg: Int = 0,
    val copies: Int = 1,
    val showBorder: Boolean = true,
)

data class MergeCardPair(
    val id: String,
    val label: String,
    val docType: DocType = DocType.NATIONAL_ID,
    val frontPath: String? = null,
    val backPath: String? = null,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
)

fun PaperSize.effectiveWidthMm(orientation: PageOrientation, customW: Float, customH: Float): Float {
    val w = if (this == PaperSize.CUSTOM) customW.coerceIn(50f, 600f) else widthMm
    val h = if (this == PaperSize.CUSTOM) customH.coerceIn(50f, 900f) else heightMm
    return if (orientation == PageOrientation.PORTRAIT) minOf(w, h) else maxOf(w, h)
}

fun PaperSize.effectiveHeightMm(orientation: PageOrientation, customW: Float, customH: Float): Float {
    val w = if (this == PaperSize.CUSTOM) customW.coerceIn(50f, 600f) else widthMm
    val h = if (this == PaperSize.CUSTOM) customH.coerceIn(50f, 900f) else heightMm
    return if (orientation == PageOrientation.PORTRAIT) maxOf(w, h) else minOf(w, h)
}

fun Color.toAndroidInt(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(),
    (red * 255).toInt(),
    (green * 255).toInt(),
    (blue * 255).toInt(),
)
