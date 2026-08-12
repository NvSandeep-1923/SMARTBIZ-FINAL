package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Business
import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Product
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BusinessRepository @Inject constructor(
    private val supabaseClient: SupabaseClient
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
        return supabaseClient.postgrest["products"]
            .insert(product) { select() }
            .decodeSingle<Product>()
    }

    suspend fun updateProduct(product: Product) {
        supabaseClient.postgrest["products"]
            .update(product) { filter { eq("id", product.id) } }
    }

    suspend fun deleteProduct(productId: String) {
        supabaseClient.postgrest["products"]
            .delete { filter { eq("id", productId) } }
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
}
