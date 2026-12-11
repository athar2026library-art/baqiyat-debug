package com.example.ui.screens

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.BaqiyatButton
import com.example.ui.components.MihrabCard
import com.example.ui.components.ProgressRing
import com.example.ui.theme.ZekrTextStyle
import com.example.ui.theme.rememberMotionEnabled
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AzkarData
import com.example.data.CategoryDefaults
import com.example.data.CustomWirds
import com.example.data.HisnAlMuslimData
import com.example.data.Zekr
import com.example.ui.AppViewModel
import com.example.ui.AudioPlayer
import com.example.ui.ShareHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzkarScreen(
    category: String,
    viewModel: AppViewModel,
    onNavigateBack: () -> Unit,
    playOnOpen: Boolean = false
) {
    val customWirds by viewModel.customWirds.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val isCustomWird = category.startsWith("wird_")
    val isSnapshotMode = category == "favorites" || isCustomWird
    val customWird = if (isCustomWird) customWirds.firstOrNull { "wird_${it.id}" == category } else null
    val fallbackAzkar = remember(category, customWirds, favorites) {
        when {
            category == "favorites" -> AzkarData.byIds(favorites)
            isCustomWird -> customWirds.firstOrNull { "wird_${it.id}" == category }
                ?.let { CustomWirds.resolve(it, AzkarData.all()) }.orEmpty()
            else -> AzkarData.builtInOrEmpty(category)
        }
    }
    // The Android app reads only bundled data. Updates arrive with a new APK.
    val azkarList = remember(fallbackAzkar) { fallbackAzkar }
    val isLoadingContent = false
    val title = when {
        category == "favorites" -> "المفضلة"
        isCustomWird -> customWird?.name ?: "وردي"
        CategoryDefaults.isBuiltIn(category) -> AzkarData.titleFor(category)
        else -> categories.firstOrNull { it.id == category }?.title ?: "الأذكار"
    }

    val lastReadCategory by viewModel.lastReadCategory.collectAsStateWithLifecycle()
    val lastReadIndex by viewModel.lastReadIndex.collectAsStateWithLifecycle()
    val lastReadRemaining by viewModel.lastReadRemaining.collectAsStateWithLifecycle()
    val fontSize by viewModel.fontSize.collectAsStateWithLifecycle()
    val isVibrationEnabled by viewModel.isVibrationEnabled.collectAsStateWithLifecycle()
    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()
    val autoDnd by viewModel.autoDnd.collectAsStateWithLifecycle()
    val hideVirtues by viewModel.hideVirtues.collectAsStateWithLifecycle()
    val hideSources by viewModel.hideSources.collectAsStateWithLifecycle()
    val autoPlayEnabled by viewModel.autoPlayEnabled.collectAsStateWithLifecycle()
    val audioSpeed by viewModel.audioSpeed.collectAsStateWithLifecycle()
    var commandAutoPlay by remember(category, playOnOpen) { mutableStateOf(playOnOpen) }
    val reciterId by viewModel.reciterId.collectAsStateWithLifecycle()

    var currentIndex by remember { mutableIntStateOf(0) }
    var countRemaining by remember { mutableIntStateOf(1) }
    var isInitialized by remember { mutableStateOf(false) }
    var showBottomSheet by remember { mutableStateOf(false) }
    var isDownloadingAudio by remember { mutableStateOf(false) }
    var audioStatus by remember { mutableStateOf("") }

    val motionEnabled = rememberMotionEnabled()
    val context = LocalContext.current
    val view = LocalView.current
    val audioPlayer = remember(context.applicationContext) {
        AudioPlayer(context.applicationContext)
    }
    val isPlaying by audioPlayer.isPlaying.collectAsStateWithLifecycle()
    val playbackError by audioPlayer.error.collectAsStateWithLifecycle()
    val narrationStatus by audioPlayer.narrationStatus.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(audioPlayer) {
        onDispose {
            audioPlayer.shutdown()
            viewModel.flushPendingTasbeeh()
        }
    }

    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(autoDnd) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        var originalFilter = -1
        if (autoDnd && notificationManager.isNotificationPolicyAccessGranted) {
            originalFilter = notificationManager.currentInterruptionFilter
            notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        }
        onDispose {
            if (autoDnd && notificationManager.isNotificationPolicyAccessGranted && originalFilter != -1) {
                notificationManager.setInterruptionFilter(originalFilter)
            }
        }
    }

    LaunchedEffect(azkarList, category) {
        if (!isSnapshotMode && lastReadCategory == category && lastReadIndex in azkarList.indices) {
            currentIndex = lastReadIndex
            countRemaining = lastReadRemaining.coerceIn(1, azkarList[lastReadIndex].repeatCount.coerceAtLeast(1))
        } else {
            currentIndex = 0
            countRemaining = azkarList.firstOrNull()?.repeatCount ?: 1
        }
        isInitialized = true
    }

    val latestReadState by rememberUpdatedState(currentIndex to countRemaining)
    DisposableEffect(category, isSnapshotMode, isInitialized) {
        onDispose {
            val (index, remaining) = latestReadState
            if (isInitialized && !isSnapshotMode && index in azkarList.indices) {
                viewModel.saveLastReadState(category, index, remaining)
            }
        }
    }
    LaunchedEffect(category, currentIndex, countRemaining, isInitialized) {
        if (isInitialized && !isSnapshotMode && currentIndex in azkarList.indices) {
            viewModel.saveLastReadState(category, currentIndex, countRemaining)
        }
    }

    if (!isInitialized) return

    if (isLoadingContent) {
        Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }

    if (azkarList.isEmpty()) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
                )
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("لا أذكار بعد", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isCustomWird) "هذا الورد فارغ أو حُذفت أذكاره."
                    else "لم تُنشر أذكار لهذا التصنيف بعد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                BaqiyatButton(text = "العودة", onClick = onNavigateBack)
            }
        }
        return
    }

    if (currentIndex >= azkarList.size) {
        LaunchedEffect(Unit) {
            viewModel.flushPendingTasbeeh()
            if (!isSnapshotMode) {
                if (category == "sabah") viewModel.completeSabah()
                else if (category == "masaa") viewModel.completeMasaa()
                else if (category == "sleep") viewModel.completeSleep()
                viewModel.clearLastReadState()
            }
        }
        Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🌿", fontSize = 64.sp)
                Spacer(modifier = Modifier.height(24.dp))
                Text("تقبل الله طاعتك", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(32.dp))
                BaqiyatButton(
                    text = "العودة للرئيسية",
                    onClick = onNavigateBack,
                    modifier = Modifier.padding(horizontal = 40.dp)
                )
            }
        }
        return
    }

    val currentZekr = azkarList[currentIndex]
    val humanNarratorName = remember(currentZekr.text) { audioPlayer.humanNarratorName(currentZekr.text) }
    val hasHumanNarration = humanNarratorName != null
    val selectedAudioUrl = if (hasHumanNarration) null else currentZekr.audioUrlsByReciter[reciterId] ?: currentZekr.audioUrl
    val hasBundledNarration = remember(currentZekr.text) { audioPlayer.hasBundledNarration(currentZekr.text) }
    val chapterAudioUrl = remember(currentZekr.category) {
        HisnAlMuslimData.chapterFor(currentZekr.category)?.audioUrl
    }
    val playCurrentZekr: (Int, Boolean) -> Unit = { repetitions, autoAdvance ->
        val itemIndex = currentIndex
        val onComplete: (() -> Unit)? = if (autoAdvance) {
            {
                if (currentIndex == itemIndex) {
                    countRemaining = azkarList.getOrNull(itemIndex + 1)?.repeatCount ?: 0
                    currentIndex++
                }
            }
        } else null

        if (!selectedAudioUrl.isNullOrBlank() && selectedAudioUrl.startsWith("https://")) {
            audioPlayer.playRecording(
                url = selectedAudioUrl,
                speed = audioSpeed,
                repetitions = repetitions,
                onCompletion = onComplete
            )
        } else {
            audioPlayer.playFixedNarration(
                text = currentZekr.text,
                times = repetitions,
                rate = audioSpeed,
                onCompletion = onComplete
            )
        }
    }
    val completedItems = currentIndex +
        ((currentZekr.repeatCount - countRemaining).toFloat() / currentZekr.repeatCount.coerceAtLeast(1))
    val readingProgress = (completedItems / azkarList.size.coerceAtLeast(1)).coerceIn(0f, 1f)

    LaunchedEffect(currentIndex, autoPlayEnabled) {
        if (isInitialized) {
            audioPlayer.stop()
            if (autoPlayEnabled || commandAutoPlay) {
                delay(350)
                playCurrentZekr(countRemaining.coerceAtLeast(1), true)
            }
        }
    }

    val onDecrement = {
        if (countRemaining > 0) {
            countRemaining--
            viewModel.addTasbeeh(1)
            if (isVibrationEnabled) vibrateLight(context)
            if (countRemaining == 0) {
                if (isVibrationEnabled) vibrateCompletion(context)
                val itemIndex = currentIndex
                audioPlayer.stop()
                coroutineScope.launch {
                    delay(if (autoPlayEnabled) 1200 else 300)
                    if (currentIndex == itemIndex && countRemaining == 0) {
                        countRemaining = azkarList.getOrNull(itemIndex + 1)?.repeatCount ?: 0
                        currentIndex++
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    },
                    actions = {
                        FilterChip(
                            selected = autoPlayEnabled,
                            onClick = { viewModel.setAutoPlay(!autoPlayEnabled) },
                            label = { Text(if (autoPlayEnabled) "تلقائي" else "يدوي", fontSize = 12.sp) }
                        )
                        TextButton(onClick = { viewModel.setFontSize((fontSize - 2f).coerceAtLeast(16f)) }) {
                            Text("A-", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { viewModel.setFontSize((fontSize + 2f).coerceAtMost(48f)) }) {
                            Text("A+", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
                )
                LinearProgressIndicator(
                    progress = { readingProgress },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${currentIndex + 1} / ${azkarList.size}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                    if (autoPlayEnabled) {
                        Text("قراءة مستمرة", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = androidx.compose.ui.graphics.Color.Transparent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(onClick = {
                            if (isPlaying) { commandAutoPlay = false; audioPlayer.stop() }
                            else playCurrentZekr(1, false)
                        }) {
                            Icon(
                                if (isPlaying) Icons.Default.Stop else Icons.Default.VolumeUp,
                                contentDescription = if (isPlaying) "إيقاف" else "استماع"
                            )
                        }
                        FilledTonalIconButton(onClick = { playCurrentZekr(3, false) }) {
                            Icon(Icons.Default.Repeat, contentDescription = "تكرار 3 مرات")
                        }
                        FilledTonalIconButton(onClick = { playCurrentZekr(5, false) }) {
                            Icon(Icons.Default.RepeatOne, contentDescription = "تكرار 5 مرات")
                        }
                    }
                    narrationStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    playbackError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (selectedAudioUrl.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (hasHumanNarration) "${humanNarratorName} — تسجيل بشري يعمل دون الإنترنت."
                            else if (hasBundledNarration) "تسجيل رجالي مولّد مسبقًا، يعمل دون الإنترنت."
                            else "التسجيل الرجالي لهذا الذكر قيد المراجعة. يمكنك تشغيل تسجيل الفصل إن توفر.",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!chapterAudioUrl.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    if (isPlaying) audioPlayer.stop()
                                    else audioPlayer.playRecording(chapterAudioUrl, speed = audioSpeed)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Default.Stop else Icons.Default.VolumeUp,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (isPlaying) "إيقاف الصوت" else "استماع لتسجيل الفصل كاملًا")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!isDownloadingAudio) {
                                        coroutineScope.launch {
                                            isDownloadingAudio = true
                                            val downloaded = audioPlayer.downloadRecording(chapterAudioUrl)
                                            isDownloadingAudio = false
                                            audioStatus = if (downloaded) {
                                                "تم حفظ تسجيل الفصل للاستماع دون إنترنت."
                                            } else {
                                                "تعذر تنزيل تسجيل الفصل؛ تحقق من الرابط والاتصال."
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isDownloadingAudio
                            ) {
                                Text(
                                    if (audioPlayer.hasCachedRecording(chapterAudioUrl)) {
                                        "تسجيل الفصل محفوظ دون إنترنت"
                                    } else if (isDownloadingAudio) {
                                        "جارٍ تنزيل تسجيل الفصل..."
                                    } else {
                                        "تنزيل تسجيل الفصل"
                                    }
                                )
                            }
                            if (audioStatus.isNotBlank()) {
                                Text(
                                    audioStatus,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (!selectedAudioUrl.isNullOrBlank() && selectedAudioUrl.startsWith("https://")) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (!isDownloadingAudio) {
                                    coroutineScope.launch {
                                        isDownloadingAudio = true
                                        val downloaded = audioPlayer.downloadRecording(selectedAudioUrl)
                                        isDownloadingAudio = false
                                        audioStatus = if (downloaded) {
                                            "تم حفظ الصوت على الجهاز للاستماع دون إنترنت."
                                        } else {
                                            "تعذر تنزيل التسجيل. تحقق من الرابط والاتصال بالإنترنت."
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isDownloadingAudio
                        ) {
                            if (isDownloadingAudio) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (audioPlayer.hasCachedRecording(selectedAudioUrl)) {
                                    "الصوت محفوظ دون إنترنت"
                                } else {
                                    "تنزيل صوت القارئ"
                                }
                            )
                        }
                        if (audioStatus.isNotBlank()) {
                            Text(
                                audioStatus,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            if (currentIndex > 0) {
                                audioPlayer.stop()
                                countRemaining = azkarList[currentIndex - 1].repeatCount
                                currentIndex--
                            }
                        }, enabled = currentIndex > 0) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("السابق")
                        }
                        TextButton(onClick = {
                            countRemaining = currentZekr.repeatCount
                            if (isVibrationEnabled) vibrateLight(context)
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("إعادة")
                        }
                        IconButton(onClick = { showBottomSheet = true }) {
                            Icon(Icons.Default.Info, contentDescription = "معلومات", tint = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = {
                            if (currentIndex < azkarList.size - 1) {
                                audioPlayer.stop()
                                countRemaining = azkarList[currentIndex + 1].repeatCount
                                currentIndex++
                            }
                        }, enabled = currentIndex < azkarList.size - 1) {
                            Text("التالي")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MihrabCard(
                modifier = Modifier.fillMaxWidth().testTag("dhikr-card"),
                onClick = onDecrement,
                clickLabel = "إنقاص العدّاد"
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp, end = 26.dp, top = 92.dp, bottom = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedContent(
                        targetState = currentZekr,
                        transitionSpec = {
                            if (motionEnabled) fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                            else EnterTransition.None togetherWith ExitTransition.None
                        },
                        label = "zekr_text"
                    ) { zekr ->
                        Text(
                            text = zekr.text,
                            style = ZekrTextStyle.copy(fontSize = fontSize.sp, lineHeight = (fontSize * 1.95f).sp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(28.dp))
                    ProgressRing(
                        progress = if (currentZekr.repeatCount == 0) 1f
                        else (currentZekr.repeatCount - countRemaining).toFloat() / currentZekr.repeatCount,
                        size = 96.dp
                    ) {
                        Text(
                            "$countRemaining",
                            modifier = Modifier.testTag("dhikr-counter"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 34.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "اضغط على القوس أو الزر للمتابعة",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            BaqiyatButton(
                text = if (countRemaining > 1) "سبّح • متبقي $countRemaining" else "تمّ الذكر",
                onClick = onDecrement,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(24.dp).padding(bottom = 24.dp)) {
                    Text("شرح وفضل الذكر", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(24.dp))

                    if (!hideVirtues && currentZekr.fadl.isNotEmpty()) {
                        Text("الفضل:", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(currentZekr.fadl, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 24.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                    } else if (!hideVirtues) {
                        Text("لم يرد فضل محدد نصاً لهذا الذكر.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (!hideSources && currentZekr.source.isNotEmpty()) {
                        Text("المصدر:", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(currentZekr.source, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 24.sp)
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { copyText(context, currentZekr.text); showBottomSheet = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("نسخ")
                        }
                        Button(
                            onClick = {
                                try {
                                    ShareHelper.shareZekrAsImage(
                                        context,
                                        currentZekr.text,
                                        currentZekr.source
                                    )
                                } catch (_: Exception) { }
                                showBottomSheet = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Share, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("مشاركة")
                        }
                    }
                }
            }
        }
    }
}

private fun vibrateLight(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(30)
        }
    } catch (_: Exception) { }
}

private fun vibrateCompletion(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 40, 40, 40), -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 40, 40, 40), -1)
        }
    } catch (_: Exception) { }
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("zekr", text))
}
