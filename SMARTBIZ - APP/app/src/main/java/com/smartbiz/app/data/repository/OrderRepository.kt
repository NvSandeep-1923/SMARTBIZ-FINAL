package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderItem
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
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.buildJsonArray

@Singleton
class OrderRepository @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val notificationRepository: NotificationRepository,
    private val apiClient: com.smartbiz.app.data.api.SmartBizApiClient
) {
    fun isValidStatusTransition(current: com.smartbiz.app.data.model.OrderStatus, next: com.smartbiz.app.data.model.OrderStatus): Boolean {
        if (current == next) return true
        if (next == com.smartbiz.app.data.model.OrderStatus.CANCELLED) {
            return current != com.smartbiz.app.data.model.OrderStatus.DELIVERED && current != com.smartbiz.app.data.model.OrderStatus.COMPLETED
        }
        return when (current) {
            com.smartbiz.app.data.model.OrderStatus.PENDING -> next in setOf(com.smartbiz.app.data.model.OrderStatus.PLACED, com.smartbiz.app.data.model.OrderStatus.CONFIRMED, com.smartbiz.app.data.model.OrderStatus.PACKED, com.smartbiz.app.data.model.OrderStatus.SHIPPED, com.smartbiz.app.data.model.OrderStatus.COMPLETED)
            com.smartbiz.app.data.model.OrderStatus.PLACED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.CONFIRMED, com.smartbiz.app.data.model.OrderStatus.PACKED, com.smartbiz.app.data.model.OrderStatus.SHIPPED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.CONFIRMED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.PACKED, com.smartbiz.app.data.model.OrderStatus.SHIPPED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.PACKED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.SHIPPED, com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY, com.smartbiz.app.data.model.OrderStatus.DELIVERED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.SHIPPED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY, com.smartbiz.app.data.model.OrderStatus.DELIVERED, com.smartbiz.app.data.model.OrderStatus.COMPLETED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY -> next in setOf(com.smartbiz.app.data.model.OrderStatus.DELIVERED, com.smartbiz.app.data.model.OrderStatus.COMPLETED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.DELIVERED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.COMPLETED)
            com.smartbiz.app.data.model.OrderStatus.COMPLETED -> false
            com.smartbiz.app.data.model.OrderStatus.CANCELLED -> false
        }
    }

    suspend fun getOrders(businessId: String): List<Order> {
        return try {
            val jsonList = supabaseClient.postgrest["orders"]
                .select { filter { eq("business_id", businessId) } }
                .decodeList<kotlinx.serialization.json.JsonObject>()

            jsonList.mapNotNull { jsonObj ->
                val id = jsonObj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val bizId = jsonObj["business_id"]?.jsonPrimitive?.content ?: businessId
                val custId = jsonObj["customer_id"]?.jsonPrimitive?.contentOrNull
                val workerId = jsonObj["worker_id"]?.jsonPrimitive?.contentOrNull
                val totalAmt = jsonObj["total_amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val statusStr = jsonObj["status"]?.jsonPrimitive?.content ?: "PLACED"
                val createdAt = jsonObj["created_at"]?.jsonPrimitive?.contentOrNull

                val stEnum = com.smartbiz.app.data.model.OrderStatus.fromString(statusStr)

                Order(
                    id = id,
                    businessId = bizId,
                    customerId = custId,
                    workerId = workerId,
                    totalAmount = totalAmt,
                    status = stEnum,
                    paymentStatus = "PAID",
                    paymentMethod = "Online / Cash",
                    createdAt = createdAt
                )
            }.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            android.util.Log.e("ORDER_REPO", "Error fetching orders: ${e.message}")
            emptyList()
        }
    }

    suspend fun createOrder(order: Order): Order {
        val validOrderId = if (order.id.isBlank()) java.util.UUID.randomUUID().toString() else order.id
        val orderJson = kotlinx.serialization.json.buildJsonObject {
            put("id", validOrderId)
            put("businessId", order.businessId)
            order.customerId?.let { put("customerId", it) }
            order.workerId?.let { put("workerId", it) }
            put("totalAmount", order.totalAmount)
            put("status", order.status.name)
            put("paymentStatus", "PAID")
            put("paymentMethod", "Online / Cash")
        }
        val payload = kotlinx.serialization.json.buildJsonObject {
            put("order", orderJson)
            put("items", buildJsonArray {})
        }

        return try {
            val result = apiClient.post("/orders", payload.toString())
            if (result.isSuccess) {
                val jsonObject = kotlinx.serialization.json.Json.parseToJsonElement(result.getOrThrow()).jsonObject
                val createdId = jsonObject["data"]?.jsonObject?.get("id")?.jsonPrimitive?.content ?: validOrderId
                val createdTime = jsonObject["data"]?.jsonObject?.get("created_at")?.jsonPrimitive?.contentOrNull
                order.copy(id = createdId, createdAt = createdTime)
            } else {
                order
            }
        } catch (e: Exception) {
            order
        }
    }

    suspend fun updateOrderStatus(
        order: Order,
        newStatus: com.smartbiz.app.data.model.OrderStatus,
        userRole: com.smartbiz.app.data.model.UserRole
    ): Result<Order> {
        if (!isValidStatusTransition(order.status, newStatus)) {
            return Result.failure(IllegalArgumentException("Invalid status transition from ${order.status.name} to ${newStatus.name}"))
        }

        if (userRole == com.smartbiz.app.data.model.UserRole.SHOP_WORKER) {
            if (newStatus == com.smartbiz.app.data.model.OrderStatus.CANCELLED) {
                return Result.failure(SecurityException("Shop workers cannot cancel orders"))
            }
        }

        val requestBody = kotlinx.serialization.json.buildJsonObject {
            put("newStatus", newStatus.name)
            put("userRole", userRole.name)
        }

        return try {
            val result = apiClient.put("/orders/${order.id}/status", requestBody.toString())
            if (result.isSuccess) {
                val updatedOrder = order.copy(status = newStatus, updatedAt = java.time.Instant.now().toString())
                Result.success(updatedOrder)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Failed to update status"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createOrderItem(orderItem: OrderItem): OrderItem {
        return orderItem
    }

    suspend fun getOrderItemsForProduct(productId: String): List<OrderItem> {
        return try {
            supabaseClient.postgrest["order_items"]
                .select { filter { eq("product_id", productId) } }
                .decodeList<OrderItem>()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun observeOrders(): Flow<Order> {
        val channel = supabaseClient.channel("public:orders_${System.currentTimeMillis()}")
        val flow = channel.postgresChangeFlow<PostgresAction.Insert>("public") { 
            table = "orders" 
        }
            .map { action ->
                val recordObj = action.record
                val id = recordObj["id"]?.jsonPrimitive?.content ?: ""
                val bizId = recordObj["business_id"]?.jsonPrimitive?.content ?: ""
                val custId = recordObj["customer_id"]?.jsonPrimitive?.contentOrNull
                val workerId = recordObj["worker_id"]?.jsonPrimitive?.contentOrNull
                val totalAmt = recordObj["total_amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val statusStr = recordObj["status"]?.jsonPrimitive?.content ?: "PLACED"
                val createdAt = recordObj["created_at"]?.jsonPrimitive?.contentOrNull
                val stEnum = try { com.smartbiz.app.data.model.OrderStatus.valueOf(statusStr) } catch(e: Exception) { com.smartbiz.app.data.model.OrderStatus.PLACED }

                Order(
                    id = id,
                    businessId = bizId,
                    customerId = custId,
                    workerId = workerId,
                    totalAmount = totalAmt,
                    status = stEnum,
                    createdAt = createdAt
                )
            }
        channel.subscribe()
        return flow
    }
}
