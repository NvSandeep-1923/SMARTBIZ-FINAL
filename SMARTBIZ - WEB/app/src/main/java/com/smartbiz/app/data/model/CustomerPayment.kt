package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CustomerPayment(
    @SerialName("id") val id: String = "",
    @SerialName("business_id") val businessId: String,
    @SerialName("customer_id") val customerId: String,
    @SerialName("order_id") val orderId: String? = null,
    @SerialName("amount") val amount: Double,
    @SerialName("payment_method") val paymentMethod: String = "UPI / Online",
    @SerialName("transaction_id") val transactionId: String? = null,
    @SerialName("invoice_number") val invoiceNumber: String? = null,
    @SerialName("status") val status: String = "COMPLETED", // COMPLETED, PENDING, PARTIAL, OVERDUE
    @SerialName("payment_date") val paymentDate: String? = null,
    @SerialName("due_date") val dueDate: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
