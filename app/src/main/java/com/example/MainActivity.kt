package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DocType
import com.example.data.DocumentSide
import com.example.ui.components.ZakTopBar
import com.example.ui.screens.DocumentStudioScreen
import com.example.ui.screens.EnhancerStudioScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.FamilyStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IdPhotoStudioScreen
import com.example.ui.screens.MergeStudioScreen
import com.example.ui.screens.PrintStudioScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.ZakDocProTheme
import com.example.viewmodel.ZakRoute
import com.example.viewmodel.ZakViewModel
import kotlinx.coroutines.launch

private sealed class PickTarget {
    data object DocStudio : PickTarget()
    data class MergeSide(val pairId: String, val side: DocumentSide) : PickTarget()
    data class FamilyDoc(val memberId: Long, val docType: DocType, val side: DocumentSide) : PickTarget()
    data object IdPhoto : PickTarget()
    data object Enhancer : PickTarget()
    data object PrintItem : PickTarget()
    data object HomeQuickDoc : PickTarget()
}

private data class NavEntry(
    val route: ZakRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector = selectedIcon,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: ZakViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            ZakDocProTheme(darkTheme = settings.darkMode) {
                ZakDocProApp(viewModel = vm)
            }
        }
    }
}

@Composable
private fun ZakDocProApp(viewModel: ZakViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allDocs by viewModel.allDocuments.collectAsStateWithLifecycle()
    val docState by viewModel.docState.collectAsStateWithLifecycle()
    val mergeState by viewModel.mergeState.collectAsStateWithLifecycle()
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val idState by viewModel.idState.collectAsStateWithLifecycle()
    val printState by viewModel.printState.collectAsStateWithLifecycle()
    val enhancerState by viewModel.enhancerState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()

    var pendingPickTarget by remember { mutableStateOf<PickTarget>(PickTarget.DocStudio) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraTarget by remember { mutableStateOf<PickTarget>(PickTarget.DocStudio) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        when (val t = pendingPickTarget) {
            PickTarget.DocStudio -> viewModel.loadDocImage(uri)
            PickTarget.HomeQuickDoc -> {
                viewModel.navigateTo(ZakRoute.DOCUMENTS)
                viewModel.loadDocImage(uri)
            }
            is PickTarget.MergeSide -> viewModel.loadMergeSideFromUri(t.pairId, t.side, uri)
            is PickTarget.FamilyDoc -> viewModel.addFamilyDocumentFromUri(t.memberId, t.docType, t.side, "", uri)
            PickTarget.IdPhoto -> viewModel.loadIdPhotoUri(uri)
            PickTarget.Enhancer -> viewModel.loadEnhancerUri(uri)
            PickTarget.PrintItem -> viewModel.addPrintImageFromUri(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            when (pendingCameraTarget) {
                PickTarget.IdPhoto -> viewModel.loadIdPhotoUri(uri)
                else -> viewModel.loadDocImage(uri)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = viewModel.createQuickCameraUri()
            if (uri != null) {
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            } else {
                viewModel.emitMessage("تعذر تجهيز ملف الكاميرا")
            }
        } else {
            viewModel.emitMessage("تم رفض إذن الكاميرا — يمكنك رفع الصور من الجهاز مباشرة")
        }
    }

    fun launchPhotoPicker(target: PickTarget) {
        pendingPickTarget = target
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchCamera(target: PickTarget) {
        pendingCameraTarget = target
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = viewModel.createQuickCameraUri()
            if (uri != null) {
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            }
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = currentRoute != ZakRoute.HOME || drawerState.isOpen) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateBack()
        }
    }

    val bottomItems = remember {
        listOf(
            NavEntry(ZakRoute.HOME, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
            NavEntry(ZakRoute.DOCUMENTS, "المستمسكات", Icons.Filled.Badge, Icons.Outlined.Badge),
            NavEntry(ZakRoute.MERGE, "الدمج", Icons.Filled.Compare, Icons.Outlined.Compare),
            NavEntry(ZakRoute.ID_PHOTO, "الصور", Icons.Filled.Face, Icons.Outlined.Face),
            NavEntry(ZakRoute.PRINT, "الطباعة", Icons.Filled.Print, Icons.Outlined.Print),
        )
    }

    val drawerItems = remember {
        listOf(
            NavEntry(ZakRoute.HOME, "الصفحة الرئيسية", Icons.Filled.Home),
            NavEntry(ZakRoute.DOCUMENTS, "تجهيز المستمسكات العراقية", Icons.Filled.Badge),
            NavEntry(ZakRoute.MERGE, "دمج وجه وظهر المستمسكات", Icons.Filled.Compare),
            NavEntry(ZakRoute.FAMILY, "مستمسكات العائلة", Icons.Filled.Groups),
            NavEntry(ZakRoute.ID_PHOTO, "استوديو الصور الشخصية", Icons.Filled.Face),
            NavEntry(ZakRoute.PRINT, "استوديو الطباعة (A4/A5/A3)", Icons.Filled.Print),
            NavEntry(ZakRoute.ENHANCE, "تحسين الصور والمستندات", Icons.Filled.AutoAwesome),
            NavEntry(ZakRoute.EXPORT, "التصدير والحفظ PDF/JPG", Icons.Filled.PictureAsPdf),
            NavEntry(ZakRoute.PROJECTS, "إدارة المشاريع المحفوظة", Icons.Filled.FolderOpen),
            NavEntry(ZakRoute.SETTINGS, "الإعدادات والخصوصية", Icons.Filled.Settings),
        )
    }

    val showHistory = currentRoute == ZakRoute.DOCUMENTS || currentRoute == ZakRoute.ID_PHOTO || currentRoute == ZakRoute.ENHANCE
    val canUndo = when (currentRoute) {
        ZakRoute.DOCUMENTS -> docState.undoStack.isNotEmpty()
        ZakRoute.ID_PHOTO -> idState.undoStack.isNotEmpty()
        ZakRoute.ENHANCE -> enhancerState.undoStack.isNotEmpty()
        else -> false
    }
    val canRedo = when (currentRoute) {
        ZakRoute.DOCUMENTS -> docState.redoStack.isNotEmpty()
        ZakRoute.ID_PHOTO -> idState.redoStack.isNotEmpty()
        ZakRoute.ENHANCE -> enhancerState.redoStack.isNotEmpty()
        else -> false
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(300.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyDeep)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SkyPrimary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Badge, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Column {
                            Text("ZAK DOC PRO", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("استوديو المستمسكات والطباعة", style = MaterialTheme.typography.labelSmall, color = SkyBright)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldSuccess.copy(alpha = 0.2f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Security, null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                            Text("يعمل محلياً بدون رفع صورك", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
                    drawerItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationDrawerItem(
                            label = { Text(item.label, style = MaterialTheme.typography.labelLarge) },
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.navigateTo(item.route)
                            },
                            icon = { Icon(item.selectedIcon, contentDescription = null) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = SkyPrimary,
                                selectedTextColor = NavyDeep,
                            ),
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                        if (item.route == ZakRoute.EXPORT) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                ZakTopBar(
                    title = currentRoute.titleAr,
                    subtitle = currentRoute.subtitleAr,
                    isHome = currentRoute == ZakRoute.HOME,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onHomeOrBackClick = { viewModel.navigateBack() },
                    showHistory = showHistory,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onUndo = {
                        when (currentRoute) {
                            ZakRoute.DOCUMENTS -> viewModel.undoDoc()
                            ZakRoute.ID_PHOTO -> viewModel.undoId()
                            ZakRoute.ENHANCE -> viewModel.undoEnhancer()
                            else -> Unit
                        }
                    },
                    onRedo = {
                        when (currentRoute) {
                            ZakRoute.DOCUMENTS -> viewModel.redoDoc()
                            ZakRoute.ID_PHOTO -> viewModel.redoId()
                            ZakRoute.ENHANCE -> viewModel.redoEnhancer()
                            else -> Unit
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                ) {
                    bottomItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                )
                            },
                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NavyDeep,
                                selectedTextColor = NavyDeep,
                                indicatorColor = SkyBright.copy(alpha = 0.28f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("bottom_nav_${item.route.name.lowercase()}"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Crossfade(
                targetState = currentRoute,
                label = "zak_route_transition",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) { route ->
                when (route) {
                    ZakRoute.HOME -> HomeScreen(
                        projects = projects,
                        totalDocsCount = allDocs.size,
                        onNavigate = viewModel::navigateTo,
                        onQuickUpload = { launchPhotoPicker(PickTarget.HomeQuickDoc) },
                        onOpenProject = viewModel::openProject,
                    )
                    ZakRoute.DOCUMENTS -> DocumentStudioScreen(
                        state = docState,
                        viewModel = viewModel,
                        onPickGallery = { launchPhotoPicker(PickTarget.DocStudio) },
                        onTakeCamera = { launchCamera(PickTarget.DocStudio) },
                    )
                    ZakRoute.MERGE -> MergeStudioScreen(
                        state = mergeState,
                        viewModel = viewModel,
                        onPickSide = { pairId, side -> launchPhotoPicker(PickTarget.MergeSide(pairId, side)) },
                    )
                    ZakRoute.FAMILY -> FamilyStudioScreen(
                        state = familyState,
                        viewModel = viewModel,
                        onPickDocForMember = { mId, type, side -> launchPhotoPicker(PickTarget.FamilyDoc(mId, type, side)) },
                    )
                    ZakRoute.ID_PHOTO -> IdPhotoStudioScreen(
                        state = idState,
                        viewModel = viewModel,
                        onPickGallery = { launchPhotoPicker(PickTarget.IdPhoto) },
                        onTakeCamera = { launchCamera(PickTarget.IdPhoto) },
                    )
                    ZakRoute.PRINT -> PrintStudioScreen(
                        state = printState,
                        viewModel = viewModel,
                        onPickImage = { launchPhotoPicker(PickTarget.PrintItem) },
                    )
                    ZakRoute.ENHANCE -> EnhancerStudioScreen(
                        state = enhancerState,
                        viewModel = viewModel,
                        onPickGallery = { launchPhotoPicker(PickTarget.Enhancer) },
                    )
                    ZakRoute.EXPORT -> ExportScreen(
                        exportState = exportState,
                        printState = printState,
                        viewModel = viewModel,
                    )
                    ZakRoute.PROJECTS -> ProjectsScreen(
                        projects = projects,
                        viewModel = viewModel,
                    )
                    ZakRoute.SETTINGS -> SettingsScreen(
                        settings = settings,
                        storageBytes = storageBytes,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}
