package com.example.saweather.database

import androidx.room.*

@Dao
interface WeatherDao {
    @Query("SELECT * FROM cached_weather WHERE city = :city")
    suspend fun getWeather(city: String): CachedWeather?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeather(weather: CachedWeather)

    @Query("SELECT * FROM cached_weather")
    suspend fun getAllCachedWeather(): List<CachedWeather>

    @Query("DELETE FROM cached_weather WHERE city = :city")
    suspend fun deleteWeather(city: String)
}

@Dao
interface OfflineActionDao {
    @Query("SELECT * FROM offline_actions WHERE synced = 0")
    suspend fun getPendingActions(): List<OfflineAction>

    @Insert
    suspend fun insertAction(action: OfflineAction): Long

    @Query("UPDATE offline_actions SET synced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: Long)
}

@Dao
interface UserPreferenceDao {
    @Query("SELECT * FROM user_preferences WHERE `key` = :key") // ADD BACKTICKS around key
    suspend fun getPreference(key: String): UserPreference?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreference(preference: UserPreference)
}