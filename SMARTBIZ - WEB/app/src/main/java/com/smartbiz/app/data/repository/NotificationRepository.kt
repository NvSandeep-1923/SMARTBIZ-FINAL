package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Notification
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

@Singleton
class NotificationRepository @Inject constructor(
    private val supabaseClient: SupabaseClient
) {
    suspend fun getNotifications(userId: String): List<Notification> {
        return supabaseClient.postgrest["notifications"]
            .select { filter { eq("user_id", userId) } }
            .decodeList<Notification>()
    }

    suspend fun observeNotifications(userId: String): Flow<Notification> {
        val channel = supabaseClient.channel("public:notifications_$userId")
        val flow = channel.postgresChangeFlow<PostgresAction.Insert>("public") { 
            table = "notifications"
            filter = "user_id=eq.$userId"
        }
            .map { action ->
                val json = Json { ignoreUnknownKeys = true }
                json.decodeFromJsonElement<Notification>(action.record)
            }
        channel.subscribe()
        return flow
    }
    
    suspend fun markAsRead(notificationId: String) {
        try {
            supabaseClient.postgrest["notifications"]
                .update({ set("is_read", true) }) { filter { eq("id", notificationId) } }
        } catch (e: Exception) {
            android.util.Log.e("NOTIFICATION_REPO", "Error marking notification as read", e)
        }
    }

    suspend fun sendNotification(userId: String, title: String, body: String): Boolean {
        return try {
            val notif = Notification(
                id = java.util.UUID.randomUUID().toString(),
                userId = userId,
                title = title,
                body = body,
                isRead = false
            )
            supabaseClient.postgrest["notifications"].insert(notif)
            true
        } catch (e: Exception) {
            android.util.Log.e("NOTIFICATION_REPO", "Failed to send notification to user $userId: ${e.message}")
            false
        }
    }

    suspend fun notifyBusinessStaff(businessId: String, title: String, body: String) {
        try {
            val staffProfiles = supabaseClient.postgrest["profiles"]
                .select { filter { eq("business_id", businessId) } }
                .decodeList<com.smartbiz.app.data.model.Profile>()

            for (profile in staffProfiles) {
                if (profile.role == com.smartbiz.app.data.model.UserRole.BUSINESS_OWNER || 
                    profile.role == com.smartbiz.app.data.model.UserRole.SHOP_WORKER) {
                    sendNotification(profile.id, title, body)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("NOTIFICATION_REPO", "Failed to notify business staff: ${e.message}")
        }
    }
}
