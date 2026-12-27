package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.DocType
import com.example.data.DocumentItemEntity
import com.example.data.DocumentSide
import com.example.data.EnhanceParams
import com.example.data.ExportFormat
import com.example.data.FamilyMemberEntity
import com.example.data.IdBgOption
import com.example.data.IdPhotoPreset
import com.example.data.MergeCardPair
import com.example.data.MergeLayout
import com.example.data.PageOrientation
import com.example.data.PaperSize
import com.example.data.PrintItem
import com.example.data.ProjectEntity
import com.example.data.ProjectType
import com.example.data.QuadNorm
import com.example.data.ZakDatabase
import com.example.data.ZakPreferences
import com.example.data.ZakRepository
import com.example.data.effectiveHeightMm
import com.example.data.effectiveWidthMm
import com.example.engine.ExportEngine
import com.example.engine.ImageProcessor
import com.example.engine.SampleGenerator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class ZakRoute(val titleAr: String, val subtitleAr: String) {
    HOME("ZAK DOC PRO", "استوديو المستمسكات والطباعة"),
    DOCUMENTS("تجهيز المستمسكات", "اكتشاف الحدود والقص وتصحيح المنظور"),
    MERGE("دمج المستمسكات", "دمج الوجه والظهر بصفحة واحدة"),
    FAMILY("مستمسكات العائلة", "إدارة ودمج ملفات أفراد العائلة"),
    ID_PHOTO("الصور الشخصية", "قص وإزالة خلفية وتكرار الطباعة"),
    PRINT("استوديو الطباعة", "ترتيب دقيق بالسنتيمتر والمليمتر"),
    ENHANCE("تحسين الصور", "الوضوح والتباين وإزالة التشويش"),
    EXPORT("التصدير والحفظ", "PDF و JPG و PNG وطباعة مباشرة"),
    PROJECTS("إدارة المشاريع", "المحفوظة محلياً على جهازك"),
    SETTINGS("الإعدادات والخصوصية", "الأمان والتخزين المحلي"),
}

data class DocStudioState(
    val docType: DocType = DocType.NATIONAL_ID,
    val side: DocumentSide = DocumentSide.FRONT,
    val customLabel: String = "",
    val originalBitmap: Bitmap? = null,
    val workingBitmap: Bitmap? = null,
    val processedBitmap: Bitmap? = null,
    val quad: QuadNorm = QuadNorm(),
    val isCroppingMode: Boolean = false,
    val showBeforeAfter: Boolean = false,
    val params: EnhanceParams = EnhanceParams(),
    val undoStack: List<Pair<Bitmap, EnhanceParams>> = emptyList(),
    val redoStack: List<Pair<Bitmap, EnhanceParams>> = emptyList(),
    val isBusy: Boolean = false,
)

data class MergeStudioState(
    val pairs: List<MergeCardPair> = listOf(MergeCardPair(id = UUID.randomUUID().toString(), label = "المستمسك الأول")),
    val layout: MergeLayout = MergeLayout.VERTICAL,
    val gapMm: Float = 8f,
    val cardScale: Float = 1.0f,
    val showCutLines: Boolean = true,
    val previewBitmap: Bitmap? = null,
    val isBusy: Boolean = false,
)

data class FamilyStudioState(
    val activeProjectId: Long? = null,
    val projectTitle: String = "ملف مستمسكات العائلة",
    val members: List<FamilyMemberEntity> = emptyList(),
    val documents: List<DocumentItemEntity> = emptyList(),
    val isBusy: Boolean = false,
)

data class IdPhotoStudioState(
    val preset: IdPhotoPreset = IdPhotoPreset.SIZE_35X45,
    val customWidthCm: Float = 3.5f,
    val customHeightCm: Float = 4.5f,
    val bgOption: IdBgOption = IdBgOption.WHITE,
    val zoom: Float = 1.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val copies: Int = 8,
    val originalBitmap: Bitmap? = null,
    val singleProcessed: Bitmap? = null,
    val sheetPreview: Bitmap? = null,
    val params: EnhanceParams = EnhanceParams(removeBg = true, bgColorInt = android.graphics.Color.WHITE, bgTolerance = 0.18f),
    val undoStack: List<EnhanceParams> = emptyList(),
    val redoStack: List<EnhanceParams> = emptyList(),
    val isBusy: Boolean = false,
) {
    val widthMm: Float get() = if (preset == IdPhotoPreset.CUSTOM) customWidthCm.coerceIn(2f, 15f) * 10f else preset.widthMm
    val heightMm: Float get() = if (preset == IdPhotoPreset.CUSTOM) customHeightCm.coerceIn(2f, 15f) * 10f else preset.heightMm
}

data class PrintStudioState(
    val paperSize: PaperSize = PaperSize.A4,
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val customWidthMm: Float = 210f,
    val customHeightMm: Float = 297f,
    val marginMm: Float = 10f,
    val gapMm: Float = 6f,
    val dpi: Int = 300,
    val items: List<PrintItem> = emptyList(),
    val selectedItemId: String? = null,
    val currentPage: Int = 0,
    val showGrid: Boolean = true,
    val isBusy: Boolean = false,
) {
    val effectiveW: Float get() = paperSize.effectiveWidthMm(orientation, customWidthMm, customHeightMm)
    val effectiveH: Float get() = paperSize.effectiveHeightMm(orientation, customWidthMm, customHeightMm)
    val pageCount: Int get() = ((items.maxOfOrNull { it.pageIndex } ?: 0) + 1).coerceAtLeast(1)
}

data class EnhancerStudioState(
    val originalBitmap: Bitmap? = null,
    val processedBitmap: Bitmap? = null,
    val showBeforeAfter: Boolean = true,
    val resizePercent: Float = 100f,
    val params: EnhanceParams = EnhanceParams(),
    val undoStack: List<EnhanceParams> = emptyList(),
    val redoStack: List<EnhanceParams> = emptyList(),
    val isBusy: Boolean = false,
)

data class ExportState(
    val format: ExportFormat = ExportFormat.PDF,
    val quality: Int = 92,
    val dpi: Int = 300,
    val copies: Int = 1,
    val fileName: String = "ZAK_DOC_PRO_Export",
    val lastExportedFile: File? = null,
    val lastExportSummary: String? = null,
    val isBusy: Boolean = false,
)

class ZakViewModel(app: Application) : AndroidViewModel(app) {

    private val db = ZakDatabase.getInstance(app)
    val repository = ZakRepository(app, db.zakDao())
    val preferences = ZakPreferences(app)

    val settings: StateFlow<AppSettings> = preferences.settings
    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allDocuments: StateFlow<List<DocumentItemEntity>> = repository.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _routeStack = MutableStateFlow(listOf(ZakRoute.HOME))
    val currentRoute: StateFlow<ZakRoute> = MutableStateFlow(ZakRoute.HOME).also { target ->
        viewModelScope.launch {
            _routeStack.collect { stack -> target.value = stack.lastOrNull() ?: ZakRoute.HOME }
        }
    }

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _docState = MutableStateFlow(DocStudioState())
    val docState: StateFlow<DocStudioState> = _docState.asStateFlow()

    private val _mergeState = MutableStateFlow(MergeStudioState())
    val mergeState: StateFlow<MergeStudioState> = _mergeState.asStateFlow()

    private val _familyState = MutableStateFlow(FamilyStudioState())
    val familyState: StateFlow<FamilyStudioState> = _familyState.asStateFlow()

    private val _idState = MutableStateFlow(IdPhotoStudioState())
    val idState: StateFlow<IdPhotoStudioState> = _idState.asStateFlow()

    private val _printState = MutableStateFlow(PrintStudioState())
    val printState: StateFlow<PrintStudioState> = _printState.asStateFlow()

    private val _enhancerState = MutableStateFlow(EnhancerStudioState())
    val enhancerState: StateFlow<EnhancerStudioState> = _enhancerState.asStateFlow()

    private val _exportState = MutableStateFlow(ExportState())
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _storageBytes = MutableStateFlow(0L to 0L)
    val storageBytes: StateFlow<Pair<Long, Long>> = _storageBytes.asStateFlow()

    init {
        viewModelScope.launch {
            settings.collect { s ->
                _printState.update { it.copy(dpi = s.defaultDpi) }
                _exportState.update { it.copy(dpi = s.defaultDpi, quality = s.defaultExportQuality) }
            }
        }
        refreshStorageInfo()
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun navigateTo(route: ZakRoute) {
        _routeStack.update { stack ->
            if (route == ZakRoute.HOME) listOf(ZakRoute.HOME)
            else if (stack.lastOrNull() == route) stack
            else stack + route
        }
        if (route == ZakRoute.FAMILY && _familyState.value.activeProjectId == null) {
            ensureActiveFamilyProject()
        }
        if (route == ZakRoute.SETTINGS) refreshStorageInfo()
    }

    fun navigateBack(): Boolean {
        val stack = _routeStack.value
        return if (stack.size > 1) {
            _routeStack.value = stack.dropLast(1)
            true
        } else {
            false
        }
    }

    fun navigateHome() {
        _routeStack.value = listOf(ZakRoute.HOME)
    }

    fun refreshStorageInfo() {
        viewModelScope.launch {
            _storageBytes.value = repository.getStorageUsageBytes()
        }
    }

    // =========================================================
    // 1) DOCUMENT STUDIO (Iraqi IDs, Auto-detect, Dewarp, Enhance)
    // =========================================================

    fun selectDocType(type: DocType) {
        _docState.update { it.copy(docType = type) }
    }

    fun selectDocSide(side: DocumentSide) {
        _docState.update { it.copy(side = side) }
    }

    fun loadDocImage(uri: Uri) {
        viewModelScope.launch {
            _docState.update { it.copy(isBusy = true) }
            val bmp = ImageProcessor.decodeUri(getApplication(), uri, 1600)
            if (bmp == null) {
                _docState.update { it.copy(isBusy = false) }
                emitMessage("تعذر قراءة الصورة المختارة")
                return@launch
            }
            val detected = ImageProcessor.detectDocumentCorners(bmp)
            _docState.update {
                it.copy(
                    originalBitmap = bmp,
                    workingBitmap = bmp,
                    processedBitmap = bmp,
                    quad = detected,
                    isCroppingMode = true,
                    showBeforeAfter = false,
                    params = EnhanceParams(),
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    isBusy = false,
                )
            }
            emitMessage("تم اكتشاف حدود المستمسك تلقائياً — يمكنك سحب الزوايا للتعديل")
        }
    }

    fun loadDocDemoSample() {
        viewModelScope.launch {
            val s = _docState.value
            _docState.update { it.copy(isBusy = true) }
            val bmp = SampleGenerator.createDemoDocument(s.docType, s.side, withDeskBorder = true)
            val detected = ImageProcessor.detectDocumentCorners(bmp)
            _docState.update {
                it.copy(
                    originalBitmap = bmp,
                    workingBitmap = bmp,
                    processedBitmap = bmp,
                    quad = detected,
                    isCroppingMode = true,
                    showBeforeAfter = false,
                    params = EnhanceParams(),
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    isBusy = false,
                )
            }
            emitMessage("تم تحميل نموذج تجريبي مع اكتشاف الحدود تلقائياً")
        }
    }

    fun updateDocQuad(quad: QuadNorm) {
        _docState.update { it.copy(quad = quad) }
    }

    fun setDocCroppingMode(enabled: Boolean) {
        _docState.update { it.copy(isCroppingMode = enabled) }
    }

    fun setDocBeforeAfter(enabled: Boolean) {
        _docState.update { it.copy(showBeforeAfter = enabled) }
    }

    fun autoDetectDocCorners() {
        val bmp = _docState.value.originalBitmap ?: return
        viewModelScope.launch {
            _docState.update { it.copy(isBusy = true) }
            val quad = ImageProcessor.detectDocumentCorners(bmp)
            _docState.update { it.copy(quad = quad, isCroppingMode = true, isBusy = false) }
            emitMessage("أعيد اكتشاف الحدود تلقائياً")
        }
    }

    fun applyDocPerspectiveCrop() {
        val s = _docState.value
        val src = s.originalBitmap ?: return
        viewModelScope.launch {
            _docState.update { it.copy(isBusy = true) }
            val aspect = s.docType.widthMm / s.docType.heightMm
            val warped = ImageProcessor.warpPerspective(src, s.quad, aspect)
            val prevWorking = s.workingBitmap ?: src
            val enhanced = ImageProcessor.applyEnhancements(warped, s.params)
            _docState.update {
                it.copy(
                    undoStack = (it.undoStack + (prevWorking to it.params)).takeLast(12),
                    redoStack = emptyList(),
                    workingBitmap = warped,
                    processedBitmap = enhanced,
                    isCroppingMode = false,
                    isBusy = false,
                )
            }
            emitMessage("تم القص وتصحيح المنظور بنجاح")
        }
    }

    fun updateDocParams(pushHistory: Boolean = true, transform: (EnhanceParams) -> EnhanceParams) {
        val s = _docState.value
        val working = s.workingBitmap ?: return
        val nextParams = transform(s.params)
        val undoNext = if (pushHistory) (s.undoStack + (working to s.params)).takeLast(12) else s.undoStack
        _docState.update { it.copy(params = nextParams, undoStack = undoNext, redoStack = if (pushHistory) emptyList() else it.redoStack) }
        viewModelScope.launch {
            val out = ImageProcessor.applyEnhancements(working, nextParams)
            _docState.update { it.copy(processedBitmap = out) }
        }
    }

    fun undoDoc() {
        val s = _docState.value
        if (s.undoStack.isEmpty()) return
        val (prevBmp, prevParams) = s.undoStack.last()
        val currentBmp = s.workingBitmap ?: return
        viewModelScope.launch {
            val out = ImageProcessor.applyEnhancements(prevBmp, prevParams)
            _docState.update {
                it.copy(
                    workingBitmap = prevBmp,
                    params = prevParams,
                    processedBitmap = out,
                    undoStack = it.undoStack.dropLast(1),
                    redoStack = (it.redoStack + (currentBmp to s.params)).takeLast(12),
                )
            }
        }
    }

    fun redoDoc() {
        val s = _docState.value
        if (s.redoStack.isEmpty()) return
        val (nextBmp, nextParams) = s.redoStack.last()
        val currentBmp = s.workingBitmap ?: return
        viewModelScope.launch {
            val out = ImageProcessor.applyEnhancements(nextBmp, nextParams)
            _docState.update {
                it.copy(
                    workingBitmap = nextBmp,
                    params = nextParams,
                    processedBitmap = out,
                    redoStack = it.redoStack.dropLast(1),
                    undoStack = (it.undoStack + (currentBmp to s.params)).takeLast(12),
                )
            }
        }
    }

    fun saveDocToProject(sendToPrint: Boolean = false, sendToMergeSide: DocumentSide? = null) {
        val s = _docState.value
        val result = s.processedBitmap ?: s.workingBitmap ?: run {
            emitMessage("الرجاء رفع صورة أو إنشاء نموذج تجريبي أولاً")
            return
        }
        viewModelScope.launch {
            _docState.update { it.copy(isBusy = true) }
            val origPath = ImageProcessor.saveBitmapToInternal(repository.docsDir, s.originalBitmap ?: result, "orig")
            val procPath = ImageProcessor.saveBitmapToInternal(repository.docsDir, result, "proc")
            val label = s.customLabel.ifBlank { "${s.docType.shortAr} - ${s.side.titleAr}" }
            val projectId = repository.createProject(
                title = label,
                type = ProjectType.DOCUMENT,
                thumbnailPath = procPath,
            )
            repository.addDocument(
                DocumentItemEntity(
                    projectId = projectId,
                    docType = s.docType.name,
                    customLabel = label,
                    side = s.side.name,
                    originalPath = origPath,
                    processedPath = procPath,
                    widthMm = s.docType.widthMm,
                    heightMm = s.docType.heightMm,
                )
            )
            refreshStorageInfo()
            _docState.update { it.copy(isBusy = false) }
            emitMessage("تم حفظ المستمسك محلياً بنجاح")

            if (sendToPrint) {
                addItemToPrintStudio(label, procPath, s.docType.widthMm, s.docType.heightMm)
                navigateTo(ZakRoute.PRINT)
            } else if (sendToMergeSide != null) {
                attachToMergePair(sendToMergeSide, procPath, s.docType)
                navigateTo(ZakRoute.MERGE)
            }
        }
    }

    // =========================================================
    // 2) MERGE STUDIO (Front & Back Composite)
    // =========================================================

    fun setMergeLayout(layout: MergeLayout) {
        _mergeState.update { it.copy(layout = layout) }
        rebuildMergePreview()
    }

    fun updateMergeSpacing(gapMm: Float) {
        _mergeState.update { it.copy(gapMm = gapMm) }
        rebuildMergePreview()
    }

    fun updateMergeScale(scale: Float) {
        _mergeState.update { it.copy(cardScale = scale) }
        rebuildMergePreview()
    }

    fun toggleMergeCutLines(show: Boolean) {
        _mergeState.update { it.copy(showCutLines = show) }
        rebuildMergePreview()
    }

    fun addMergePair() {
        val nextNum = _mergeState.value.pairs.size + 1
        _mergeState.update {
            it.copy(pairs = it.pairs + MergeCardPair(id = UUID.randomUUID().toString(), label = "مستمسك #$nextNum"))
        }
        rebuildMergePreview()
    }

    fun removeMergePair(pairId: String) {
        if (_mergeState.value.pairs.size <= 1) return
        _mergeState.update { it.copy(pairs = it.pairs.filterNot { p -> p.id == pairId }) }
        rebuildMergePreview()
    }

    fun updatePairDocType(pairId: String, docType: DocType) {
        _mergeState.update { st ->
            st.copy(pairs = st.pairs.map { if (it.id == pairId) it.copy(docType = docType) else it })
        }
        rebuildMergePreview()
    }

    fun moveMergePairOffset(pairId: String, dxFraction: Float, dyFraction: Float) {
        _mergeState.update { st ->
            st.copy(
                pairs = st.pairs.map {
                    if (it.id == pairId) {
                        it.copy(
                            offsetXFraction = (it.offsetXFraction + dxFraction).coerceIn(-0.45f, 0.45f),
                            offsetYFraction = (it.offsetYFraction + dyFraction).coerceIn(-0.45f, 0.45f),
                        )
                    } else it
                }
            )
        }
        rebuildMergePreview()
    }

    fun loadMergeSideFromUri(pairId: String, side: DocumentSide, uri: Uri) {
        viewModelScope.launch {
            _mergeState.update { it.copy(isBusy = true) }
            val bmp = ImageProcessor.decodeUri(getApplication(), uri, 1200)
            if (bmp == null) {
                _mergeState.update { it.copy(isBusy = false) }
                emitMessage("تعذر قراءة الصورة")
                return@launch
            }
            val savedPath = ImageProcessor.saveBitmapToInternal(repository.docsDir, bmp, "merge_${side.name.lowercase()}")
            _mergeState.update { st ->
                st.copy(
                    pairs = st.pairs.map {
                        if (it.id == pairId) {
                            if (side == DocumentSide.BACK) it.copy(backPath = savedPath) else it.copy(frontPath = savedPath)
                        } else it
                    },
                    isBusy = false,
                )
            }
            rebuildMergePreview()
        }
    }

    fun loadMergeDemoPair(pairId: String) {
        val pair = _mergeState.value.pairs.find { it.id == pairId } ?: return
        viewModelScope.launch {
            _mergeState.update { it.copy(isBusy = true) }
            val front = SampleGenerator.createDemoDocument(pair.docType, DocumentSide.FRONT, false)
            val back = SampleGenerator.createDemoDocument(pair.docType, DocumentSide.BACK, false)
            val frontPath = ImageProcessor.saveBitmapToInternal(repository.docsDir, front, "demo_front")
            val backPath = ImageProcessor.saveBitmapToInternal(repository.docsDir, back, "demo_back")
            _mergeState.update { st ->
                st.copy(
                    pairs = st.pairs.map { if (it.id == pairId) it.copy(frontPath = frontPath, backPath = backPath) else it },
                    isBusy = false,
                )
            }
            rebuildMergePreview()
            emitMessage("تم إضافة وجه وظهر تجريبي للمعاينة")
        }
    }

    private fun attachToMergePair(side: DocumentSide, path: String, docType: DocType) {
        _mergeState.update { st ->
            val first = st.pairs.firstOrNull()
            if (first == null) {
                st.copy(pairs = listOf(MergeCardPair(UUID.randomUUID().toString(), docType.shortAr, docType, if (side == DocumentSide.BACK) null else path, if (side == DocumentSide.BACK) path else null)))
            } else {
                val updated = st.pairs.mapIndexed { idx, p ->
                    if (idx == 0) {
                        p.copy(
                            docType = docType,
                            frontPath = if (side == DocumentSide.BACK) p.frontPath else path,
                            backPath = if (side == DocumentSide.BACK) path else p.backPath,
                        )
                    } else p
                }
                st.copy(pairs = updated)
            }
        }
        rebuildMergePreview()
    }

    fun rebuildMergePreview() {
        val s = _mergeState.value
        val hasAny = s.pairs.any { it.frontPath != null || it.backPath != null }
        if (!hasAny) return
        viewModelScope.launch {
            val gapPx = s.gapMm * (1000f / 210f)
            val preview = ImageProcessor.renderMergeComposite(
                pairs = s.pairs,
                layout = s.layout,
                gapPx = gapPx,
                cardScale = s.cardScale,
                showCutLines = s.showCutLines,
                canvasWidth = 1000,
                canvasHeight = 1414,
            )
            _mergeState.update { it.copy(previewBitmap = preview) }
        }
    }

    fun saveMergedResultToProject(sendToPrint: Boolean = false) {
        val s = _mergeState.value
        if (s.pairs.none { it.frontPath != null || it.backPath != null }) {
            emitMessage("أضف صورة الوجه أو الظهر أولاً")
            return
        }
        viewModelScope.launch {
            _mergeState.update { it.copy(isBusy = true) }
            val composite = ImageProcessor.renderMergeComposite(
                pairs = s.pairs,
                layout = s.layout,
                gapPx = s.gapMm * (1654f / 210f),
                cardScale = s.cardScale,
                showCutLines = s.showCutLines,
                canvasWidth = 1654,
                canvasHeight = 2339,
            )
            val path = ImageProcessor.saveBitmapToInternal(repository.docsDir, composite, "merged")
            val pid = repository.createProject("دمج مستمسكات (${s.pairs.size})", ProjectType.MERGE, thumbnailPath = path)
            repository.addDocument(
                DocumentItemEntity(
                    projectId = pid,
                    docType = DocType.OTHER.name,
                    customLabel = "صفحة دمج وجه وظهر",
                    side = DocumentSide.SINGLE.name,
                    originalPath = path,
                    processedPath = path,
                    widthMm = 200f,
                    heightMm = 283f,
                )
            )
            _mergeState.update { it.copy(previewBitmap = composite, isBusy = false) }
            refreshStorageInfo()
            emitMessage("تم حفظ الصفحة المدمجة بنجاح")
            if (sendToPrint) {
                addItemToPrintStudio("دمج مستمسكات", path, 190f, 268f)
                navigateTo(ZakRoute.PRINT)
            }
        }
    }

    // =========================================================
    // 3) FAMILY STUDIO (Multiple members & batch print export)
    // =========================================================

    private fun ensureActiveFamilyProject() {
        viewModelScope.launch {
            val existing = projects.value.firstOrNull { it.projectType == ProjectType.FAMILY.name }
            val pid = existing?.id ?: repository.createProject("ملف مستمسكات العائلة", ProjectType.FAMILY)
            bindFamilyProject(pid, existing?.title ?: "ملف مستمسكات العائلة")
        }
    }

    fun bindFamilyProject(projectId: Long, title: String) {
        _familyState.update { it.copy(activeProjectId = projectId, projectTitle = title) }
        viewModelScope.launch {
            repository.observeMembers(projectId).collect { list ->
                _familyState.update { it.copy(members = list) }
            }
        }
        viewModelScope.launch {
            repository.observeDocuments(projectId).collect { list ->
                _familyState.update { it.copy(documents = list) }
            }
        }
    }

    fun addFamilyMember(name: String, relation: String) {
        val pid = _familyState.value.activeProjectId ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addMember(pid, name, relation.ifBlank { "فرد" }, _familyState.value.members.size)
            emitMessage("تم إضافة $name إلى ملف العائلة")
        }
    }

    fun deleteFamilyMember(member: FamilyMemberEntity) {
        viewModelScope.launch {
            repository.deleteMember(member)
            emitMessage("تم حذف ${member.fullName}")
        }
    }

    fun addFamilyDocumentFromUri(memberId: Long, docType: DocType, side: DocumentSide, label: String, uri: Uri) {
        val pid = _familyState.value.activeProjectId ?: return
        viewModelScope.launch {
            _familyState.update { it.copy(isBusy = true) }
            val bmp = ImageProcessor.decodeUri(getApplication(), uri, 1200)
            if (bmp == null) {
                _familyState.update { it.copy(isBusy = false) }
                emitMessage("تعذر قراءة الصورة")
                return@launch
            }
            val path = ImageProcessor.saveBitmapToInternal(repository.docsDir, bmp, "fam_${memberId}")
            repository.addDocument(
                DocumentItemEntity(
                    projectId = pid,
                    memberId = memberId,
                    docType = docType.name,
                    customLabel = label.ifBlank { "${docType.shortAr} - ${side.titleAr}" },
                    side = side.name,
                    originalPath = path,
                    processedPath = path,
                    widthMm = docType.widthMm,
                    heightMm = docType.heightMm,
                    sortOrder = _familyState.value.documents.size,
                )
            )
            _familyState.update { it.copy(isBusy = false) }
            refreshStorageInfo()
            emitMessage("تم إضافة المستمسك بنجاح")
        }
    }

    fun addFamilyDemoDoc(memberId: Long, docType: DocType, side: DocumentSide) {
        val pid = _familyState.value.activeProjectId ?: return
        viewModelScope.launch {
            _familyState.update { it.copy(isBusy = true) }
            val bmp = SampleGenerator.createDemoDocument(docType, side, false)
            val path = ImageProcessor.saveBitmapToInternal(repository.docsDir, bmp, "fam_demo")
            repository.addDocument(
                DocumentItemEntity(
                    projectId = pid,
                    memberId = memberId,
                    docType = docType.name,
                    customLabel = "${docType.shortAr} - ${side.titleAr}",
                    side = side.name,
                    originalPath = path,
                    processedPath = path,
                    widthMm = docType.widthMm,
                    heightMm = docType.heightMm,
                    sortOrder = _familyState.value.documents.size,
                )
            )
            _familyState.update { it.copy(isBusy = false) }
            refreshStorageInfo()
            emitMessage("تم إضافة مستمسك تجريبي للفرد")
        }
    }

    fun updateFamilyDocCopies(doc: DocumentItemEntity, delta: Int) {
        val next = (doc.copies + delta).coerceIn(1, 20)
        viewModelScope.launch {
            repository.updateDocument(doc.copy(copies = next))
        }
    }

    fun renameFamilyDoc(doc: DocumentItemEntity, newLabel: String) {
        if (newLabel.isBlank()) return
        viewModelScope.launch {
            repository.updateDocument(doc.copy(customLabel = newLabel.trim()))
        }
    }

    fun deleteFamilyDoc(doc: DocumentItemEntity) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
        }
    }

    fun sendFamilyPackToPrint() {
        val docs = _familyState.value.documents
        if (docs.isEmpty()) {
            emitMessage("أضف مستمسكاً واحداً على الأقل لإرساله للطباعة")
            return
        }
        val printItems = mutableListOf<PrintItem>()
        docs.forEach { doc ->
            repeat(doc.copies.coerceIn(1, 10)) {
                printItems.add(
                    PrintItem(
                        id = UUID.randomUUID().toString(),
                        label = doc.customLabel,
                        imagePath = doc.processedPath,
                        widthMm = doc.widthMm,
                        heightMm = doc.heightMm,
                    )
                )
            }
        }
        val st = _printState.value
        val arranged = ExportEngine.autoArrangeItems(printItems, st.effectiveW, st.effectiveH, st.marginMm, st.gapMm)
        _printState.update { it.copy(items = arranged, currentPage = 0, selectedItemId = arranged.firstOrNull()?.id) }
        navigateTo(ZakRoute.PRINT)
        emitMessage("تم ترتيب ${arranged.size} عنصر على ${(_printState.value.pageCount)} صفحة")
    }

    // =========================================================
    // 4) ID PHOTO STUDIO (3.5×4.5, 4×6, 3×4, bg replace, multi-copy)
    // =========================================================

    fun loadIdPhotoUri(uri: Uri) {
        viewModelScope.launch {
            _idState.update { it.copy(isBusy = true) }
            val bmp = ImageProcessor.decodeUri(getApplication(), uri, 1400)
            if (bmp == null) {
                _idState.update { it.copy(isBusy = false) }
                emitMessage("تعذر قراءة الصورة")
                return@launch
            }
            _idState.update {
                it.copy(
                    originalBitmap = bmp,
                    zoom = 1f,
                    panX = 0f,
                    panY = 0f,
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    isBusy = false,
                )
            }
            recomputeIdPhoto()
        }
    }

    fun loadIdDemoSample() {
        viewModelScope.launch {
            _idState.update { it.copy(isBusy = true) }
            val bmp = SampleGenerator.createDemoIdPortrait()
            _idState.update {
                it.copy(
                    originalBitmap = bmp,
                    zoom = 1f,
                    panX = 0f,
                    panY = 0f,
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    isBusy = false,
                )
            }
            recomputeIdPhoto()
            emitMessage("تم تحميل نموذج صورة شخصية تجريبي")
        }
    }

    fun setIdPreset(preset: IdPhotoPreset) {
        _idState.update { it.copy(preset = preset) }
        recomputeIdPhoto()
    }

    fun setIdCustomSize(wCm: Float, hCm: Float) {
        _idState.update { it.copy(customWidthCm = wCm, customHeightCm = hCm, preset = IdPhotoPreset.CUSTOM) }
        recomputeIdPhoto()
    }

    fun setIdBgOption(option: IdBgOption) {
        updateIdParams {
            if (option == IdBgOption.ORIGINAL) it.copy(removeBg = false)
            else it.copy(removeBg = true, bgColorInt = option.colorInt)
        }
        _idState.update { it.copy(bgOption = option) }
    }

    fun setIdCrop(zoom: Float, panX: Float, panY: Float) {
        _idState.update { it.copy(zoom = zoom.coerceIn(1f, 2.5f), panX = panX.coerceIn(-1f, 1f), panY = panY.coerceIn(-1f, 1f)) }
        recomputeIdPhoto()
    }

    fun setIdCopies(copies: Int) {
        _idState.update { it.copy(copies = copies.coerceIn(1, 24)) }
        rebuildIdSheetPreview()
    }

    fun updateIdParams(pushHistory: Boolean = true, transform: (EnhanceParams) -> EnhanceParams) {
        val s = _idState.value
        val next = transform(s.params)
        _idState.update {
            it.copy(
                params = next,
                undoStack = if (pushHistory) (it.undoStack + s.params).takeLast(12) else it.undoStack,
                redoStack = if (pushHistory) emptyList() else it.redoStack,
            )
        }
        recomputeIdPhoto()
    }

    fun undoId() {
        val s = _idState.value
        if (s.undoStack.isEmpty()) return
        val prev = s.undoStack.last()
        _idState.update { it.copy(params = prev, undoStack = it.undoStack.dropLast(1), redoStack = it.redoStack + s.params) }
        recomputeIdPhoto()
    }

    fun redoId() {
        val s = _idState.value
        if (s.redoStack.isEmpty()) return
        val next = s.redoStack.last()
        _idState.update { it.copy(params = next, redoStack = it.redoStack.dropLast(1), undoStack = it.undoStack + s.params) }
        recomputeIdPhoto()
    }

    private fun recomputeIdPhoto() {
        val s = _idState.value
        val src = s.originalBitmap ?: return
        viewModelScope.launch {
            val aspect = s.widthMm / s.heightMm
            val cropped = ImageProcessor.cropCenterAspect(src, aspect, s.zoom, s.panX, s.panY)
            // Always protect central face region so identity/facial features stay completely natural
            val processed = ImageProcessor.applyEnhancements(cropped, s.params, protectCenterFace = true)
            _idState.update { it.copy(singleProcessed = processed) }
            rebuildIdSheetPreview()
        }
    }

    private fun rebuildIdSheetPreview() {
        val s = _idState.value
        val single = s.singleProcessed ?: return
        viewModelScope.launch {
            val sheet = ImageProcessor.renderIdPhotoSheet(
                photo = single,
                photoWidthMm = s.widthMm,
                photoHeightMm = s.heightMm,
                copies = s.copies,
                paperWidthMm = 150f,
                paperHeightMm = 100f,
                gapMm = 3.5f,
                dpi = 180,
            )
            _idState.update { it.copy(sheetPreview = sheet) }
        }
    }

    fun saveIdPhotoAndSendToPrint(asSheet: Boolean) {
        val s = _idState.value
        val single = s.singleProcessed ?: run {
            emitMessage("الرجاء رفع صورة شخصية أو تحميل نموذج أولاً")
            return
        }
        viewModelScope.launch {
            _idState.update { it.copy(isBusy = true) }
            val singlePath = ImageProcessor.saveBitmapToInternal(repository.docsDir, single, "id_photo")
            val sheet = ImageProcessor.renderIdPhotoSheet(single, s.widthMm, s.heightMm, s.copies, 150f, 100f, 3.5f, 300)
            val sheetPath = ImageProcessor.saveBitmapToInternal(repository.docsDir, sheet, "id_sheet")
            val pid = repository.createProject("صور شخصية ${s.preset.titleAr}", ProjectType.ID_PHOTO, thumbnailPath = singlePath)
            repository.addDocument(
                DocumentItemEntity(
                    projectId = pid,
                    docType = DocType.OTHER.name,
                    customLabel = "صورة شخصية ${s.preset.titleAr}",
                    side = DocumentSide.SINGLE.name,
                    originalPath = singlePath,
                    processedPath = sheetPath,
                    widthMm = 150f,
                    heightMm = 100f,
                    copies = 1,
                )
            )
            _idState.update { it.copy(isBusy = false) }
            refreshStorageInfo()
            if (asSheet) {
                addItemToPrintStudio("لوحة صور (${s.copies})", sheetPath, 150f, 100f)
            } else {
                addItemToPrintStudio("صورة شخصية", singlePath, s.widthMm, s.heightMm)
            }
            navigateTo(ZakRoute.PRINT)
            emitMessage("تم الحفظ وإضافة الصور إلى استوديو الطباعة")
        }
    }

    // =========================================================
    // 5) ENHANCER STUDIO (Dedicated Image Processing Workbench)
    // =========================================================

    fun loadEnhancerUri(uri: Uri) {
        viewModelScope.launch {
            _enhancerState.update { it.copy(isBusy = true) }
            val bmp = ImageProcessor.decodeUri(getApplication(), uri, 1600)
            if (bmp == null) {
                _enhancerState.update { it.copy(isBusy = false) }
                emitMessage("تعذر قراءة الصورة")
                return@launch
            }
            _enhancerState.update {
                it.copy(
                    originalBitmap = bmp,
                    processedBitmap = bmp,
                    params = EnhanceParams(),
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    isBusy = false,
                )
            }
        }
    }

    fun loadEnhancerDemo() {
        viewModelScope.launch {
            val bmp = SampleGenerator.createDemoDocument(DocType.RESIDENCE_CARD, DocumentSide.FRONT, false)
            _enhancerState.update {
                it.copy(originalBitmap = bmp, processedBitmap = bmp, params = EnhanceParams(), undoStack = emptyList(), redoStack = emptyList())
            }
        }
    }

    fun toggleEnhancerCompare(enabled: Boolean) {
        _enhancerState.update { it.copy(showBeforeAfter = enabled) }
    }

    fun setEnhancerResizePercent(percent: Float) {
        _enhancerState.update { it.copy(resizePercent = percent.coerceIn(25f, 100f)) }
    }

    fun updateEnhancerParams(pushHistory: Boolean = true, transform: (EnhanceParams) -> EnhanceParams) {
        val s = _enhancerState.value
        val src = s.originalBitmap ?: return
        val next = transform(s.params)
        _enhancerState.update {
            it.copy(
                params = next,
                undoStack = if (pushHistory) (it.undoStack + s.params).takeLast(12) else it.undoStack,
                redoStack = if (pushHistory) emptyList() else it.redoStack,
            )
        }
        viewModelScope.launch {
            val out = ImageProcessor.applyEnhancements(src, next)
            _enhancerState.update { it.copy(processedBitmap = out) }
        }
    }

    fun undoEnhancer() {
        val s = _enhancerState.value
        if (s.undoStack.isEmpty()) return
        val prev = s.undoStack.last()
        val src = s.originalBitmap ?: return
        _enhancerState.update { it.copy(params = prev, undoStack = it.undoStack.dropLast(1), redoStack = it.redoStack + s.params) }
        viewModelScope.launch {
            val out = ImageProcessor.applyEnhancements(src, prev)
            _enhancerState.update { it.copy(processedBitmap = out) }
        }
    }

    fun redoEnhancer() {
        val s = _enhancerState.value
        if (s.redoStack.isEmpty()) return
        val next = s.redoStack.last()
        val src = s.originalBitmap ?: return
        _enhancerState.update { it.copy(params = next, redoStack = it.redoStack.dropLast(1), undoStack = it.undoStack + s.params) }
        viewModelScope.launch {
            val out = ImageProcessor.applyEnhancements(src, next)
            _enhancerState.update { it.copy(processedBitmap = out) }
        }
    }

    fun saveEnhancedImage(sendToExport: Boolean = false) {
        val s = _enhancerState.value
        val bmp = s.processedBitmap ?: run {
            emitMessage("لا توجد صورة للحفظ")
            return
        }
        viewModelScope.launch {
            val scaled = if (s.resizePercent < 99f) {
                val factor = s.resizePercent / 100f
                Bitmap.createScaledBitmap(bmp, (bmp.width * factor).toInt().coerceAtLeast(100), (bmp.height * factor).toInt().coerceAtLeast(100), true)
            } else bmp
            val savedPath = ImageProcessor.saveBitmapToInternal(repository.docsDir, scaled, "enhanced")
            val pid = repository.createProject("تحسين صورة", ProjectType.ENHANCE, thumbnailPath = savedPath)
            repository.addDocument(
                DocumentItemEntity(
                    projectId = pid,
                    docType = DocType.OTHER.name,
                    customLabel = "صورة محسّنة",
                    side = DocumentSide.SINGLE.name,
                    originalPath = savedPath,
                    processedPath = savedPath,
                    widthMm = 148f,
                    heightMm = 105f,
                )
            )
            refreshStorageInfo()
            if (sendToExport) {
                addItemToPrintStudio("صورة محسّنة", savedPath, 148f, 105f)
                navigateTo(ZakRoute.EXPORT)
            } else {
                emitMessage("تم حفظ الصورة المحسّنة محلياً")
            }
        }
    }

    // =========================================================
    // 6) PRINT STUDIO (Exact cm/mm layout, drag, resize, auto-arrange)
    // =========================================================

    fun setPrintPaperSize(size: PaperSize) {
        _printState.update { it.copy(paperSize = size) }
    }

    fun setPrintOrientation(orientation: PageOrientation) {
        _printState.update { it.copy(orientation = orientation) }
    }

    fun setPrintCustomSize(wMm: Float, hMm: Float) {
        _printState.update { it.copy(customWidthMm = wMm, customHeightMm = hMm, paperSize = PaperSize.CUSTOM) }
    }

    fun setPrintMargin(marginMm: Float) {
        _printState.update { it.copy(marginMm = marginMm.coerceIn(0f, 30f)) }
    }

    fun setPrintGap(gapMm: Float) {
        _printState.update { it.copy(gapMm = gapMm.coerceIn(0f, 25f)) }
    }

    fun setPrintGrid(show: Boolean) {
        _printState.update { it.copy(showGrid = show) }
    }

    fun setPrintPage(index: Int) {
        _printState.update { it.copy(currentPage = index.coerceIn(0, (it.pageCount - 1).coerceAtLeast(0))) }
    }

    fun selectPrintItem(id: String?) {
        _printState.update { it.copy(selectedItemId = id) }
    }

    fun addItemToPrintStudio(label: String, path: String, widthMm: Float, heightMm: Float) {
        val item = PrintItem(
            id = UUID.randomUUID().toString(),
            label = label,
            imagePath = path,
            pageIndex = _printState.value.currentPage,
            xMm = _printState.value.marginMm,
            yMm = _printState.value.marginMm,
            widthMm = widthMm,
            heightMm = heightMm,
            showBorder = settings.value.showCutMarksByDefault,
        )
        _printState.update {
            val next = it.items + item
            val arranged = ExportEngine.autoArrangeItems(next, it.effectiveW, it.effectiveH, it.marginMm, it.gapMm)
            it.copy(items = arranged, selectedItemId = item.id)
        }
    }

    fun addPrintImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = ImageProcessor.decodeUri(getApplication(), uri, 1400) ?: return@launch
            val path = ImageProcessor.saveBitmapToInternal(repository.docsDir, bmp, "print_item")
            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
            val wMm = 90f
            val hMm = (wMm / aspect).coerceIn(25f, 180f)
            addItemToPrintStudio("عنصر مضاف", path, wMm, hMm)
            emitMessage("تم إضافة الصورة إلى صفحة الطباعة")
        }
    }

    fun addPrintDemoCard() {
        viewModelScope.launch {
            val bmp = SampleGenerator.createDemoDocument(DocType.NATIONAL_ID, DocumentSide.FRONT, false)
            val path = ImageProcessor.saveBitmapToInternal(repository.docsDir, bmp, "print_demo")
            addItemToPrintStudio("البطاقة الوطنية (تجريبي)", path, DocType.NATIONAL_ID.widthMm, DocType.NATIONAL_ID.heightMm)
        }
    }

    fun moveSelectedPrintItem(dxMm: Float, dyMm: Float) {
        val st = _printState.value
        val id = st.selectedItemId ?: return
        _printState.update { cur ->
            cur.copy(
                items = cur.items.map {
                    if (it.id == id) {
                        it.copy(
                            xMm = (it.xMm + dxMm).coerceIn(0f, (cur.effectiveW - it.widthMm).coerceAtLeast(0f)),
                            yMm = (it.yMm + dyMm).coerceIn(0f, (cur.effectiveH - it.heightMm).coerceAtLeast(0f)),
                        )
                    } else it
                }
            )
        }
    }

    fun scaleSelectedPrintItem(scaleFactor: Float) {
        val st = _printState.value
        val id = st.selectedItemId ?: return
        _printState.update { cur ->
            cur.copy(
                items = cur.items.map {
                    if (it.id == id) {
                        val nw = (it.widthMm * scaleFactor).coerceIn(20f, cur.effectiveW)
                        val ratio = it.heightMm / it.widthMm.coerceAtLeast(1f)
                        val nh = (nw * ratio).coerceIn(15f, cur.effectiveH)
                        it.copy(widthMm = nw, heightMm = nh)
                    } else it
                }
            )
        }
    }

    fun rotateSelectedPrintItem() {
        val id = _printState.value.selectedItemId ?: return
        _printState.update { cur ->
            cur.copy(items = cur.items.map { if (it.id == id) it.copy(rotationDeg = (it.rotationDeg + 90) % 360) else it })
        }
    }

    fun duplicateSelectedPrintItem() {
        val id = _printState.value.selectedItemId ?: return
        val src = _printState.value.items.find { it.id == id } ?: return
        val copy = src.copy(id = UUID.randomUUID().toString(), xMm = (src.xMm + 8f).coerceAtMost(_printState.value.effectiveW - src.widthMm), yMm = (src.yMm + 8f).coerceAtMost(_printState.value.effectiveH - src.heightMm))
        _printState.update { it.copy(items = it.items + copy, selectedItemId = copy.id) }
    }

    fun deleteSelectedPrintItem() {
        val id = _printState.value.selectedItemId ?: return
        _printState.update { cur ->
            val next = cur.items.filterNot { it.id == id }
            cur.copy(items = next, selectedItemId = next.firstOrNull()?.id)
        }
    }

    fun autoArrangePrintSheet() {
        val st = _printState.value
        val arranged = ExportEngine.autoArrangeItems(st.items, st.effectiveW, st.effectiveH, st.marginMm, st.gapMm)
        _printState.update { it.copy(items = arranged, currentPage = 0) }
        emitMessage("تم ترتيب العناصر تلقائياً على ${(_printState.value.pageCount)} صفحة")
    }

    // =========================================================
    // 7) EXPORT, PRINT, SHARE
    // =========================================================

    fun updateExportState(transform: (ExportState) -> ExportState) {
        _exportState.update(transform)
    }

    fun runExport(saveToDevice: Boolean = true, shareAfter: Boolean = false, printAfter: Boolean = false) {
        val pState = _printState.value
        val eState = _exportState.value
        if (pState.items.isEmpty()) {
            emitMessage("أضف مستنداً واحداً على الأقل في استوديو الطباعة للتصدير")
            navigateTo(ZakRoute.PRINT)
            return
        }
        viewModelScope.launch {
            _exportState.update { it.copy(isBusy = true) }
            val safeName = eState.fileName.replace(Regex("[^a-zA-Z0-9_\\-\\u0600-\\u06FF]"), "_").ifBlank { "ZAK_DOC_PRO" }
            val ctx = getApplication<Application>()

            if (eState.format == ExportFormat.PDF || printAfter) {
                val outFile = File(repository.exportsDir, "${safeName}_${System.currentTimeMillis()}.pdf")
                ExportEngine.generatePdfFromPrintItems(
                    outputFile = outFile,
                    items = pState.items,
                    paperWidthMm = pState.effectiveW,
                    paperHeightMm = pState.effectiveH,
                    copies = eState.copies,
                    dpi = eState.dpi,
                )
                val savedName = if (saveToDevice) ExportEngine.savePdfToDownloads(ctx, outFile, safeName) else null
                _exportState.update {
                    it.copy(
                        isBusy = false,
                        lastExportedFile = outFile,
                        lastExportSummary = "تم إنشاء PDF (${pState.pageCount} صفحة • ${pState.paperSize.titleAr})",
                    )
                }
                if (printAfter) {
                    ExportEngine.printPdfFile(ctx, outFile, safeName)
                } else if (shareAfter) {
                    ExportEngine.shareFile(ctx, outFile, "application/pdf", "مشاركة ملف PDF")
                } else {
                    emitMessage(if (savedName != null) "تم حفظ $savedName في مجلد التنزيلات" else "تم تجهيز ملف PDF بنجاح")
                }
            } else {
                val bmp = ExportEngine.renderPrintPageToBitmap(
                    items = pState.items,
                    pageIndex = pState.currentPage,
                    paperWidthMm = pState.effectiveW,
                    paperHeightMm = pState.effectiveH,
                    dpi = eState.dpi.coerceAtMost(300),
                )
                val isPng = eState.format == ExportFormat.PNG
                val outFile = File(repository.exportsDir, "${safeName}_${System.currentTimeMillis()}.${eState.format.extension}")
                outFile.outputStream().use { stream ->
                    bmp.compress(if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, eState.quality, stream)
                }
                val savedName = if (saveToDevice) ExportEngine.saveImageToGallery(ctx, bmp, safeName, isPng, eState.quality) else null
                _exportState.update {
                    it.copy(
                        isBusy = false,
                        lastExportedFile = outFile,
                        lastExportSummary = "تم تصدير ${eState.format.name} (${bmp.width}×${bmp.height}px)",
                    )
                }
                if (shareAfter) {
                    ExportEngine.shareFile(ctx, outFile, eState.format.mimeType, "مشاركة الصورة")
                } else {
                    emitMessage(if (savedName != null) "تم حفظ $savedName في معرض الصور" else "تم تجهيز الصورة بنجاح")
                }
            }
            refreshStorageInfo()
        }
    }

    // =========================================================
    // 8) PROJECTS & PRIVACY MANAGEMENT
    // =========================================================

    fun openProject(project: ProjectEntity) {
        viewModelScope.launch {
            val docs = repository.getDocuments(project.id)
            when (runCatching { ProjectType.valueOf(project.projectType) }.getOrDefault(ProjectType.DOCUMENT)) {
                ProjectType.FAMILY -> {
                    bindFamilyProject(project.id, project.title)
                    navigateTo(ZakRoute.FAMILY)
                }
                ProjectType.PRINT -> {
                    val items = docs.map {
                        PrintItem(
                            id = UUID.randomUUID().toString(),
                            label = it.customLabel,
                            imagePath = it.processedPath,
                            widthMm = it.widthMm,
                            heightMm = it.heightMm,
                        )
                    }
                    _printState.update {
                        it.copy(
                            paperSize = runCatching { PaperSize.valueOf(project.paperSize) }.getOrDefault(PaperSize.A4),
                            orientation = runCatching { PageOrientation.valueOf(project.orientation) }.getOrDefault(PageOrientation.PORTRAIT),
                            marginMm = project.marginMm,
                            gapMm = project.gapMm,
                            dpi = project.dpi,
                            items = items,
                        )
                    }
                    navigateTo(ZakRoute.PRINT)
                }
                else -> {
                    val first = docs.firstOrNull()
                    if (first != null) {
                        val bmp = ImageProcessor.decodeFile(first.processedPath, 1600)
                        if (bmp != null) {
                            _printState.update {
                                it.copy(
                                    items = docs.map { d ->
                                        PrintItem(UUID.randomUUID().toString(), d.customLabel, d.processedPath, widthMm = d.widthMm, heightMm = d.heightMm)
                                    }
                                )
                            }
                            _docState.update {
                                it.copy(
                                    originalBitmap = bmp,
                                    workingBitmap = bmp,
                                    processedBitmap = bmp,
                                    customLabel = first.customLabel,
                                    isCroppingMode = false,
                                )
                            }
                        }
                    }
                    navigateTo(ZakRoute.DOCUMENTS)
                }
            }
        }
    }

    fun renameProject(id: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.renameProject(id, title)
            emitMessage("تم إعادة تسمية المشروع")
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch {
            repository.deleteProject(id)
            refreshStorageInfo()
            emitMessage("تم حذف المشروع وملفاته المحلية")
        }
    }

    fun clearTempCache() {
        viewModelScope.launch {
            val freed = repository.clearTempCache()
            refreshStorageInfo()
            emitMessage("تم تنظيف الملفات المؤقتة (${freed / 1024} كيلوبايت)")
        }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            repository.wipeAllLocalData()
            _printState.update { PrintStudioState(dpi = settings.value.defaultDpi) }
            _familyState.update { FamilyStudioState() }
            _docState.update { DocStudioState() }
            _idState.update { IdPhotoStudioState() }
            _mergeState.update { MergeStudioState() }
            _enhancerState.update { EnhancerStudioState() }
            refreshStorageInfo()
            emitMessage("تم حذف جميع المشاريع والمستمسكات المحلية نهائياً")
        }
    }

    fun createQuickCameraUri(): Uri? {
        return try {
            val file = File(repository.cameraDir, "cap_${System.currentTimeMillis()}.jpg")
            androidx.core.content.FileProvider.getUriForFile(
                getApplication(),
                "${getApplication<Application>().packageName}.fileprovider",
                file,
            )
        } catch (_: Exception) {
            null
        }
    }
}
