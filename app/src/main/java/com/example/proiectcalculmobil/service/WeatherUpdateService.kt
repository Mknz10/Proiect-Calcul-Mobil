package com.example.proiectcalculmobil.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.proiectcalculmobil.data.WeatherDatabase
import com.example.proiectcalculmobil.data.WeatherEntity
import com.example.proiectcalculmobil.model.LocationData
import kotlinx.coroutines.*

class WeatherUpdateService : Service() {

    companion object {
        // Variabilă statică care verifică dacă service-ul rulează deja
        var isRunning = false
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: WeatherDatabase

    override fun onCreate() {
        super.onCreate()

        // Dacă rulează deja, oprește instanța nouă
        if (isRunning) {
            stopSelf()
            return
        }
        isRunning = true

        db = WeatherDatabase.getDatabase(this)

        createNotificationChannel()
        startForeground(1, createNotification())

        startUpdatingWeather()
    }

    private fun startUpdatingWeather() {
        serviceScope.launch {
            while (true) {
                try {
                    val allWeather = db.weatherDao().getAllWeather()
                    allWeather.forEach { entity ->
                        val loc = LocationData(
                            city = entity.city,
                            temperature = entity.temperature,
                            wind = entity.wind,
                            latitude = entity.latitude,
                            longitude = entity.longitude
                        )
                        fetchWeatherAndUpdateDB(loc)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(60 * 1000) // update la 1 minut
            }
        }
    }

    private suspend fun fetchWeatherAndUpdateDB(location: LocationData) {
        try {
            val url =
                "https://api.open-meteo.com/v1/forecast?latitude=${location.latitude}&longitude=${location.longitude}&current_weather=true"
            val response = java.net.URL(url).readText()
            val json = org.json.JSONObject(response)
            val current = json.getJSONObject("current_weather")
            val temp = current.getDouble("temperature")
            val wind = current.getDouble("windspeed")

            val updatedEntity = WeatherEntity(
                latitude = location.latitude,
                longitude = location.longitude,
                city = location.city,
                temperature = temp,
                wind = wind,
                lastUpdated = System.currentTimeMillis()
            )

            db.weatherDao().insert(updatedEntity)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "weather_channel",
                "Weather Updates",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, "weather_channel")
            .setContentTitle("Weather App")
            .setContentText("Updating weather in background")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        // resetează flag-ul ca să poată fi pornit din nou
        isRunning = false
        serviceScope.cancel()
        super.onDestroy()
    }
}
