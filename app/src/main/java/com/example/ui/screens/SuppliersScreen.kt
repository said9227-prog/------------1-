package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SupplierEntity
import com.example.data.local.SupplierWithCount
import com.example.ui.components.SupplierEditorDialog
import com.example.ui.viewmodel.NahbalViewModel
import com.example.util.FormatUtils
import com.example.util.TextNormalizer

@Composable
fun SuppliersScreen(
    viewModel: NahbalViewModel,
    onViewSupplierProducts: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val suppliersWithCount by viewModel.suppliersWithCount.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var deletingSupplier by remember { mutableStateOf<SupplierWithCount?>(null) }
    var transferTargetId by remember { mutableStateOf<Long?>(null) }
    var transferRequiredCount by remember { mutableStateOf<Int?>(null) }

    val filtered = remember(suppliersWithCount, searchQuery) {
        val norm = TextNormalizer.normalize(searchQuery)
        if (norm.isEmpty()) suppliersWithCount
        else suppliersWithCount.filter {
            it.supplier.normalizedName.contains(norm) || it.supplier.phone.contains(searchQuery.trim())
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "إدارة الموردين",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${suppliersWithCount.size} مورد مسجل",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث باسم المورد أو رقم الهاتف...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suppliers_search_input")
                    )
                }
            }

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Business,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isBlank()) "لا يوجد موردون مسجلون بعد" else "لا توجد نتائج مطابقة",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "أضف شركات الأدوية والموردين لربط كل صنف بمورده المعتمد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (searchQuery.isBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { showAddDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة أول مورد")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.supplier.id }) { item ->
                        SupplierCard(
                            item = item,
                            onViewProducts = { onViewSupplierProducts(item.supplier.id) },
                            onEdit = { editingSupplier = item.supplier },
                            onDelete = {
                                deletingSupplier = item
                                transferTargetId = null
                                transferRequiredCount = null
                            }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("مورد جديد") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_supplier_fab")
        )
    }

    if (showAddDialog) {
        SupplierEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, email, address, notes ->
                viewModel.saveSupplier(
                    name = name,
                    phone = phone,
                    email = email,
                    address = address,
                    notes = notes
                ) {
                    showAddDialog = false
                }
            }
        )
    }

    editingSupplier?.let { sup ->
        SupplierEditorDialog(
            existing = sup,
            onDismiss = { editingSupplier = null },
            onSave = { name, phone, email, address, notes ->
                viewModel.saveSupplier(
                    id = sup.id,
                    name = name,
                    phone = phone,
                    email = email,
                    address = address,
                    notes = notes
                ) {
                    editingSupplier = null
                }
            }
        )
    }

    deletingSupplier?.let { target ->
        val otherSuppliers = suppliersWithCount.filter { it.supplier.id != target.supplier.id }
        val linkedCount = target.productCount

        if (linkedCount == 0 && transferRequiredCount == null) {
            AlertDialog(
                onDismissRequest = { deletingSupplier = null },
                title = { Text("تأكيد حذف المورد") },
                text = { Text("هل أنت متأكد من حذف المورد «${target.supplier.name}»؟") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteSupplier(target.supplier.id) { count ->
                                transferRequiredCount = count
                            }
                            deletingSupplier = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) { Text("حذف") }
                },
                dismissButton = {
                    TextButton(onClick = { deletingSupplier = null }) { Text("إلغاء") }
                }
            )
        } else {
            val count = transferRequiredCount ?: linkedCount
            AlertDialog(
                onDismissRequest = { deletingSupplier = null },
                title = { Text("المورد مرتبط بأصناف") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "لا يمكن حذف «${target.supplier.name}» مباشرة لأن لديه $count صنف مرتبط به.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (otherSuppliers.isEmpty()) {
                            Text(
                                "أضف موردًا آخر أولًا لتتمكن من نقل الأصناف إليه قبل الحذف.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                "اختر المورد البديل لنقل الأصناف إليه ثم حذف المورد الحالي:",
                                style = MaterialTheme.typography.labelMedium
                            )
                            LazyColumn(modifier = Modifier.height(160.dp)) {
                                items(otherSuppliers, key = { it.supplier.id }) { candidate ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { transferTargetId = candidate.supplier.id }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = transferTargetId == candidate.supplier.id,
                                            onClick = { transferTargetId = candidate.supplier.id }
                                        )
                                        Text(candidate.supplier.name)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (otherSuppliers.isNotEmpty()) {
                        Button(
                            onClick = {
                                val dest = transferTargetId ?: return@Button
                                viewModel.transferAndDeleteSupplier(target.supplier.id, dest) {
                                    deletingSupplier = null
                                }
                            },
                            enabled = transferTargetId != null,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("نقل وحذف") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingSupplier = null }) { Text("إلغاء") }
                }
            )
        }
    }
}

@Composable
private fun SupplierCard(
    item: SupplierWithCount,
    onViewProducts: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sup = item.supplier
    Card(
        onClick = onViewProducts,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("supplier_card_${sup.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Business,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sup.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${item.productCount} صنف مرتبط",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_supplier_${sup.id}")) {
                    Icon(Icons.Outlined.Edit, contentDescription = "تعديل المورد")
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_supplier_${sup.id}")) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "حذف المورد",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (sup.phone.isNotBlank() || sup.email.isNotBlank() || sup.address.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (sup.phone.isNotBlank()) {
                        InfoLine(Icons.Outlined.Phone, FormatUtils.ltr(sup.phone))
                    }
                    if (sup.email.isNotBlank()) {
                        InfoLine(Icons.Outlined.Email, FormatUtils.ltr(sup.email))
                    }
                    if (sup.address.isNotBlank()) {
                        InfoLine(Icons.Outlined.LocationOn, sup.address)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
