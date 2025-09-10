package com.example.testuiflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.testuiflow.model.AuthType
import com.example.testuiflow.model.ProxyProfile
import com.example.testuiflow.model.TestState
import com.example.testuiflow.room.ProxyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
class ProxyDetailViewModel(private val repo: ProxyRepository, initial: ProxyProfile? = null) : ViewModel() {
    data class Form(
        val id: String? = null,
        val name: String = "",
        val domain: String = "",
        val port: String = "8080",
        val authType: AuthType = AuthType.NONE,
        val username: String = "",
        val password: String = "",
        val enabled: Boolean = true,
        val isActive: Boolean = false,
    )


    private val _form = MutableStateFlow(
        initial?.let { f ->
            Form(
                id = f.id,
                name = f.name,
                domain = f.domain,
                port = f.port.toString(),
                authType = f.authType,
                username = f.username.orEmpty(),
                password = f.password.orEmpty(),
                enabled = f.enabled,
                isActive = f.isActive,
            )
        } ?: Form()
    )
    val form: StateFlow<Form> = _form.asStateFlow()


    private val _testState = MutableStateFlow<TestState>(TestState.Idle)
    val testState: StateFlow<TestState> = _testState.asStateFlow()


    fun update(transform: (Form) -> Form) {
        _form.value = transform(_form.value)
    }


    fun save() {
        val f = _form.value
        val portInt = f.port.toIntOrNull() ?: 0
        val model = ProxyProfile(
            id = f.id ?: UUID.randomUUID().toString(),
            name = f.name.trim(),
            domain = f.domain.trim(),
            port = portInt,
            authType = f.authType,
            username = f.username.ifBlank { null },
            password = f.password.ifBlank { null },
            enabled = f.enabled,
            isActive = f.isActive,
        )
        viewModelScope.launch { repo.update(model) }
    }


    fun delete() {
        _form.value.id?.let { id -> viewModelScope.launch { repo.delete(id) } }
    }


    fun testConnection() {
        val f = _form.value
        val portInt = f.port.toIntOrNull() ?: 0
    }
}