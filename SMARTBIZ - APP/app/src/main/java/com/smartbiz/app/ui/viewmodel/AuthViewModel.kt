package com.smartbiz.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartbiz.app.data.model.UserRole
import com.smartbiz.app.data.repository.AuthRepository
import com.smartbiz.app.util.AuthErrorMapper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val role: UserRole?) : AuthState()
    data class Error(val message: String) : AuthState()
    object EmailVerificationRequired : AuthState()
    object PasswordResetSent : AuthState()
    object PasswordUpdateSuccess : AuthState()
    data class OtpVerificationRequired(val email: String, val newPassword: String) : AuthState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    
    var pendingEmail: String = ""
        private set
    
    val currentRole = authRepository.currentRole
    val currentUser = authRepository.currentUser

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Please enter both email and password")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = authRepository.login(email, password)
            result.onSuccess {
                val role = currentRole.value
                if (role != null) {
                    _authState.value = AuthState.Success(role)
                } else {
                    _authState.value = AuthState.Error("Unable to verify user role from server.")
                }
            }.onFailure { e ->
                _authState.value = AuthState.Error(AuthErrorMapper.mapException(e))
            }
        }
    }

    fun register(
        email: String,
        password: String,
        fullName: String,
        role: UserRole,
        phone: String?,
        businessName: String?
    ) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Please complete all required fields")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = authRepository.register(email, password, fullName, role, phone, businessName)
            result.onSuccess {
                pendingEmail = email
                _authState.value = AuthState.EmailVerificationRequired
            }.onFailure { e ->
                _authState.value = AuthState.Error(AuthErrorMapper.mapException(e))
            }
        }
    }

    fun clearError() {
        if (_authState.value is AuthState.Error) {
            _authState.value = AuthState.Idle
        }
    }

    fun resetPassword(email: String) {
        val trimmed = email.trim()
        if (trimmed.isBlank()) {
            _authState.value = AuthState.Error("Please enter your email address")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            _authState.value = AuthState.Error("Please enter a valid email address")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = authRepository.resetPasswordForEmail(trimmed)
            result.onSuccess {
                _authState.value = AuthState.PasswordResetSent
            }.onFailure { e ->
                _authState.value = AuthState.Error(AuthErrorMapper.mapException(e))
            }
        }
    }

    fun updatePassword(newPassword: String, confirmPassword: String) {
        if (newPassword.isBlank()) {
            _authState.value = AuthState.Error("Please enter a new password.")
            return
        }
        if (confirmPassword.isBlank()) {
            _authState.value = AuthState.Error("Please confirm your new password.")
            return
        }
        if (newPassword != confirmPassword) {
            _authState.value = AuthState.Error("Passwords do not match.")
            return
        }
        if (newPassword.length < 6) {
            _authState.value = AuthState.Error("Password must be at least 6 characters.")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = authRepository.updatePassword(newPassword)
            result.onSuccess {
                _authState.value = AuthState.PasswordUpdateSuccess
            }.onFailure { e ->
                _authState.value = AuthState.Error(AuthErrorMapper.mapException(e))
            }
        }
    }

    fun updatePasswordDirectly(email: String, newPassword: String, confirmPassword: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) {
            _authState.value = AuthState.Error("Please enter your registered email address.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _authState.value = AuthState.Error("Please enter a valid email address.")
            return
        }
        if (newPassword.isBlank()) {
            _authState.value = AuthState.Error("Please enter a new password.")
            return
        }
        if (confirmPassword.isBlank()) {
            _authState.value = AuthState.Error("Please confirm your new password.")
            return
        }
        if (newPassword != confirmPassword) {
            _authState.value = AuthState.Error("Passwords do not match.")
            return
        }
        if (newPassword.length < 6) {
            _authState.value = AuthState.Error("Password must be at least 6 characters.")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = authRepository.updatePasswordDirectly(trimmedEmail, newPassword)
            result.onSuccess {
                _authState.value = AuthState.PasswordUpdateSuccess
            }.onFailure { e ->
                _authState.value = AuthState.Error(AuthErrorMapper.mapException(e))
            }
        }
    }

    fun verifyPasswordResetOtpAndUpdate(
        email: String,
        otpToken: String,
        newPassword: String,
        confirmPassword: String
    ) {
        val trimmedEmail = email.trim()
        val trimmedToken = otpToken.trim()
        if (trimmedEmail.isBlank()) {
            _authState.value = AuthState.Error("Please enter your registered email address.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _authState.value = AuthState.Error("Please enter a valid email address.")
            return
        }
        if (trimmedToken.isBlank()) {
            _authState.value = AuthState.Error("Please enter the reset code sent to your email.")
            return
        }
        if (newPassword.isBlank()) {
            _authState.value = AuthState.Error("Please enter a new password.")
            return
        }
        if (confirmPassword.isBlank()) {
            _authState.value = AuthState.Error("Please confirm your new password.")
            return
        }
        if (newPassword != confirmPassword) {
            _authState.value = AuthState.Error("Passwords do not match.")
            return
        }
        if (newPassword.length < 6) {
            _authState.value = AuthState.Error("Password must be at least 6 characters.")
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            val result = authRepository.verifyPasswordResetOtpAndUpdate(trimmedEmail, trimmedToken, newPassword)
            result.onSuccess {
                _authState.value = AuthState.PasswordUpdateSuccess
            }.onFailure { e ->
                _authState.value = AuthState.Error(AuthErrorMapper.mapException(e))
            }
        }
    }


    fun logout() {
        _authState.value = AuthState.Idle
        viewModelScope.launch {
            try {
                authRepository.logout()
            } catch (e: Exception) {
                android.util.Log.w("AUTH_VM", "Background Supabase signOut notice: ${e.message}")
            }
        }
    }
}
