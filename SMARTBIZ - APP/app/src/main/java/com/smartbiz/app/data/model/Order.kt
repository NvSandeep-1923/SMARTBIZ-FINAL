package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class OrderStatus {
    @SerialName("PLACED") PLACED,
    @SerialName("CONFIRMED") CONFIRMED,
    @SerialName("PACKED") PACKED,
    @SerialName("SHIPPED") SHIPPED,
    @SerialName("OUT_FOR_DELIVERY") OUT_FOR_DELIVERY,
    @SerialName("DELIVERED") DELIVERED,
    @SerialName("CANCELLED") CANCELLED,
    @SerialName("PENDING") PENDING,
    @SerialName("COMPLETED") COMPLETED
}

@Serializable
data class Order(
    @SerialName("id") val id: String = "",
    @SerialName("business_id") val businessId: String,
    @SerialName("customer_id") val customerId: String? = null,
    @SerialName("worker_id") val workerId: String? = null,
    @SerialName("total_amount") val totalAmount: Double,
    @SerialName("status") val status: OrderStatus = OrderStatus.PLACED,
    @SerialName("payment_status") val paymentStatus: String = "PAID",
    @SerialName("payment_method") val paymentMethod: String? = "Razorpay / Online",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
