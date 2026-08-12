package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Supplier(
    @SerialName("id") val id: String = "",
    @SerialName("business_id") val businessId: String,
    @SerialName("name") val name: String,
    @SerialName("contact_person") val contactPerson: String? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("gstin") val gstin: String? = null,
    @SerialName("address") val address: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
