package com.example.proiectcalculmobil.ui.map

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.proiectcalculmobil.R
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import android.location.Geocoder
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MapActivity : AppCompatActivity(), OnMapReadyCallback {

    private var currentMarker: Marker? = null
    private lateinit var map: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Initializare fragment harta
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        val btnSaveLocation = findViewById<Button>(R.id.btnSaveLocation)
        btnSaveLocation.setOnClickListener {
            saveCurrentLocation()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        checkLocationPermission()

        map.setOnMapClickListener { latLng ->
            updateMarker(latLng.latitude, latLng.longitude, "Selected location")
        }

        val btnZoomIn = findViewById<Button>(R.id.btnZoomIn)
        val btnZoomOut = findViewById<Button>(R.id.btnZoomOut)

        btnZoomIn.setOnClickListener {
            map.animateCamera(CameraUpdateFactory.zoomIn())
        }

        btnZoomOut.setOnClickListener {
            map.animateCamera(CameraUpdateFactory.zoomOut())
        }

    }


    private fun checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            enableUserLocation()
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                enableUserLocation()
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    private fun enableUserLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }

        map.isMyLocationEnabled = true

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            location?.let {
                // Mută camera și adaugă marker, dar NU trimite intent și NU finish()
                updateMarker(it.latitude, it.longitude, "You are here")
            }
        }
    }



    private fun saveCurrentLocation() {
        if (currentMarker == null) {
            Toast.makeText(this, "Please select a location on the map", Toast.LENGTH_SHORT).show()
            return
        }

        val latLng = currentMarker!!.position

        getAddressAsync(latLng.latitude, latLng.longitude) { addressName ->
            val resultIntent = Intent().apply {
                putExtra("lat", latLng.latitude)
                putExtra("lon", latLng.longitude)
                putExtra("address", addressName)
            }
            setResult(RESULT_OK, resultIntent)
            finish()
        }
    }

    private fun updateMarker(lat: Double, lon: Double, title: String? = null) {
        val latLng = LatLng(lat, lon)

        // Șterge markerul anterior
        currentMarker?.remove()

        if (title != null) {
            currentMarker = map.addMarker(MarkerOptions().position(latLng).title(title))
        } else {
            getAddressAsync(lat, lon) { addressName ->
                currentMarker = map.addMarker(MarkerOptions().position(latLng).title(addressName))
            }
        }

        map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
    }

    private fun getAddressAsync(lat: Double, lon: Double, callback: (String) -> Unit) {
        lifecycleScope.launch(Dispatchers.IO) {
            val addressName = try {
                val geocoder = Geocoder(this@MapActivity, Locale.getDefault())
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                if (!addresses.isNullOrEmpty()) {
                    val city = addresses[0].locality ?: addresses[0].subAdminArea ?: ""
                    val country = addresses[0].countryName ?: ""
                    if (city.isNotEmpty()) "$city, $country" else country
                } else {
                    "Unknown location"
                }
            } catch (e: Exception) {
                "Unknown location"
            }

            // Trimite rezultatul pe thread-ul UI
            withContext(Dispatchers.Main) {
                callback(addressName)
            }
        }
    }


}
