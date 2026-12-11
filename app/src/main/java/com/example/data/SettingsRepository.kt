package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {
    private companion object { const val MAX_SAVED_AI_AZKAR = 100 }


    private val FONT_SIZE = floatPreferencesKey("font_size")
    private val DARK_MODE = booleanPreferencesKey("dark_mode")
    private val VIBRATION = booleanPreferencesKey("vibration")
    private val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    private val HIDE_VIRTUES = booleanPreferencesKey("hide_virtues")
    private val HIDE_SOURCES = booleanPreferencesKey("hide_sources")
    private val LAST_READ_CATALOG = stringPreferencesKey("last_read_catalog")
    private val LAST_READ_CATEGORY = stringPreferencesKey("last_read_category")
    private val LAST_READ_INDEX = intPreferencesKey("last_read_index")
    private val LAST_READ_REMAINING = intPreferencesKey("last_read_remaining")
    private val AUTO_DND = booleanPreferencesKey("auto_dnd")
    private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
    private val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    private val REMIND_SABAH = booleanPreferencesKey("remind_sabah")
    private val REMIND_MASAA = booleanPreferencesKey("remind_masaa")
    private val REMIND_SLEEP = booleanPreferencesKey("remind_sleep")
    private val REMIND_FRIDAY = booleanPreferencesKey("remind_friday")
    private val REMINDER_SABAH_TIME = stringPreferencesKey("reminder_sabah_time")
    private val REMINDER_MASAA_TIME = stringPreferencesKey("reminder_masaa_time")
    private val REMINDER_SLEEP_TIME = stringPreferencesKey("reminder_sleep_time")
    private val REMINDER_FRIDAY_TIME = stringPreferencesKey("reminder_friday_time")
    private val AUTO_PLAY = booleanPreferencesKey("auto_play")
    private val ONLINE_NARRATION = booleanPreferencesKey("online_narration")
    private val AUDIO_SPEED = floatPreferencesKey("audio_speed")
    private val RECITER_ID = stringPreferencesKey("reciter_id")
    private val CUSTOM_WIRDS = stringPreferencesKey("custom_wirds")
    private val WEEKLY_GOAL = intPreferencesKey("weekly_days_goal")
    private val ACCENT = stringPreferencesKey("accent_theme")
    private val READER_FONT = stringPreferencesKey("reader_font")
    private val DAILY_GOAL = intPreferencesKey("daily_tasbeeh_goal")
    private val TASBIH_TARGET = intPreferencesKey("tasbih_target")
    private val FAVORITES = stringSetPreferencesKey("favorite_zekr_ids")
    private val MY_AZKAR = stringSetPreferencesKey("my_azkar")

    val fontSizeFlow: Flow<Float> = dataStore.data.map { it[FONT_SIZE] ?: 24f }
    val darkModeFlow: Flow<Boolean> = dataStore.data.map { it[DARK_MODE] ?: true }
    val vibrationFlow: Flow<Boolean> = dataStore.data.map { it[VIBRATION] ?: true }
    val keepScreenOnFlow: Flow<Boolean> = dataStore.data.map { it[KEEP_SCREEN_ON] ?: true }
    val autoDndFlow: Flow<Boolean> = dataStore.data.map { it[AUTO_DND] ?: false }
    val hideVirtuesFlow: Flow<Boolean> = dataStore.data.map { it[HIDE_VIRTUES] ?: false }
    val hideSourcesFlow: Flow<Boolean> = dataStore.data.map { it[HIDE_SOURCES] ?: false }
    val onboardingCompleteFlow: Flow<Boolean> = dataStore.data.map { it[ONBOARDING_COMPLETE] ?: false }
    val notificationsEnabledFlow: Flow<Boolean> = dataStore.data.map { it[NOTIFICATIONS_ENABLED] ?: true }
    val remindSabahFlow: Flow<Boolean> = dataStore.data.map { it[REMIND_SABAH] ?: true }
    val remindMasaaFlow: Flow<Boolean> = dataStore.data.map { it[REMIND_MASAA] ?: true }
    val remindSleepFlow: Flow<Boolean> = dataStore.data.map { it[REMIND_SLEEP] ?: true }
    val remindFridayFlow: Flow<Boolean> = dataStore.data.map { it[REMIND_FRIDAY] ?: false }
    val reminderSabahTimeFlow: Flow<String> = dataStore.data.map { it[REMINDER_SABAH_TIME] ?: "07:00" }
    val reminderMasaaTimeFlow: Flow<String> = dataStore.data.map { it[REMINDER_MASAA_TIME] ?: "18:00" }
    val reminderSleepTimeFlow: Flow<String> = dataStore.data.map { it[REMINDER_SLEEP_TIME] ?: "22:00" }
    val reminderFridayTimeFlow: Flow<String> = dataStore.data.map { it[REMINDER_FRIDAY_TIME] ?: "09:00" }
    val autoPlayFlow: Flow<Boolean> = dataStore.data.map { it[AUTO_PLAY] ?: false }
    val onlineNarrationFlow: Flow<Boolean> = dataStore.data.map { it[ONLINE_NARRATION] ?: false }
    val audioSpeedFlow: Flow<Float> = dataStore.data.map { it[AUDIO_SPEED] ?: 1.0f }
    val reciterIdFlow: Flow<String> = dataStore.data.map { it[RECITER_ID] ?: "mishary" }
    val customWirdsFlow: Flow<List<CustomWird>> = dataStore.data.map { CustomWirds.decode(it[CUSTOM_WIRDS]) }
    val weeklyGoalFlow: Flow<Int> = dataStore.data.map { it[WEEKLY_GOAL] ?: 5 }
    val accentFlow: Flow<String> = dataStore.data.map { it[ACCENT] ?: "gold" }
    val readerFontFlow: Flow<String> = dataStore.data.map { it[READER_FONT] ?: "amiri" }
    val dailyGoalFlow: Flow<Int> = dataStore.data.map { it[DAILY_GOAL] ?: 100 }
    val tasbihTargetFlow: Flow<Int> = dataStore.data.map { it[TASBIH_TARGET] ?: 33 }
    val favoritesFlow: Flow<Set<Int>> = dataStore.data.map { prefs ->
        prefs[FAVORITES]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
    }
    val savedAiAzkarFlow: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[MY_AZKAR].orEmpty().toList().sorted()
    }

    val lastReadCategoryFlow: Flow<String> = dataStore.data.map { if (it[LAST_READ_CATALOG] == RecordedAzkar.revision) it[LAST_READ_CATEGORY] ?: "" else "" }
    val lastReadIndexFlow: Flow<Int> = dataStore.data.map { it[LAST_READ_INDEX] ?: 0 }
    val lastReadRemainingFlow: Flow<Int> = dataStore.data.map { it[LAST_READ_REMAINING] ?: 0 }

    suspend fun saveLastReadState(category: String, index: Int, remaining: Int) {
        dataStore.edit {
            it[LAST_READ_CATALOG] = RecordedAzkar.revision
            it[LAST_READ_CATEGORY] = category
            it[LAST_READ_INDEX] = index
            it[LAST_READ_REMAINING] = remaining
        }
    }

    suspend fun clearLastReadState() {
        dataStore.edit {
            it.remove(LAST_READ_CATEGORY)
            it.remove(LAST_READ_INDEX)
            it.remove(LAST_READ_REMAINING)
        }
    }

    suspend fun setFontSize(size: Float) { dataStore.edit { it[FONT_SIZE] = size } }
    suspend fun setDarkMode(isDark: Boolean) { dataStore.edit { it[DARK_MODE] = isDark } }
    suspend fun setVibration(enabled: Boolean) { dataStore.edit { it[VIBRATION] = enabled } }
    suspend fun setKeepScreenOn(enabled: Boolean) { dataStore.edit { it[KEEP_SCREEN_ON] = enabled } }
    suspend fun setAutoDnd(enabled: Boolean) { dataStore.edit { it[AUTO_DND] = enabled } }
    suspend fun setHideVirtues(hide: Boolean) { dataStore.edit { it[HIDE_VIRTUES] = hide } }
    suspend fun setOnboardingComplete() { dataStore.edit { it[ONBOARDING_COMPLETE] = true } }
    suspend fun setHideSources(hide: Boolean) { dataStore.edit { it[HIDE_SOURCES] = hide } }
    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }
    suspend fun setReminderEnabled(category: String, enabled: Boolean) {
        val key = when (category) {
            "sabah" -> REMIND_SABAH
            "masaa" -> REMIND_MASAA
            "sleep" -> REMIND_SLEEP
            "friday" -> REMIND_FRIDAY
            else -> return
        }
        dataStore.edit { it[key] = enabled }
    }

    suspend fun setReminderTime(category: String, time: String) {
        if (!time.matches(Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$"))) return
        val parts = time.split(":")
        val normalized = "${parts[0].padStart(2, '0')}:${parts[1]}"
        val key = when (category) {
            "sabah" -> REMINDER_SABAH_TIME
            "masaa" -> REMINDER_MASAA_TIME
            "sleep" -> REMINDER_SLEEP_TIME
            "friday" -> REMINDER_FRIDAY_TIME
            else -> return
        }
        dataStore.edit { it[key] = normalized }
    }

    /** Claims one reminder category for a date, preventing repeat notifications from periodic work. */
    suspend fun claimReminderForDate(category: String, date: String): Boolean {
        if (category !in setOf("sabah", "masaa", "sleep", "friday")) return false
        var claimed = false
        val key = stringPreferencesKey("last_reminder_$category")
        dataStore.edit { prefs ->
            if (prefs[key] != date) {
                prefs[key] = date
                claimed = true
            }
        }
        return claimed
    }
    suspend fun releaseReminderForDate(category: String, date: String) {
        val key = stringPreferencesKey("last_reminder_$category")
        dataStore.edit { if (it[key] == date) it.remove(key) }
    }

    // Only reminder preferences trigger a reschedule, not every reading/progress write.
    val reminderScheduleFlow = dataStore.data.map { prefs ->
        listOf(NOTIFICATIONS_ENABLED, REMIND_SABAH, REMIND_MASAA, REMIND_SLEEP, REMIND_FRIDAY,
            REMINDER_SABAH_TIME, REMINDER_MASAA_TIME, REMINDER_SLEEP_TIME, REMINDER_FRIDAY_TIME)
            .map { key -> prefs.asMap()[key] }
    }

    suspend fun setAutoPlay(enabled: Boolean) { dataStore.edit { it[AUTO_PLAY] = enabled } }
    suspend fun setOnlineNarration(enabled: Boolean) { dataStore.edit { it[ONLINE_NARRATION] = enabled } }
    suspend fun setAudioSpeed(speed: Float) {
        val allowed = listOf(0.75f, 1.0f, 1.25f)
        val selected = allowed.minByOrNull { kotlin.math.abs(it - speed) } ?: 1.0f
        dataStore.edit { it[AUDIO_SPEED] = selected }
    }

    suspend fun setReciterId(id: String) {
        val allowed = setOf("mishary", "abdulbasit", "maher", "yasser")
        if (id !in allowed) return
        dataStore.edit { it[RECITER_ID] = id }
    }
    suspend fun saveCustomWird(wird: CustomWird) {
        dataStore.edit { prefs ->
            val current = CustomWirds.decode(prefs[CUSTOM_WIRDS])
            prefs[CUSTOM_WIRDS] = CustomWirds.encode(CustomWirds.upsert(current, wird))
        }
    }

    suspend fun deleteCustomWird(id: String) {
        dataStore.edit { prefs ->
            val current = CustomWirds.decode(prefs[CUSTOM_WIRDS])
            prefs[CUSTOM_WIRDS] = CustomWirds.encode(current.filterNot { it.id == id })
        }
    }

    suspend fun setWeeklyGoal(days: Int) { dataStore.edit { it[WEEKLY_GOAL] = days.coerceIn(1, 7) } }
    suspend fun setAccent(key: String) { dataStore.edit { it[ACCENT] = key } }
    suspend fun setReaderFont(key: String) { dataStore.edit { it[READER_FONT] = key } }
    suspend fun setDailyGoal(goal: Int) { dataStore.edit { it[DAILY_GOAL] = goal.coerceIn(10, 100_000) } }
    suspend fun setTasbihTarget(target: Int) { dataStore.edit { it[TASBIH_TARGET] = target.coerceIn(0, 100_000) } }
    suspend fun toggleFavorite(id: Int) {
        dataStore.edit { prefs ->
            val current = prefs[FAVORITES] ?: emptySet()
            val key = id.toString()
            prefs[FAVORITES] = if (key in current) current - key else current + key
        }
    }
    suspend fun saveAiZekr(text: String) {
        val clean = text.trim().take(4000)
        if (clean.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[MY_AZKAR] ?: emptySet()
            if (clean !in current) {
                val updated = (current + clean).toList().sorted().takeLast(MAX_SAVED_AI_AZKAR).toSet()
                prefs[MY_AZKAR] = updated
            }
        }
    }

    suspend fun removeAiZekr(text: String) {
        dataStore.edit { prefs ->
            prefs[MY_AZKAR] = (prefs[MY_AZKAR] ?: emptySet()) - text
        }
    }

    /** Removes all local preferences when the signed-in account is permanently deleted. */
    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}
