package com.example.proiectcalculmobil.ui.forecast

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proiectcalculmobil.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class ForecastActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: DailyWeatherAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forecast)

        recyclerView = findViewById(R.id.recyclerForecast)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val city = intent.getStringExtra("city") ?: "Unknown"
        val lat = intent.getDoubleExtra("lat", 0.0)
        val lon = intent.getDoubleExtra("lon", 0.0)

        fetchForecast(lat, lon, city)
    }

    private fun fetchForecast(lat: Double, lon: Double, city: String) {
        lifecycleScope.launch {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                        "&daily=temperature_2m_max,temperature_2m_min,windspeed_10m_max,precipitation_sum" +
                        "&timezone=auto"

                val response = withContext(Dispatchers.IO) { java.net.URL(url).readText() }
                val json = JSONObject(response)
                val daily = json.getJSONObject("daily")

                val dates = daily.getJSONArray("time")
                val tempsMax = daily.getJSONArray("temperature_2m_max")
                val tempsMin = daily.getJSONArray("temperature_2m_min")
                val winds = daily.getJSONArray("windspeed_10m_max")
                val precip = daily.getJSONArray("precipitation_sum")

                val forecastList = mutableListOf<DailyWeather>()
                for (i in 0 until dates.length()) {
                    forecastList.add(
                        DailyWeather(
                            date = dates.getString(i),
                            tempMax = tempsMax.getDouble(i),
                            tempMin = tempsMin.getDouble(i),
                            windSpeed = winds.getDouble(i),
                            precipitation = precip.getDouble(i)
                        )
                    )
                }

                adapter = DailyWeatherAdapter(forecastList)
                recyclerView.adapter = adapter

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
