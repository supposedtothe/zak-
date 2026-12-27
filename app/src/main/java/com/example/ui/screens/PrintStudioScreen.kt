package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.PageOrientation
import com.example.data.PaperSize
import com.example.ui.components.ImageSourceBar
import com.example.ui.components.LabeledSlider
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.SelectionChipPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.PrintStudioState
import com.example.viewmodel.ZakRoute
import com.example.viewmodel.ZakViewModel
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PrintStudioScreen(
    state: PrintStudioState,
    viewModel: ZakViewModel,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageItems = state.items.filter { it.pageIndex == state.currentPage }
    val selectedItem = state.items.find { it.id == state.selectedItemId }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(title = "إعدادات الورق والمقاسات (سم / مم)", icon = Icons.Filled.Print) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaperSize.entries.forEach { size ->
                        SelectionChipPill(
                            text = size.titleAr,
                            selected = state.paperSize == size,
                            onClick = { viewModel.setPrintPaperSize(size) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageOrientation.entries.forEach { o ->
                        SelectionChipPill(
                            text = o.titleAr,
                            selected = state.orientation == o,
                            onClick = { viewModel.setPrintOrientation(o) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (state.paperSize == PaperSize.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    LabeledSlider("العرض (مم)", state.customWidthMm, 80f..450f, { viewModel.setPrintCustomSize(it, state.customHeightMm) }, valueFormatter = { "${it.roundToInt()} مم" })
                    LabeledSlider("الارتفاع (مم)", state.customHeightMm, 80f..600f, { viewModel.setPrintCustomSize(state.customWidthMm, it) }, valueFormatter = { "${it.roundToInt()} مم" })
                }
                Spacer(Modifier.height(6.dp))
                LabeledSlider("الهوامش (مم)", state.marginMm, 0f..25f, viewModel::setPrintMargin, valueFormatter = { "${it.roundToInt()} مم" })
                LabeledSlider("المسافات بين العناصر (مم)", state.gapMm, 0f..20f, viewModel::setPrintGap, valueFormatter = { "${it.roundToInt()} مم" })
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("إظهار شبكة السنتيمتر", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.showGrid, onCheckedChange = viewModel::setPrintGrid)
                }
                Spacer(Modifier.height(8.dp))
                ImageSourceBar(
                    onPickGallery = onPickImage,
                    onTakeCamera = null,
                    onUseDemo = { viewModel.addPrintDemoCard() },
                    galleryLabel = "إضافة مستمسك للورقة",
                    demoLabel = "بطاقة تجريبية",
                )
            }
        }

        // Interactive true-proportion paper canvas
        item {
            StudioCard(
                title = "ورقة الطباعة (${String.format("%.1f×%.1f", state.effectiveW / 10f, state.effectiveH / 10f)} سم)",
                icon = Icons.Filled.GridOn,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.setPrintPage(state.currentPage - 1) },
                            enabled = state.currentPage > 0,
                        ) { Icon(Icons.Filled.ChevronRight, "السابق") }
                        Text(
                            "صفحة ${state.currentPage + 1} من ${state.pageCount}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = { viewModel.setPrintPage(state.currentPage + 1) },
                            enabled = state.currentPage < state.pageCount - 1,
                        ) { Icon(Icons.Filled.ChevronLeft, "التالي") }
                    }
                    OutlinedButton(
                        onClick = viewModel::autoArrangePrintSheet,
                        modifier = Modifier.height(48.dp).testTag("print_auto_arrange_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ترتيب تلقائي")
                    }
                }

                val paperAspect = (state.effectiveW / state.effectiveH).coerceIn(0.6f, 1.6f)
                val density = LocalDensity.current

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(paperAspect)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .border(2.dp, NavyDeep, RoundedCornerShape(6.dp)),
                ) {
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }
                    val pxPerMmX = widthPx / state.effectiveW.coerceAtLeast(1f)
                    val pxPerMmY = heightPx / state.effectiveH.coerceAtLeast(1f)

                    // 1cm grid overlay + margin guide
                    if (state.showGrid) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stepX = 10f * pxPerMmX
                            val stepY = 10f * pxPerMmY
                            val gridColor = Color(0xFFE2E8F0)
                            var x = stepX
                            while (x < size.width) {
                                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                x += stepX
                            }
                            var y = stepY
                            while (y < size.height) {
                                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                y += stepY
                            }
                            // Margin border
                            val mx = state.marginMm * pxPerMmX
                            val my = state.marginMm * pxPerMmY
                            drawRect(
                                color = SkyPrimary.copy(alpha = 0.25f),
                                topLeft = Offset(mx, my),
                                size = androidx.compose.ui.geometry.Size(
                                    (size.width - mx * 2).coerceAtLeast(0f),
                                    (size.height - my * 2).coerceAtLeast(0f),
                                ),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f),
                            )
                        }
                    }

                    if (pageItems.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(36.dp))
                            Text("اسحب وأضف المستمسكات هنا", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF64748B))
                        }
                    }

                    pageItems.forEach { item ->
                        val isSelected = item.id == state.selectedItemId
                        val itemWdp = with(density) { (item.widthMm * pxPerMmX).toDp() }
                        val itemHdp = with(density) { (item.heightMm * pxPerMmY).toDp() }
                        val xPx = (item.xMm * pxPerMmX).roundToInt()
                        val yPx = (item.yMm * pxPerMmY).roundToInt()

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(xPx, yPx) }
                                .size(itemWdp, itemHdp)
                                .graphicsLayer { rotationZ = item.rotationDeg.toFloat() }
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) SkyPrimary else Color(0xFF94A3B8),
                                )
                                .clickable { viewModel.selectPrintItem(item.id) }
                                .pointerInput(item.id, state.effectiveW, state.effectiveH) {
                                    detectDragGestures(
                                        onDragStart = { viewModel.selectPrintItem(item.id) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            viewModel.moveSelectedPrintItem(
                                                dxMm = dragAmount.x / pxPerMmX,
                                                dyMm = dragAmount.y / pxPerMmY,
                                            )
                                        },
                                    )
                                },
                        ) {
                            val file = File(item.imagePath)
                            if (file.exists()) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = item.label,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }

                if (selectedItem != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${selectedItem.label} • ${String.format("%.1f×%.1f", selectedItem.widthMm / 10f, selectedItem.heightMm / 10f)} سم",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                IconButton(onClick = { viewModel.scaleSelectedPrintItem(0.9f) }) {
                                    Icon(Icons.Filled.ZoomOut, "تصغير")
                                }
                                IconButton(onClick = { viewModel.scaleSelectedPrintItem(1.1f) }) {
                                    Icon(Icons.Filled.ZoomIn, "تكبير")
                                }
                                IconButton(onClick = viewModel::rotateSelectedPrintItem) {
                                    Icon(Icons.Filled.RotateRight, "تدوير")
                                }
                                IconButton(onClick = viewModel::duplicateSelectedPrintItem) {
                                    Icon(Icons.Filled.ContentCopy, "نسخ")
                                }
                                IconButton(onClick = viewModel::deleteSelectedPrintItem) {
                                    Icon(Icons.Filled.Delete, "حذف", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.runExport(saveToDevice = false, printAfter = true) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("print_direct_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                ) {
                    Icon(Icons.Filled.Print, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("طباعة مباشرة")
                }
                Button(
                    onClick = { viewModel.navigateTo(ZakRoute.EXPORT) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("print_to_export_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                ) {
                    Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير PDF/JPG")
                }
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
