package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ExpiryBucket
import com.example.data.local.ExpiryEvaluation
import com.example.data.local.ProductListItem
import com.example.ui.components.ExpiryStatusBadge
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.SupplierPickerDialog
import com.example.ui.theme.LocalExpiryStatusColors
import com.example.ui.viewmodel.NahbalViewModel
import com.example.util.DateUtils
import com.example.util.FormatUtils

@Composable
fun ExpiryMonitorScreen(
    viewModel: NahbalViewModel,
    onOpenProductDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary by viewModel.expirySummary.collectAsStateWithLifecycle()
    val filtered by viewModel.filteredExpiryProducts.collectAsStateWithLifecycle()
    val bucket by viewModel.expiryBucketFilter.collectAsStateWithLifecycle()
    val supplierFilterId by viewModel.expirySupplierFilter.collectAsStateWithLifecycle()
    val suppliers by viewModel.allSuppliers.collectAsStateWithLifecycle()
    val colors = LocalExpiryStatusColors.current

    var showSupplierDialog by remember { mutableStateOf(false) }

    val selectedSupplierName = remember(suppliers, supplierFilterId) {
        if (supplierFilterId == null) "جميع الموردين"
        else suppliers.firstOrNull { it.id == supplierFilterId }?.name ?: "جميع الموردين"
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الأصناف القريبة من الانتهاء",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "إجمالي الأصناف المراقبة: ${summary.totalWithExpiry}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = viewModel::runManualExpiryCheck,
                            modifier = Modifier.testTag("expiry_check_now_btn")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "فحص الصلاحية الآن")
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("expiry_open_settings_btn")
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = "إعدادات التنبيهات")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Summary Metric Cards (tappable filters!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpiryStatTile(
                        label = "قريبة",
                        count = summary.approachingCount,
                        textColor = colors.earlyText,
                        bgColor = colors.earlyBg,
                        selected = bucket == ExpiryBucket.APPROACHING,
                        onClick = { viewModel.setExpiryBucketFilter(ExpiryBucket.APPROACHING) },
                        modifier = Modifier.weight(1f)
                    )
                    ExpiryStatTile(
                        label = "عاجلة",
                        count = summary.urgentCount,
                        textColor = colors.urgentText,
                        bgColor = colors.urgentBg,
                        selected = bucket == ExpiryBucket.URGENT,
                        onClick = { viewModel.setExpiryBucketFilter(ExpiryBucket.URGENT) },
                        modifier = Modifier.weight(1f)
                    )
                    ExpiryStatTile(
                        label = "منتهية",
                        count = summary.expiredCount,
                        textColor = colors.expiredText,
                        bgColor = colors.expiredBg,
                        selected = bucket == ExpiryBucket.EXPIRED,
                        onClick = { viewModel.setExpiryBucketFilter(ExpiryBucket.EXPIRED) },
                        modifier = Modifier.weight(1f)
                    )
                    ExpiryStatTile(
                        label = "صالحة",
                        count = summary.validCount,
                        textColor = colors.validText,
                        bgColor = colors.validBg,
                        selected = bucket == ExpiryBucket.VALID,
                        onClick = { viewModel.setExpiryBucketFilter(ExpiryBucket.VALID) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = supplierFilterId != null,
                        onClick = { showSupplierDialog = true },
                        leadingIcon = {
                            Icon(Icons.Outlined.Business, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(selectedSupplierName) }
                    )
                    FilterChip(
                        selected = bucket == ExpiryBucket.ALL,
                        onClick = { viewModel.setExpiryBucketFilter(ExpiryBucket.ALL) },
                        label = { Text("الكل") }
                    )
                }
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
                    imageVector = Icons.Outlined.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "لا توجد أصناف ضمن «${bucket.labelAr}»",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "عند تسجيل أصناف بتاريخ انتهاء صلاحية سيتم تصنيفها ومراقبتها تلقائيًا.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.first.product.id }) { (item, eval) ->
                    ExpiryProductCard(
                        item = item,
                        eval = eval,
                        onClick = { onOpenProductDetail(item.product.id) }
                    )
                }
            }
        }
    }

    if (showSupplierDialog) {
        SupplierPickerDialog(
            suppliers = suppliers,
            selectedSupplierId = supplierFilterId,
            includeAllOption = true,
            onSelect = { viewModel.setExpirySupplierFilter(it) },
            onDismiss = { showSupplierDialog = false }
        )
    }
}

@Composable
private fun ExpiryStatTile(
    label: String,
    count: Int,
    textColor: Color,
    bgColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) textColor else textColor.copy(alpha = 0.2f)),
        modifier = modifier
            .height(64.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpiryProductCard(
    item: ProductListItem,
    eval: ExpiryEvaluation,
    onClick: () -> Unit
) {
    val p = item.product
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductThumbnail(imagePath = p.imagePath, thumbnailPath = p.thumbnailPath, sizeDp = 66)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = p.nameAr.ifBlank { FormatUtils.ltr(p.nameEn) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (p.nameEn.isNotBlank() && p.nameAr.isNotBlank()) {
                    Text(
                        text = FormatUtils.ltr(p.nameEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Business,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = item.supplierName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatQuantity(p.quantity),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = FormatUtils.ltr(DateUtils.formatFullDate(p.expiryDateEpochDay)),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ExpiryStatusBadge(evaluation = eval, compact = true)
                }
            }
        }
    }
}
