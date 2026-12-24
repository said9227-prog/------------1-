package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.ExpiryEvaluator
import com.example.ui.components.EmbeddedAudioPlayerCard
import com.example.ui.components.ExpiryStatusBadge
import com.example.ui.viewmodel.NahbalViewModel
import com.example.util.DateUtils
import com.example.util.FormatUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: Long,
    viewModel: NahbalViewModel,
    onNavigateBack: () -> Unit,
    onEditProduct: (Long) -> Unit,
    onViewSupplierProducts: (Long) -> Unit
) {
    val item by remember(productId) { viewModel.observeProductDetail(productId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val settings by viewModel.alertSettings.collectAsStateWithLifecycle()
    val playerState by viewModel.audioPlayerState.collectAsStateWithLifecycle()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showFullImage by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { viewModel.audioPlayer.stop() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل الصنف") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "عودة")
                    }
                },
                actions = {
                    if (item != null) {
                        IconButton(
                            onClick = { onEditProduct(productId) },
                            modifier = Modifier.testTag("detail_edit_icon_btn")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل الصنف")
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("detail_delete_icon_btn")
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "حذف الصنف",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val currentItem = item
        if (currentItem == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("جارٍ تحميل بيانات الصنف أو تم حذفه...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        val p = currentItem.product
        val evaluation = ExpiryEvaluator.evaluate(p.expiryDateEpochDay, settings)
        val validImage = p.imagePath?.takeIf { File(it).exists() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(enabled = validImage != null) { showFullImage = true },
                contentAlignment = Alignment.Center
            ) {
                if (validImage != null) {
                    AsyncImage(
                        model = File(validImage),
                        contentDescription = "صورة الصنف",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "لا توجد صورة مرفقة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Title & Status Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = p.nameAr.ifBlank { FormatUtils.ltr(p.nameEn) },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (p.nameEn.isNotBlank() && p.nameAr.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FormatUtils.ltr(p.nameEn),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpiryStatusBadge(evaluation = evaluation)
                }
            }

            // Key Pharmaceutical Specs
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "المواصفات الدوائية والمخزون",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    val strengthStr = FormatUtils.formatStrength(p.strengthValue, p.strengthUnit)
                    DetailRow(
                        icon = Icons.Outlined.LocalPharmacy,
                        label = "تركيز العلاج والوحدة",
                        value = strengthStr.ifBlank { "غير محدد" }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    val ingText = buildString {
                        if (p.ingredientAr.isNotBlank()) append(p.ingredientAr)
                        if (p.ingredientAr.isNotBlank() && p.ingredientEn.isNotBlank()) append(" — ")
                        if (p.ingredientEn.isNotBlank()) append(FormatUtils.ltr(p.ingredientEn))
                    }.ifBlank { "غير محدد" }
                    DetailRow(
                        icon = Icons.Outlined.Science,
                        label = "المادة العلمية",
                        value = ingText
                    )
                    if (p.isCompoundIngredient && p.compoundComponents.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "مكونات المادة المركبة: ${FormatUtils.ltr(p.compoundComponents.replace("|", " + "))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailRow(
                        icon = Icons.Outlined.Inventory2,
                        label = "الكمية المتوفرة",
                        value = FormatUtils.formatQuantity(p.quantity)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailRow(
                        icon = Icons.Outlined.Medication,
                        label = "الشكل العلاجي",
                        value = if (p.dosageFormAr.isNotBlank()) {
                            "${p.dosageFormAr} — ${FormatUtils.ltr(p.dosageFormEn)}"
                        } else "غير محدد"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailRow(
                        icon = Icons.Outlined.Payments,
                        label = "السعر والعملة",
                        value = "${currentItem.currencyFlag} ${FormatUtils.formatPrice(p.price, p.currencyCode)}",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailRow(
                        icon = Icons.Outlined.CalendarMonth,
                        label = "تاريخ انتهاء الصلاحية",
                        value = p.expiryDateEpochDay?.let { FormatUtils.ltr(DateUtils.formatFullDate(it)) } ?: "غير محدد"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailRow(
                        icon = Icons.Outlined.ReceiptLong,
                        label = "تاريخ عرض السعر",
                        value = p.quotationDateEpochDay?.let { FormatUtils.ltr(DateUtils.formatFullDate(it)) } ?: "غير محدد"
                    )
                }
            }

            // Supplier Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "بيانات المورد",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    DetailRow(Icons.Outlined.Business, "المورد", currentItem.supplierName)
                    if (currentItem.supplierPhone.isNotBlank()) {
                        DetailRow(Icons.Outlined.Phone, "الهاتف", FormatUtils.ltr(currentItem.supplierPhone))
                    }
                    if (currentItem.supplierAddress.isNotBlank()) {
                        DetailRow(Icons.Outlined.LocationOn, "العنوان", currentItem.supplierAddress)
                    }
                    TextButton(
                        onClick = { onViewSupplierProducts(p.supplierId) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("عرض جميع أصناف هذا المورد")
                    }
                }
            }

            // Embedded In-Place Audio Player (never leaves detail page)
            if (!p.audioPath.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "الملف الصوتي المرفق",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        EmbeddedAudioPlayerCard(
                            audioPath = p.audioPath,
                            fileName = p.audioFileName,
                            mimeType = p.audioMimeType,
                            sizeBytes = p.audioSizeBytes,
                            durationMs = p.audioDurationMs,
                            playerState = playerState,
                            onPlayPause = {
                                if (playerState.activePath == p.audioPath && playerState.isPlaying) {
                                    viewModel.audioPlayer.pause()
                                } else {
                                    viewModel.audioPlayer.playOrResume(p.audioPath)
                                }
                            },
                            onStop = viewModel.audioPlayer::stop,
                            onSeek = viewModel.audioPlayer::seekTo
                        )
                    }
                }
            }

            if (p.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ملاحظات",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = p.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Bottom Action Buttons (Edit / Delete / Back)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onEditProduct(productId) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_edit_btn")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تعديل الصنف")
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_delete_btn")
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حذف الصنف")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("تأكيد حذف الصنف") },
            text = {
                Text("هل أنت متأكد من حذف هذا الصنف؟ سيتم حذف ملفات الوسائط المرتبطة غير المستخدمة وإلغاء جميع تنبيهات الصلاحية المجدولة له.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteProduct(productId, onDeleted = onNavigateBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_product_btn")
                ) { Text("تأكيد الحذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    if (showFullImage && item?.product?.imagePath != null) {
        Dialog(
            onDismissRequest = { showFullImage = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showFullImage = false }
            ) {
                AsyncImage(
                    model = File(item!!.product.imagePath!!),
                    contentDescription = "عرض الصورة بالحجم الكامل",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { showFullImage = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "إغلاق", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = valueColor
            )
        }
    }
}
