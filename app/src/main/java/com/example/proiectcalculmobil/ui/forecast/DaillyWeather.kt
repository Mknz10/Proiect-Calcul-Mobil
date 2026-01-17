// DailyWeather.kt
package com.example.proiectcalculmobil.ui.forecast

data class DailyWeather(
    val date: String,
    val tempMax: Double,
    val tempMin: Double,
    val windSpeed: Double,
    val precipitation: Double
)

data class WeatherForecast(
    val latitude: Double,
    val longitude: Double,
    val city: String,
    val daily: List<DailyWeather>
)
