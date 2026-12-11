package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.RainAlerts
import com.example.ui.RainArea
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun RainSettings(notificationsEnabled: Boolean) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var area by remember { mutableStateOf(RainAlerts.area(context)) }
    var enabled by remember { mutableStateOf(RainAlerts.enabled(context)) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<RainArea>()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("إشعار نزول المطر", style = MaterialTheme.typography.titleMedium)
                Text(area?.name ?: "اختر مدينتك أولاً", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = enabled, enabled = enabled || (area != null && notificationsEnabled), onCheckedChange = {
                RainAlerts.setEnabled(context, it)
                enabled = RainAlerts.enabled(context)
            })
        }
        Text("اختيار المدينة اختياري. تُرسل إحداثيات المدينة التقريبية إلى Open-Meteo للتحقق من المطر، دون تتبّع موقعك أو طلب إذن الموقع.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = query, onValueChange = { query = it.take(80); results = emptyList() },
            label = { Text("اسم المدينة") }, singleLine = true, enabled = !loading, modifier = Modifier.fillMaxWidth())
        OutlinedButton(enabled = query.trim().length >= 2 && !loading, modifier = Modifier.fillMaxWidth(), onClick = {
            loading = true
            message = ""
            scope.launch {
                try {
                    results = RainAlerts.findAreas(query)
                    if (results.isEmpty()) message = "لم نجد المدينة. جرّب الاسم باللغة الإنجليزية."
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = "تعذّر الاتصال بخدمة الطقس. حاول مجددًا." }
                finally { loading = false }
            }
        }) { Text(if (loading) "جارٍ البحث…" else "البحث عن المدينة") }
        results.forEach { result ->
            TextButton(onClick = {
                RainAlerts.setArea(context, result)
                area = RainAlerts.area(context)
                results = emptyList()
                query = ""
                message = "تم حفظ المنطقة. فعّل إشعار المطر من المفتاح أعلاه."
            }, modifier = Modifier.fillMaxWidth()) { Text(result.name) }
        }
        if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall)
        if (!notificationsEnabled) Text("فعّل تذكيرات الأذكار للسماح بتنبيه المطر.", style = MaterialTheme.typography.bodySmall)
        Text("يُفحص الطقس دوريًا عبر الإنترنت (كل 15 دقيقة تقريبًا، وقد يؤخره النظام). البيانات تقديرية وليست رصدًا مباشرًا. مصدر الطقس: Open-Meteo.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
