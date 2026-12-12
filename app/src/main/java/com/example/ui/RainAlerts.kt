package com.example.ui

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.SettingsRepository
import com.example.data.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.round

data class RainArea(val name: String, val latitude: Double, val longitude: Double) {
    fun valid() = name.isNotBlank() && latitude in -90.0..90.0 && longitude in -180.0..180.0
}

/** Current liquid precipitation only; don't alert for a forecast probability or snow. */
object RainDetection {
    fun wet(rain: Double, showers: Double): Boolean =
        rain.isFinite() && showers.isFinite() && rain >= 0 && showers >= 0 && rain + showers >= 0.1

    fun shouldNotify(wasWet: Boolean, isWet: Boolean) = !wasWet && isWet
}

object RainAlerts {
    private const val PREFS = "rain_alerts"
    private const val WORK = "BaqiyatRainCheck"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun area(context: Context): RainArea? {
        val p = prefs(context)
        return RainArea(p.getString("name", "").orEmpty(),
            p.getString("lat", "")?.toDoubleOrNull() ?: return null,
            p.getString("lon", "")?.toDoubleOrNull() ?: return null).takeIf { it.valid() }
    }

    fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)
    @Synchronized
    fun setArea(context: Context, area: RainArea) {
        require(area.valid())
        val coarse = area.copy(latitude = round(area.latitude * 100) / 100, longitude = round(area.longitude * 100) / 100)
        if (RainAlerts.area(context) == coarse) return
        prefs(context).edit().putString("name", coarse.name).putString("lat", coarse.latitude.toString())
            .putString("lon", coarse.longitude.toString()).remove("wet").apply()
        if (enabled(context)) schedule(context, replace = true)
    }

    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        val active = enabled && area(context) != null
        prefs(context).edit().putBoolean("enabled", active).apply()
        if (active) schedule(context)
        else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
            prefs(context).edit().remove("wet").apply()
        }
    }

    private fun schedule(context: Context, replace: Boolean = false) {
        val request = PeriodicWorkRequestBuilder<RainWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK,
            if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP, request)
    }

    suspend fun findAreas(query: String): List<RainArea> = withContext(Dispatchers.IO) {
        val term = URLEncoder.encode(query.trim().take(80), "UTF-8")
        val response = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$term&count=7&language=ar&format=json")
        val results = response.optJSONArray("results") ?: return@withContext emptyList()
        (0 until results.length()).mapNotNull { i ->
            val item = results.optJSONObject(i) ?: return@mapNotNull null
            val name = listOf("name", "admin1", "country").map { item.optString(it) }
                .filter { it.isNotBlank() }.distinct().joinToString("، ")
            RainArea(name, item.optDouble("latitude"), item.optDouble("longitude")).takeIf { it.valid() }
        }
    }

    internal suspend fun isRaining(area: RainArea): Boolean = withContext(Dispatchers.IO) {
        val current = getJson("https://api.open-meteo.com/v1/forecast?latitude=${area.latitude}&longitude=${area.longitude}&current=rain,showers")
            .getJSONObject("current")
        val rain = current.getDouble("rain")
        val showers = current.getDouble("showers")
        require(rain.isFinite() && showers.isFinite() && rain >= 0 && showers >= 0)
        RainDetection.wet(rain, showers)
    }

    private fun getJson(url: String): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12_000
        conn.readTimeout = 12_000
        conn.instanceFollowRedirects = false
        try {
            check(conn.responseCode == 200) { "Weather service unavailable" }
            return conn.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally { conn.disconnect() }
    }

    @Synchronized
    internal fun clearWetState(context: Context, expectedArea: RainArea) {
        if (area(context) == expectedArea) prefs(context).edit().remove("wet").apply()
    }

    @Synchronized
    internal fun applyReading(context: Context, expectedArea: RainArea, wet: Boolean) {
        if (!enabled(context) || area(context) != expectedArea) return
        val p = prefs(context)
        val wasWet = p.getBoolean("wet", false)
        if (RainDetection.shouldNotify(wasWet, wet)) {
            val posted = NotificationWorker.showNotification(context,
                "مطر في منطقتك",
                "تشير بيانات الطقس إلى نزول المطر في ${expectedArea.name}. اللَّهُمَّ صَيِّبًا نَافِعًا (رواه البخاري).", 1010)
            if (!posted) return
        }
        p.edit().putBoolean("wet", wet).apply()
    }
}

class RainWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val area = RainAlerts.area(ctx) ?: return Result.success()
        val settings = SettingsRepository(ctx.dataStore)
        if (!RainAlerts.enabled(ctx) || !settings.notificationsEnabledFlow.first() ||
            !NotificationWorker.canNotify(ctx)) {
            RainAlerts.clearWetState(ctx, area)
            return Result.success()
        }
        return try {
            val raining = RainAlerts.isRaining(area)
            if (settings.notificationsEnabledFlow.first() && NotificationWorker.canNotify(ctx)) RainAlerts.applyReading(ctx, area, raining)
            else RainAlerts.clearWetState(ctx, area)
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { Result.retry() }
    }
}
