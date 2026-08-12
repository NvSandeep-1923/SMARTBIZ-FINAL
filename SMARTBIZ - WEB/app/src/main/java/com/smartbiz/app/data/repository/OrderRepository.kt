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

@Singleton
class OrderRepository @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val notificationRepository: NotificationRepository
) {
    fun isValidStatusTransition(current: com.smartbiz.app.data.model.OrderStatus, next: com.smartbiz.app.data.model.OrderStatus): Boolean {
        if (current == next) return true
        if (next == com.smartbiz.app.data.model.OrderStatus.CANCELLED) return current != com.smartbiz.app.data.model.OrderStatus.DELIVERED
        return when (current) {
            com.smartbiz.app.data.model.OrderStatus.PENDING -> next in setOf(com.smartbiz.app.data.model.OrderStatus.PLACED, com.smartbiz.app.data.model.OrderStatus.CONFIRMED, com.smartbiz.app.data.model.OrderStatus.COMPLETED)
            com.smartbiz.app.data.model.OrderStatus.PLACED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.CONFIRMED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.CONFIRMED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.PACKED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.PACKED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.SHIPPED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.SHIPPED -> next in setOf(com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY -> next in setOf(com.smartbiz.app.data.model.OrderStatus.DELIVERED, com.smartbiz.app.data.model.OrderStatus.CANCELLED)
            com.smartbiz.app.data.model.OrderStatus.DELIVERED -> false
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

                val stEnum = try { com.smartbiz.app.data.model.OrderStatus.valueOf(statusStr) } catch(e: Exception) { com.smartbiz.app.data.model.OrderStatus.PLACED }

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
        val orderJsonObject = kotlinx.serialization.json.buildJsonObject {
            put("id", kotlinx.serialization.json.JsonPrimitive(validOrderId))
            put("business_id", kotlinx.serialization.json.JsonPrimitive(order.businessId))
            if (!order.customerId.isNullOrBlank()) {
                put("customer_id", kotlinx.serialization.json.JsonPrimitive(order.customerId))
            }
            if (!order.workerId.isNullOrBlank()) {
                put("worker_id", kotlinx.serialization.json.JsonPrimitive(order.workerId))
            }
            put("total_amount", kotlinx.serialization.json.JsonPrimitive(order.totalAmount))
            put("status", kotlinx.serialization.json.JsonPrimitive(order.status.name))
        }

        val jsonObj = supabaseClient.postgrest["orders"]
            .insert(orderJsonObject) { select() }
            .decodeSingle<kotlinx.serialization.json.JsonObject>()

        return order.copy(
            id = jsonObj["id"]?.jsonPrimitive?.content ?: validOrderId,
            createdAt = jsonObj["created_at"]?.jsonPrimitive?.contentOrNull
        )
    }

    suspend fun updateOrderStatus(
        order: Order,
        newStatus: com.smartbiz.app.data.model.OrderStatus,
        userRole: com.smartbiz.app.data.model.UserRole
    ): Result<Order> {
        if (!isValidStatusTransition(order.status, newStatus)) {
            return Result.failure(IllegalArgumentException("Invalid status transition from ${order.status.name} to ${newStatus.name}"))
        }

        // Role restriction check for worker
        if (userRole == com.smartbiz.app.data.model.UserRole.SHOP_WORKER) {
            if (newStatus == com.smartbiz.app.data.model.OrderStatus.CANCELLED) {
                return Result.failure(SecurityException("Shop workers cannot cancel orders"))
            }
        }

        return try {
            val nowStr = java.time.Instant.now().toString()
            supabaseClient.postgrest["orders"]
                .update({
                    set("status", newStatus.name)
                }) {
                    filter { eq("id", order.id) }
                }

            val updatedOrder = order.copy(status = newStatus, updatedAt = nowStr)

            // Send notification to customer
            val custId = order.customerId
            if (!custId.isNullOrBlank()) {
                val customerObj = try {
                    supabaseClient.postgrest["customers"]
                        .select { filter { eq("id", custId) } }
                        .decodeList<com.smartbiz.app.data.model.Customer>()
                        .firstOrNull()
                } catch (e: Exception) { null }

                val targetUserId = customerObj?.profileId ?: custId
                val (title, msg) = when (newStatus) {
                    com.smartbiz.app.data.model.OrderStatus.CONFIRMED -> "Order Confirmed" to "Your order #${order.id.take(8).uppercase()} has been confirmed by the store."
                    com.smartbiz.app.data.model.OrderStatus.PACKED -> "Order Packed" to "Your order #${order.id.take(8).uppercase()} is packed and ready for dispatch."
                    com.smartbiz.app.data.model.OrderStatus.SHIPPED -> "Order Shipped" to "Your order #${order.id.take(8).uppercase()} is on its way."
                    com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY -> "Out for Delivery" to "Your order #${order.id.take(8).uppercase()} is out for delivery."
                    com.smartbiz.app.data.model.OrderStatus.DELIVERED -> "Order Delivered" to "Your order #${order.id.take(8).uppercase()} has been delivered successfully. Thank you!"
                    com.smartbiz.app.data.model.OrderStatus.CANCELLED -> "Order Cancelled" to "Your order #${order.id.take(8).uppercase()} was cancelled."
                    else -> "Order Update" to "Order #${order.id.take(8).uppercase()} status changed to ${newStatus.name}."
                }
                notificationRepository.sendNotification(targetUserId, title, msg)
            }

            Result.success(updatedOrder)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createOrderItem(orderItem: OrderItem): OrderItem {
        return try {
            val itemJson = kotlinx.serialization.json.buildJsonObject {
                put("id", kotlinx.serialization.json.JsonPrimitive(if (orderItem.id.isBlank()) java.util.UUID.randomUUID().toString() else orderItem.id))
                put("order_id", kotlinx.serialization.json.JsonPrimitive(orderItem.orderId))
                put("product_id", kotlinx.serialization.json.JsonPrimitive(orderItem.productId))
                put("quantity", kotlinx.serialization.json.JsonPrimitive(orderItem.quantity))
                put("price_at_time", kotlinx.serialization.json.JsonPrimitive(orderItem.priceAtTime))
            }
            supabaseClient.postgrest["order_items"].insert(itemJson)
            orderItem
        } catch (e: Exception) {
            orderItem
        }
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
