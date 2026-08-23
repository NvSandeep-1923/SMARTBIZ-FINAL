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
    @SerialName("COMPLETED") COMPLETED;

    val dbValue: String
        get() = when (this) {
            OUT_FOR_DELIVERY -> "out_for_delivery"
            else -> name.lowercase()
        }

    val displayLabel: String
        get() = when (this) {
            OUT_FOR_DELIVERY -> "OUT FOR DELIVERY"
            else -> name
        }

    companion object {
        fun fromString(value: String?): OrderStatus {
            if (value.isNullOrBlank()) return PLACED
            val normalized = value.trim().lowercase()
            return when (normalized) {
                "pending" -> PENDING
                "placed" -> PLACED
                "confirmed" -> CONFIRMED
                "packed" -> PACKED
                "shipped" -> SHIPPED
                "out_for_delivery", "out for delivery" -> OUT_FOR_DELIVERY
                "delivered" -> DELIVERED
                "completed" -> COMPLETED
                "cancelled" -> CANCELLED
                else -> {
                    try {
                        valueOf(value.trim().uppercase())
                    } catch (e: Exception) {
                        PLACED
                    }
                }
            }
        }
    }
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
