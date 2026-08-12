package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderItem
import com.smartbiz.app.data.model.Product
import com.smartbiz.app.data.model.Profile

data class CartItem(
    val product: Product,
    val quantity: Int
)

interface CustomerRepository {
    suspend fun getCustomerByProfileId(profileId: String): Customer?
    suspend fun getProfileById(profileId: String): Profile?
    suspend fun getOrdersForCustomer(customerId: String): List<Order>
    suspend fun getOrderItemsForOrder(orderId: String): List<OrderItem>
    suspend fun createOrder(order: Order, items: List<OrderItem>): Order?
    suspend fun updateCustomerProfile(profileId: String, name: String, phone: String?): Boolean
    suspend fun payCustomerCredit(customerId: String, amount: Double): Boolean
}
