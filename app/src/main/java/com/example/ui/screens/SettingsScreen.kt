package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alerts.ExpiryNotificationManager
import com.example.data.local.AlertPeriodUnit
import com.example.ui.viewmodel.NahbalViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: NahbalViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val persisted by viewModel.alertSettings.collectAsStateWithLifecycle()
    val ingredientCount by viewModel.ingredientCount.collectAsStateWithLifecycle()

    var draft by remember(persisted) { mutableStateOf(persisted) }
    var customValText by remember(persisted) { mutableStateOf(persisted.earlyAlertValue.toString()) }
    var customUnit by remember(persisted) { mutableStateOf(AlertPeriodUnit.fromName(persisted.earlyAlertUnit)) }
    var importantText by remember(persisted) { mutableStateOf(persisted.importantDays.toString()) }
    var urgentText by remember(persisted) { mutableStateOf(persisted.urgentDays.toString()) }
    var criticalText by remember(persisted) { mutableStateOf(persisted.criticalDays.toString()) }
    var audioLimitText by remember(persisted) { mutableStateOf(persisted.maxAudioSizeMb.toString()) }

    var hasNotifPermission by remember {
        mutableStateOf(ExpiryNotificationManager.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    LaunchedEffect(Unit) {
        viewModel.refreshIngredientCount()
        hasNotifPermission = ExpiryNotificationManager.hasNotificationPermission(context)
    }

    val presets = remember {
        listOf(
            Triple("15 يومًا", 15, AlertPeriodUnit.DAYS),
            Triple("شهر", 1, AlertPeriodUnit.MONTHS),
            Triple("شهرين", 2, AlertPeriodUnit.MONTHS),
            Triple("3 أشهر", 3, AlertPeriodUnit.MONTHS),
            Triple("4 أشهر", 4, AlertPeriodUnit.MONTHS),
            Triple("6 أشهر", 6, AlertPeriodUnit.MONTHS),
            Triple("9 أشهر", 9, AlertPeriodUnit.MONTHS),
            Triple("سنة", 1, AlertPeriodUnit.YEARS)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنبيهات الصلاحية والإعدادات") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Notification permission status banner
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = "إذن الإشعارات غير مفعّل",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "لن تظهر تنبيهات الصلاحية في شريط الإشعارات ما لم تمنح صلاحية الإشعارات. التطبيق يستمر في العمل ويسجل التنبيهات في مركز التنبيهات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("تفعيل الإشعارات")
                            }
                            OutlinedButton(onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            }) {
                                Text("إعدادات النظام")
                            }
                        }
                    }
                }
            }

            // Master expiry alerts toggle
            SettingsCard(title = "تنبيهات انتهاء صلاحية الأصناف") {
                SwitchRow(
                    title = "تفعيل نظام مراقبة الصلاحية",
                    subtitle = "فحص دوري في الخلفية وإرسال إشعارات تلقائية دون تكرار المستوى نفسه",
                    checked = draft.alertsEnabled,
                    onCheckedChange = { draft = draft.copy(alertsEnabled = it) }
                )
                Spacer(modifier = Modifier.height(6.dp))
                SwitchRow(
                    title = "التنبيه عند انتهاء الصلاحية",
                    subtitle = "إرسال تنبيه فوري عند تجاوز الصنف تاريخ الانتهاء",
                    checked = draft.expiredAlertEnabled,
                    onCheckedChange = { draft = draft.copy(expiredAlertEnabled = it) }
                )
            }

            // Early alert presets + custom duration
            SettingsCard(title = "مدة التنبيه المبكر") {
                Text(
                    text = "اختر مدة جاهزة أو حدد مدة مخصصة بالأيام أو الأشهر أو السنوات:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (label, value, unit) ->
                        val days = value * unit.approxDays
                        FilterChip(
                            selected = customValText.toIntOrNull() == value && customUnit == unit,
                            onClick = {
                                customValText = value.toString()
                                customUnit = unit
                                draft = draft.copy(
                                    earlyAlertValue = value,
                                    earlyAlertUnit = unit.name,
                                    earlyAlertDays = days
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "مدة مخصصة:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customValText,
                        onValueChange = { v ->
                            customValText = v
                            val num = v.toIntOrNull()?.coerceAtLeast(1)
                            if (num != null) {
                                draft = draft.copy(
                                    earlyAlertValue = num,
                                    earlyAlertDays = num * customUnit.approxDays
                                )
                            }
                        },
                        label = { Text("العدد") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(96.dp)
                    )
                    AlertPeriodUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = customUnit == unit,
                            onClick = {
                                customUnit = unit
                                val num = customValText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                draft = draft.copy(
                                    earlyAlertValue = num,
                                    earlyAlertUnit = unit.name,
                                    earlyAlertDays = num * unit.approxDays
                                )
                            },
                            label = { Text(unit.labelAr) }
                        )
                    }
                }
                Text(
                    text = "المعادِل التقريبي: ${draft.earlyAlertDays} يومًا قبل تاريخ الانتهاء",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // Alert severity levels
            SettingsCard(title = "مستويات التنبيه (بالأيام)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = importantText,
                        onValueChange = { importantText = it },
                        label = { Text("مهم") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = urgentText,
                        onValueChange = { urgentText = it },
                        label = { Text("عاجل") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = criticalText,
                        onValueChange = { criticalText = it },
                        label = { Text("شديد") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Background behavior & persistent status notification
            SettingsCard(title = "إشعار الحالة والمواعيد الدقيقة") {
                SwitchRow(
                    title = "إشعار حالة المراقبة المستمر",
                    subtitle = "يعرض عدد الأصناف المراقبة والقريبة من الانتهاء في شريط الإشعارات (اختياري)",
                    checked = draft.persistentStatusNotification,
                    onCheckedChange = { draft = draft.copy(persistentStatusNotification = it) }
                )
                Spacer(modifier = Modifier.height(6.dp))
                SwitchRow(
                    title = "استخدام منبّه دقيق لأقرب تنبيه",
                    subtitle = "يجدول منبهًا موحدًا واحدًا لأقرب موعد صلاحية قادم دون استنزاف البطارية",
                    checked = draft.exactAlarmEnabled,
                    onCheckedChange = { draft = draft.copy(exactAlarmEnabled = it) }
                )
            }

            // Audio max file size
            SettingsCard(title = "إعدادات الملفات الصوتية") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = audioLimitText,
                        onValueChange = { audioLimitText = it },
                        label = { Text("الحد الأقصى لحجم الملف الصوتي (ميجابايت)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Scientific ingredients database stats
            SettingsCard(title = "قاعدة المواد العلمية المحلية") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "عدد المواد العلمية المسجلة: $ingredientCount",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تعمل بالكامل دون إنترنت مع دعم الأسماء العربية والإنجليزية والبديلة والمواد المركبة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Honest Android Background Reliability Note
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = "ملاحظة تقنية: تعمل التنبيهات عبر WorkManager وAlarmManager وإعادة الجدولة بعد إعادة تشغيل الهاتف أو تحديث التطبيق. في حال قيام المستخدم بعمل «إيقاف إجباري / Force Stop» للتطبيق من إعدادات Android، يوقف النظام المهام الخلفية مؤقتًا حتى يعيد المستخدم فتح التطبيق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Save & Manual Check Actions
            Button(
                onClick = {
                    val valNum = customValText.toIntOrNull()?.coerceAtLeast(1) ?: draft.earlyAlertValue
                    val updated = draft.copy(
                        earlyAlertValue = valNum,
                        earlyAlertUnit = customUnit.name,
                        earlyAlertDays = valNum * customUnit.approxDays,
                        importantDays = importantText.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                        urgentDays = urgentText.toIntOrNull()?.coerceAtLeast(1) ?: 7,
                        criticalDays = criticalText.toIntOrNull()?.coerceAtLeast(0) ?: 1,
                        maxAudioSizeMb = audioLimitText.toIntOrNull()?.coerceIn(1, 200) ?: 25
                    )
                    viewModel.updateSettings(updated)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_save_btn")
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حفظ الإعدادات وإعادة الجدولة")
            }

            OutlinedButton(
                onClick = viewModel::runManualExpiryCheck,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_run_check_btn")
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("فحص الصلاحية الآن")
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
