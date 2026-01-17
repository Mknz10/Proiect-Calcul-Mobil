package com.example.proiectcalculmobil.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proiectcalculmobil.R
import com.example.proiectcalculmobil.data.WeatherDatabase
import com.example.proiectcalculmobil.data.WeatherEntity
import com.example.proiectcalculmobil.model.LocationData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LocationAdapter(
    val locations: MutableList<LocationData>,
    val onDeleteClick: (LocationData) -> Unit,
    private val onClick: (LocationData) -> Unit
) : RecyclerView.Adapter<LocationAdapter.LocationViewHolder>() {

    inner class LocationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvLocationName: TextView = itemView.findViewById(R.id.tvLocationName)
        val tvTemperature: TextView = itemView.findViewById(R.id.tvTemperature)
        val btnDelete: Button = itemView.findViewById(R.id.btnDelete)
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LocationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_location, parent, false)
        return LocationViewHolder(view)
    }

    override fun onBindViewHolder(holder: LocationViewHolder, position: Int) {
        val location = locations[position]

        // Afișăm oraș și temperatură
        holder.tvLocationName.text = location.city
        holder.tvTemperature.text = "Temperature: ${location.temperature}°C, Wind: ${location.wind} km/h"

        // Delete button
        holder.btnDelete.setOnClickListener {
            onDeleteClick(locations[position])
        }

        // CLICK pe item → deschide forecast
        holder.itemView.setOnClickListener {
            onClick(location)
        }
    }

    override fun getItemCount(): Int = locations.size

}
