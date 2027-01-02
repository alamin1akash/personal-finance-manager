package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.RealWeatherData
import com.example.util.WeatherKind
import com.example.util.WeatherManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeatherAndTimeTest {

    @Test
    fun parseOpenMeteoJson_extractsRealTemperatureAndCondition() {
        val json = """
            {
              "latitude": 23.81,
              "longitude": 90.41,
              "current": {
                "time": "2027-01-01T15:00",
                "temperature_2m": 28.6,
                "weather_code": 2,
                "is_day": 1
              }
            }
        """.trimIndent()

        val parsed = WeatherManager.parseOpenMeteoJson(
            jsonText = json,
            city = "Dhaka",
            fetchedAtMillis = 1_700_000_000_000L
        )
        assertNotNull(parsed)
        assertEquals(28.6, parsed!!.temperatureCelsius, 0.001)
        assertEquals(WeatherKind.PARTLY_CLOUDY, parsed.kind)
        assertEquals("Dhaka", parsed.city)
        assertTrue(parsed.isDay)
        assertEquals("29°C", WeatherManager.formatTemperature(parsed.temperatureCelsius, isBn = false))
        assertEquals("২৯°C", WeatherManager.formatTemperature(parsed.temperatureCelsius, isBn = true))
    }

    @Test
    fun parseOpenMeteoJson_rejectsMalformedOrMissingCurrentPayload() {
        assertNull(WeatherManager.parseOpenMeteoJson("{}", city = "Dhaka"))
        assertNull(WeatherManager.parseOpenMeteoJson("""{"current":{"weather_code":1}}"""))
        assertNull(WeatherManager.parseOpenMeteoJson("not-json"))
    }

    @Test
    fun parseIpGeoPayloads_handlesValidAndErrorResponses() {
        val ipWhoIsValid = """{"success":true,"latitude":23.777,"longitude":90.399,"city":"Dhaka"}"""
        val geo1 = WeatherManager.parseIpWhoIsJson(ipWhoIsValid)
        assertNotNull(geo1)
        assertEquals(23.777, geo1!!.latitude, 0.0001)
        assertEquals("Dhaka", geo1.city)

        val ipWhoIsFail = """{"success":false,"message":"reserved range"}"""
        assertNull(WeatherManager.parseIpWhoIsJson(ipWhoIsFail))

        val ipApiValid = """{"latitude":22.3569,"longitude":91.7832,"city":"Chattogram"}"""
        val geo2 = WeatherManager.parseIpApiJson(ipApiValid)
        assertNotNull(geo2)
        assertEquals("Chattogram", geo2!!.city)

        val ipApiFail = """{"error":true,"reason":"RateLimited"}"""
        assertNull(WeatherManager.parseIpApiJson(ipApiFail))
    }

    @Test
    fun formatCurrentTime_formatsEnglishAndBengaliCorrectly() {
        val cal = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 1, 16, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val en = WeatherManager.formatCurrentTime(cal.timeInMillis, isBn = false)
        val bn = WeatherManager.formatCurrentTime(cal.timeInMillis, isBn = true)
        assertEquals("4:05 PM", en)
        assertEquals("৪:০৫ PM", bn)
    }

    @Test
    fun mapWmoWeatherCode_coversDayNightAndStormStates() {
        val clearDay = WeatherManager.mapWmoWeatherCode(0, isDay = true)
        val clearNight = WeatherManager.mapWmoWeatherCode(0, isDay = false)
        val storm = WeatherManager.mapWmoWeatherCode(95, isDay = true)

        assertEquals(WeatherKind.SUNNY, clearDay.first)
        assertEquals(WeatherKind.CLEAR_NIGHT, clearNight.first)
        assertEquals(WeatherKind.STORM, storm.first)
        assertFalse(clearDay.third.isBlank())
    }

    @Test
    fun weatherCache_persistsWithinTtlAndExpiresAfterTtl() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fetchedAt = 1_800_000_000_000L
        val sample = RealWeatherData(
            temperatureCelsius = 31.2,
            weatherCode = 0,
            isDay = true,
            kind = WeatherKind.SUNNY,
            conditionEn = "Clear",
            conditionBn = "পরিষ্কার",
            city = "Dhaka",
            fetchedAtMillis = fetchedAt
        )
        WeatherManager.saveCachedWeather(context, sample)

        val fresh = WeatherManager.readCachedWeather(context, nowMillis = fetchedAt + 60_000L)
        assertNotNull(fresh)
        assertEquals("Dhaka", fresh!!.city)
        assertEquals(31.2f.toDouble(), fresh.temperatureCelsius, 0.05)

        val expired = WeatherManager.readCachedWeather(
            context,
            nowMillis = fetchedAt + WeatherManager.CACHE_TTL_MS + 1_000L
        )
        assertNull(expired)
    }
}
