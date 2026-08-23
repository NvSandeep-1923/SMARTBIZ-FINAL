package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Business
import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Product
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

@Singleton
class BusinessRepository @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val apiClient: com.smartbiz.app.data.api.SmartBizApiClient
) {
    suspend fun getBusinesses(): List<Business> {
        return supabaseClient.postgrest["businesses"].select().decodeList<Business>()
    }

    suspend fun createBusiness(name: String, ownerId: String): Business {
        val business = Business(id = "", ownerId = ownerId, name = name)
        // Ignoring the auto-generated id field on insert
        return supabaseClient.postgrest["businesses"]
            .insert(business) { select() }
            .decodeSingle<Business>()
    }

    suspend fun getProducts(businessId: String): List<Product> {
        return supabaseClient.postgrest["products"]
            .select { filter { eq("business_id", businessId) } }
            .decodeList<Product>()
    }
    
    suspend fun addProduct(product: Product): Product {
        val payload = kotlinx.serialization.json.buildJsonObject {
            put("business_id", product.businessId)
            put("name", product.name)
            put("price", product.price)
            put("description", product.description ?: "")
            put("sku", product.sku ?: "")
        }
        val response = apiClient.post("/products", payload.toString())
        if (response.isSuccess) {
            val element = response.getOrNull()
            if (element != null) {
                val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                val dataObj = element.jsonObject["data"]
                if (dataObj != null) {
                    return json.decodeFromJsonElement<Product>(dataObj)
                }
            }
        }
        throw Exception("Failed to add product via API")
    }

    suspend fun updateProduct(product: Product) {
        val payload = kotlinx.serialization.json.buildJsonObject {
            put("name", product.name)
            put("price", product.price)
            put("description", product.description ?: "")
            put("sku", product.sku ?: "")
        }
        val response = apiClient.put("/products/${product.id}", payload.toString())
        if (!response.isSuccess) {
            throw Exception("Failed to update product via API")
        }
    }

    suspend fun deleteProduct(productId: String) {
        val response = apiClient.delete("/products/$productId", "")
        if (!response.isSuccess) {
            throw Exception("Failed to delete product via API")
        }
    }
    
    suspend fun getCustomers(businessId: String): List<Customer> {
        return supabaseClient.postgrest["customers"]
            .select { filter { eq("business_id", businessId) } }
            .decodeList<Customer>()
    }

    suspend fun getCustomerByProfileId(profileId: String): Customer? {
        return try {
            supabaseClient.postgrest["customers"]
                .select { filter { eq("profile_id", profileId) } }
                .decodeList<Customer>()
                .firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    fun observeProductChanges(businessId: String): kotlinx.coroutines.flow.Flow<Unit> = kotlinx.coroutines.flow.callbackFlow {
        val channel = supabaseClient.channel("products_realtime_$businessId")
        val flow = channel.postgresChangeFlow<io.github.jan.supabase.realtime.PostgresAction>("public") {
            table = "products"
        }
        val job = kotlinx.coroutines.launch {
            flow.collect {
                trySend(Unit)
            }
        }
        try {
            channel.subscribe()
        } catch (e: Exception) {
            android.util.Log.e("BUSINESS_REPO", "Failed to subscribe to products channel", e)
        }
        awaitClose {
            job.cancel()
        }
    }
}
