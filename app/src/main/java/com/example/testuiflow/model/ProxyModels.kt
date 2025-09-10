package com.example.testuiflow.model

data class ProxyProfile(
    val id: String,
    val name: String,
    val domain: String,
    val port: Int,
    val authType: AuthType,
    val username: String?,
    val password: String?,
    val enabled: Boolean,
    val isActive: Boolean,
)


enum class AuthType { NONE, BASIC, DIGEST, NTLM, NEGOTIATE }


sealed interface ApplyState {
    data object Idle : ApplyState
    data object Loading : ApplyState
    data class Success(val appliedId: String) : ApplyState
    data class Error(val message: String) : ApplyState
}


sealed interface TestState {
    data object Idle : TestState
    data object Loading : TestState
    data class Success(val latencyMs: Long) : TestState
    data class Error(val message: String) : TestState
}

