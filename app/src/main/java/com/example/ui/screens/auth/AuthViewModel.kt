package com.example.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN, REGISTER, RECOVER
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val username: String = "",
    val displayName: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setMode(mode: AuthMode) {
        _uiState.value = _uiState.value.copy(
            mode = mode,
            errorMessage = null,
            successMessage = null
        )
    }

    fun updateEmail(value: String) {
        _uiState.value = _uiState.value.copy(email = value, errorMessage = null)
    }

    fun updatePassword(value: String) {
        _uiState.value = _uiState.value.copy(password = value, errorMessage = null)
    }

    fun updateUsername(value: String) {
        _uiState.value = _uiState.value.copy(username = value, errorMessage = null)
    }

    fun updateDisplayName(value: String) {
        _uiState.value = _uiState.value.copy(displayName = value, errorMessage = null)
    }

    fun submit(onAuthenticated: () -> Unit) {
        val state = _uiState.value
        val email = state.email.trim()
        if (!email.contains("@") || !email.contains(".")) {
            _uiState.value = state.copy(errorMessage = "Informe um e-mail válido.")
            return
        }

        when (state.mode) {
            AuthMode.LOGIN -> {
                if (state.password.length < 6) {
                    _uiState.value = state.copy(errorMessage = "A senha deve ter pelo menos 6 caracteres.")
                    return
                }
                viewModelScope.launch {
                    _uiState.value = state.copy(isLoading = true, errorMessage = null, successMessage = null)
                    authRepository.signIn(email, state.password)
                        .onSuccess {
                            _uiState.value = _uiState.value.copy(isLoading = false)
                            onAuthenticated()
                        }
                        .onFailure { err ->
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = err.message ?: "Falha ao entrar."
                            )
                        }
                }
            }

            AuthMode.REGISTER -> {
                if (state.displayName.trim().length < 2) {
                    _uiState.value = state.copy(errorMessage = "Informe seu nome de exibição.")
                    return
                }
                if (state.username.trim().length < 3) {
                    _uiState.value = state.copy(errorMessage = "O @usuário precisa ter ao menos 3 caracteres.")
                    return
                }
                if (state.password.length < 6) {
                    _uiState.value = state.copy(errorMessage = "A senha deve ter pelo menos 6 caracteres.")
                    return
                }
                viewModelScope.launch {
                    _uiState.value = state.copy(isLoading = true, errorMessage = null, successMessage = null)
                    authRepository.signUp(
                        email = email,
                        password = state.password,
                        username = state.username,
                        displayName = state.displayName
                    ).onSuccess { loggedInImmediately ->
                        if (loggedInImmediately) {
                            _uiState.value = _uiState.value.copy(isLoading = false)
                            onAuthenticated()
                        } else {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                mode = AuthMode.LOGIN,
                                successMessage = "Cadastro realizado! Verifique seu e-mail para confirmar a conta."
                            )
                        }
                    }.onFailure { err ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Falha ao criar conta."
                        )
                    }
                }
            }

            AuthMode.RECOVER -> {
                viewModelScope.launch {
                    _uiState.value = state.copy(isLoading = true, errorMessage = null, successMessage = null)
                    authRepository.recoverPassword(email)
                        .onSuccess {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                successMessage = "Enviamos um link de recuperação para $email."
                            )
                        }
                        .onFailure { err ->
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = err.message ?: "Erro ao solicitar recuperação."
                            )
                        }
                }
            }
        }
    }
}
