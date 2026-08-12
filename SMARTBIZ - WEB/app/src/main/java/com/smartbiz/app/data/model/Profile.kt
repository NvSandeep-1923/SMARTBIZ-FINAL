package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    @SerialName("id") val id: String,
    @SerialName("business_id") val businessId: String? = null,
    @SerialName("full_name") val fullName: String,
    @SerialName("phone_number") val phoneNumber: String? = null,
    @SerialName("role") val role: UserRole,
    @SerialName("created_at") val createdAt: String? = null
)
