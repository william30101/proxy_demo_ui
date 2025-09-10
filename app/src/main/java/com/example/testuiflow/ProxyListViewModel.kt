package com.example.testuiflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.testuiflow.model.ApplyState
import com.example.testuiflow.model.AuthType
import com.example.testuiflow.model.ProxyProfile
import com.example.testuiflow.model.TestState
import com.example.testuiflow.room.ProxyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class ProxyListViewModel(private val repo: ProxyRepository) : ViewModel() {
    val query = MutableStateFlow("")
    val appliedActiveId = repo.appliedActiveId
    val activeCandidateId = MutableStateFlow<String?>(null)

    constructor() : this(ServiceLocator.repo)


    val profiles: StateFlow<List<ProxyProfile>> = combine(repo.profiles, query) { list, q ->
        if (q.isBlank()) list else list.filter { it.name.contains(q, true) || it.domain.contains(q, true) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())


    val applyState = MutableStateFlow<ApplyState>(ApplyState.Idle)


    fun onRadioSelected(id: String) { activeCandidateId.value = id }
    fun onToggleEnabled(id: String, enabled: Boolean) { viewModelScope.launch { repo.toggleEnabled(id, enabled) } }
    fun delete(id: String) { viewModelScope.launch { repo.delete(id) } }
    fun duplicate(item: ProxyProfile) { viewModelScope.launch { repo.add(item.copy(id = UUID.randomUUID().toString(), name = item.name + " (copy)", isActive = false)) } }


    fun applyActive() {
        val target = activeCandidateId.value ?: return
        viewModelScope.launch {
            applyState.value = ApplyState.Loading
            val result = repo.applyActive(target)
            applyState.value = result.fold(
                onSuccess = { ApplyState.Success(target) },
                onFailure = { ApplyState.Error(it.message ?: "Apply failed") }
            )
        }
    }
}