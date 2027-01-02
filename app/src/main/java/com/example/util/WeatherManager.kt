package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class WeatherKind {
    SUNNY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    STORM,
    SNOW
}

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val city: String = ""
)

data class RealWeatherData(
    val temperatureCelsius: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val kind: WeatherKind,
    val conditionEn: String,
    val conditionBn: String,
    val city: String,
    val fetchedAtMillis: Long
)

sealed class WeatherUiState {
    data object Loading : WeatherUiState()
    data class Ready(val data: RealWeatherData) : WeatherUiState()
    data class Unavailable(
        val messageEn: String = "Weather offline",
        val messageBn: String = "আবহাওয়া অফলাইন"
    ) : WeatherUiState()
}

/**
 * Fetches live real-time weather data from Open-Meteo using either granted coarse device
 * coordinates or real IP geolocation. Never returns hardcoded or simulated weather values.
 */
object WeatherManager {
    private const val PREFS_NAME = "my_finance_weather_prefs"
    private const val KEY_TEMP_C = "cached_temp_c"
    private const val KEY_WMO_CODE = "cached_wmo_code"
    private const val KEY_IS_DAY = "cached_is_day"
    private const val KEY_CITY = "cached_city"
    private const val KEY_FETCHED_AT = "cached_fetched_at"
    const val CACHE_TTL_MS = 15 * 60 * 1000L

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun formatCurrentTime(timestampMillis: Long, isBn: Boolean): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.US)
        val formatted = sdf.format(Date(timestampMillis))
        return if (isBn) CurrencyFormatter.toBengaliDigits(formatted) else formatted
    }

    fun formatTemperature(tempCelsius: Double, isBn: Boolean): String {
        val rounded = tempCelsius.roundToInt()
        val raw = "${rounded}°C"
        return if (isBn) CurrencyFormatter.toBengaliDigits(raw) else raw
    }

    fun mapWmoWeatherCode(code: Int, isDay: Boolean): Triple<WeatherKind, String, String> {
        return when (code) {
            0 -> if (isDay) {
                Triple(WeatherKind.SUNNY, "Clear", "পরিষ্কার")
            } else {
                Triple(WeatherKind.CLEAR_NIGHT, "Clear", "পরিষ্কার")
            }
            1, 2 -> Triple(WeatherKind.PARTLY_CLOUDY, "Partly cloudy", "আংশিক মেঘলা")
            3 -> Triple(WeatherKind.CLOUDY, "Cloudy", "মেঘলা")
            45, 48 -> Triple(WeatherKind.FOG, "Fog", "কুয়াশা")
            51, 53, 55, 56, 57 -> Triple(WeatherKind.DRIZZLE, "Drizzle", "গুঁড়িগুঁড়ি বৃষ্টি")
            61, 63, 65, 66, 67, 80, 81, 82 -> Triple(WeatherKind.RAIN, "Rain", "বৃষ্টি")
            71, 73, 75, 77, 85, 86 -> Triple(WeatherKind.SNOW, "Snow", "তুষারপাত")
            95, 96, 99 -> Triple(WeatherKind.STORM, "Storm", "ঝড়বৃষ্টি")
            else -> if (isDay) {
                Triple(WeatherKind.PARTLY_CLOUDY, "Weather", "আবহাওয়া")
            } else {
                Triple(WeatherKind.CLEAR_NIGHT, "Weather", "আবহাওয়া")
            }
        }
    }

    fun parseIpWhoIsJson(jsonText: String): GeoPoint? {
        return try {
            val obj = JSONObject(jsonText)
            if (obj.has("success") && !obj.optBoolean("success", true)) return null
            if (!obj.has("latitude") || !obj.has("longitude")) return null
            val lat = obj.optDouble("latitude", Double.NaN)
            val lon = obj.optDouble("longitude", Double.NaN)
            if (!isValidCoordinate(lat, lon)) return null
            val city = obj.optString("city", "").trim()
            GeoPoint(latitude = lat, longitude = lon, city = city)
        } catch (_: Exception) {
            null
        }
    }

    fun parseIpApiJson(jsonText: String): GeoPoint? {
        return try {
            val obj = JSONObject(jsonText)
            if (obj.optBoolean("error", false)) return null
            if (!obj.has("latitude") || !obj.has("longitude")) return null
            val lat = obj.optDouble("latitude", Double.NaN)
            val lon = obj.optDouble("longitude", Double.NaN)
            if (!isValidCoordinate(lat, lon)) return null
            val city = obj.optString("city", "").trim()
            GeoPoint(latitude = lat, longitude = lon, city = city)
        } catch (_: Exception) {
            null
        }
    }

    fun parseOpenMeteoJson(
        jsonText: String,
        city: String = "",
        fetchedAtMillis: Long = System.currentTimeMillis()
    ): RealWeatherData? {
        return try {
            val root = JSONObject(jsonText)
            val current = root.optJSONObject("current") ?: return null
            if (!current.has("temperature_2m") || !current.has("weather_code")) return null
            val tempC = current.optDouble("temperature_2m", Double.NaN)
            if (tempC.isNaN() || tempC.isInfinite()) return null
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1
            val (kind, en, bn) = mapWmoWeatherCode(code, isDay)
            RealWeatherData(
                temperatureCelsius = tempC,
                weatherCode = code,
                isDay = isDay,
                kind = kind,
                conditionEn = en,
                conditionBn = bn,
                city = city.trim(),
                fetchedAtMillis = fetchedAtMillis
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidCoordinate(lat: Double, lon: Double): Boolean {
        return !lat.isNaN() && !lon.isNaN() &&
            !lat.isInfinite() && !lon.isInfinite() &&
            lat in -90.0..90.0 && lon in -180.0..180.0
    }

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun readCachedWeather(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = CACHE_TTL_MS
    ): RealWeatherData? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        if (fetchedAt <= 0L || nowMillis - fetchedAt > maxAgeMillis) return null
        if (!prefs.contains(KEY_TEMP_C)) return null
        val tempC = prefs.getFloat(KEY_TEMP_C, Float.NaN).toDouble()
        if (tempC.isNaN() || tempC.isInfinite()) return null
        val code = prefs.getInt(KEY_WMO_CODE, 0)
        val isDay = prefs.getBoolean(KEY_IS_DAY, true)
        val city = prefs.getString(KEY_CITY, "")?.trim().orEmpty()
        val (kind, en, bn) = mapWmoWeatherCode(code, isDay)
        return RealWeatherData(
            temperatureCelsius = tempC,
            weatherCode = code,
            isDay = isDay,
            kind = kind,
            conditionEn = en,
            conditionBn = bn,
            city = city,
            fetchedAtMillis = fetchedAt
        )
    }

    fun saveCachedWeather(context: Context, data: RealWeatherData) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_TEMP_C, data.temperatureCelsius.toFloat())
            .putInt(KEY_WMO_CODE, data.weatherCode)
            .putBoolean(KEY_IS_DAY, data.isDay)
            .putString(KEY_CITY, data.city)
            .putLong(KEY_FETCHED_AT, data.fetchedAtMillis)
            .apply()
    }

    suspend fun fetchCurrentWeather(
        context: Context,
        forceRefresh: Boolean = false
    ): WeatherUiState = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            readCachedWeather(context, now)?.let { cached ->
                return@withContext WeatherUiState.Ready(cached)
            }
        }

        val geo = getCoarseDeviceLocation(context) ?: fetchIpGeoPoint()
        if (geo == null) {
            return@withContext WeatherUiState.Unavailable(
                messageEn = "Weather offline",
                messageBn = "আবহাওয়া অফলাইন"
            )
        }

        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${String.format(Locale.US, "%.4f", geo.latitude)}" +
            "&longitude=${String.format(Locale.US, "%.4f", geo.longitude)}" +
            "&current=temperature_2m,weather_code,is_day" +
            "&timezone=auto"

        val weatherBody = executeGet(url)
        val parsed = weatherBody?.let {
            parseOpenMeteoJson(it, city = geo.city, fetchedAtMillis = System.currentTimeMillis())
        }
        if (parsed != null) {
            saveCachedWeather(context, parsed)
            WeatherUiState.Ready(parsed)
        } else {
            WeatherUiState.Unavailable(
                messageEn = "Weather unavailable",
                messageBn = "আবহাওয়া পাওয়া যায়নি"
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun getCoarseDeviceLocation(context: Context): GeoPoint? {
        if (!hasCoarseLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val candidate = try {
                lm.getLastKnownLocation(provider)
            } catch (_: Exception) {
                null
            }
            if (candidate != null && isValidCoordinate(candidate.latitude, candidate.longitude)) {
                if (best == null || candidate.time > best.time) {
                    best = candidate
                }
            }
        }
        val loc = best ?: return null
        val city = resolveCityName(context, loc.latitude, loc.longitude)
        return GeoPoint(latitude = loc.latitude, longitude = loc.longitude, city = city)
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double): String {
        return try {
            if (!Geocoder.isPresent()) return ""
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Avoid blocking callback complexity on API 33+; reverse geocoding is optional.
                ""
            } else {
                val results = Geocoder(context, Locale.US).getFromLocation(lat, lon, 1)
                val first = results?.firstOrNull()
                (first?.locality ?: first?.subAdminArea ?: first?.adminArea).orEmpty().trim()
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun fetchIpGeoPoint(): GeoPoint? {
        executeGet("https://ipwho.is/")?.let { body ->
            parseIpWhoIsJson(body)?.let { return it }
        }
        executeGet("https://ipapi.co/json/")?.let { body ->
            parseIpApiJson(body)?.let { return it }
        }
        return null
    }

    private fun executeGet(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "MyFinance-Android")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }
}
