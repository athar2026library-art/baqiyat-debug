package com.example.ui.screens

import com.example.ui.components.BaqiyatBackButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AudioPlayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppViewModel
import com.example.ui.ChatMessage
import com.example.data.HadithEvidence
import com.example.ui.ShareHelper
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.data.Zekr
import com.example.data.AzkarData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiServicesScreen(
    viewModel: AppViewModel,
    onNavigateBack: (() -> Unit)? = null,
    onOpenRoute: (String) -> Unit
) {
    val messages by viewModel.chatMessages.collectAsState()
    val isLoadingAi by viewModel.isLoadingAi.collectAsState()
    val savedAiAzkar by viewModel.savedAiAzkar.collectAsStateWithLifecycle()
    val audioSpeed by viewModel.audioSpeed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val audioPlayer = remember(context.applicationContext) { AudioPlayer(context.applicationContext) }
    val isAudioPlaying by audioPlayer.isPlaying.collectAsStateWithLifecycle()
    val audioError by audioPlayer.error.collectAsStateWithLifecycle()
    var activeRecording by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.shutdown() }
    }

    fun submit(text: String) {
        val command = com.example.ui.AssistantCommand.parse(text)
        if (command == null) { viewModel.sendChatMessage(text); return }
        val result = runCatching {
            when (command) {
                is com.example.ui.AssistantCommand.Open -> {
                    onOpenRoute(command.route)
                    "تم فتح القسم المطلوب."
                }
                is com.example.ui.AssistantCommand.Read -> {
                    onOpenRoute("azkar/${command.category}?play=true")
                    "تم فتح الأذكار وطلب تشغيل الصوت."
                }
                is com.example.ui.AssistantCommand.Unavailable ->
                    "قسم ${AzkarData.titleFor(command.category)} غير متاح حاليًا؛ لا يوجد له تسجيل مطابق."
                com.example.ui.AssistantCommand.Connectivity, com.example.ui.AssistantCommand.Wifi -> {
                    val wifi = command == com.example.ui.AssistantCommand.Wifi
                    val action = if (android.os.Build.VERSION.SDK_INT >= 29) {
                        if (wifi) android.provider.Settings.Panel.ACTION_WIFI else android.provider.Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                    } else android.provider.Settings.ACTION_WIRELESS_SETTINGS
                    context.startActivity(android.content.Intent(action))
                    "فتحت لوحة الاتصال؛ يمكنك تفعيل الاتصال من لوحة النظام مباشرة."
                }
                com.example.ui.AssistantCommand.Help -> "الأوامر المدعومة: شغّل الاتصال، شغّل أذكار الصباح، افتح المسبحة، افتح الإعدادات، افتح الخطة."
            }
        }.getOrElse { "تعذر تنفيذ الأمر على هذا الجهاز." }
        viewModel.reportCommand(text, result)
    }

    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.lastOrNull()) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("المساعد الذكي", fontWeight = FontWeight.Bold) },
                navigationIcon = { if (onNavigateBack != null) BaqiyatBackButton(onNavigateBack) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 8.dp
            ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .navigationBarsPadding().imePadding(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it.take(500) },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("اسأل عن ذكر أو دعاء") },
                            maxLines = 3,
                            shape = RoundedCornerShape(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isLoadingAi) {
                            TextButton(onClick = viewModel::cancelAiRequest) {
                                Text("إلغاء")
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    val t = inputText.trim()
                                    if (t.isNotEmpty()) {
                                        submit(t)
                                        inputText = ""
                                    }
                                },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .padding(4.dp),
                                enabled = inputText.isNotBlank()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "إرسال",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("ذكرٌ بدليل", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface)
                            Text("اطلب ذكرًا مناسبًا أو أرسل نص حديث للتحقق من مصدره وحكم المحدّث.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick = { inputText = "ما صحة حديث " }, modifier = Modifier.fillMaxWidth()) {
                                Text("تحقق من حديث أو ذكر")
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { submit("أذكار الصباح") }, modifier = Modifier.weight(1f)) { Text("أذكار الصباح") }
                                OutlinedButton(onClick = { submit("دعاء السفر") }, modifier = Modifier.weight(1f)) { Text("دعاء السفر") }
                            }
                            OutlinedButton(onClick = { submit("دعاء للهم والقلق") }, modifier = Modifier.fillMaxWidth()) { Text("دعاء للهم والقلق") }
                            Text("الأذكار المحلية دون إنترنت. عند التحقق الخارجي تُرسل عبارة البحث إلى الدرر السنية فقط.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            itemsIndexed(messages) { messageIndex, message ->
                ChatBubble(
                    message = message,
                    isSaved = savedAiAzkar.contains(message.text),
                    playingId = activeRecording?.takeIf { isAudioPlaying && it.first == messageIndex }?.second,
                    onSave = { viewModel.saveAiZekr(message.text) },
                    onShare = { text, source ->
                        runCatching { ShareHelper.shareZekrAsImage(context, text, source) }
                            .onFailure { android.widget.Toast.makeText(context, "تعذرت مشاركة الصورة.", android.widget.Toast.LENGTH_SHORT).show() }
                    },
                    onOpenSource = { url ->
                        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
                            .onFailure { android.widget.Toast.makeText(context, "تعذر فتح المصدر.", android.widget.Toast.LENGTH_SHORT).show() }
                    },
                    onPlay = { zekr ->
                        val key = messageIndex to zekr.id
                        if (isAudioPlaying && activeRecording == key) {
                            audioPlayer.stop()
                            activeRecording = null
                        } else {
                            activeRecording = key
                            audioPlayer.playHumanNarration(zekr.text, 1, audioSpeed)
                        }
                    }
                )
            }
            audioError?.let { error ->
                item { Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    isSaved: Boolean = false,
    playingId: Int? = null,
    onSave: () -> Unit = {},
    onPlay: (Zekr) -> Unit = {},
    onShare: (String, String) -> Unit = { _, _ -> },
    onOpenSource: (String) -> Unit = {}
) {
    val alignment = if (message.isUser) Alignment.CenterStart else Alignment.CenterEnd
    val bubbleColor = if (message.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (message.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val shape = if (message.isUser) {
        RoundedCornerShape(24.dp, 24.dp, 4.dp, 24.dp)
    } else {
        RoundedCornerShape(24.dp, 24.dp, 24.dp, 4.dp)
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            elevation = CardDefaults.cardElevation(defaultElevation = if (message.isUser) 0.dp else 1.dp),
            modifier = if (message.isUser) Modifier.fillMaxWidth(0.85f) else Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (message.isLoading) {
                    ThinkingIndicator()
                } else {
                    Text(
                        text = message.text,
                        color = textColor,
                        fontSize = 15.sp,
                        lineHeight = 23.sp
                    )
                    message.evidence.forEach { evidence ->
                        Spacer(Modifier.height(12.dp))
                        EvidenceCard(evidence) { onShare(evidence.shareText(), "الدرر السنية") }
                    }
                    message.sourceUrl?.let { url ->
                        TextButton(onClick = { onOpenSource(url) }, modifier = Modifier.fillMaxWidth()) {
                            Text("فتح المصدر · الدرر السنية")
                        }
                    }
                    if (message.shareable) {
                        OutlinedButton(onClick = { onShare(message.text, "الباقيات · الأذكار المحلية") },
                            modifier = Modifier.fillMaxWidth()) { Text("مشاركة كصورة") }
                    }
                    if (!message.isUser && !message.isLoading && message.recordings.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        message.recordings.forEachIndexed { index, zekr ->
                            val playing = playingId == zekr.id
                            TextButton(onClick = { onPlay(zekr) }) {
                                Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (playing) "إيقاف" else if (message.recordings.size == 1) "استماع" else "استماع ${index + 1}")
                            }
                        }
                        TextButton(onClick = onSave, enabled = !isSaved) {
                            Icon(if (isSaved) Icons.Default.Check else Icons.Default.BookmarkAdd, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSaved) "محفوظ في أذكاري" else "حفظ في أذكاري")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvidenceCard(evidence: HadithEvidence, onShare: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("حكم المحدّث", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(evidence.grade, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface)
            Text(evidence.scholar, style = MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            if (evidence.excerpt) Text("مقتطف من الرواية", style = MaterialTheme.typography.labelMedium)
            Text(evidence.text, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
            if (evidence.narrator.isNotBlank()) Text("الراوي: ${evidence.narrator}", style = MaterialTheme.typography.bodySmall)
            Text("المصدر: ${evidence.book}${if (evidence.number.isNotBlank()) " · ${evidence.number}" else ""}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("مشاركة كصورة") }
        }
    }
}

@Composable
private fun ThinkingIndicator() {
    val transition = rememberInfiniteTransition(label = "ai-thinking")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai-thinking-pulse"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f + pulse * 0.35f),
                strokeWidth = 2.5.dp
            )
            Text(
                text = "✦",
                color = MaterialTheme.colorScheme.primary.copy(alpha = pulse),
                fontSize = 12.sp
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "جارٍ البحث والتحقق…",
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(
                                    alpha = (0.35f + pulse * 0.5f) - index * 0.08f
                                ),
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}
