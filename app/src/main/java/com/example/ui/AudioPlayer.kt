package com.example.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Audio playback for Baqiyat:
 * - prefers a supplied HTTPS recording when one exists,
 * - caches recordings inside app-private storage for offline playback,
 * - keeps Arabic Text-to-Speech as the offline fallback.
 *
 * Recording URLs are content metadata, not bundled API credentials.
 */
class AudioPlayer(context: Context, enableTts: Boolean = false) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile private var isInitialized = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private val _speechReady = MutableStateFlow(false)
    val speechReady: StateFlow<Boolean> = _speechReady.asStateFlow()
    private val _voiceName = MutableStateFlow<String?>(null)
    val voiceName: StateFlow<String?> = _voiceName.asStateFlow()
    private val _narrationStatus = MutableStateFlow<String?>(null)
    val narrationStatus: StateFlow<String?> = _narrationStatus.asStateFlow()
    private data class NetworkSynthesis(val id: String, val partial: File, val destination: File,
        val text: String, val repetitions: Int, val rate: Float, val completion: (() -> Unit)?)
    private var networkSynthesis: NetworkSynthesis? = null
    private var localVoice: Voice? = null
    private var onlineVoice: Voice? = null
    private val activeUtterances = ConcurrentHashMap.newKeySet<String>()
    private var speechRate = DEFAULT_TTS_RATE

    private var mediaPlayer: MediaPlayer? = null
    private var mediaGeneration = 0
    private var recordingRepeatsRemaining = 0
    private var recordingCompletion: (() -> Unit)? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val continuations = ConcurrentHashMap<String, CancellableContinuation<Boolean>>()
    private val ttsRemaining = AtomicInteger(0)
    private var ttsSequenceCompletion: (() -> Unit)? = null

    private val audioCacheDirectory = File(appContext.filesDir, "reciter-audio")
    private val syntheticDirectory = File(appContext.noBackupFilesDir, "synthetic-narration")
    private val synthesisTimeout = Runnable { networkSynthesis?.let { completeNetworkSynthesis(it.id, false) } }

    init {
        if (enableTts) tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        mainHandler.post { finishInitialization(status) }
    }

    private fun finishInitialization(status: Int) {
        if (tts == null) return
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "TTS initialization failed with status=$status")
            return
        }

        val engine = tts ?: return
        val result = engine.setLanguage(Locale.forLanguageTag("ar"))
        selectArabicVoice(engine)
        if ((result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) &&
            localVoice == null && onlineVoice == null) {
            Log.w(TAG, "Arabic TTS is unavailable on this device")
            return
        }

        engine.setSpeechRate(speechRate)
        engine.setPitch(1.0f)
        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    if (utteranceId != null && activeUtterances.contains(utteranceId)) _isPlaying.value = true
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post { handleUtterance(utteranceId, true) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post { handleUtterance(utteranceId, false) }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    mainHandler.post { handleUtterance(utteranceId, false) }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    mainHandler.post { handleUtterance(utteranceId, false) }
                }
            }
        )
        isInitialized = true
        _speechReady.value = true
        Log.d(TAG, "Arabic TTS fallback is ready")
    }

    private fun selectArabicVoice(engine: TextToSpeech) {
        val voices = engine.voices.orEmpty()
            .filter { it.locale.language.equals("ar", ignoreCase = true) }
            .sortedWith(compareByDescending<Voice> { it.quality }
                .thenBy { if (it.locale == Locale("ar", "SA")) 0 else 1 }
                .thenBy { it.latency })
        localVoice = voices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: engine.voice?.takeIf { it.locale.language == "ar" && !it.isNetworkConnectionRequired }
        onlineVoice = voices.firstOrNull { it.isNetworkConnectionRequired }
        selectLocalVoice(engine)
    }

    private fun selectLocalVoice(engine: TextToSpeech): Boolean {
        val voice = localVoice ?: return false
        return runCatching {
            if (engine.setVoice(voice) != TextToSpeech.SUCCESS) return false
            _voiceName.value = voice.locale.getDisplayName(Locale("ar")) + " — دون إنترنت"
            true
        }.getOrDefault(false)
    }

    private fun bundledPath(text: String) = "narrator/${NarrationText.bundledKey(text)}.mp3"

    private fun humanPath(text: String) = "human-narrator/${NarrationText.bundledKey(text)}.m4a"

    private val humanReciters by lazy {
        runCatching {
            appContext.assets.open("human-narrator/reciters.json").bufferedReader().use {
                JSONObject(it.readText())
            }
        }.getOrElse { JSONObject() }
    }

    fun humanNarratorName(text: String): String? =
        if (hasHumanNarration(text)) humanReciters.optString(NarrationText.bundledKey(text))
            .takeIf { it.isNotBlank() } ?: "تسجيل بشري" else null

    fun hasHumanNarration(text: String): Boolean =
        runCatching { appContext.assets.openFd(humanPath(text)).use { it.length > 0 } }.getOrDefault(false)

    fun hasBundledNarration(text: String): Boolean =
        runCatching { appContext.assets.openFd(bundledPath(text)).use { it.length > 0 } }.getOrDefault(false)

    /** The public catalog never falls back to synthetic or unrelated chapter audio. */
    fun playHumanNarration(text: String, times: Int, rate: Float, onCompletion: (() -> Unit)? = null, onRepetition: (() -> Unit)? = null) {
        if (!hasHumanNarration(text)) {
            stop()
            _narrationStatus.value = null
            _error.value = "لا يوجد تسجيل بشري معتمد لهذا النص."
            return
        }
        playSource(humanPath(text), rate, times, onCompletion, bundled = true, onRepetition = onRepetition)
        _narrationStatus.value = "${humanNarratorName(text) ?: "تسجيل بشري"} — تسجيل محفوظ"
    }

    /** Religious content must not silently fall back to an arbitrary device voice. */
    fun playFixedNarration(text: String, times: Int, rate: Float, onCompletion: (() -> Unit)? = null) {
        if (hasHumanNarration(text)) {
            playSource(humanPath(text), rate, times, onCompletion, bundled = true)
            _narrationStatus.value = "${humanNarratorName(text) ?: "تسجيل بشري"} — تسجيل محفوظ"
            return
        }
        if (!hasBundledNarration(text)) {
            stop()
            _narrationStatus.value = null
            _error.value = "لم يعتمد التسجيل الرجالي لهذا النص بعد. استخدم التسجيل البشري إن توفر."
            return
        }
        playSource(bundledPath(text), rate, times, onCompletion, bundled = true)
        _narrationStatus.value = "راوٍ رجالي مولّد مسبقًا — محفوظ داخل التطبيق"
    }

    /** Opt-in network TTS rendered once to an app-private WAV; subsequent plays use that file. */
    fun playNarration(text: String, times: Int, rate: Float, online: Boolean,
                      onCompletion: (() -> Unit)? = null) {
        val clean = cleanForSpeech(text)
        if (clean.isBlank() || times < 1) return
        if (!online) {
            _narrationStatus.value = null
            playLoop(text, times, rate, onCompletion)
            return
        }
        stop()
        _error.value = null
        val destination = File(syntheticDirectory, NarrationText.cacheKey(clean) + ".wav")
        if (validGeneratedFile(destination)) {
            destination.setLastModified(System.currentTimeMillis())
            _narrationStatus.value = "صوت آلي محفوظ — دون إنترنت"
            playSource(destination.absolutePath, rate, times, onCompletion)
            return
        }
        val engine = tts
        val voice = onlineVoice
        if (!isInitialized || engine == null || voice == null ||
            clean.length > TextToSpeech.getMaxSpeechInputLength() ||
            (!syntheticDirectory.isDirectory && !syntheticDirectory.mkdirs())) {
            fallbackNarration(text, times, rate, onCompletion)
            return
        }
        val id = UUID.randomUUID().toString()
        val partial = File(syntheticDirectory, "$id.part")
        networkSynthesis = NetworkSynthesis(id, partial, destination, text, times, rate, onCompletion)
        _isPlaying.value = true
        _narrationStatus.value = "جارٍ توليد الصوت عبر الإنترنت وحفظه…"
        val result = runCatching {
            if (engine.setVoice(voice) != TextToSpeech.SUCCESS) TextToSpeech.ERROR
            else {
                _voiceName.value = voice.locale.getDisplayName(Locale("ar")) + " — عبر الإنترنت"
                engine.setSpeechRate(1f)
                engine.synthesizeToFile(clean, android.os.Bundle(), partial, id)
            }
        }.getOrDefault(TextToSpeech.ERROR)
        if (result != TextToSpeech.SUCCESS) completeNetworkSynthesis(id, false)
        else mainHandler.postDelayed(synthesisTimeout, 30_000L)
    }

    private fun validGeneratedFile(file: File): Boolean {
        if (!file.isFile || file.length() <= 44L || file.length() > MAX_RECORDING_BYTES) return false
        return runCatching {
            java.io.RandomAccessFile(file, "r").use { input ->
                input.readInt() == 0x52494646 && run {
                    input.seek(8)
                    input.readInt() == 0x57415645
                }
            }
        }.getOrDefault(false)
    }

    private fun handleUtterance(id: String?, success: Boolean) {
        if (id != null && id == networkSynthesis?.id) completeNetworkSynthesis(id, success)
        else finishTtsUtterance(id, success)
    }

    private fun completeNetworkSynthesis(id: String, success: Boolean) {
        val pending = networkSynthesis?.takeIf { it.id == id } ?: return
        networkSynthesis = null
        mainHandler.removeCallbacks(synthesisTimeout)
        if (!success) runCatching { tts?.stop() }
        if (pending.destination.exists() && !validGeneratedFile(pending.destination)) pending.destination.delete()
        val saved = success && validGeneratedFile(pending.partial) &&
            (validGeneratedFile(pending.destination) || pending.partial.renameTo(pending.destination))
        pending.partial.delete()
        tts?.let { selectLocalVoice(it) }
        if (saved) {
            trimGeneratedCache(pending.destination)
            _narrationStatus.value = "تم حفظ الصوت الآلي للاستماع دون إنترنت"
            playSource(pending.destination.absolutePath, pending.rate, pending.repetitions, pending.completion)
        } else {
            fallbackNarration(pending.text, pending.repetitions, pending.rate, pending.completion)
        }
    }

    private fun trimGeneratedCache(keep: File) {
        val files = syntheticDirectory.listFiles()?.filter { it.extension == "wav" }
            ?.sortedBy { it.lastModified() }.orEmpty()
        var bytes = files.sumOf { it.length() }
        for (file in files) {
            if (bytes <= 64L * 1024 * 1024) break
            if (file != keep) {
                val size = file.length()
                if (file.delete()) bytes -= size
            }
        }
    }

    private fun fallbackNarration(text: String, times: Int, rate: Float, completion: (() -> Unit)?) {
        _narrationStatus.value = "الصوت الشبكي غير متاح؛ محاولة النطق المحلي"
        playLoop(text, times, rate, completion)
    }

    /** Plays a verified HTTPS recording; downloaded copies are preferred when present. */
    fun playRecording(
        url: String,
        speed: Float = 1.0f,
        repetitions: Int = 1,
        onCompletion: (() -> Unit)? = null
    ) {
        if (!isHttpsUrl(url)) {
            _error.value = "رابط التسجيل غير صالح."
            Log.w(TAG, "Refusing a non-HTTPS recording URL")
            return
        }

        _narrationStatus.value = null
        val cachedFile = cacheFileFor(url).takeIf { it.isFile && it.length() > 0L }
        playSource(cachedFile?.absolutePath ?: url.trim(), speed, repetitions, onCompletion)
    }

    private fun playSource(source: String, speed: Float, repetitions: Int, onCompletion: (() -> Unit)?, bundled: Boolean = false, onRepetition: (() -> Unit)? = null) {
        stop()
        _error.value = null
        _isPlaying.value = true
        val generation = mediaGeneration
        recordingRepeatsRemaining = repetitions.coerceIn(1, MAX_REPETITIONS)
        recordingCompletion = onCompletion
        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            if (bundled) {
                appContext.assets.openFd(source).use { descriptor ->
                    player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                }
            } else player.setDataSource(source)
            player.setOnPreparedListener { prepared ->
                if (generation != mediaGeneration || mediaPlayer !== prepared) {
                    runCatching { prepared.release() }
                    return@setOnPreparedListener
                }
                runCatching {
                    prepared.setPlaybackParams(
                        prepared.playbackParams.setSpeed(speed.coerceIn(MIN_RECORDING_RATE, MAX_RECORDING_RATE))
                    )
                }.onFailure { Log.w(TAG, "Recording speed control is unavailable", it) }
                _isPlaying.value = true
                runCatching { prepared.start() }.onFailure { finishRecording(generation, prepared, false) }
            }
            player.setOnCompletionListener { completed ->
                if (generation != mediaGeneration || mediaPlayer !== completed) return@setOnCompletionListener
                onRepetition?.invoke()
                if (generation != mediaGeneration || mediaPlayer !== completed) return@setOnCompletionListener
                if (recordingRepeatsRemaining > 1) {
                    recordingRepeatsRemaining--
                    runCatching {
                        completed.seekTo(0)
                        completed.start()
                    }.onFailure { finishRecording(generation, completed, false) }
                } else {
                    finishRecording(generation, completed)
                }
            }
            player.setOnErrorListener { failed, what, extra ->
                Log.w(TAG, "Recording playback failed (what=$what, extra=$extra)")
                finishRecording(generation, failed, false)
                true
            }
            player.prepareAsync()
        } catch (error: Exception) {
            Log.e(TAG, "Unable to start recording playback", error)
            finishRecording(generation, player, false)
        }
    }

    private fun finishRecording(generation: Int, player: MediaPlayer, success: Boolean = true) {
        if (generation != mediaGeneration) {
            runCatching { player.release() }
            return
        }
        _isPlaying.value = false
        recordingRepeatsRemaining = 0
        if (mediaPlayer === player) mediaPlayer = null
        runCatching { player.setOnCompletionListener(null) }
        runCatching { player.setOnErrorListener(null) }
        runCatching { player.release() }
        val callback = recordingCompletion
        recordingCompletion = null
        if (success) callback?.invoke() else _error.value = "تعذر تشغيل التسجيل. تحقق من الاتصال أو أعد تنزيل الصوت."
    }

    /**
     * Downloads an HTTPS recording into app-private storage. A completed file is moved
     * into place atomically; partial downloads are never treated as an offline copy.
     */
    suspend fun downloadRecording(url: String): Boolean = withContext(Dispatchers.IO) {
        if (!isHttpsUrl(url)) return@withContext false

        val destination = cacheFileFor(url)
        if (destination.isFile && destination.length() > 0L) return@withContext true
        if (!audioCacheDirectory.exists() && !audioCacheDirectory.mkdirs()) return@withContext false

        val temporary = File(audioCacheDirectory, destination.name + ".${UUID.randomUUID()}.part")
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url.trim()).openConnection() as? HttpURLConnection)
                ?: return@withContext false
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "Baqiyat/1.0")
            connection.connect()

            if (connection.responseCode !in 200..299 ||
                !connection.url.protocol.equals("https", ignoreCase = true)
            ) return@withContext false

            if (connection.contentLengthLong > MAX_RECORDING_BYTES) return@withContext false

            var downloaded = 0L
            connection.inputStream.buffered().use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        downloaded += count
                        if (downloaded > MAX_RECORDING_BYTES) {
                            throw IOException("Recording exceeds the configured download limit")
                        }
                        output.write(buffer, 0, count)
                    }
                }
            }
            if (downloaded == 0L) return@withContext false

            if (destination.exists()) destination.delete()
            if (!temporary.renameTo(destination)) {
                temporary.copyTo(destination, overwrite = true)
                temporary.delete()
            }
            destination.isFile && destination.length() > 0L
        } catch (error: Exception) {
            Log.w(TAG, "Recording download failed", error)
            false
        } finally {
            connection?.disconnect()
            if (temporary.exists()) temporary.delete()
        }
    }

    fun hasCachedRecording(url: String): Boolean {
        val file = cacheFileFor(url)
        return isHttpsUrl(url) && file.isFile && file.length() > 0L
    }

    private fun cacheFileFor(url: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(url.trim().toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
        return File(audioCacheDirectory, "$digest.mp3")
    }

    private fun isHttpsUrl(url: String): Boolean =
        url.trim().startsWith("https://", ignoreCase = true)

    suspend fun playAndWait(text: String, rate: Float = speechRate): Boolean =
        suspendCancellableCoroutine { continuation ->
            stop()
            if (!isInitialized) {
                continuation.resume(false) { _, _, _ -> }
                return@suspendCancellableCoroutine
            }

            val clean = cleanForSpeech(text)
            if (clean.isBlank()) {
                continuation.resume(false) { _, _, _ -> }
                return@suspendCancellableCoroutine
            }

            val engine = tts
            if (engine == null || !selectLocalVoice(engine)) {
                continuation.resume(false) { _, _, _ -> }
                return@suspendCancellableCoroutine
            }
            setSpeechRate(rate)
            val id = UUID.randomUUID().toString()
            continuations[id] = continuation
            activeUtterances.add(id)
            ttsRemaining.set(1)
            _isPlaying.value = true

            val result = tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
            if (result != TextToSpeech.SUCCESS) {
                continuations.remove(id)
                activeUtterances.remove(id)
                ttsRemaining.set(0)
                continuation.resume(false) { _, _, _ -> }
                _isPlaying.value = false
            }
            continuation.invokeOnCancellation {
                mainHandler.post {
                    if (activeUtterances.contains(id)) stop()
                }
            }
        }

    fun playLoop(
        text: String,
        times: Int,
        rate: Float = speechRate,
        onCompletion: (() -> Unit)? = null
    ) {
        if (!isInitialized) {
            _error.value = "الصوت العربي غير جاهز. تحقق من محرك النطق وإعدادات اللغة."
            return
        }
        if (times < 1) return
        val clean = cleanForSpeech(text)
        if (clean.isBlank()) return

        stop()
        _error.value = null
        val engine = tts
        if (engine == null || !selectLocalVoice(engine)) {
            _error.value = "لا يوجد صوت عربي محلي. ثبّت صوتاً عربياً أو فعّل الصوت عبر الإنترنت."
            return
        }
        setSpeechRate(rate)
        val count = times.coerceIn(1, MAX_REPETITIONS)
        ttsRemaining.set(count)
        ttsSequenceCompletion = onCompletion
        _isPlaying.value = true

        repeat(count) { index ->
            val id = UUID.randomUUID().toString()
            activeUtterances.add(id)
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val result = tts?.speak(clean, queueMode, null, id)
            if (result != TextToSpeech.SUCCESS) {
                Log.w(TAG, "TTS rejected an utterance")
                stop()
                _error.value = "تعذر نطق النص العربي."
                return
            }
        }
    }

    private fun finishTtsUtterance(id: String?, success: Boolean) {
        if (id == null || !activeUtterances.remove(id)) return
        continuations.remove(id)?.let { if (it.isActive) it.resume(success) { _, _, _ -> } }
        if (!success) {
            stop()
            _error.value = "توقف محرك النطق قبل إكمال القراءة."
            return
        }
        val remaining = ttsRemaining.updateAndGet { current -> if (current > 0) current - 1 else 0 }
        if (remaining == 0) {
            _isPlaying.value = false
            val callback = ttsSequenceCompletion
            ttsSequenceCompletion = null
            callback?.invoke()
        }
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(MIN_TTS_RATE, MAX_TTS_RATE)
        if (isInitialized) tts?.setSpeechRate(speechRate)
    }

    fun stop() {
        mediaGeneration++
        mainHandler.removeCallbacks(synthesisTimeout)
        val pending = networkSynthesis
        networkSynthesis = null
        if (pending != null) {
            runCatching { tts?.stop() }
            pending.partial.delete()
            tts?.let { selectLocalVoice(it) }
        }
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching { player.setOnCompletionListener(null) }
            runCatching { player.setOnErrorListener(null) }
            runCatching { player.stop() }
            runCatching { player.release() }
        }
        recordingRepeatsRemaining = 0
        recordingCompletion = null

        activeUtterances.clear()
        if (isInitialized) runCatching { tts?.stop() }
        continuations.values.forEach { continuation ->
            if (continuation.isActive) continuation.resume(false) { _, _, _ -> }
        }
        continuations.clear()
        ttsRemaining.set(0)
        ttsSequenceCompletion = null
        _isPlaying.value = false
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
        _speechReady.value = false
        _voiceName.value = null
    }

    private fun cleanForSpeech(text: String): String = NarrationText.prepare(text)

    private companion object {
        const val TAG = "AudioPlayer"
        const val DEFAULT_TTS_RATE = 0.75f
        const val MIN_TTS_RATE = 0.5f
        const val MAX_TTS_RATE = 1.5f
        const val MIN_RECORDING_RATE = 0.75f
        const val MAX_RECORDING_RATE = 1.25f
        const val MAX_REPETITIONS = 100
        const val MAX_RECORDING_BYTES = 50L * 1024L * 1024L
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
    }
}
