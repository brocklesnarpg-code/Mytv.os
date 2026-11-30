package com.mytvhome.launcher.data

import com.mytvhome.launcher.model.GeocodeResult
import com.mytvhome.launcher.model.WeatherNow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Open-Meteo client (spec section 5) — no API key required for either the
 * geocoding or forecast endpoints.
 */
class WeatherRepository {

    suspend fun geocodeCity(query: String): GeocodeResult? = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
            val body = httpGet(url)
            val results = JSONObject(body).optJSONArray("results") ?: return@withContext null
            if (results.length() == 0) return@withContext null
            val first = results.getJSONObject(0)
            GeocodeResult(
                name = first.optString("name", query),
                latitude = first.getDouble("latitude"),
                longitude = first.getDouble("longitude")
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchCurrentWeather(lat: Double, lon: Double, cityName: String): WeatherNow? =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code"
                val body = httpGet(url)
                val current = JSONObject(body).getJSONObject("current")
                WeatherNow(
                    temperatureC = current.getDouble("temperature_2m"),
                    weatherCode = current.getInt("weather_code"),
                    cityName = cityName
                )
            } catch (e: Exception) {
                null
            }
        }

    private fun httpGet(urlStr: String): String {
        val connection = URL(urlStr).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        return try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
