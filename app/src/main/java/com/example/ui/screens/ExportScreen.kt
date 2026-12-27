package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExportFormat
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MetricBadge
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.SelectionChipPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.ExportState
import com.example.viewmodel.PrintStudioState
import com.example.viewmodel.ZakViewModel
import kotlin.math.roundToInt

@Composable
fun ExportScreen(
    exportState: ExportState,
    printState: PrintStudioState,
    viewModel: ZakViewModel,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBadge("حجم الورق", printState.paperSize.titleAr.substringBefore(" "), SkyPrimary, Modifier.weight(1f))
                MetricBadge("عدد الصفحات", "${printState.pageCount} صفحة", EmeraldSuccess, Modifier.weight(1f))
            }
        }

        item {
            StudioCard(title = "صيغة وإعدادات التصدير", icon = Icons.Filled.PictureAsPdf) {
                OutlinedTextField(
                    value = exportState.fileName,
                    onValueChange = { name -> viewModel.updateExportState { it.copy(fileName = name) } },
                    label = { Text("اسم الملف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text("اختر الصيغة:", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        SelectionChipPill(
                            text = fmt.name,
                            selected = exportState.format == fmt,
                            onClick = { viewModel.updateExportState { it.copy(format = fmt) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("دقة الطباعة (DPI):", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(150, 300, 600).forEach { dpi ->
                        SelectionChipPill(
                            text = "$dpi DPI",
                            selected = exportState.dpi == dpi,
                            onClick = { viewModel.updateExportState { it.copy(dpi = dpi) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LabeledSlider(
                    label = "جودة الضغط",
                    value = exportState.quality.toFloat(),
                    valueRange = 60f..100f,
                    onValueChange = { q -> viewModel.updateExportState { it.copy(quality = q.roundToInt()) } },
                    valueFormatter = { "${it.roundToInt()}%" },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("عدد النسخ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.updateExportState { it.copy(copies = (it.copies - 1).coerceAtLeast(1)) } }) {
                            Icon(Icons.Filled.Remove, "تقليل النسخ")
                        }
                        Text("${exportState.copies}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { viewModel.updateExportState { it.copy(copies = (it.copies + 1).coerceAtMost(20)) } }) {
                            Icon(Icons.Filled.Add, "زيادة النسخ")
                        }
                    }
                }
            }
        }

        if (exportState.lastExportSummary != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSuccess.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, tint = EmeraldSuccess)
                        Text(exportState.lastExportSummary, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        item {
            if (exportState.isBusy) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = SkyPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("جاري إنشاء الملف بدقة عالية...")
                    }
                }
            } else {
                Button(
                    onClick = { viewModel.runExport(saveToDevice = true) },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_save_device_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                ) {
                    Icon(Icons.Filled.Download, null)
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير وحفظ في الجهاز (${exportState.format.name})")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.runExport(saveToDevice = false, printAfter = true) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_print_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                ) {
                    Icon(Icons.Filled.Print, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("طباعة مباشرة")
                }
                OutlinedButton(
                    onClick = { viewModel.runExport(saveToDevice = false, shareAfter = true) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_share_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة الملف")
                }
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
