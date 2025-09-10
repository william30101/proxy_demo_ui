package com.example.testuiflow.room

import com.example.testuiflow.model.ProxyProfile
import com.example.testuiflow.model.TestState
import kotlinx.coroutines.flow.Flow


interface ProxyRepository {
    val profiles: Flow<List<ProxyProfile>>
    val appliedActiveId: Flow<String?>


    suspend fun getById(id: String): ProxyProfile?
    suspend fun add(profile: ProxyProfile)
    suspend fun update(profile: ProxyProfile)
    suspend fun delete(id: String)
    suspend fun toggleEnabled(id: String, enabled: Boolean)
    suspend fun applyActive(targetId: String): Result<Unit>


    fun testConnection(profile: ProxyProfile): Flow<TestState>
}