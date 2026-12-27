package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocType
import com.example.data.DocumentSide
import com.example.ui.components.MetricBadge
import com.example.ui.components.QuickReturnHomeRow
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.viewmodel.FamilyStudioState
import com.example.viewmodel.ZakViewModel
import java.io.File

@Composable
fun FamilyStudioScreen(
    state: FamilyStudioState,
    viewModel: ZakViewModel,
    onPickDocForMember: (memberId: Long, docType: DocType, side: DocumentSide) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var memberName by remember { mutableStateOf("") }
    var memberRelation by remember { mutableStateOf("أب / أم / ابن / ابنة") }

    val totalCopies = state.documents.sumOf { it.copies }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBadge("أفراد العائلة", "${state.members.size}", SkyPrimary, Modifier.weight(1f))
                MetricBadge("إجمالي النسخ", "$totalCopies نسخة", EmeraldSuccess, Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        memberName = ""
                        memberRelation = "فرد"
                        showAddMemberDialog = true
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("add_family_member_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                ) {
                    Icon(Icons.Filled.PersonAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة فرد جديد")
                }
                Button(
                    onClick = viewModel::sendFamilyPackToPrint,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("family_export_print_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                ) {
                    Icon(Icons.Filled.Print, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("دمج للطباعة")
                }
            }
        }

        if (state.members.isEmpty()) {
            item {
                StudioCard(title = "ملف مستمسكات العائلة", icon = Icons.Filled.Groups) {
                    Text(
                        text = "أضف أفراد العائلة وأرفق مستمسكات كل فرد (البطاقة الوطنية، بطاقة السكن، الجنسية...) مع تحديد عدد النسخ، ثم اضغط «دمج للطباعة» لإخراجها في ملف PDF واحد جاهز.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(state.members, key = { it.id }) { member ->
                val memberDocs = state.documents.filter { it.memberId == member.id }
                StudioCard(title = "${member.fullName} (${member.relation})", icon = Icons.Filled.Groups) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onPickDocForMember(member.id, DocType.NATIONAL_ID, DocumentSide.FRONT) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة مستمسك")
                        }
                        OutlinedButton(
                            onClick = { viewModel.addFamilyDemoDoc(member.id, DocType.NATIONAL_ID, DocumentSide.FRONT) },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تجريبي")
                        }
                        IconButton(onClick = { viewModel.deleteFamilyMember(member) }) {
                            Icon(Icons.Filled.Delete, "حذف الفرد", tint = MaterialTheme.colorScheme.error)
                        }
                    }

                    if (memberDocs.isEmpty()) {
                        Text(
                            "لا توجد مستمسكات مضافة لهذا الفرد بعد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            memberDocs.forEach { doc ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White),
                                        ) {
                                            val f = File(doc.processedPath)
                                            if (f.exists()) {
                                                AsyncImage(
                                                    model = f,
                                                    contentDescription = doc.customLabel,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                doc.customLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                "${doc.widthMm.toInt()}×${doc.heightMm.toInt()} مم",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { viewModel.updateFamilyDocCopies(doc, -1) }) {
                                                Icon(Icons.Filled.Remove, "تقليل النسخ")
                                            }
                                            Text(
                                                "${doc.copies}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            IconButton(onClick = { viewModel.updateFamilyDocCopies(doc, 1) }) {
                                                Icon(Icons.Filled.Add, "زيادة النسخ")
                                            }
                                            IconButton(onClick = { viewModel.deleteFamilyDoc(doc) }) {
                                                Icon(Icons.Filled.Delete, "حذف", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { QuickReturnHomeRow(onHomeClick = viewModel::navigateHome) }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddMemberDialog) {
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            title = { Text("إضافة فرد عائلة جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it },
                        label = { Text("اسم الفرد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("member_name_input"),
                    )
                    OutlinedTextField(
                        value = memberRelation,
                        onValueChange = { memberRelation = it },
                        label = { Text("صلة القرابة (أب، أم، ابن...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addFamilyMember(memberName, memberRelation)
                        showAddMemberDialog = false
                    },
                    enabled = memberName.isNotBlank(),
                    modifier = Modifier.testTag("confirm_add_member_button"),
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemberDialog = false }) { Text("إلغاء") }
            },
        )
    }
}
