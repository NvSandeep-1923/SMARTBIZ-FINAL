package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Product(
    @SerialName("id") val id: String = "",
    @SerialName("business_id") val businessId: String,
    @SerialName("supplier_id") val supplierId: String? = null,
    @SerialName("product_code") val productCode: String? = null,
    @SerialName("barcode") val barcode: String? = null,
    @SerialName("qr_code") val qrCode: String? = null,
    @SerialName("name") val name: String,
    @SerialName("category") val category: String? = null,
    @SerialName("sub_category") val subCategory: String? = null,
    @SerialName("brand") val brand: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("purchase_price") val purchasePrice: Double = 0.0,
    @SerialName("price") val price: Double,
    @SerialName("gst") val gst: Double = 0.0,
    @SerialName("discount") val discount: Double = 0.0,
    @SerialName("unit") val unit: String? = null,
    @SerialName("weight") val weight: String? = null,
    @SerialName("color") val color: String? = null,
    @SerialName("size") val size: String? = null,
    @SerialName("location") val location: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("status") val status: String = "ACTIVE",
    @SerialName("sku") val sku: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
