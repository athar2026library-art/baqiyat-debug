package com.example

import android.os.Bundle
import android.content.Intent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.OutlinedCard
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.ExistingPeriodicWorkPolicy
import com.example.data.AiRepository
import com.example.data.AppDatabase
import com.example.data.AuthRepository
import com.example.data.FirestoreRepository
import com.example.data.ProgressRepository
import com.example.data.SettingsRepository
import com.example.data.dataStore
import com.example.ui.AppNavGraph
import com.example.ui.AppViewModel
import com.example.ui.AppViewModelFactory
import com.example.ui.components.BaqiyatBackground
import com.example.ui.components.BaqiyatButton
import com.example.ui.theme.BaqiyatTheme
import com.example.ui.theme.rememberTimeMode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ui.NotificationWorker
import com.example.ui.SyncWorker
import java.util.concurrent.TimeUnit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import androidx.glance.appwidget.updateAll
import com.example.widget.BaqiyatGlanceWidget

class MainActivity : ComponentActivity() {
    private var pendingReminderId by mutableStateOf<Int?>(null)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingReminderId = intent.getIntExtra("open_reminder_id", -1).takeIf { it > 0 }
    }

    override fun onResume() {
        super.onResume()
        com.example.ui.ReminderScheduler.refresh(applicationContext)
    }

    private val requestNotifications = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { if (it) com.example.ui.ReminderScheduler.refresh(applicationContext) }

    @androidx.compose.material3.ExperimentalMaterial3Api
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingReminderId = intent.getIntExtra("open_reminder_id", -1).takeIf { it > 0 }

        enableEdgeToEdge()

        // Schedule background work off the UI thread so first composition can start promptly.
        lifecycleScope.launch(Dispatchers.IO) {
            val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
                "AzkarNotifications",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
            SyncWorker.disable(applicationContext)
        }

        val progressRepository = ProgressRepository.getInstance(applicationContext)
        lifecycleScope.launch {
            progressRepository.getTodayProgress().collectLatest {
                delay(800L)
                runCatching { BaqiyatGlanceWidget().updateAll(applicationContext) }
            }
        }
        val settingsRepository = SettingsRepository(applicationContext.dataStore)
        val aiRepository = AiRepository(applicationContext)
        val authRepository = AuthRepository(this)
        val firestoreRepository = FirestoreRepository()

        // Token registration must never block app launch. A missing/invalid Firebase
        // configuration should degrade cloud notifications, not crash MainActivity.
        runCatching {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null && !user.isAnonymous) {
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        FirebaseFirestore.getInstance().collection("users").document(user.uid).set(
                            mapOf(
                                "fcmTokens" to listOf(token),
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            com.google.firebase.firestore.SetOptions.merge()
                        )
                    }
                    .addOnFailureListener { error ->
                        Log.w("BaqiyatStartup", "FCM token registration skipped", error)
                    }
            }
        }.onFailure { error ->
            Log.w("BaqiyatStartup", "Firebase messaging unavailable during startup", error)
        }

        setContent {
            // Do not hold the user behind an artificial 1.4-second splash. Render the
            // first useful screen immediately; Android already provides the launch screen.
            val viewModel: AppViewModel = viewModel(
                factory = AppViewModelFactory(
                    progressRepository,
                    settingsRepository,
                    aiRepository,
                    authRepository,
                    firestoreRepository
                )
            )

            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val accent by viewModel.accentTheme.collectAsState()
            val onboardingComplete by settingsRepository.onboardingCompleteFlow.collectAsState(initial = null)

            val timeMode = rememberTimeMode(isDarkMode)
            BaqiyatTheme(mode = timeMode, accent = accent) {
                BaqiyatBackground {
                    if (onboardingComplete == true) {
                        AppNavGraph(viewModel = viewModel, reminderId = pendingReminderId,
                            onReminderOpened = { pendingReminderId = null; intent.removeExtra("open_reminder_id") })
                    } else if (onboardingComplete == false) {
                        BaqiyatOnboarding(onDone = {
                            lifecycleScope.launch { settingsRepository.setOnboardingComplete() }
                            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                                androidx.core.content.ContextCompat.checkSelfPermission(
                                    this@MainActivity, android.Manifest.permission.POST_NOTIFICATIONS
                                ) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                requestNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun BaqiyatOnboarding(onDone: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(0) }
    val pages = listOf(
        Triple("وردك اليومي بين يديك", "ابدأ بأذكار الصباح والمساء بواجهة هادئة تساعدك على الاستمرار.", com.baqiyat.azkar.R.drawable.logo_baqiyat),
        Triple("تابع وردك براحة", "استمع للأذكار أو اقرأها، واحفظ تقدّمك واضبط تذكيراتك اليومية.", com.baqiyat.azkar.R.drawable.logo_baqiyat),
        Triple("ذكرٌ بدليل", "تحقّق من مصدر الحديث وحكم المحدّث عبر المساعد الذكي، وشارك الأذكار الموثقة كصورة.", com.baqiyat.azkar.R.drawable.logo_baqiyat)
    )
    val current = pages[page]
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(24.dp))
        Image(painterResource(current.third), contentDescription = "شعار الباقيات", modifier = Modifier.size(112.dp))
        Spacer(Modifier.height(30.dp))
        androidx.compose.material3.Text("مرحباً بك في الباقيات", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.Text("الخطوة ${page + 1} من ${pages.size}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.material3.Text(current.first, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                androidx.compose.material3.Text(current.second, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 26.sp)
            }
        }
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            pages.indices.forEach { index ->
                Box(Modifier.size(if (index == page) 26.dp else 8.dp, 8.dp).background(if (index == page) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = .35f), RoundedCornerShape(8.dp)))
            }
        }
        Spacer(Modifier.height(24.dp))
        BaqiyatButton(
            text = if (page == pages.lastIndex) "ابدأ الآن" else "التالي",
            onClick = { if (page == pages.lastIndex) onDone() else page++ },
            modifier = Modifier.fillMaxWidth()
        )
        if (page < pages.lastIndex) { TextButton(onClick = onDone) { androidx.compose.material3.Text("تخطي") } } else { Spacer(Modifier.height(48.dp)) }
    }
}
