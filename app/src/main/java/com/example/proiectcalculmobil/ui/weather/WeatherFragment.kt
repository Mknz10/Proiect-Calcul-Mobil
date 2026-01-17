package com.example.proiectcalculmobil.ui.weather

import android.location.Geocoder
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.proiectcalculmobil.R
import com.example.proiectcalculmobil.data.WeatherDatabase
import com.example.proiectcalculmobil.data.WeatherEntity
import com.example.proiectcalculmobil.data.network.RetrofitClient
import com.example.proiectcalculmobil.model.LocationData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class WeatherFragment : Fragment() {

    private lateinit var tvWeatherInfo: TextView
    private lateinit var tvTempWind: TextView // This was unused, can be removed if not needed

    private var location: LocationData? = null

    companion object {
        fun newInstance(location: LocationData) = WeatherFragment().apply {
            arguments = Bundle().apply {
                putDouble("lat", location.latitude)
                putDouble("lon", location.longitude)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_weather, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tvWeatherInfo = view.findViewById(R.id.tvWeatherInfo)

        val lat = arguments?.getDouble("lat")
        val lon = arguments?.getDouble("lon")

        if (lat != null && lon != null) {
            location = LocationData(
                city = "Loading...",
                temperature = 0.0,
                latitude = lat,
                longitude = lon
            )
            fetchWeather(lat, lon)
        }
    }

    private fun fetchWeather(lat: Double, lon: Double) {
        tvWeatherInfo.text = "Loading weather..."

        lifecycleScope.launch {
            try {
                val (city, temp, wind) = withContext(Dispatchers.IO) {
                    val cityName = getCityName(lat, lon)

                    val response = RetrofitClient.instance.getCurrentWeather(lat, lon)
                    if (response.isSuccessful && response.body() != null) {
                        val weatherData = response.body()!!
                        val temperature = weatherData.currentWeather.temperature
                        val windSpeed = weatherData.currentWeather.windspeed

                        // --- FIX IS HERE ---
                        val entity = WeatherEntity(
                            latitude = lat,
                            longitude = lon,
                            city = cityName,
                            temperature = temperature,
                            wind = windSpeed, // Pass the wind speed to the entity
                            lastUpdated = System.currentTimeMillis()
                        )
                        val db = WeatherDatabase.getDatabase(requireContext())
                        db.weatherDao().insert(entity)

                        Triple(cityName, temperature, windSpeed)
                    } else {
                        throw Exception("Failed to fetch weather: ${response.message()}")
                    }
                }

                tvWeatherInfo.text = "$city:\nTemperature: $temp°C\nWind: $wind km/h"

            } catch (e: Exception) {
                e.printStackTrace()
                tvWeatherInfo.text = "Weather not available"
            }
        }
    }

    private fun getCityName(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(requireContext(), Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            if (!addresses.isNullOrEmpty()) {
                val city = addresses[0].locality ?: addresses[0].subAdminArea ?: "Unknown city"
                val country = addresses[0].countryName ?: "Unknown country"
                "$city, $country"
            } else {
                "Unknown location"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            "Unknown location"
        }
    }
}
