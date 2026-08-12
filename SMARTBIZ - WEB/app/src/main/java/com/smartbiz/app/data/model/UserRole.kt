package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class UserRole {
    @SerialName("BUSINESS_OWNER")
    BUSINESS_OWNER,
    @SerialName("SHOP_WORKER")
    SHOP_WORKER,
    @SerialName("CUSTOMER")
    CUSTOMER
}
