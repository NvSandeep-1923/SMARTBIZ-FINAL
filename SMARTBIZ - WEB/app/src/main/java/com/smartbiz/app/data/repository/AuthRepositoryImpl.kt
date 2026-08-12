package com.smartbiz.app.data.repository

import android.util.Log

import com.smartbiz.app.data.model.Business
import com.smartbiz.app.data.model.UserRole
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.gotrue.providers.builtin.OTP
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.user.UserInfo
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.ktor.client.statement.bodyAsText

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val supabaseClient: SupabaseClient
) : AuthRepository {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _currentRole = MutableStateFlow<UserRole?>(null)
    override val currentRole: StateFlow<UserRole?> = _currentRole

    override val currentUser: StateFlow<UserInfo?> = supabaseClient.auth.sessionStatus.map {
        when(it) {
            is SessionStatus.Authenticated -> {
                fetchRole(it.session.user?.id)
                it.session.user
            }
            else -> {
                _currentRole.value = null
                null
            }
        }
    }.stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, null)

    private suspend fun fetchRole(userId: String?) {
        if (userId == null) return
        try {
            val profile = supabaseClient.postgrest["profiles"]
                .select { filter { eq("id", userId) } }
                .decodeSingle<com.smartbiz.app.data.model.Profile>()
            _currentRole.value = profile.role
        } catch (e: Exception) {
            _currentRole.value = null
        }
    }

    override suspend fun register(
        email: String,
        password: String,
        fullName: String,
        role: UserRole,
        phone: String?,
        businessName: String?
    ): Result<Unit> {
        Log.d("REGISTER", "AuthRepositoryImpl.register called for email: $email")
        return try {
            val response = supabaseClient.auth.signUpWith(Email) {
                this.email = email
                this.password = password
                data = buildJsonObject {
                    put("full_name", fullName)
                    put("role", role.name)
                    phone?.let { put("phone", it) }
                    businessName?.let { put("business_name", it) }
                }
            }
            Log.d("REGISTER", "Supabase signUp SUCCESS - Result: $response")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("REGISTER", "Supabase signUp failed with exception: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun login(email: String, password: String): Result<Unit> {
        return try {
            supabaseClient.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val userId = supabaseClient.auth.currentUserOrNull()?.id
            fetchRole(userId)
            if (_currentRole.value == null) {
                Result.failure(Exception("Could not verify user profile and role."))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e("LOGIN", "Supabase signIn failed: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            supabaseClient.auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resetPasswordForEmail(email: String): Result<Unit> {
        return try {
            supabaseClient.auth.resetPasswordForEmail(email)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyEmailOtp(email: String, token: String): Result<Unit> {
        return try {
            supabaseClient.auth.verifyEmailOtp(
                type = io.github.jan.supabase.gotrue.OtpType.Email.EMAIL,
                email = email,
                token = token
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> {
        return try {
            supabaseClient.auth.modifyUser {
                password = newPassword
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updatePasswordDirectly(email: String, newPassword: String): Result<Unit> {
        return try {
            supabaseClient.auth.modifyUser {
                password = newPassword
            }
            Result.success(Unit)
        } catch (e: Exception) {
            try {
                supabaseClient.auth.resetPasswordForEmail(email)
                Result.success(Unit)
            } catch (e2: Exception) {
                Log.e("RESET_PWD_DIRECT", "Direct update exception: ${e2.message}")
                Result.failure(e2)
            }
        }
    }
}
