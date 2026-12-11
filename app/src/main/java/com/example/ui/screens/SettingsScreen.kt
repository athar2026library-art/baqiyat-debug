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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppViewModel
import com.example.ui.findActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AppViewModel
) {
    val fontSize by viewModel.fontSize.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isVibrationEnabled by viewModel.isVibrationEnabled.collectAsStateWithLifecycle()
    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()
    val autoDnd by viewModel.autoDnd.collectAsStateWithLifecycle()
    val hideVirtues by viewModel.hideVirtues.collectAsStateWithLifecycle()
    val hideSources by viewModel.hideSources.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val autoPlayEnabled by viewModel.autoPlayEnabled.collectAsStateWithLifecycle()
    val audioSpeed by viewModel.audioSpeed.collectAsStateWithLifecycle()
    val onlineNarration by viewModel.onlineNarration.collectAsStateWithLifecycle()
    val reciterId by viewModel.reciterId.collectAsStateWithLifecycle()
    val remindSabah by viewModel.remindSabah.collectAsStateWithLifecycle()
    val remindMasaa by viewModel.remindMasaa.collectAsStateWithLifecycle()
    val remindSleep by viewModel.remindSleep.collectAsStateWithLifecycle()
    val remindFriday by viewModel.remindFriday.collectAsStateWithLifecycle()
    val reminderSabahTime by viewModel.reminderSabahTime.collectAsStateWithLifecycle()
    val reminderMasaaTime by viewModel.reminderMasaaTime.collectAsStateWithLifecycle()
    val reminderSleepTime by viewModel.reminderSleepTime.collectAsStateWithLifecycle()
    val reminderFridayTime by viewModel.reminderFridayTime.collectAsStateWithLifecycle()

    val userSignedIn by viewModel.userSignedIn.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isSigningIn by viewModel.isSigningIn.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current
    val activity = context.findActivity()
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
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف الحساب نهائياً؟") },
            text = {
                Text("سيُحذف تقدمك السحابي والشكاوى وحساب تسجيل الدخول. لا يمكن التراجع.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount()
                    }
                ) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات", fontWeight = FontWeight.Bold) },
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

            if (statusMessage.isNotBlank()) {
                Text(
                    statusMessage,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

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
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Text("التذكيرات", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تذكيرات الأذكار", fontSize = 16.sp)
                            Text(
                                "خصص أوقات الصباح والمساء والنوم والجمعة",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (
                                    enabled &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    viewModel.setNotificationsEnabled(true)
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setNotificationsEnabled(enabled)
                                }
                            }
                        )
                    }

                    if (notificationsEnabled && !systemNotificationsAllowed) {
                        Spacer(Modifier.height(8.dp))
                        Text("التذكيرات مفعّلة في التطبيق لكن النظام يمنعها.", color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = openNotificationSettings) { Text("فتح إعدادات الإشعارات") }
                    }
                    if (notificationsEnabled) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val posted = com.example.ui.NotificationWorker.showNotification(context,
                                        "الباقيات", "هذا إشعار تجريبي للتأكد من وصول التذكيرات.", 1099)
                                    reminderFeedback = if (posted) "أُرسل الإشعار التجريبي." else "النظام يمنع الإشعارات؛ افتح إعداداته."
                                    systemNotificationsAllowed = com.example.ui.NotificationWorker.canNotify(context)
                                }
                            }, modifier = Modifier.fillMaxWidth()
                        ) { Text("اختبار وصول الإشعار") }
                        if (reminderFeedback.isNotBlank()) Text(reminderFeedback, style = MaterialTheme.typography.bodySmall)
                        Text("قد يؤخر النظام الموعد عند تقييد البطارية. على ريدمي تأكد من السماح بالتشغيل في الخلفية.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        Spacer(Modifier.height(12.dp))

                        SettingSwitchRow("أذكار الصباح", remindSabah) {
                            viewModel.setReminderEnabled("sabah", it)
                        }
                        ReminderTimeChoices(
                            label = "وقت الصباح",
                            selected = reminderSabahTime,
                            options = listOf("06:00", "07:00", "08:00", "09:00")
                        ) { viewModel.setReminderTime("sabah", it) }

                        SettingDivider()
                        SettingSwitchRow("أذكار المساء", remindMasaa) {
                            viewModel.setReminderEnabled("masaa", it)
                        }
                        ReminderTimeChoices(
                            label = "وقت المساء",
                            selected = reminderMasaaTime,
                            options = listOf("17:00", "18:00", "19:00", "20:00")
                        ) { viewModel.setReminderTime("masaa", it) }

                        SettingDivider()
                        SettingSwitchRow("قبل النوم", remindSleep) {
                            viewModel.setReminderEnabled("sleep", it)
                        }
                        ReminderTimeChoices(
                            label = "وقت ما قبل النوم",
                            selected = reminderSleepTime,
                            options = listOf("21:00", "22:00", "23:00")
                        ) { viewModel.setReminderTime("sleep", it) }

                        SettingDivider()
                        SettingSwitchRow("تذكير يوم الجمعة", remindFriday) {
                            viewModel.setReminderEnabled("friday", it)
                        }
                        ReminderTimeChoices(
                            label = "وقت تذكير الجمعة",
                            selected = reminderFridayTime,
                            options = listOf("09:00", "12:00", "15:00")
                        ) { viewModel.setReminderTime("friday", it) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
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
                    Text("القارئ المفضل", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    listOf(
                        "mishary" to "مشاري العفاسي",
                        "abdulbasit" to "عبد الباسط",
                        "maher" to "ماهر المعيقلي",
                        "yasser" to "ياسر الدوسري"
                    ).chunked(2).forEach { options ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            options.forEach { (id, label) ->
                                FilterChip(
                                    selected = reciterId == id,
                                    onClick = { viewModel.setReciterId(id) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    SettingDivider()
                    SettingSwitchRow("صوت عربي عبر الإنترنت", onlineNarration,
                        "يرسل النص الذي تختار الاستماع إليه إلى محرك النطق المثبّت، ويحفظ التسجيل محلياً؛ لا يحتاج مفتاح API.") {
                        viewModel.setOnlineNarration(it)
                    }
                    NarratorPreview(audioSpeed, onlineNarration)
                    TextButton(onClick = {
                        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://huggingface.co/spaces/oddadmix/Nabra-82M-Demo"))) }
                    }) { Text("جرّب صوت نبرة (Nabra) في المتصفح") }
                    SettingDivider()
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
                    Text(
                        "اختيار القارئ يؤثر فقط عند توفر تسجيل باسمه. معظم الأذكار المحلية تستخدم نطق الهاتف الآلي؛ لا يُعدّ تلاوة بشرية وقد يخطئ في التشكيل.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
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

            Spacer(modifier = Modifier.height(32.dp))
            Text("المزامنة السحابية", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "المزامنة التلقائية تعمل في الخلفية كل 6 ساعات عند تسجيل الدخول.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    if (userSignedIn) {
                        Text("تم تسجيل الدخول", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.syncData() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Text("مزامنة الآن")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = { viewModel.signOut() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Text("تسجيل الخروج")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("حذف الحساب نهائياً", color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        Text("سجّل الدخول أو أنشئ حساباً بالبريد الإلكتروني لحفظ تقدمك وتشغيل المساعد الذكي.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 21.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            modifier = Modifier.fillMaxWidth().testTag("email-auth-email"),
                            label = { Text("البريد الإلكتروني") },
                            placeholder = { Text("name@example.com") },
                            singleLine = true,
                            enabled = !isSigningIn
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            modifier = Modifier.fillMaxWidth().testTag("email-auth-password"),
                            label = { Text("كلمة المرور") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            enabled = !isSigningIn
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.signInWithEmail(email.trim(), password) },
                            modifier = Modifier.fillMaxWidth().testTag("email-sign-in-button"),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isSigningIn && email.isNotBlank() && password.isNotBlank()
                        ) {
                            Text(if (isSigningIn) "جارٍ التحقق..." else "تسجيل الدخول بالبريد")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.createAccountWithEmail(email.trim(), password) },
                            modifier = Modifier.fillMaxWidth().testTag("email-create-account-button"),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isSigningIn && email.isNotBlank() && password.length >= 6
                        ) {
                            Text("إنشاء حساب جديد")
                        }
                        TextButton(
                            onClick = { viewModel.sendPasswordReset(email.trim()) },
                            modifier = Modifier.fillMaxWidth().testTag("email-password-reset-button"),
                            enabled = !isSigningIn && email.isNotBlank()
                        ) {
                            Text("نسيت كلمة المرور؟ أرسل رابط الاستعادة")
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { activity?.let { viewModel.signIn(it) } },
                            modifier = Modifier.fillMaxWidth().testTag("google-sign-in-button"),
                            shape = RoundedCornerShape(12.dp),
                            enabled = activity != null && !isSigningIn
                        ) {
                            Text("أو المتابعة باستخدام Google")
                        }
                    }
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
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ReminderTimeChoices(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        options.chunked(3).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowOptions.forEach { time ->
                    FilterChip(
                        selected = selected == time,
                        onClick = { onSelect(time) },
                        label = { Text(time) }
                    )
                }
            }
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

/** Preview the actual device voice before committing to a reading session. */
@Composable
private fun NarratorPreview(rate: Float, online: Boolean) {
    val context = LocalContext.current
    var showPreview by remember { mutableStateOf(false) }
    Text("صوت الراوي الآلي", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    Text("جرّب الصوت العربي المثبّت على هاتفك. هذا نطق آلي وليس تسجيلاً لقارئ.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (!showPreview) {
        OutlinedButton(onClick = { showPreview = true }, modifier = Modifier.fillMaxWidth()) {
            Text("معاينة الصوت العربي")
        }
    } else {
        val player = remember(context.applicationContext) { com.example.ui.AudioPlayer(context.applicationContext) }
        val ready by player.speechReady.collectAsStateWithLifecycle()
        val playing by player.isPlaying.collectAsStateWithLifecycle()
        val error by player.error.collectAsStateWithLifecycle()
        val voice by player.voiceName.collectAsStateWithLifecycle()
        val narrationStatus by player.narrationStatus.collectAsStateWithLifecycle()
        DisposableEffect(player) { onDispose { player.shutdown() } }
        voice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        OutlinedButton(
            onClick = {
                if (playing) player.stop()
                else player.playNarration("مَرْحَبًا بِكَ فِي تَطْبِيقِ الْبَاقِيَاتِ. هَذِهِ مُعَايَنَةٌ لِجَوْدَةِ الصَّوْتِ الْعَرَبِيِّ.", 1, rate, online)
            },
            enabled = ready,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (playing) "إيقاف المعاينة" else if (ready) "استمع إلى عينة" else "جارٍ تجهيز الصوت") }
        narrationStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        TextButton(onClick = { showPreview = false }) { Text("إغلاق المعاينة") }
    }
}
