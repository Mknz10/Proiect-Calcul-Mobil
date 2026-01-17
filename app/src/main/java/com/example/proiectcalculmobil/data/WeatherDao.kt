package com.example.proiectcalculmobil.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM weather_table WHERE latitude = :lat AND longitude = :lon LIMIT 1")
    suspend fun getByLatLon(lat: Double, lon: Double): WeatherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(weather: WeatherEntity)

    @Query("SELECT * FROM weather_table")
    suspend fun getAllWeather(): List<WeatherEntity>

    // Live Flow corect
    @Query("SELECT * FROM weather_table ORDER BY city ASC")
    fun getAllWeatherFlow(): Flow<List<WeatherEntity>>

    @Query("DELETE FROM weather_table WHERE latitude = :lat AND longitude = :lon")
    suspend fun deleteByLatLon(lat: Double, lon: Double)
}
