package com.example.proiectcalculmobil.ui.forecast

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.proiectcalculmobil.R

class DailyWeatherAdapter(private val list: List<DailyWeather>) :
    RecyclerView.Adapter<DailyWeatherAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvTemp: TextView = view.findViewById(R.id.tvTemp)
        val tvWind: TextView = view.findViewById(R.id.tvWind)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_daily_weather, parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val day = list[position]
        holder.tvDate.text = day.date
        holder.tvTemp.text = "Temp: ${day.tempMin}°C / ${day.tempMax}°C"
        holder.tvWind.text = "Wind: ${day.windSpeed} km/h, Precip: ${day.precipitation} mm"
    }

    override fun getItemCount() = list.size
}
