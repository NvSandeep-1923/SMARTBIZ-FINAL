package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderItem
import com.smartbiz.app.data.model.Profile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

@Singleton
class CustomerRepositoryImpl @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val notificationRepository: NotificationRepository
) : CustomerRepository {

    private suspend fun getDefaultBusinessId(): String {
        return try {
            val list = supabaseClient.postgrest["businesses"].select().decodeList<kotlinx.serialization.json.JsonObject>()
            val firstId = list.firstOrNull()?.get("id")?.jsonPrimitive?.content
            if (!firstId.isNullOrBlank() && isValidUuid(firstId)) firstId else "22222222-2222-2222-2222-222222222222"
        } catch (e: Exception) {
            "22222222-2222-2222-2222-222222222222"
        }
    }

    override suspend fun getCustomerByProfileId(profileId: String): Customer? {
        return try {
            val list = supabaseClient.postgrest["customers"]
                .select { filter { or { eq("profile_id", profileId); eq("id", profileId) } } }
                .decodeList<Customer>()
            
            if (list.isNotEmpty()) {
                list.first()
            } else {
                // Auto-create customer record in Supabase customers table with valid UUIDs
                val profile = getProfileById(profileId)
                var resolvedBizId = profile?.businessId ?: ""
                if (resolvedBizId.isBlank() || !isValidUuid(resolvedBizId)) {
                    resolvedBizId = getDefaultBusinessId()
                }

                val newCustId = java.util.UUID.randomUUID().toString()
                val custJsonObject = kotlinx.serialization.json.buildJsonObject {
                    put("id", kotlinx.serialization.json.JsonPrimitive(newCustId))
                    put("profile_id", kotlinx.serialization.json.JsonPrimitive(profileId))
                    put("business_id", kotlinx.serialization.json.JsonPrimitive(resolvedBizId))
                    put("name", kotlinx.serialization.json.JsonPrimitive(profile?.fullName ?: "Customer"))
                    put("email", kotlinx.serialization.json.JsonPrimitive("customer@example.com"))
                    put("phone", kotlinx.serialization.json.JsonPrimitive(profile?.phoneNumber ?: "9999999999"))
                    put("credit_balance", kotlinx.serialization.json.JsonPrimitive(0.0))
                    put("loyalty_points", kotlinx.serialization.json.JsonPrimitive(50))
                }

                try {
                    android.util.Log.d("CUST_REPO", "[CUSTOMER_INSERT] Creating customer row: $custJsonObject")
                    supabaseClient.postgrest["customers"].insert(custJsonObject)
                    Customer(
                        id = newCustId,
                        profileId = profileId,
                        businessId = resolvedBizId,
                        name = profile?.fullName ?: "Customer",
                        email = "customer@example.com",
                        phone = profile?.phoneNumber,
                        creditBalance = 0.0,
                        loyaltyPoints = 50
                    )
                } catch (e: Exception) {
                    android.util.Log.e("CUST_REPO", "[CUSTOMER_INSERT_ERROR] ${e.message}")
                    Customer(
                        id = if (isValidUuid(profileId)) profileId else newCustId,
                        profileId = profileId,
                        businessId = resolvedBizId,
                        name = profile?.fullName ?: "Customer"
                    )
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("CUST_REPO", "Error in getCustomerByProfileId: ${e.message}")
            null
        }
    }

    override suspend fun getProfileById(profileId: String): Profile? {
        return try {
            val list = supabaseClient.postgrest["profiles"]
                .select { filter { eq("id", profileId) } }
                .decodeList<Profile>()
            list.firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun getOrdersForCustomer(customerId: String): List<Order> {
        return try {
            val matchingCustomerIds = mutableSetOf<String>()
            if (isValidUuid(customerId)) {
                matchingCustomerIds.add(customerId)
            }
            
            try {
                val custs = supabaseClient.postgrest["customers"]
                    .select { filter { or { eq("id", customerId); eq("profile_id", customerId) } } }
                    .decodeList<Customer>()
                custs.forEach { c ->
                    if (isValidUuid(c.id)) matchingCustomerIds.add(c.id)
                    if (!c.profileId.isNullOrBlank() && isValidUuid(c.profileId)) matchingCustomerIds.add(c.profileId!!)
                }
            } catch (e: Exception) {
                // ignore resolution error
            }

            android.util.Log.d("CUST_REPO", "[REPORT_QUERY] getOrdersForCustomer query IDs: $matchingCustomerIds")

            val allOrders = mutableListOf<Order>()
            for (idVal in matchingCustomerIds) {
                try {
                    val fetchedJsonList = supabaseClient.postgrest["orders"]
                        .select { filter { eq("customer_id", idVal) } }
                        .decodeList<kotlinx.serialization.json.JsonObject>()

                    for (jsonObj in fetchedJsonList) {
                        val orderId = jsonObj["id"]?.jsonPrimitive?.content ?: continue
                        val bizId = jsonObj["business_id"]?.jsonPrimitive?.content ?: ""
                        val custId = jsonObj["customer_id"]?.jsonPrimitive?.contentOrNull
                        val totalAmt = jsonObj["total_amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                        val statusStr = jsonObj["status"]?.jsonPrimitive?.content ?: "PLACED"
                        val created = jsonObj["created_at"]?.jsonPrimitive?.contentOrNull

                        val stEnum = try { com.smartbiz.app.data.model.OrderStatus.valueOf(statusStr) } catch(e: Exception) { com.smartbiz.app.data.model.OrderStatus.PLACED }

                        allOrders.add(
                            Order(
                                id = orderId,
                                businessId = bizId,
                                customerId = custId,
                                totalAmount = totalAmt,
                                status = stEnum,
                                paymentStatus = "PAID",
                                paymentMethod = "Online / Cash",
                                createdAt = created
                            )
                        )
                    }
                } catch (e: Exception) {
                    android.util.Log.w("CUST_REPO", "[REPORT_QUERY_WARNING] Order parse error for ID $idVal: ${e.message}")
                }
            }

            val resultList = allOrders.distinctBy { it.id }.sortedByDescending { it.createdAt }
            android.util.Log.d("CUST_REPO", "[REPORT_QUERY_RESULT] Found orders count=${resultList.size}")
            resultList
        } catch (e: Exception) {
            android.util.Log.e("CUST_REPO", "[REPORT_QUERY_ERROR] ${e.message}")
            emptyList()
        }
    }

    override suspend fun getOrderItemsForOrder(orderId: String): List<OrderItem> {
        return try {
            supabaseClient.postgrest["order_items"]
                .select { filter { eq("order_id", orderId) } }
                .decodeList<OrderItem>()
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun createOrder(order: Order, items: List<OrderItem>): Order? {
        return try {
            val validOrderId = if (order.id.isBlank()) java.util.UUID.randomUUID().toString() else order.id

            // Resolve real business ID
            var finalBusinessId = order.businessId
            if (finalBusinessId.isBlank() || !isValidUuid(finalBusinessId)) {
                finalBusinessId = getDefaultBusinessId()
            }

            // Resolve real customer ID in Supabase
            val rawCustId = order.customerId
            var finalCustomerId: String? = null

            if (!rawCustId.isNullOrBlank()) {
                try {
                    val custObj = getCustomerByProfileId(rawCustId)
                    if (custObj != null && isValidUuid(custObj.id)) {
                        finalCustomerId = custObj.id
                    } else if (isValidUuid(rawCustId)) {
                        finalCustomerId = rawCustId
                    }
                } catch (e: Exception) {
                    android.util.Log.w("CREATE_ORDER", "[CUSTOMER_LOOKUP_WARNING] ${e.message}")
                }
            }

            val nowStr = java.time.Instant.now().toString()

            // Build JsonObject containing ONLY schema columns of public.orders table
            val orderJsonObject = kotlinx.serialization.json.buildJsonObject {
                put("id", kotlinx.serialization.json.JsonPrimitive(validOrderId))
                put("business_id", kotlinx.serialization.json.JsonPrimitive(finalBusinessId))
                if (!finalCustomerId.isNullOrBlank() && isValidUuid(finalCustomerId)) {
                    put("customer_id", kotlinx.serialization.json.JsonPrimitive(finalCustomerId))
                }
                if (!order.workerId.isNullOrBlank() && isValidUuid(order.workerId)) {
                    put("worker_id", kotlinx.serialization.json.JsonPrimitive(order.workerId))
                }
                put("total_amount", kotlinx.serialization.json.JsonPrimitive(order.totalAmount))
                put("status", kotlinx.serialization.json.JsonPrimitive(order.status.name))
                put("created_at", kotlinx.serialization.json.JsonPrimitive(order.createdAt ?: nowStr))
            }

            android.util.Log.d("CREATE_ORDER", "[ORDER_INSERT] Payload: $orderJsonObject")
            val returnedJsonObj = supabaseClient.postgrest["orders"]
                .insert(orderJsonObject) { select() }
                .decodeSingle<kotlinx.serialization.json.JsonObject>()

            val insertedOrderId = returnedJsonObj["id"]?.jsonPrimitive?.content ?: validOrderId
            val insertedCreatedAt = returnedJsonObj["created_at"]?.jsonPrimitive?.contentOrNull ?: nowStr
            android.util.Log.d("CREATE_ORDER", "[ORDER_INSERT_SUCCESS] Created order ID: $insertedOrderId")

            val isCod = order.paymentMethod?.contains("Cash", ignoreCase = true) == true || 
                        order.paymentMethod?.contains("COD", ignoreCase = true) == true
            val computedPaymentStatus = if (isCod) "UNPAID (COD)" else "PAID"

            val createdOrder = Order(
                id = insertedOrderId,
                businessId = finalBusinessId,
                customerId = finalCustomerId ?: rawCustId,
                workerId = order.workerId,
                totalAmount = order.totalAmount,
                status = order.status,
                paymentStatus = computedPaymentStatus,
                paymentMethod = order.paymentMethod ?: "Cash on Delivery",
                createdAt = insertedCreatedAt,
                updatedAt = nowStr
            )

            // Insert order items
            val itemsToInsert = items.map { item ->
                item.copy(
                    id = if (item.id.isBlank()) java.util.UUID.randomUUID().toString() else item.id,
                    orderId = createdOrder.id
                )
            }

            if (itemsToInsert.isNotEmpty()) {
                android.util.Log.d("CREATE_ORDER", "Inserting order_items count=${itemsToInsert.size}")
                try {
                    supabaseClient.postgrest["order_items"].insert(itemsToInsert)
                } catch (e: Exception) {
                    android.util.Log.e("CREATE_ORDER", "order_items insert warning: ${e.message}")
                }
            }

            // Create payment record in customer_payments table
            if (finalCustomerId != null && isValidUuid(finalCustomerId)) {
                try {
                    val paymentRecord = kotlinx.serialization.json.buildJsonObject {
                        put("id", kotlinx.serialization.json.JsonPrimitive(java.util.UUID.randomUUID().toString()))
                        put("business_id", kotlinx.serialization.json.JsonPrimitive(createdOrder.businessId))
                        put("customer_id", kotlinx.serialization.json.JsonPrimitive(finalCustomerId))
                        put("order_id", kotlinx.serialization.json.JsonPrimitive(createdOrder.id))
                        put("amount", kotlinx.serialization.json.JsonPrimitive(createdOrder.totalAmount))
                        put("payment_method", kotlinx.serialization.json.JsonPrimitive(createdOrder.paymentMethod ?: "Cash on Delivery"))
                        put("transaction_id", kotlinx.serialization.json.JsonPrimitive("TXN_${createdOrder.id.take(8).uppercase()}"))
                        put("status", kotlinx.serialization.json.JsonPrimitive(if (isCod) "PENDING" else "COMPLETED"))
                    }
                    supabaseClient.postgrest["customer_payments"].insert(paymentRecord)
                } catch (e: Exception) {
                    android.util.Log.w("CREATE_ORDER", "Could not record payment entry: ${e.message}")
                }
            }

            // Trigger Notifications
            val orderRef = createdOrder.id.take(8).uppercase()
            // 1. Notify Owner & Worker of the business
            notificationRepository.notifyBusinessStaff(
                businessId = createdOrder.businessId,
                title = "New Customer Order (${createdOrder.paymentMethod})",
                body = "New order #$orderRef for ₹${String.format("%.2f", createdOrder.totalAmount)} via ${createdOrder.paymentMethod}."
            )

            // 2. Notify Customer
            val custUserId = rawCustId ?: finalCustomerId
            if (!custUserId.isNullOrBlank()) {
                notificationRepository.sendNotification(
                    userId = custUserId,
                    title = "Order Placed Successfully",
                    body = "Your order #$orderRef for ₹${String.format("%.2f", createdOrder.totalAmount)} via ${createdOrder.paymentMethod} is placed!"
                )
            }

            android.util.Log.d("CREATE_ORDER", "Order creation SUCCESS: ${createdOrder.id}")
            createdOrder
        } catch (e: Exception) {
            android.util.Log.e("CREATE_ORDER", "Order insertion failed: ${e.message}", e)
            null
        }
    }

    private fun isValidUuid(str: String?): Boolean {
        if (str.isNullOrBlank()) return false
        return try {
            java.util.UUID.fromString(str)
            true
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun updateCustomerProfile(profileId: String, name: String, phone: String?): Boolean {
        return try {
            supabaseClient.postgrest["profiles"]
                .update({
                    set("full_name", name)
                    if (phone != null) set("phone_number", phone)
                }) {
                    filter { eq("id", profileId) }
                }
            true
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun payCustomerCredit(customerId: String, amount: Double): Boolean {
        return try {
            val customer = supabaseClient.postgrest["customers"]
                .select { filter { eq("id", customerId) } }
                .decodeList<Customer>()
                .firstOrNull() ?: return false

            val newBalance = maxOf(0.0, customer.creditBalance - amount)
            supabaseClient.postgrest["customers"]
                .update({
                    set("credit_balance", newBalance)
                }) {
                    filter { eq("id", customerId) }
                }
            true
        } catch (e: Exception) {
            false
        }
    }
}
