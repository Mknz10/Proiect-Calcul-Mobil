package com.example.proiectcalculmobil.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_table", primaryKeys = ["latitude", "longitude"])
data class WeatherEntity(
    val latitude: Double,
    val longitude: Double,
    val city: String,
    val temperature: Double,
    val wind: Double,
    val lastUpdated: Long
)
