package com.example.proiectcalculmobil

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.proiectcalculmobil.adapter.LocationAdapter
import com.example.proiectcalculmobil.data.WeatherDatabase
import com.example.proiectcalculmobil.data.WeatherEntity
import com.example.proiectcalculmobil.model.LocationData
import com.example.proiectcalculmobil.service.WeatherUpdateService
import com.example.proiectcalculmobil.ui.auth.AuthActivity
import com.example.proiectcalculmobil.ui.forecast.ForecastActivity
import com.example.proiectcalculmobil.ui.map.MapActivity
import com.example.proiectcalculmobil.ui.weather.WeatherFragment
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private val locations = mutableListOf<LocationData>()
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: LocationAdapter
    private lateinit var containerWeather: FrameLayout
    private lateinit var db: WeatherDatabase
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = WeatherDatabase.getDatabase(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // UI
        containerWeather = findViewById(R.id.weatherContainer)
        recyclerView = findViewById(R.id.recyclerLocations)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = LocationAdapter(
            locations,
            onDeleteClick = { location -> deleteLocation(location) },
            onClick = { location ->
                val intent = Intent(this, ForecastActivity::class.java)
                intent.putExtra("lat", location.latitude)
                intent.putExtra("lon", location.longitude)
                intent.putExtra("city", location.city)
                startActivity(intent)
            }
        )
        recyclerView.adapter = adapter

        val btnLogout = findViewById<Button>(R.id.btnLogout)
        btnLogout.setOnClickListener {
            // 1. Logout Firebase
            FirebaseAuth.getInstance().signOut()

            // 2. Revino la ecranul de login
            val intent = Intent(this, AuthActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }


        // Buton Map
        val btnMap = findViewById<Button>(R.id.btnMap)
        btnMap.setOnClickListener {
            val intent = Intent(this, MapActivity::class.java)
            startActivityForResult(intent, 1001)
        }

        // Observă DB-ul și actualizează RecyclerView
        observeLocations()

        // Pornește service-ul de background
        val serviceIntent = Intent(this, WeatherUpdateService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)

        // Pornim actualizarea GPS curent periodic
        startUpdatingGpsLocation()
    }

    // --- OBSERVE DB ---
    private fun observeLocations() {
        lifecycleScope.launch {
            db.weatherDao().getAllWeatherFlow().collect { allWeather ->
                val updatedLocations = allWeather.map {
                    LocationData(
                        city = it.city,
                        temperature = it.temperature,
                        wind = it.wind,
                        latitude = it.latitude,
                        longitude = it.longitude
                    )
                }
                withContext(Dispatchers.Main) {
                    locations.clear()
                    locations.addAll(updatedLocations)
                    adapter.notifyDataSetChanged()
                }
            }
        }
    }

    // --- DELETE LOCATION ---
    private fun deleteLocation(location: LocationData) {
        lifecycleScope.launch(Dispatchers.IO) {
            db.weatherDao().deleteByLatLon(location.latitude, location.longitude)
        }
    }

    // --- ACTUALIZARE GPS ---
    private fun startUpdatingGpsLocation() {
        lifecycleScope.launch {
            while (true) {
                updateGpsLocationAndWeather()
                delay(60_000) // 1 minut
            }
        }
    }

    private fun updateGpsLocationAndWeather() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    val gpsLoc = LocationData(
                        city = "Current Location",
                        latitude = it.latitude,
                        longitude = it.longitude,
                        temperature = 0.0,
                        wind = 0.0
                    )

                    // Fetch temperature + wind
                    lifecycleScope.launch {
                        fetchWeatherForLocation(gpsLoc) { updatedLoc ->
                            // Update fragment UI direct
                            val fragment = WeatherFragment.newInstance(updatedLoc)
                            supportFragmentManager.beginTransaction()
                                .replace(R.id.weatherContainer, fragment, "GPS_FRAGMENT")
                                .commit()
                        }
                    }
                }
            }
        }
    }

    private fun fetchWeatherForLocation(location: LocationData, onComplete: (LocationData) -> Unit) {
        lifecycleScope.launch {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=${location.latitude}&longitude=${location.longitude}&current_weather=true"
                val response = withContext(Dispatchers.IO) { java.net.URL(url).readText() }
                val json = org.json.JSONObject(response)
                val current = json.getJSONObject("current_weather")
                val temp = current.getDouble("temperature")
                val wind = current.getDouble("windspeed")

                val updatedLoc = location.copy(
                    temperature = temp,
                    wind = wind
                )

                // Trimite datele actualizate
                onComplete(updatedLoc)

                // Dacă locația e în DB (nu GPS), salvează update-ul
                if (location.city != "Current Location") {
                    val entity = WeatherEntity(
                        latitude = updatedLoc.latitude,
                        longitude = updatedLoc.longitude,
                        city = updatedLoc.city,
                        temperature = updatedLoc.temperature,
                        wind = updatedLoc.wind,
                        lastUpdated = System.currentTimeMillis()
                    )
                    withContext(Dispatchers.IO) { db.weatherDao().insert(entity) }
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- ACTIVITY RESULT MAP ---
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        // Inside onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.pink_50));
        }

        if (requestCode == 1001 && resultCode == RESULT_OK) {
            val lat = data?.getDoubleExtra("lat", -1.0)
            val lon = data?.getDoubleExtra("lon", -1.0)
            val address = data?.getStringExtra("address") ?: "Unknown location"

            if (lat != null && lon != null && lat != -1.0 && lon != -1.0) {
                // Creează obiect fără 0.0
                val newLoc = LocationData(
                    city = address,
                    latitude = lat,
                    longitude = lon,
                    temperature = 0.0,
                    wind = 0.0
                )

                // Fetch temperature + wind înainte de a salva în DB
                fetchWeatherForLocation(newLoc) { updatedLoc ->
                    // Salvează în DB cu date reale
                    val entity = WeatherEntity(
                        latitude = updatedLoc.latitude,
                        longitude = updatedLoc.longitude,
                        city = updatedLoc.city,
                        temperature = updatedLoc.temperature,
                        wind = updatedLoc.wind,
                        lastUpdated = System.currentTimeMillis()
                    )

                    lifecycleScope.launch(Dispatchers.IO) {
                        db.weatherDao().insert(entity)
                    }
                }
            }
        }

    }
}
