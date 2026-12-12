package com.example.ui

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Optional synthetic announcement only for personal reminders, never for the adhkar narrator. */
object ReminderVoice {
    suspend fun speak(context: Context, text: String) = withContext(Dispatchers.Main) {
        val audio = context.getSystemService(AudioManager::class.java)
        val notifications = context.getSystemService(NotificationManager::class.java)
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            notifications.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return@withContext
        val initialized = CompletableDeferred<Int>()
        val tts = TextToSpeech(context.applicationContext) { initialized.complete(it) }
        try {
            if (withTimeoutOrNull(4000L) { initialized.await() } != TextToSpeech.SUCCESS) return@withContext
            val voice = tts.voices?.filter { it.locale.language == "ar" && !it.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
                ?.maxByOrNull { it.quality } ?: return@withContext
            if (tts.setVoice(voice) != TextToSpeech.SUCCESS) return@withContext
            tts.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            val finished = CompletableDeferred<Unit>()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) { finished.complete(Unit) }
                @Deprecated("Deprecated in Java") override fun onError(id: String?) { finished.complete(Unit) }
            })
            if (tts.speak(text.take(180), TextToSpeech.QUEUE_FLUSH, null, "personal-reminder") == TextToSpeech.SUCCESS) {
                withTimeoutOrNull(12_000L) { finished.await() }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // The audible notification has already been posted; speech is best effort.
        } finally { tts.stop(); tts.shutdown() }
    }
}
