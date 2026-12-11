package com.example.ui.screens

import com.example.ui.components.BaqiyatBackButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.foundation.horizontalScroll
import com.example.ui.AppViewModel
import com.example.ui.ChatMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiServicesScreen(
    viewModel: AppViewModel,
    onNavigateBack: (() -> Unit)? = null,
    onOpenRoute: (String) -> Unit
) {
    val messages by viewModel.chatMessages.collectAsState()
    val isLoadingAi by viewModel.isLoadingAi.collectAsState()
    val aiAccessReady by viewModel.aiAccessReady.collectAsStateWithLifecycle()
    val isPreparingAiAccess by viewModel.isPreparingAiAccess.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val savedAiAzkar by viewModel.savedAiAzkar.collectAsStateWithLifecycle()
    val audioSpeed by viewModel.audioSpeed.collectAsStateWithLifecycle()
    val onlineNarration by viewModel.onlineNarration.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val audioPlayer = remember(context.applicationContext) { AudioPlayer(context.applicationContext) }
    val isAudioPlaying by audioPlayer.isPlaying.collectAsStateWithLifecycle()
    val audioError by audioPlayer.error.collectAsStateWithLifecycle()
    val narrationStatus by audioPlayer.narrationStatus.collectAsStateWithLifecycle()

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

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    LaunchedEffect(Unit) {
        // No visible account is needed for ordinary AI questions.
        viewModel.ensureAiAccess()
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
                if (!aiAccessReady) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .navigationBarsPadding(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isPreparingAiAccess) {
                            CircularProgressIndicator()
                            Text(
                                "جارٍ تجهيز المساعد الذكي… لا حاجة لإنشاء حساب.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Text(
                                statusMessage.ifBlank {
                                    "تعذر تجهيز المساعد المحلي. أعد المحاولة."
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = viewModel::ensureAiAccess,
                                enabled = !isPreparingAiAccess,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .navigationBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it.take(500) },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("اسأل أو اطلب إجراءً...") },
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
            narrationStatus?.let { status -> item { Text(status, style = MaterialTheme.typography.bodySmall) } }
            audioError?.let { error ->
                item { Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            items(messages) { message ->
                ChatBubble(
                    message = message,
                    isSaved = savedAiAzkar.contains(message.text),
                    isAudioPlaying = isAudioPlaying,
                    onSave = { viewModel.saveAiZekr(message.text) },
                    onPlay = {
                        if (isAudioPlaying) {
                            audioPlayer.stop()
                        } else {
                            audioPlayer.playNarration(extractDuaForSpeech(message.text), 1, audioSpeed, onlineNarration)
                        }
                    }
                )
            }
            if (!aiAccessReady) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            if (isPreparingAiAccess) {
                                "جارٍ تجهيز المساعد المحلي… لا تحتاج إلى إنشاء حساب."
                            } else {
                                statusMessage.ifBlank { "تعذر تجهيز المساعد. اضغط إعادة المحاولة في الأسفل." }
                            },
                            modifier = Modifier.padding(18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (messages.size <= 1 && !isLoadingAi) {
                item {
                    Text("أوامر سريعة", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())) {
                        listOf("شغّل الاتصال", "شغّل أذكار الصباح", "افتح المسبحة").forEach { command ->
                            TextButton(onClick = { submit(command) }) { Text(command) }
                        }
                    }
                    MoodChips(onPick = { submit(it) })
                }
            }
        }
    }
}

private val MOODS = listOf(
    "قلق" to "أشعر بالقلق",
    "حزن" to "أشعر بالحزن",
    "ضيق" to "أشعر بضيق في صدري",
    "خوف" to "أشعر بالخوف",
    "شكر" to "أريد أن أشكر الله",
    "فرح" to "أشعر بالفرح والسرور",
    "سفر" to "أنا مسافر الآن",
    "استخارة" to "أريد أن أستخير الله في أمر",
    "مرض" to "أنا أو أحد أحبابي مريض",
    "توبة" to "أريد التوبة والاستغفار"
)

/** رقائق شعور سريعة قبل الكتابة: تُرسل طلباً جاهزاً للمساعد. */
@Composable
private fun MoodChips(onPick: (String) -> Unit) {
    Column {
        Text("كيف تشعر الآن؟", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        MOODS.chunked(5).forEach { row ->
            Row(
                Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (label, phrase) ->
                    com.example.ui.components.BaqiyatChip(
                        text = label,
                        onClick = { onPick("$phrase. اقترح لي ذكراً أو دعاءً مناسباً من الأحاديث الصحيحة مع مصدره.") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    isSaved: Boolean = false,
    isAudioPlaying: Boolean = false,
    onSave: () -> Unit = {},
    onPlay: () -> Unit = {}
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
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (message.isLoading) {
                    ThinkingIndicator()
                } else {
                    Text(
                        text = message.text,
                        color = textColor,
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    )
                    if (message.actionsEnabled && !message.isUser && !message.isLoading) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onPlay) {
                                androidx.compose.material3.Icon(
                                    if (isAudioPlaying) Icons.Default.Stop
                                    else Icons.Default.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAudioPlaying) "إيقاف الصوت" else "استماع")
                            }
                            TextButton(onClick = onSave, enabled = !isSaved) {
                                androidx.compose.material3.Icon(
                                    if (isSaved) Icons.Default.Check
                                    else Icons.Default.BookmarkAdd,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isSaved) "محفوظ في أذكاري" else "أضف إلى أذكاري")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun extractDuaForSpeech(reply: String): String {
    val heading = Regex("(?m)^\\s*(?:\\*\\*)?الذكر(?:\\*\\*)?\\s*[:：]\\s*")
    val match = heading.find(reply) ?: return reply
    val start = match.range.last + 1
    val tail = reply.substring(start)
    val nextSection = Regex("(?m)^\\s*(?:\\*\\*)?(?:فضله|الفضل|المصدر|المرجع)(?:\\*\\*)?\\s*[:：]")
        .find(tail)
    val dua = if (nextSection == null) tail else tail.substring(0, nextSection.range.first)
    return dua.trim().ifBlank { reply }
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
                text = "جاري التحضير...",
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
