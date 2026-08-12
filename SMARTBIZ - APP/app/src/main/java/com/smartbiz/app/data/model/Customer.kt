package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Customer(
    @SerialName("id") val id: String = "",
    @SerialName("profile_id") val profileId: String? = null,
    @SerialName("business_id") val businessId: String,
    @SerialName("name") val name: String,
    @SerialName("email") val email: String? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("credit_balance") val creditBalance: Double = 0.0,
    @SerialName("loyalty_points") val loyaltyPoints: Int = 0,
    @SerialName("created_at") val createdAt: String? = null
)
