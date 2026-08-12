package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.UserRole
import io.github.jan.supabase.gotrue.user.UserInfo
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<UserInfo?>
    val currentRole: StateFlow<UserRole?>
    
    suspend fun register(email: String, password: String, fullName: String, role: UserRole, phone: String? = null, businessName: String? = null): Result<Unit>
    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun logout(): Result<Unit>
    suspend fun resetPasswordForEmail(email: String): Result<Unit>
    suspend fun verifyEmailOtp(email: String, token: String): Result<Unit>
    suspend fun verifyPasswordResetOtpAndUpdate(email: String, token: String, newPassword: String): Result<Unit>
    suspend fun updatePassword(newPassword: String): Result<Unit>
    suspend fun updatePasswordDirectly(email: String, newPassword: String): Result<Unit>
}
