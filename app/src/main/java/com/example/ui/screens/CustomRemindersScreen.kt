package com.example.ui.screens

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.ui.CustomReminder
import com.example.ui.CustomReminders
import com.example.ui.ReminderScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TimeChoice(time: String, onSelect: (String) -> Unit, label: String = "اختر الوقت") {
    val context = LocalContext.current
    OutlinedButton(onClick = {
        val parts = time.split(":")
        TimePickerDialog(context, { _, h, m ->
            onSelect(String.format(Locale.US, "%02d:%02d", h, m))
        }, parts.getOrNull(0)?.toIntOrNull() ?: 7, parts.getOrNull(1)?.toIntOrNull() ?: 0, true).show()
    }) { Text("$label · $time") }
}

@Composable
fun CustomRemindersPanel() {
    val context = LocalContext.current
    var items by remember { mutableStateOf(CustomReminders.list(context)) }
    var exact by remember { mutableStateOf(ReminderScheduler.canScheduleExact(context)) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                items = CustomReminders.list(context)
                exact = ReminderScheduler.canScheduleExact(context)
            }
        }
        val prefs = context.getSharedPreferences("custom_reminders", Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "items") items = CustomReminders.list(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var editing by remember { mutableStateOf<CustomReminder?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<CustomReminder?>(null) }
    var showOptions by remember { mutableStateOf(false) }
    Text("منبهاتي الشخصية", style = MaterialTheme.typography.titleMedium)
    Text("عبارة تذكير بموعد يومي أو تكرار محدد.", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Button(onClick = { editing = null; showEditor = true }, enabled = items.size < 30,
        modifier = Modifier.fillMaxWidth()) { Text("إضافة منبه شخصي") }
    if (items.isEmpty()) Text("لا توجد منبهات شخصية بعد.", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    items.forEach { reminder ->
        Spacer(Modifier.height(10.dp))
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(reminder.text, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Switch(checked = reminder.enabled, onCheckedChange = {
                        CustomReminders.setEnabled(context, reminder.id, it)
                        items = CustomReminders.list(context)
                    })
                }
                Text(if (reminder.intervalMinutes > 0) "كل ${reminder.intervalMinutes} دقيقة" else "يوميًا الساعة ${reminder.time}",
                    style = MaterialTheme.typography.bodyMedium)
                Text(when (reminder.sound) {
                    CustomReminders.SILENT -> "صامت"
                    CustomReminders.SPOKEN -> "صوت النظام الاصطناعي (عربي محلي إن توفر)"
                    else -> "نغمة إشعار"
                }, style = MaterialTheme.typography.bodySmall)
                if (reminder.enabled) Text("الموعد التالي: " + SimpleDateFormat("EEE HH:mm", Locale.forLanguageTag("ar")).format(Date(reminder.nextAt)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Row {
                    TextButton(onClick = { editing = reminder; showEditor = true }) { Text("تعديل") }
                    TextButton(onClick = { deleting = reminder }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    TextButton(onClick = { showOptions = !showOptions }) {
        Text(if (showOptions) "إخفاء خيارات المنبه" else "خيارات الدقة والصوت")
    }
    if (showOptions) {
        Text("التذكيرات حسب ساعة الجهاز وقد يتأخر وصولها عند توفير الطاقة.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (Build.VERSION.SDK_INT >= 31 && !exact) {
            OutlinedButton(onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${context.packageName}"))) }
            }, modifier = Modifier.fillMaxWidth()) { Text("السماح بالمنبهات الدقيقة") }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            TextButton(onClick = {
                com.example.ui.NotificationWorker.canNotify(context, com.example.ui.NotificationWorker.SOUND_CHANNEL)
                runCatching { context.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, com.example.ui.NotificationWorker.SOUND_CHANNEL)) }
            }) { Text("اختيار نغمة المنبه") }
        }
    }

    if (showEditor) {
        ReminderEditor(editing, onDismiss = { showEditor = false }) { text, interval, time, sound ->
            CustomReminders.save(context, editing?.id, text, interval, time, sound)
            items = CustomReminders.list(context)
            showEditor = false
        }
    }
    deleting?.let { reminder ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("حذف المنبه؟") },
            text = { Text(reminder.text) },
            confirmButton = { TextButton(onClick = {
                CustomReminders.delete(context, reminder.id)
                items = CustomReminders.list(context)
                deleting = null
            }) { Text("حذف") } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("إلغاء") } })
    }
}

@Composable
private fun ReminderEditor(initial: CustomReminder?, onDismiss: () -> Unit,
    onSave: (String, Int, String, String) -> Unit) {
    var text by remember { mutableStateOf(initial?.text ?: "صلّ على محمد ﷺ") }
    var repeating by remember { mutableStateOf(initial == null || initial.intervalMinutes > 0) }
    var minutes by remember { mutableStateOf((initial?.intervalMinutes?.takeIf { it > 0 } ?: 10).toString()) }
    var time by remember { mutableStateOf(initial?.time ?: "07:00") }
    var sound by remember { mutableStateOf(initial?.sound ?: CustomReminders.TONE) }
    val duration = minutes.toIntOrNull()
    val valid = text.isNotBlank() && (!repeating || duration != null && duration in 10..1440)
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) "منبه جديد" else "تعديل المنبه") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(text, { text = it.take(180) }, label = { Text("عبارة التذكير") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(repeating, { repeating = true }, label = { Text("متكرر") })
                    FilterChip(!repeating, { repeating = false }, label = { Text("يومي") })
                }
                if (repeating) {
                    OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(4) },
                        label = { Text("كل كم دقيقة؟ (10–1440)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, isError = duration == null || duration !in 10..1440, modifier = Modifier.fillMaxWidth())
                } else TimeChoice(time, { time = it })
                Text("الصوت", style = MaterialTheme.typography.titleSmall)
                for ((key, label) in listOf(CustomReminders.TONE to "نغمة", CustomReminders.SILENT to "صامت",
                    CustomReminders.SPOKEN to "نطق العبارة بصوت النظام")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sound == key, onClick = { sound = key })
                        Text(label)
                    }
                }
                if (sound == CustomReminders.SPOKEN) Text("نطق اصطناعي اختياري، وليس صوت القارئ المعتمد. يحتاج صوتًا عربيًا محليًا؛ وإلا تبقى النغمة.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(enabled = valid, onClick = { onSave(text, if (repeating) duration!! else 0, time, sound) }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } })
}
