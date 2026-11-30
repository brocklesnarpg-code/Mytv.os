package com.mytvhome.launcher.model

data class GeocodeResult(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

data class WeatherNow(
    val temperatureC: Double,
    val weatherCode: Int,
    val cityName: String
) {
    /** Open-Meteo WMO weather codes collapsed into a short human label. */
    fun conditionLabel(): String = when (weatherCode) {
        0 -> "Clear"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "—"
    }
}
