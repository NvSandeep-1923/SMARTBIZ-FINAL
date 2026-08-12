package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Inventory(
    @SerialName("id") val id: String = "",
    @SerialName("product_id") val productId: String,
    @SerialName("quantity") val quantity: Int,
    @SerialName("low_stock_threshold") val lowStockThreshold: Int = 10,
    @SerialName("maximum_stock") val maximumStock: Int? = null,
    @SerialName("batch_number") val batchNumber: String? = null,
    @SerialName("manufacturing_date") val manufacturingDate: String? = null,
    @SerialName("expiry_date") val expiryDate: String? = null,
    @SerialName("last_updated") val lastUpdated: String? = null
)
