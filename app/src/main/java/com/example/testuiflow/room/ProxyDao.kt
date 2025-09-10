package com.example.testuiflow.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProxyDao {
    @Query("SELECT * FROM proxies ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ProxyEntity>>


    @Query("SELECT * FROM proxies WHERE id = :id")
    suspend fun getById(id: String): ProxyEntity?


    @Upsert
    suspend fun upsert(entity: ProxyEntity)


    @Delete
    suspend fun delete(entity: ProxyEntity)


    @Query("UPDATE proxies SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)


    @Query("UPDATE proxies SET isActive = 0 WHERE isActive = 1")
    suspend fun clearActive()


    @Query("UPDATE proxies SET isActive = 1 WHERE id = :id")
    suspend fun setActive(id: String)


    @Transaction
    suspend fun setActiveExclusive(id: String) {
        clearActive()
        setActive(id)
    }


    @Query("SELECT id FROM proxies WHERE isActive = 1 LIMIT 1")
    fun observeAppliedId(): Flow<String?>
}