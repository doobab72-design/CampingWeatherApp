package com.campingweather.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.campingweather.data.model.CampingSite
import kotlinx.coroutines.flow.Flow

@Dao
interface CampingSiteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sites: List<CampingSite>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(site: CampingSite)

    @Query("SELECT * FROM camping_sites WHERE name LIKE '%' || :keyword || '%' ORDER BY name ASC LIMIT 20")
    suspend fun searchByName(keyword: String): List<CampingSite>

    @Query("SELECT * FROM camping_sites WHERE id = :id")
    suspend fun findById(id: String): CampingSite?

    @Query("SELECT * FROM camping_sites ORDER BY name ASC")
    fun getAllFlow(): Flow<List<CampingSite>>

    @Query("DELETE FROM camping_sites WHERE cachedAt < :threshold")
    suspend fun deleteOldCache(threshold: Long)

    @Query("SELECT COUNT(*) FROM camping_sites")
    suspend fun count(): Int
}
