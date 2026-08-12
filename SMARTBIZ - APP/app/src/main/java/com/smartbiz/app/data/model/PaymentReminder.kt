package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PaymentReminder(
    @SerialName("id") val id: String = "",
    @SerialName("customer_id") val customerId: String,
    @SerialName("business_id") val businessId: String,
    @SerialName("reminder_type") val reminderType: String, // CALL, WHATSAPP, SMS, EMAIL
    @SerialName("status") val status: String = "SENT",
    @SerialName("sent_at") val sentAt: String? = null
)
