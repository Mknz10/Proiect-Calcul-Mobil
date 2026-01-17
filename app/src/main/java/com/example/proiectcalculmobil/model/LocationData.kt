package com.example.proiectcalculmobil.model

data class LocationData(
    val city: String,
    val temperature: Double,
    val latitude: Double,
    val longitude: Double,
    val wind: Double = 0.0
)