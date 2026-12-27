package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.EnhanceParams
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.ImageSourceBar
import com.example.ui.components.LabeledSlider
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.EnhancerStudioState
import com.example.viewmodel.ZakViewModel
import kotlin.math.roundToInt

@Composable
fun EnhancerStudioScreen(
    state: EnhancerStudioState,
    viewModel: ZakViewModel,
    onPickGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(title = "تحسين الصور والمستندات", icon = Icons.Filled.AutoAwesome) {
                ImageSourceBar(
                    onPickGallery = onPickGallery,
                    onTakeCamera = null,
                    onUseDemo = { viewModel.loadEnhancerDemo() },
                )
            }
        }

        if (state.originalBitmap != null && state.processedBitmap != null) {
            item {
                StudioCard(title = "المقارنة المباشرة قبل وبعد") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FilterChip(
                            selected = state.showBeforeAfter,
                            onClick = { viewModel.toggleEnhancerCompare(true) },
                            label = { Text("شريط مقارنة قبل/بعد") },
                            modifier = Modifier.height(48.dp),
                        )
                        FilterChip(
                            selected = !state.showBeforeAfter,
                            onClick = { viewModel.toggleEnhancerCompare(false) },
                            label = { Text("النتيجة الكاملة") },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.showBeforeAfter) {
                        BeforeAfterSlider(before = state.originalBitmap, after = state.processedBitmap)
                    } else {
                        val imgBmp = remember(state.processedBitmap) { state.processedBitmap.asImageBitmap() }
                        val aspect = (state.processedBitmap.width.toFloat() / state.processedBitmap.height.coerceAtLeast(1)).coerceIn(0.65f, 1.95f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NavyDeep),
                        ) {
                            Image(
                                bitmap = imgBmp,
                                contentDescription = "الصورة المحسّنة",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.updateEnhancerParams {
                                    it.copy(brightness = 12f, contrast = 1.18f, sharpness = 0.45f, denoise = 0.25f, textClarity = true)
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تحسين تلقائي")
                        }
                        OutlinedButton(
                            onClick = { viewModel.updateEnhancerParams { EnhanceParams() } },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("إعادة ضبط")
                        }
                    }
                }
            }

            item {
                StudioCard(title = "ضبط يدوي دقيق للتأثيرات", icon = Icons.Filled.Tune) {
                    LabeledSlider("الإضاءة / السطوع", state.params.brightness, -80f..80f, { v -> viewModel.updateEnhancerParams(false) { it.copy(brightness = v) } })
                    LabeledSlider("التباين", state.params.contrast, 0.5f..1.9f, { v -> viewModel.updateEnhancerParams(false) { it.copy(contrast = v) } }, valueFormatter = { "${(it * 100).roundToInt()}%" })
                    LabeledSlider("التشبع اللوني", state.params.saturation, 0f..2f, { v -> viewModel.updateEnhancerParams(false) { it.copy(saturation = v) } }, valueFormatter = { "${(it * 100).roundToInt()}%" })
                    LabeledSlider("تصحيح حرارة الألوان", state.params.warmth, -45f..45f, { v -> viewModel.updateEnhancerParams(false) { it.copy(warmth = v) } })
                    LabeledSlider("زيادة الحدة (Sharpen)", state.params.sharpness, 0f..1f, { v -> viewModel.updateEnhancerParams(false) { it.copy(sharpness = v) } }, valueFormatter = { "${(it * 100).roundToInt()}%" })
                    LabeledSlider("إزالة التشويش (Denoise)", state.params.denoise, 0f..1f, { v -> viewModel.updateEnhancerParams(false) { it.copy(denoise = v) } }, valueFormatter = { "${(it * 100).roundToInt()}%" })
                    LabeledSlider("نسبة تغيير الحجم", state.resizePercent, 25f..100f, viewModel::setEnhancerResizePercent, valueFormatter = { "${it.roundToInt()}%" })

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("أبيض وأسود عالي التباين", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.params.bwScanMode,
                            onCheckedChange = { c -> viewModel.updateEnhancerParams { it.copy(bwScanMode = c) } },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.updateEnhancerParams { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.RotateRight, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تدوير 90°")
                        }
                        OutlinedButton(
                            onClick = { viewModel.updateEnhancerParams { it.copy(flipHorizontal = !it.flipHorizontal) } },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.Flip, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("قلب أفقي")
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.saveEnhancedImage(sendToExport = true) },
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("enhancer_export_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ وتصدير")
                    }
                    Button(
                        onClick = { viewModel.saveEnhancedImage(sendToExport = false) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("enhancer_save_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    ) {
                        Icon(Icons.Filled.Save, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ")
                    }
                }
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
