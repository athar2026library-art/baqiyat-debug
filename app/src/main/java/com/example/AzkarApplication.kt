package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings

import com.example.data.SettingsRepository
import com.example.data.dataStore
import com.example.ui.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class AzkarApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Generated cache from the retired local model, not user recordings or data.
            listOf("Qwen2_0.5B_Instruct.litertlm", "Qwen2_0.5B_Instruct.litertlm.copying").forEach {
                runCatching { java.io.File(filesDir, "local-ai/$it").delete() }
            }
            SettingsRepository(dataStore).reminderScheduleFlow.distinctUntilChanged().collect {
                ReminderScheduler.refresh(this@AzkarApplication)
            }
        }
        try {
            FirebaseApp.initializeApp(this)

            // Install App Check immediately after Firebase initialization and before
            // touching Firebase products (Firestore, AI Logic, etc.).
            AppCheckInstaller.install()

            // Offline cache so published content from the owner panel survives brief offline periods.
            runCatching {
                val db = FirebaseFirestore.getInstance()
                db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setPersistenceEnabled(true)
                    .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                    .build()
            }.onFailure { Log.w("AzkarApplication", "Firestore persistence setup skipped", it) }
        } catch (e: Exception) {
            Log.e("AzkarApplication", "Firebase / App Check init failed", e)
        }
    }
}
