package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WebsiteDao {
    @Query("SELECT * FROM websites ORDER BY createdAt ASC")
    fun getAllWebsites(): Flow<List<WebsiteEntity>>

    @Query("SELECT * FROM websites ORDER BY createdAt ASC")
    suspend fun getWebsitesList(): List<WebsiteEntity>

    @Query("SELECT COUNT(*) FROM websites")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWebsite(website: WebsiteEntity)

    @Query("DELETE FROM websites WHERE id = :id")
    suspend fun deleteWebsite(id: String)
}
