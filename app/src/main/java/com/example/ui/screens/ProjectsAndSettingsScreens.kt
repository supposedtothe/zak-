package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
import androidx.compose.foundation.background
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.PaperSize
import com.example.data.ProjectEntity
import com.example.ui.components.MetricBadge
import com.example.ui.components.PrivacyLocalPill
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.SelectionChipPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.ZakViewModel

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    viewModel: ZakViewModel,
    modifier: Modifier = Modifier,
) {
    var renamingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deletingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    val previewEmpty = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_docs) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (projects.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_docs,
                            contentDescription = "لا توجد مشاريع",
                            placeholder = previewEmpty,
                            error = previewEmpty,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth(0.75f).aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp)),
                        )
                        Text("لا توجد مشاريع محفوظة محلياً بعد", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        } else {
            items(projects, key = { it.id }) { project ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        RecentProjectRow(project = project, onClick = { viewModel.openProject(project) })
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            IconButton(
                                onClick = { viewModel.openProject(project) },
                            ) { Icon(Icons.Filled.FolderOpen, "فتح المشروع", tint = SkyPrimary) }
                            IconButton(
                                onClick = {
                                    renameText = project.title
                                    renamingProject = project
                                },
                            ) { Icon(Icons.Filled.Edit, "إعادة تسمية") }
                            IconButton(
                                onClick = { deletingProject = project },
                            ) { Icon(Icons.Filled.Delete, "حذف المشروع", tint = CrimsonError) }
                        }
                    }
                }
            }
        }
        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }

    renamingProject?.let { proj ->
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            title = { Text("إعادة تسمية المشروع") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("اسم المشروع الجديد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameProject(proj.id, renameText)
                    renamingProject = null
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { renamingProject = null }) { Text("إلغاء") } },
        )
    }

    deletingProject?.let { proj ->
        AlertDialog(
            onDismissRequest = { deletingProject = null },
            title = { Text("حذف المشروع نهائياً؟") },
            text = { Text("سيتم حذف «${proj.title}» وجميع الصور المرتبطة به من جهازك.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProject(proj.id)
                        deletingProject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deletingProject = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    storageBytes: Pair<Long, Long>,
    viewModel: ZakViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var confirmWipe by remember { mutableStateOf(false) }
    val docsMb = String.format("%.2f MB", storageBytes.first / (1024f * 1024f))
    val cacheKb = "${storageBytes.second / 1024} KB"
    val tiktokHandle = "@zak_t9"
    val tiktokUrl = "https://www.tiktok.com/@zak_t9"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PrivacyLocalPill(modifier = Modifier.fillMaxWidth())
        }

        item {
            StudioCard(title = "الخصوصية والأمان", icon = Icons.Filled.Security) {
                Text(
                    text = "جميع عمليات اكتشاف الحدود، تصحيح المنظور، تحسين الصور، إزالة الخلفية، وإنشاء ملفات PDF تتم داخل جهازك بالكامل بدون اتصال بالإنترنت وبدون رفع أي مستمسك إلى خوادم خارجية.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricBadge("بيانات المستمسكات", docsMb, SkyPrimary, Modifier.weight(1f))
                    MetricBadge("ملفات مؤقتة", cacheKb, EmeraldSuccess, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = viewModel::clearTempCache,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("clear_cache_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.CleaningServices, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسح المؤقت")
                    }
                    Button(
                        onClick = { confirmWipe = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("wipe_all_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White),
                    ) {
                        Icon(Icons.Filled.DeleteForever, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسح الكل")
                    }
                }
            }
        }

        item {
            StudioCard(title = "إعدادات الطباعة الافتراضية", icon = Icons.Filled.Print) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaperSize.A4, PaperSize.A5, PaperSize.A3).forEach { sz ->
                        SelectionChipPill(
                            text = sz.name,
                            selected = settings.defaultPaperSize == sz,
                            onClick = { viewModel.preferences.update { it.copy(defaultPaperSize = sz) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(150, 300, 600).forEach { dpi ->
                        SelectionChipPill(
                            text = "$dpi DPI",
                            selected = settings.defaultDpi == dpi,
                            onClick = { viewModel.preferences.update { it.copy(defaultDpi = dpi) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("إظهار خطوط القص افتراضياً", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = settings.showCutMarksByDefault,
                        onCheckedChange = { c -> viewModel.preferences.update { it.copy(showCutMarksByDefault = c) } },
                    )
                }
            }
        }

        item {
            StudioCard(title = "المظهر", icon = Icons.Filled.DarkMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("الوضع الداكن الاحترافي", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = settings.darkMode,
                        onCheckedChange = { c -> viewModel.preferences.update { it.copy(darkMode = c) } },
                    )
                }
            }
        }

        item {
            StudioCard(title = "قناة التيك توك الرسمية", icon = Icons.Filled.MusicNote) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tiktokUrl))
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                viewModel.emitMessage("تعذر فتح رابط التيك توك على هذا الجهاز")
                            }
                        }
                        .testTag("tiktok_channel_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, SkyPrimary.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF010101)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "TikTok",
                                tint = Color(0xFF25F4EE),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "تابعنا على TikTok",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = tiktokHandle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SkyPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "فتح حساب التيك توك",
                            tint = SkyPrimary,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tiktokUrl))
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                viewModel.emitMessage("تعذر فتح رابط التيك توك على هذا الجهاز")
                            }
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("open_tiktok_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF010101),
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح الحساب")
                    }
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("TikTok Username", "zak_t9"))
                            viewModel.emitMessage("تم نسخ اليوزر zak_t9")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_tiktok_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نسخ اليوزر")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "ملاحظة: الضغط على الرابط يفتح تطبيق TikTok أو المتصفح خارج التطبيق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("تأكيد حذف جميع البيانات؟") },
            text = { Text("سيتم حذف جميع المشاريع والمستمسكات والصور المخزنة محلياً داخل التطبيق نهائياً.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.wipeAllLocalData()
                        confirmWipe = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                ) { Text("حذف نهائي") }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("إلغاء") } },
        )
    }
}
