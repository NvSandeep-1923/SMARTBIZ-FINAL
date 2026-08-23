package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Inventory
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

import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject

@Singleton
class InventoryRepository @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val apiClient: com.smartbiz.app.data.api.SmartBizApiClient
) {
    suspend fun getInventoryForProduct(productId: String): Inventory? {
        val list = supabaseClient.postgrest["inventory"]
            .select { filter { eq("product_id", productId) } }
            .decodeList<Inventory>()
        return list.firstOrNull()
    }

    suspend fun updateInventoryQuantity(productId: String, newQuantity: Int) {
        try {
            val payload = kotlinx.serialization.json.buildJsonObject {
                put("productId", productId)
                put("quantity", newQuantity)
            }
            apiClient.put("/inventory", payload.toString())
        } catch (e: Exception) {
            android.util.Log.e("INVENTORY_UPDATE", "Failed to update inventory for product: $productId", e)
        }
    }

    suspend fun updateInventoryDetails(inventory: Inventory) {
        try {
            val payload = kotlinx.serialization.json.buildJsonObject {
                put("productId", inventory.productId)
                put("quantity", inventory.quantity)
                put("lowStockThreshold", inventory.lowStockThreshold)
            }
            apiClient.put("/inventory", payload.toString())
        } catch (e: Exception) {
            android.util.Log.e("INVENTORY_UPDATE", "Failed to update inventory details for product: ${inventory.productId}", e)
        }
    }

    suspend fun deleteInventoryForProduct(productId: String) {
        try {
            supabaseClient.postgrest["inventory"]
                .delete { filter { eq("product_id", productId) } }
        } catch (e: Exception) {
            android.util.Log.e("INVENTORY_DELETE", "Failed to delete inventory for product: $productId", e)
        }
    }

    suspend fun observeInventoryChanges(): Flow<Inventory> {
        val channel = supabaseClient.channel("public:inventory")
        val flow = channel.postgresChangeFlow<PostgresAction.Update>("public") { 
            table = "inventory" 
        }
            .map { action ->
                val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                json.decodeFromJsonElement<Inventory>(action.record)
            }
        channel.subscribe()
        return flow
    }
}
