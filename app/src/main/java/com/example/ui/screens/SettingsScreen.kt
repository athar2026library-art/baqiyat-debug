package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import com.example.ui.theme.AccentTheme
import com.example.ui.theme.NightPalette
import com.example.ui.theme.withAccent
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    onOpenReminders: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val fontSize by viewModel.fontSize.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isVibrationEnabled by viewModel.isVibrationEnabled.collectAsStateWithLifecycle()
    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()
    val autoDnd by viewModel.autoDnd.collectAsStateWithLifecycle()
    val hideVirtues by viewModel.hideVirtues.collectAsStateWithLifecycle()
    val hideSources by viewModel.hideSources.collectAsStateWithLifecycle()
    val autoPlayEnabled by viewModel.autoPlayEnabled.collectAsStateWithLifecycle()
    val audioSpeed by viewModel.audioSpeed.collectAsStateWithLifecycle()

    val accent by viewModel.accentTheme.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات", fontWeight = FontWeight.Bold) },
                navigationIcon = { com.example.ui.components.BaqiyatBackButton(onBack) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Button(onClick = onOpenReminders, modifier = Modifier.fillMaxWidth().testTag("reminders-settings-button")) {
                Icon(Icons.Default.Notifications, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("مركز التذكيرات والمنبهات")
            }
            Spacer(Modifier.height(20.dp))

            Text("المظهر", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(0.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الوضع الليلي", fontSize = 16.sp)
                        Switch(checked = isDarkMode, onCheckedChange = { viewModel.setDarkMode(it) })
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("حجم الخط (${fontSize.toInt()})", fontSize = 16.sp)
                    var localFontSize by remember(fontSize) { mutableFloatStateOf(fontSize) }
                    Slider(
                        value = localFontSize,
                        onValueChange = { localFontSize = it },
                        onValueChangeFinished = { viewModel.setFontSize(localFontSize) },
                        valueRange = 16f..48f,
                        steps = 8
                    )
                    SettingDivider()
                    Text("لون الواجهة", style = MaterialTheme.typography.titleMedium)
                    Text("جميع الألوان متاحة دون شروط.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        AccentTheme.entries.forEach { theme ->
                            Column(
                                Modifier.weight(1f).selectable(selected = accent == theme, role = Role.RadioButton,
                                    onClick = { viewModel.setAccentTheme(theme.key) }).padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(Modifier.size(38.dp).clip(CircleShape)
                                    .background(NightPalette.withAccent(theme).primary)
                                    .border(if (accent == theme) 3.dp else 1.dp,
                                        if (accent == theme) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                        CircleShape))
                                Text(theme.label, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("الصوت والتلاوة", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("سرعة التشغيل", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.75f, 1.0f, 1.25f).forEach { rate ->
                            FilterChip(
                                selected = audioSpeed == rate,
                                onClick = { viewModel.setAudioSpeed(rate) },
                                label = { Text("${rate}×") }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("القراءة والتفاعل", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SettingSwitchRow("الاهتزاز عند التسبيح", isVibrationEnabled) { viewModel.setVibration(it) }
                    SettingDivider()
                    SettingSwitchRow("القراءة المستمرة", autoPlayEnabled, "تشغيل الصوت والانتقال للذكر التالي تلقائياً") { viewModel.setAutoPlay(it) }
                    SettingDivider()
                    SettingSwitchRow("إبقاء الشاشة مضاءة", keepScreenOn, "أثناء قراءة الأذكار فقط") { viewModel.setKeepScreenOn(it) }
                    SettingDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("وضع التركيز", fontSize = 16.sp)
                            Text("كتم الإشعارات تلقائياً في شاشة الأذكار", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = autoDnd,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                    if (!nm.isNotificationPolicyAccessGranted) {
                                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                    } else viewModel.setAutoDnd(true)
                                } else viewModel.setAutoDnd(false)
                            }
                        )
                    }
                    SettingDivider()
                    SettingSwitchRow("إخفاء الفضائل", hideVirtues, "قراءة النص فقط بدون تفاصيل إضافية") { viewModel.setHideVirtues(it) }
                    SettingDivider()
                    SettingSwitchRow("إخفاء المصادر", hideSources, "تبسيط شاشة القراءة") { viewModel.setHideSources(it) }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text("عن التطبيق", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(com.baqiyat.azkar.R.drawable.logo_baqiyat),
                        contentDescription = "شعار الباقيات",
                        modifier = Modifier.size(112.dp).clip(RoundedCornerShape(20.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("الباقيات", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "تطبيق هادئ يساعدك على المحافظة على الأذكار والورد اليومي.\nالمساعد الذكي: إجابة آلية، ليست فتوى.",
                        fontSize = 13.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "جرّب تطبيق الباقيات")
                                putExtra(Intent.EXTRA_TEXT, "جرّب تطبيق الباقيات للمحافظة على الأذكار والورد اليومي.")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة الباقيات"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("مشاركة التطبيق")
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingDivider() {
    Spacer(modifier = Modifier.height(16.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            if (subtitle != null) {
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val remindSabah by viewModel.remindSabah.collectAsStateWithLifecycle()
    val remindMasaa by viewModel.remindMasaa.collectAsStateWithLifecycle()
    val remindSleep by viewModel.remindSleep.collectAsStateWithLifecycle()
    val remindFriday by viewModel.remindFriday.collectAsStateWithLifecycle()
    val reminderSabahTime by viewModel.reminderSabahTime.collectAsStateWithLifecycle()
    val reminderMasaaTime by viewModel.reminderMasaaTime.collectAsStateWithLifecycle()
    val reminderSleepTime by viewModel.reminderSleepTime.collectAsStateWithLifecycle()
    val reminderFridayTime by viewModel.reminderFridayTime.collectAsStateWithLifecycle()

    var systemNotificationsAllowed by remember { mutableStateOf(com.example.ui.NotificationWorker.canNotify(context)) }
    var reminderFeedback by remember { mutableStateOf("") }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                systemNotificationsAllowed = com.example.ui.NotificationWorker.canNotify(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        systemNotificationsAllowed = com.example.ui.NotificationWorker.canNotify(context)
        if (granted) viewModel.setNotificationsEnabled(true)
        else reminderFeedback = "فعّل إذن الإشعارات من إعدادات النظام."
    }
    val openNotificationSettings = {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
        }
        context.startActivity(intent)
    }

    var showDelivery by remember { mutableStateOf(false) }
    val reminders = listOf(
        ReminderUi("sabah", "أذكار الصباح", remindSabah, reminderSabahTime),
        ReminderUi("masaa", "أذكار المساء", remindMasaa, reminderMasaaTime),
        ReminderUi("sleep", "قبل النوم", remindSleep, reminderSleepTime),
        ReminderUi("friday", "تذكير الجمعة", remindFriday, reminderFridayTime)
    ).filter { it.id == "friday" || com.example.data.RecordedAzkar.available(it.id) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(title = { Text("التذكيرات والمنبهات") },
                navigationIcon = { com.example.ui.components.BaqiyatBackButton(onBack) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent))
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            com.example.ui.components.GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                SettingSwitchRow("تفعيل التذكيرات", notificationsEnabled,
                    if (notificationsEnabled && systemNotificationsAllowed) "مفعّلة" else "متوقفة أو محظورة من النظام") { enabled ->
                    viewModel.setNotificationsEnabled(enabled)
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                if (notificationsEnabled && !systemNotificationsAllowed) {
                    Text("اسمح بالإشعارات من إعدادات النظام.", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = openNotificationSettings) { Text("فتح إعدادات الإشعارات") }
                }
            }
            if (notificationsEnabled) {
                com.example.ui.components.GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Text("المواعيد اليومية", style = MaterialTheme.typography.titleMedium)
                    Text("حسب ساعة الجهاز، وليست مواقيت صلاة محسوبة.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    reminders.forEachIndexed { index, reminder ->
                        if (index > 0) HorizontalDivider(Modifier.padding(vertical = 7.dp))
                        SettingSwitchRow(reminder.title, reminder.enabled) {
                            viewModel.setReminderEnabled(reminder.id, it)
                        }
                        if (reminder.enabled) {
                            TimeChoice(reminder.time, { viewModel.setReminderTime(reminder.id, it) }, "تغيير الوقت")
                        }
                    }
                }
                com.example.ui.components.GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    CustomRemindersPanel()
                }
            }
            com.example.ui.components.GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                RainSettings(notificationsEnabled)
            }
            com.example.ui.components.GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                OutlinedButton(onClick = { showDelivery = !showDelivery }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showDelivery) "إخفاء خيارات وصول الإشعارات" else "خيارات وصول الإشعارات")
                }
                if (showDelivery) {
                    Text("قد يؤخر النظام بعض المواعيد عند توفير البطارية.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = openNotificationSettings) { Text("إعدادات النظام") }
                    OutlinedButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val posted = com.example.ui.NotificationWorker.showNotification(context,
                                "الباقيات", "هذا إشعار تجريبي للتأكد من وصول التذكيرات.", 1099)
                            reminderFeedback = if (posted) "أُرسل الإشعار التجريبي." else "النظام يمنع الإشعارات."
                            systemNotificationsAllowed = com.example.ui.NotificationWorker.canNotify(context)
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("اختبار وصول الإشعار") }
                    if (reminderFeedback.isNotBlank()) Text(reminderFeedback, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private data class ReminderUi(val id: String, val title: String, val enabled: Boolean, val time: String)
