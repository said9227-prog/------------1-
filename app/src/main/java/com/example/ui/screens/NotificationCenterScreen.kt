package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AlertLevel
import com.example.data.local.NotificationHistoryEntity
import com.example.ui.components.SupplierPickerDialog
import com.example.ui.components.alertLevelColors
import com.example.ui.viewmodel.NahbalViewModel
import com.example.util.DateUtils
import com.example.util.FormatUtils

@Composable
fun NotificationCenterScreen(
    viewModel: NahbalViewModel,
    onOpenProductDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val history by viewModel.notificationHistory.collectAsStateWithLifecycle()
    val unreadOnly by viewModel.notifUnreadOnly.collectAsStateWithLifecycle()
    val supplierFilter by viewModel.notifSupplierFilter.collectAsStateWithLifecycle()
    val levelFilter by viewModel.notifLevelFilter.collectAsStateWithLifecycle()
    val suppliers by viewModel.allSuppliers.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    var showSupplierPicker by remember { mutableStateOf(false) }

    val selectedSupplierName = remember(suppliers, supplierFilter) {
        if (supplierFilter == null) "جميع الموردين"
        else suppliers.firstOrNull { it.id == supplierFilter }?.name ?: "جميع الموردين"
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
                            text = "مركز التنبيهات",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (unreadCount > 0) "$unreadCount تنبيه جديد غير مقروء" else "كل التنبيهات مقروءة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = viewModel::markAllNotificationsRead,
                            modifier = Modifier.testTag("notif_mark_all_read_btn")
                        ) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = "تحديد الكل كمقروء")
                        }
                        IconButton(
                            onClick = viewModel::clearReadNotifications,
                            modifier = Modifier.testTag("notif_clear_read_btn")
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "حذف المقروءة")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !unreadOnly,
                        onClick = { viewModel.setNotifUnreadOnly(false) },
                        label = { Text("الكل") }
                    )
                    FilterChip(
                        selected = unreadOnly,
                        onClick = { viewModel.setNotifUnreadOnly(true) },
                        label = { Text("الجديدة") }
                    )
                    FilterChip(
                        selected = supplierFilter != null,
                        onClick = { showSupplierPicker = true },
                        leadingIcon = {
                            Icon(Icons.Outlined.Business, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(selectedSupplierName) }
                    )
                    listOf(AlertLevel.EXPIRED, AlertLevel.CRITICAL, AlertLevel.URGENT, AlertLevel.IMPORTANT, AlertLevel.EARLY)
                        .forEach { lvl ->
                            FilterChip(
                                selected = levelFilter == lvl,
                                onClick = {
                                    viewModel.setNotifLevelFilter(if (levelFilter == lvl) null else lvl)
                                },
                                label = { Text(lvl.labelAr) }
                            )
                        }
                }
            }
        }

        if (history.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsNone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "لا توجد تنبيهات في السجل",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "سيتم حفظ جميع تنبيهات الصلاحية هنا للرجوع إليها في أي وقت حتى بعد إعادة تشغيل الهاتف.",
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
                items(history, key = { it.id }) { entry ->
                    NotificationHistoryCard(
                        entry = entry,
                        onOpen = {
                            if (!entry.isRead) viewModel.markNotificationRead(entry.id)
                            onOpenProductDetail(entry.productId)
                        },
                        onMarkRead = { viewModel.markNotificationRead(entry.id) },
                        onDelete = { viewModel.deleteNotification(entry.id) }
                    )
                }
            }
        }
    }

    if (showSupplierPicker) {
        SupplierPickerDialog(
            suppliers = suppliers,
            selectedSupplierId = supplierFilter,
            includeAllOption = true,
            onSelect = { viewModel.setNotifSupplierFilter(it) },
            onDismiss = { showSupplierPicker = false }
        )
    }
}

@Composable
private fun NotificationHistoryCard(
    entry: NotificationHistoryEntity,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit
) {
    val level = AlertLevel.fromName(entry.alertLevel)
    val (fg, bg) = alertLevelColors(level)

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!entry.isRead) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(
            width = if (!entry.isRead) 1.5.dp else 1.dp,
            color = if (!entry.isRead) fg.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = bg) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (!entry.isRead) FontWeight.Bold else FontWeight.Medium,
                        color = if (!entry.isRead) fg else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = FormatUtils.ltr(DateUtils.formatDateTime(entry.sentAtMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!entry.isRead) {
                    IconButton(onClick = onMarkRead) {
                        Icon(Icons.Outlined.MarkEmailRead, contentDescription = "تحديد كمقروء")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "حذف التنبيه",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
