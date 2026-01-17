package com.example.proiectcalculmobil.data.network

import com.google.gson.annotations.SerializedName

// Clasa principală care mapează întregul răspuns JSON
data class WeatherApiResponse(
    @SerializedName("current_weather")
    val currentWeather: CurrentWeather
)

// Clasa care mapează obiectul "current_weather" din JSON
data class CurrentWeather(
    @SerializedName("temperature")
    val temperature: Double,

    @SerializedName("windspeed")
    val windspeed: Double
)
