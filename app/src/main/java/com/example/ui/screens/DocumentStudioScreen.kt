package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DocType
import com.example.data.DocumentSide
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.ImageSourceBar
import com.example.ui.components.InteractiveQuadCropper
import com.example.ui.components.LabeledSlider
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.SelectionChipPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.DocStudioState
import com.example.viewmodel.ZakViewModel
import kotlin.math.roundToInt

@Composable
fun DocumentStudioScreen(
    state: DocStudioState,
    viewModel: ZakViewModel,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(title = "نوع المستمسك الرسمي والوجه", icon = Icons.Filled.DocumentScanner) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DocType.entries.forEach { dt ->
                        SelectionChipPill(
                            text = dt.titleAr,
                            selected = state.docType == dt,
                            onClick = { viewModel.selectDocType(dt) },
                            modifier = Modifier.testTag("doc_type_${dt.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(DocumentSide.FRONT, DocumentSide.BACK, DocumentSide.SINGLE).forEach { s ->
                        SelectionChipPill(
                            text = s.titleAr,
                            selected = state.side == s,
                            onClick = { viewModel.selectDocSide(s) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ImageSourceBar(
                    onPickGallery = onPickGallery,
                    onTakeCamera = onTakeCamera,
                    onUseDemo = { viewModel.loadDocDemoSample() },
                )
            }
        }

        if (state.originalBitmap != null) {
            item {
                StudioCard(title = "المعاينة وتصحيح المنظور والحدود", icon = Icons.Filled.Crop) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = state.isCroppingMode,
                            onClick = { viewModel.setDocCroppingMode(true) },
                            label = { Text("القص والمنظور") },
                            leadingIcon = { Icon(Icons.Filled.Crop, null, Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp),
                        )
                        FilterChip(
                            selected = !state.isCroppingMode && !state.showBeforeAfter,
                            onClick = {
                                viewModel.setDocCroppingMode(false)
                                viewModel.setDocBeforeAfter(false)
                            },
                            label = { Text("النتيجة") },
                            modifier = Modifier.height(48.dp),
                        )
                        FilterChip(
                            selected = !state.isCroppingMode && state.showBeforeAfter,
                            onClick = {
                                viewModel.setDocCroppingMode(false)
                                viewModel.setDocBeforeAfter(true)
                            },
                            label = { Text("قبل/بعد") },
                            leadingIcon = { Icon(Icons.Filled.Compare, null, Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp),
                        )
                    }

                    if (state.isBusy) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(240.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = SkyPrimary)
                        }
                    } else if (state.isCroppingMode) {
                        InteractiveQuadCropper(
                            bitmap = state.originalBitmap,
                            quad = state.quad,
                            onQuadChange = viewModel::updateDocQuad,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "اسحب الدوائر الزرقاء لضبط زوايا المستمسك بدقة، ثم اضغط تطبيق القص وتصحيح الميلان.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.autoDetectDocCorners() },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اكتشاف تلقائي")
                            }
                            Button(
                                onClick = { viewModel.applyDocPerspectiveCrop() },
                                modifier = Modifier.weight(1.2f).height(48.dp).testTag("apply_crop_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                            ) {
                                Text("قص وتصحيح المنظور")
                            }
                        }
                    } else {
                        val proc = state.processedBitmap ?: state.workingBitmap ?: state.originalBitmap
                        val before = state.workingBitmap ?: state.originalBitmap
                        if (state.showBeforeAfter) {
                            BeforeAfterSlider(before = before, after = proc)
                        } else {
                            val imgBmp = remember(proc) { proc.asImageBitmap() }
                            val aspect = (proc.width.toFloat() / proc.height.coerceAtLeast(1)).coerceIn(0.65f, 1.95f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(aspect)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NavyDeep),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    bitmap = imgBmp,
                                    contentDescription = "معاينة المستمسك المعالج",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }

            item {
                StudioCard(title = "أدوات تحسين الوضوح واللون", icon = Icons.Filled.Tune) {
                    LabeledSlider(
                        label = "السطوع",
                        value = state.params.brightness,
                        valueRange = -80f..80f,
                        onValueChange = { v -> viewModel.updateDocParams(pushHistory = false) { it.copy(brightness = v) } },
                        valueFormatter = { "${it.roundToInt()}" },
                    )
                    LabeledSlider(
                        label = "التباين",
                        value = state.params.contrast,
                        valueRange = 0.6f..1.8f,
                        onValueChange = { v -> viewModel.updateDocParams(pushHistory = false) { it.copy(contrast = v) } },
                        valueFormatter = { "${(it * 100).roundToInt()}%" },
                    )
                    LabeledSlider(
                        label = "زيادة الحدة ووضوح النصوص",
                        value = state.params.sharpness,
                        valueRange = 0f..1f,
                        onValueChange = { v -> viewModel.updateDocParams(pushHistory = false) { it.copy(sharpness = v) } },
                        valueFormatter = { "${(it * 100).roundToInt()}%" },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("تحسين وضوح النصوص (Scan)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.params.textClarity,
                            onCheckedChange = { c -> viewModel.updateDocParams { it.copy(textClarity = c) } },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("وضع أبيض وأسود للطباعة", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.params.bwScanMode,
                            onCheckedChange = { c -> viewModel.updateDocParams { it.copy(bwScanMode = c) } },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("إزالة الخلفية المحيطة وتبييضها", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.params.removeBg,
                            onCheckedChange = { c -> viewModel.updateDocParams { it.copy(removeBg = c, bgColorInt = android.graphics.Color.WHITE) } },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.updateDocParams { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.RotateRight, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تدوير 90 درجة")
                    }
                }
            }

            item {
                StudioCard(title = "حفظ النتيجة وإرسالها", icon = Icons.Filled.Save) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.saveDocToProject(sendToPrint = true) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("doc_save_print_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = Color.White),
                        ) {
                            Icon(Icons.Filled.Print, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("حفظ وإرسال إلى استوديو الطباعة")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.saveDocToProject(sendToMergeSide = state.side) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Filled.Compare, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("أرسل للدمج")
                            }
                            Button(
                                onClick = { viewModel.saveDocToProject(sendToPrint = false) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("doc_save_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            ) {
                                Icon(Icons.Filled.Save, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ محلي")
                            }
                        }
                    }
                }
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
