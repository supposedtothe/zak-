package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.example.data.IdBgOption
import com.example.data.IdPhotoPreset
import com.example.ui.components.ImageSourceBar
import com.example.ui.components.LabeledSlider
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.SelectionChipPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.IdPhotoStudioState
import com.example.viewmodel.ZakViewModel
import kotlin.math.roundToInt

@Composable
fun IdPhotoStudioScreen(
    state: IdPhotoStudioState,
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
            StudioCard(title = "مقاس الصورة الشخصية", icon = Icons.Filled.Face) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IdPhotoPreset.entries.forEach { p ->
                        SelectionChipPill(
                            text = p.titleAr,
                            selected = state.preset == p,
                            onClick = { viewModel.setIdPreset(p) },
                        )
                    }
                }
                if (state.preset == IdPhotoPreset.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    LabeledSlider(
                        label = "العرض (سم)",
                        value = state.customWidthCm,
                        valueRange = 2f..10f,
                        onValueChange = { viewModel.setIdCustomSize(it, state.customHeightCm) },
                        valueFormatter = { String.format("%.1f سم", it) },
                    )
                    LabeledSlider(
                        label = "الارتفاع (سم)",
                        value = state.customHeightCm,
                        valueRange = 2f..12f,
                        onValueChange = { viewModel.setIdCustomSize(state.customWidthCm, it) },
                        valueFormatter = { String.format("%.1f سم", it) },
                    )
                }
                Spacer(Modifier.height(10.dp))
                ImageSourceBar(
                    onPickGallery = onPickGallery,
                    onTakeCamera = onTakeCamera,
                    onUseDemo = { viewModel.loadIdDemoSample() },
                    galleryLabel = "رفع صورة شخصية",
                )
            }
        }

        if (state.singleProcessed != null) {
            item {
                val singleImg = remember(state.singleProcessed) { state.singleProcessed.asImageBitmap() }
                StudioCard(title = "معاينة الصورة (يحافظ على الملامح الطبيعية)", icon = Icons.Filled.Face) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(150.dp)
                                .aspectRatio((state.widthMm / state.heightMm).coerceIn(0.6f, 1.3f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(2.dp, SkyPrimary, RoundedCornerShape(10.dp)),
                        ) {
                            Image(
                                bitmap = singleImg,
                                contentDescription = "الصورة الشخصية المعالجة",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "المقاس الفعلي: ${String.format("%.1f×%.1f", state.widthMm / 10f, state.heightMm / 10f)} سم",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                "حماية تلقائية لمنطقة الوجه للحفاظ على الهوية والتفاصيل الطبيعية 100%.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { viewModel.updateIdParams { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Filled.RotateRight, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تدوير 90°")
                            }
                        }
                    }
                }
            }

            item {
                StudioCard(title = "الخلفية وإزالة الخلفية", icon = Icons.Filled.Tune) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IdBgOption.entries.forEach { opt ->
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { viewModel.setIdBgOption(opt) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (state.bgOption == opt) NavyDeep else MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (state.bgOption == opt) SkyPrimary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(if (opt == IdBgOption.ORIGINAL) Color.Gray else Color(opt.colorInt))
                                            .border(1.dp, Color.LightGray, CircleShape),
                                    )
                                    Text(
                                        opt.titleAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (state.bgOption == opt) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.bgOption != IdBgOption.ORIGINAL) {
                        LabeledSlider(
                            label = "حساسية إزالة الخلفية",
                            value = state.params.bgTolerance,
                            valueRange = 0.08f..0.42f,
                            onValueChange = { v -> viewModel.updateIdParams(false) { it.copy(bgTolerance = v) } },
                            valueFormatter = { "${(it * 100).roundToInt()}%" },
                        )
                    }
                    LabeledSlider(
                        label = "الإضاءة",
                        value = state.params.brightness,
                        valueRange = -60f..60f,
                        onValueChange = { v -> viewModel.updateIdParams(false) { it.copy(brightness = v) } },
                    )
                    LabeledSlider(
                        label = "التباين والوضوح",
                        value = state.params.contrast,
                        valueRange = 0.7f..1.5f,
                        onValueChange = { v -> viewModel.updateIdParams(false) { it.copy(contrast = v) } },
                        valueFormatter = { "${(it * 100).roundToInt()}%" },
                    )
                    LabeledSlider(
                        label = "حدة التفاصيل",
                        value = state.params.sharpness,
                        valueRange = 0f..0.8f,
                        onValueChange = { v -> viewModel.updateIdParams(false) { it.copy(sharpness = v) } },
                        valueFormatter = { "${(it * 100).roundToInt()}%" },
                    )
                }
            }

            item {
                StudioCard(title = "القص والتأطير", icon = Icons.Filled.Crop) {
                    LabeledSlider(
                        label = "التكبير (Zoom)",
                        value = state.zoom,
                        valueRange = 1f..2.2f,
                        onValueChange = { viewModel.setIdCrop(it, state.panX, state.panY) },
                        valueFormatter = { String.format("%.1fx", it) },
                    )
                    LabeledSlider(
                        label = "تحريك أفقي",
                        value = state.panX,
                        valueRange = -1f..1f,
                        onValueChange = { viewModel.setIdCrop(state.zoom, it, state.panY) },
                        valueFormatter = { "${(it * 100).roundToInt()}%" },
                    )
                    LabeledSlider(
                        label = "تحريك عمودي",
                        value = state.panY,
                        valueRange = -1f..1f,
                        onValueChange = { viewModel.setIdCrop(state.zoom, state.panX, it) },
                        valueFormatter = { "${(it * 100).roundToInt()}%" },
                    )
                }
            }

            item {
                StudioCard(title = "تكرار الصور في ورقة 10×15 سم", icon = Icons.Filled.GridView) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(2, 4, 6, 8, 12).forEach { count ->
                            SelectionChipPill(
                                text = "$count صور",
                                selected = state.copies == count,
                                onClick = { viewModel.setIdCopies(count) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.sheetPreview != null) {
                        val sheetImg = remember(state.sheetPreview) { state.sheetPreview.asImageBitmap() }
                        Image(
                            bitmap = sheetImg,
                            contentDescription = "معاينة لوحة الصور الشخصية",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(150f / 100f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .background(Color.White),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.saveIdPhotoAndSendToPrint(asSheet = true) },
                            modifier = Modifier.weight(1.2f).height(48.dp).testTag("id_save_sheet_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        ) {
                            Icon(Icons.Filled.Print, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("طباعة اللوحة (${state.copies})")
                        }
                        Button(
                            onClick = { viewModel.saveIdPhotoAndSendToPrint(asSheet = false) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        ) {
                            Text("صورة مفردة")
                        }
                    }
                }
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
