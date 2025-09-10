package com.example.testuiflow.room

import com.example.testuiflow.model.ProxyProfile
import com.example.testuiflow.model.TestState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomProxyRepository(
    private val dao: ProxyDao,
) : ProxyRepository {


    override val profiles: Flow<List<ProxyProfile>> = dao.observeAll().map { it.map { e -> e.toModel() } }


    override val appliedActiveId: Flow<String?> = dao.observeAppliedId()


    override suspend fun getById(id: String): ProxyProfile? = dao.getById(id)?.toModel()


    override suspend fun add(profile: ProxyProfile) { dao.upsert(profile.toEntity()) }


    override suspend fun update(profile: ProxyProfile) { dao.upsert(profile.toEntity()) }


    override suspend fun delete(id: String) {
        dao.getById(id)?.let { dao.delete(it) }
    }


    override suspend fun toggleEnabled(id: String, enabled: Boolean) {
        dao.setEnabled(id, enabled)
    }


    override suspend fun applyActive(targetId: String): Result<Unit> = try {
        dao.setActiveExclusive(targetId)
        Result.success(Unit)
    } catch (t: Throwable) {
        Result.failure(t)
    }


    override fun testConnection(profile: ProxyProfile): Flow<TestState> = kotlinx.coroutines.flow.flow {
        emit(TestState.Loading)
        val start = System.currentTimeMillis()
        delay(400)
        if (profile.domain.isBlank() || profile.port !in 1..65535 || profile.domain.contains("fail", true)) {
            emit(TestState.Error("Unable to reach proxy or invalid settings"))
        } else {
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(80)
            emit(TestState.Success(latency))
        }
    }
}


private fun ProxyEntity.toModel() = ProxyProfile(
    id = id,
    name = name,
    domain = domain,
    port = port,
    authType = authType,
    username = username,
    password = password,
    enabled = enabled,
    isActive = isActive,
)


private fun ProxyProfile.toEntity() = ProxyEntity(
    id = id,
    name = name,
    domain = domain,
    port = port,
    authType = authType,
    username = username,
    password = password,
    enabled = enabled,
    isActive = isActive,
)