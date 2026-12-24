package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CurrencyEntity
import com.example.data.local.DosageFormEntity
import com.example.data.local.MeasurementUnitEntity
import com.example.data.local.SupplierEntity
import com.example.util.FormatUtils
import com.example.util.TextNormalizer

@Composable
fun SearchablePickerDialog(
    title: String,
    searchPlaceholder: String,
    onDismiss: () -> Unit,
    addActionLabel: String? = null,
    onAddAction: (() -> Unit)? = null,
    content: @Composable (query: String) -> Unit
) {
    var query by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("picker_search_input")
                )

                if (addActionLabel != null && onAddAction != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onAddAction,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("picker_add_new_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(addActionLabel)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                content(query)
            }
        }
    }
}

@Composable
fun SupplierPickerDialog(
    suppliers: List<SupplierEntity>,
    selectedSupplierId: Long?,
    includeAllOption: Boolean,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
    onAddNewSupplier: (() -> Unit)? = null
) {
    SearchablePickerDialog(
        title = "اختيار المورد",
        searchPlaceholder = "ابحث باسم المورد...",
        onDismiss = onDismiss,
        addActionLabel = if (onAddNewSupplier != null) "إضافة مورد جديد" else null,
        onAddAction = onAddNewSupplier
    ) { query ->
        val norm = TextNormalizer.normalize(query)
        val filtered = remember(suppliers, norm) {
            if (norm.isEmpty()) suppliers
            else suppliers.filter { it.normalizedName.contains(norm) || it.phone.contains(query.trim()) }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (includeAllOption) {
                item(key = "all_suppliers") {
                    PickerRow(
                        primary = "جميع الموردين",
                        secondary = "عرض الأصناف من كافة الموردين",
                        selected = selectedSupplierId == null,
                        onClick = {
                            onSelect(null)
                            onDismiss()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = if (suppliers.isEmpty()) "لا يوجد موردون مسجلون بعد." else "لا توجد نتائج مطابقة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
                    )
                }
            } else {
                items(filtered, key = { it.id }) { supplier ->
                    PickerRow(
                        primary = supplier.name,
                        secondary = supplier.phone.ifBlank { supplier.address },
                        selected = selectedSupplierId == supplier.id,
                        onClick = {
                            onSelect(supplier.id)
                            onDismiss()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
fun UnitPickerDialog(
    units: List<MeasurementUnitEntity>,
    selectedSymbol: String,
    onSelect: (MeasurementUnitEntity) -> Unit,
    onDismiss: () -> Unit,
    onAddCustomUnit: () -> Unit
) {
    SearchablePickerDialog(
        title = "وحدة قياس التركيز",
        searchPlaceholder = "ابحث بالرمز أو بالعربية أو بالإنجليزية...",
        onDismiss = onDismiss,
        addActionLabel = "إضافة وحدة قياس جديدة",
        onAddAction = onAddCustomUnit
    ) { query ->
        val norm = TextNormalizer.normalize(query)
        val filtered = remember(units, norm) {
            if (norm.isEmpty()) units
            else units.filter {
                TextNormalizer.normalize(it.symbol).contains(norm) ||
                    TextNormalizer.normalize(it.nameAr).contains(norm) ||
                    TextNormalizer.normalize(it.nameEn).contains(norm)
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(filtered, key = { it.symbol }) { unit ->
                PickerRow(
                    primary = "${FormatUtils.ltr(unit.symbol)}  —  ${unit.nameAr}",
                    secondary = FormatUtils.ltr(unit.nameEn),
                    selected = selectedSymbol == unit.symbol,
                    onClick = {
                        onSelect(unit)
                        onDismiss()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
fun DosageFormPickerDialog(
    forms: List<DosageFormEntity>,
    selectedId: Long?,
    selectedAr: String,
    onSelect: (DosageFormEntity) -> Unit,
    onDismiss: () -> Unit,
    onAddCustomForm: () -> Unit
) {
    SearchablePickerDialog(
        title = "الشكل العلاجي",
        searchPlaceholder = "ابحث بالعربية أو بالإنجليزية...",
        onDismiss = onDismiss,
        addActionLabel = "إضافة شكل علاجي جديد",
        onAddAction = onAddCustomForm
    ) { query ->
        val norm = TextNormalizer.normalize(query)
        val filtered = remember(forms, norm) {
            if (norm.isEmpty()) forms
            else forms.filter {
                TextNormalizer.normalize(it.nameAr).contains(norm) ||
                    TextNormalizer.normalize(it.nameEn).contains(norm)
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(filtered, key = { it.id }) { form ->
                PickerRow(
                    primary = form.nameAr,
                    secondary = FormatUtils.ltr(form.nameEn),
                    selected = (selectedId != null && selectedId == form.id) || (selectedAr == form.nameAr),
                    onClick = {
                        onSelect(form)
                        onDismiss()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
fun CurrencyPickerDialog(
    currencies: List<CurrencyEntity>,
    selectedCode: String,
    onSelect: (CurrencyEntity) -> Unit,
    onDismiss: () -> Unit
) {
    SearchablePickerDialog(
        title = "اختيار العملة",
        searchPlaceholder = "ابحث باسم العملة أو الرمز (YER, SAR, USD)...",
        onDismiss = onDismiss
    ) { query ->
        val norm = TextNormalizer.normalize(query)
        val filtered = remember(currencies, norm) {
            if (norm.isEmpty()) currencies
            else currencies.filter {
                TextNormalizer.normalize(it.code).contains(norm) ||
                    TextNormalizer.normalize(it.nameAr).contains(norm) ||
                    TextNormalizer.normalize(it.nameEn).contains(norm)
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(filtered, key = { it.code }) { currency ->
                PickerRow(
                    primary = "${currency.flagEmoji}  ${FormatUtils.ltr(currency.code)}  —  ${currency.nameAr}",
                    secondary = FormatUtils.ltr(currency.nameEn),
                    selected = selectedCode == currency.code,
                    onClick = {
                        onSelect(currency)
                        onDismiss()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
private fun PickerRow(
    primary: String,
    secondary: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = primary,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (secondary.isNotBlank()) {
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "مختار",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun SupplierEditorDialog(
    existing: SupplierEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, email: String, address: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var email by remember { mutableStateOf(existing?.email.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "إضافة مورد جديد" else "تعديل بيانات المورد")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        showError = false
                    },
                    label = { Text("اسم المورد *") },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("اسم المورد مطلوب") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supplier_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("العنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        showError = true
                    } else {
                        onSave(name, phone, email, address, notes)
                    }
                },
                modifier = Modifier.testTag("supplier_save_btn")
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun AddCustomIngredientDialog(
    initialAr: String,
    initialEn: String,
    onDismiss: () -> Unit,
    onSave: (nameAr: String, nameEn: String, isCompound: Boolean, components: String) -> Unit
) {
    var nameAr by remember { mutableStateOf(initialAr) }
    var nameEn by remember { mutableStateOf(initialEn) }
    var isCompound by remember { mutableStateOf(false) }
    var components by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة مادة علمية جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it },
                    label = { Text("الاسم بالعربية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text("الاسم بالإنجليزية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isCompound = !isCompound }
                ) {
                    Checkbox(checked = isCompound, onCheckedChange = { isCompound = it })
                    Text("مادة مركبة (أكثر من مادة فعالة)")
                }
                if (isCompound) {
                    OutlinedTextField(
                        value = components,
                        onValueChange = { components = it },
                        label = { Text("المكونات (افصل بعلامة |)") },
                        placeholder = { Text("Amoxicillin|Clavulanic Acid") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(nameAr, nameEn, isCompound, components) },
                enabled = nameAr.isNotBlank() || nameEn.isNotBlank()
            ) { Text("إضافة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun AddSimpleReferenceDialog(
    title: String,
    primaryLabel: String,
    secondaryLabel: String,
    thirdLabel: String? = null,
    onDismiss: () -> Unit,
    onSave: (first: String, second: String, third: String) -> Unit
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var third by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = first,
                    onValueChange = { first = it },
                    label = { Text(primaryLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = second,
                    onValueChange = { second = it },
                    label = { Text(secondaryLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (thirdLabel != null) {
                    OutlinedTextField(
                        value = third,
                        onValueChange = { third = it },
                        label = { Text(thirdLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(first, second, third) },
                enabled = first.isNotBlank()
            ) { Text("إضافة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
