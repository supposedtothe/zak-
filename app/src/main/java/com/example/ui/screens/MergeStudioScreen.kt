package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import coil.compose.AsyncImage
import com.example.data.DocType
import com.example.data.DocumentSide
import com.example.data.MergeLayout
import com.example.ui.components.LabeledSlider
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.SelectionChipPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.MergeStudioState
import com.example.viewmodel.ZakViewModel
import java.io.File
import kotlin.math.roundToInt

@Composable
fun MergeStudioScreen(
    state: MergeStudioState,
    viewModel: ZakViewModel,
    onPickSide: (pairId: String, side: DocumentSide) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(title = "إعدادات صفحة الدمج", icon = Icons.Filled.Compare) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MergeLayout.entries.forEach { l ->
                        SelectionChipPill(
                            text = l.titleAr,
                            selected = state.layout == l,
                            onClick = { viewModel.setMergeLayout(l) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LabeledSlider(
                    label = "المسافة بين الوجه والظهر",
                    value = state.gapMm,
                    valueRange = 2f..30f,
                    onValueChange = viewModel::updateMergeSpacing,
                    valueFormatter = { "${it.roundToInt()} مم" },
                )
                LabeledSlider(
                    label = "نسبة حجم البطاقات",
                    value = state.cardScale,
                    valueRange = 0.7f..1.35f,
                    onValueChange = viewModel::updateMergeScale,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("إظهار خطوط القص حول البطاقات", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.showCutLines, onCheckedChange = viewModel::toggleMergeCutLines)
                }
            }
        }

        items(state.pairs, key = { it.id }) { pair ->
            StudioCard(title = pair.label, icon = Icons.Filled.AddPhotoAlternate) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DocType.entries.forEach { dt ->
                        SelectionChipPill(
                            text = dt.shortAr,
                            selected = pair.docType == dt,
                            onClick = { viewModel.updatePairDocType(pair.id, dt) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SideSlotCard(
                        title = "الوجه الأمامي",
                        path = pair.frontPath,
                        onClick = { onPickSide(pair.id, DocumentSide.FRONT) },
                        modifier = Modifier.weight(1f),
                    )
                    SideSlotCard(
                        title = "الوجه الخلفي",
                        path = pair.backPath,
                        onClick = { onPickSide(pair.id, DocumentSide.BACK) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                // Fine position controls & demo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.moveMergePairOffset(pair.id, -0.05f, 0f) }) {
                            Icon(Icons.Filled.KeyboardArrowRight, "يمين")
                        }
                        IconButton(onClick = { viewModel.moveMergePairOffset(pair.id, 0.05f, 0f) }) {
                            Icon(Icons.Filled.KeyboardArrowLeft, "يسار")
                        }
                        IconButton(onClick = { viewModel.moveMergePairOffset(pair.id, 0f, -0.04f) }) {
                            Icon(Icons.Filled.KeyboardArrowUp, "أعلى")
                        }
                        IconButton(onClick = { viewModel.moveMergePairOffset(pair.id, 0f, 0.04f) }) {
                            Icon(Icons.Filled.KeyboardArrowDown, "أسفل")
                        }
                    }
                    Row {
                        OutlinedButton(
                            onClick = { viewModel.loadMergeDemoPair(pair.id) },
                            modifier = Modifier.height(48.dp).testTag("merge_demo_button"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تجريبي")
                        }
                        if (state.pairs.size > 1) {
                            IconButton(onClick = { viewModel.removeMergePair(pair.id) }) {
                                Icon(Icons.Filled.Delete, "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = viewModel::addMergePair,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("إضافة مستمسك آخر في نفس الصفحة")
            }
        }

        if (state.previewBitmap != null) {
            item {
                val imgBmp = remember(state.previewBitmap) { state.previewBitmap.asImageBitmap() }
                StudioCard(title = "معاينة صفحة A4 المدمجة") {
                    Image(
                        bitmap = imgBmp,
                        contentDescription = "معاينة الدمج",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(210f / 297f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .background(Color.White),
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.saveMergedResultToProject(sendToPrint = true) },
                    modifier = Modifier.weight(1.2f).height(48.dp).testTag("merge_print_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                ) {
                    Icon(Icons.Filled.Print, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إرسال للطباعة")
                }
                Button(
                    onClick = { viewModel.saveMergedResultToProject(sendToPrint = false) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("merge_save_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                ) {
                    Icon(Icons.Filled.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ")
                }
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SideSlotCard(
    title: String,
    path: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val file = path?.let { File(it) }?.takeIf { it.exists() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.55f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.5.dp, if (file != null) SkyPrimary else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(Icons.Filled.AddPhotoAlternate, null, tint = SkyPrimary, modifier = Modifier.size(28.dp))
            }
        }
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(10.dp),
        ) {
            Text(if (file != null) "تغيير" else "رفع صورة", style = MaterialTheme.typography.labelMedium)
        }
    }
}
