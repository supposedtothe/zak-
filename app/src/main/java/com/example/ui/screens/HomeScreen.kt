package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ProjectEntity
import com.example.data.ProjectType
import com.example.ui.components.ActionIconTile
import com.example.ui.components.MetricBadge
import com.example.ui.components.PrivacyLocalPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.ZakRoute
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    projects: List<ProjectEntity>,
    totalDocsCount: Int,
    onNavigate: (ZakRoute) -> Unit,
    onQuickUpload: () -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_banner) else null
    val previewEmpty = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_docs) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Branded Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(NavyDeep),
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_banner,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    NavyDeep.copy(alpha = 0.25f),
                                    NavyDeep.copy(alpha = 0.88f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SkyPrimary,
                        ) {
                            Text(
                                "ZAK DOC PRO",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldSuccess.copy(alpha = 0.25f),
                        ) {
                            Text(
                                "محلي 100%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = "نظام تجهيز المستمسكات والطباعة الاحترافي",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Button(
                        onClick = onQuickUpload,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_quick_upload_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyBright, contentColor = NavyDeep),
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("رفع صورة مستمسك الآن", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Privacy Pill + Local Metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrivacyLocalPill(modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricBadge(
                        label = "المشاريع المحفوظة",
                        value = "${projects.size} مشروع",
                        accent = SkyPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    MetricBadge(
                        label = "المستمسكات المعالجة",
                        value = "$totalDocsCount مستند",
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Studio Tools Grid Title
        item {
            Text(
                text = "أدوات الاستوديو المتكامل",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // 2x4 Equal Height Tool Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ActionIconTile(
                        icon = Icons.Filled.Badge,
                        label = "تجهيز المستمسكات العراقية",
                        accent = SkyPrimary,
                        onClick = { onNavigate(ZakRoute.DOCUMENTS) },
                        modifier = Modifier.weight(1f).testTag("tool_documents"),
                    )
                    ActionIconTile(
                        icon = Icons.Filled.Compare,
                        label = "دمج الوجه والظهر",
                        accent = NavyPrimary,
                        onClick = { onNavigate(ZakRoute.MERGE) },
                        modifier = Modifier.weight(1f).testTag("tool_merge"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ActionIconTile(
                        icon = Icons.Filled.Groups,
                        label = "مستمسكات العائلة",
                        accent = EmeraldSuccess,
                        onClick = { onNavigate(ZakRoute.FAMILY) },
                        modifier = Modifier.weight(1f).testTag("tool_family"),
                    )
                    ActionIconTile(
                        icon = Icons.Filled.Face,
                        label = "استوديو الصور الشخصية",
                        accent = Color(0xFF0284C7),
                        onClick = { onNavigate(ZakRoute.ID_PHOTO) },
                        modifier = Modifier.weight(1f).testTag("tool_id_photo"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ActionIconTile(
                        icon = Icons.Filled.Print,
                        label = "استوديو الطباعة (A4/A5/A3)",
                        accent = AmberWarning,
                        onClick = { onNavigate(ZakRoute.PRINT) },
                        modifier = Modifier.weight(1f).testTag("tool_print"),
                    )
                    ActionIconTile(
                        icon = Icons.Filled.AutoAwesome,
                        label = "تحسين الصور والمستندات",
                        accent = Color(0xFF0891B2),
                        onClick = { onNavigate(ZakRoute.ENHANCE) },
                        modifier = Modifier.weight(1f).testTag("tool_enhance"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ActionIconTile(
                        icon = Icons.Filled.PictureAsPdf,
                        label = "التصدير والحفظ PDF/JPG",
                        accent = Color(0xFFDC2626),
                        onClick = { onNavigate(ZakRoute.EXPORT) },
                        modifier = Modifier.weight(1f).testTag("tool_export"),
                    )
                    ActionIconTile(
                        icon = Icons.Filled.Settings,
                        label = "الإعدادات والخصوصية",
                        accent = Color(0xFF475569),
                        onClick = { onNavigate(ZakRoute.SETTINGS) },
                        modifier = Modifier.weight(1f).testTag("tool_settings"),
                    )
                }
            }
        }

        // Recent Projects Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "سجل آخر المشاريع",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clickable { onNavigate(ZakRoute.PROJECTS) }
                        .testTag("view_all_projects_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("إدارة الكل", style = MaterialTheme.typography.labelLarge, color = SkyPrimary)
                    }
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_docs,
                            contentDescription = stringResource(R.string.cd_empty_projects),
                            placeholder = previewEmpty,
                            error = previewEmpty,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Text(
                            text = "لا توجد مشاريع محفوظة بعد",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "ابدأ برفع صورة مستمسك أو تجربة نموذج تجريبي آمن بدون إنترنت.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(projects.take(5), key = { it.id }) { project ->
                RecentProjectRow(project = project, onClick = { onOpenProject(project) })
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun RecentProjectRow(
    project: ProjectEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val type = runCatching { ProjectType.valueOf(project.projectType) }.getOrDefault(ProjectType.DOCUMENT)
    val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    val thumbFile = project.thumbnailPath?.let { File(it) }?.takeIf { it.exists() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbFile != null) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = SkyPrimary)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            type.badgeAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(dateStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(
                imageVector = Icons.Filled.ChevronLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
