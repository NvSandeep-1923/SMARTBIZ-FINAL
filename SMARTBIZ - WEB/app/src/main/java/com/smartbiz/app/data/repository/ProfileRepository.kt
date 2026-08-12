package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Profile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val supabaseClient: SupabaseClient
) {
    suspend fun getProfile(userId: String): Profile {
        return supabaseClient.postgrest["profiles"]
            .select { filter { eq("id", userId) } }
            .decodeSingle<Profile>()
    }

    suspend fun updateProfile(userId: String, fullName: String, phoneNumber: String?) {
        supabaseClient.postgrest["profiles"]
            .update({
                set("full_name", fullName)
                if (phoneNumber != null) set("phone_number", phoneNumber)
            }) { filter { eq("id", userId) } }
    }
}
