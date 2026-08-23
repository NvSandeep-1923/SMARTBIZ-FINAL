package com.smartbiz.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartbiz.app.data.model.Business
import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Inventory
import com.smartbiz.app.data.model.Product
import com.smartbiz.app.data.repository.AIRepository
import com.smartbiz.app.data.repository.BusinessRepository
import com.smartbiz.app.data.repository.InventoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.repository.OrderRepository
import com.smartbiz.app.data.repository.AuthRepository
import com.smartbiz.app.security.Permission
import com.smartbiz.app.security.RBACManager

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val businessRepository: BusinessRepository,
    private val inventoryRepository: InventoryRepository,
    private val orderRepository: OrderRepository,
    private val aiRepository: AIRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _businesses = MutableStateFlow<List<Business>>(emptyList())
    val businesses: StateFlow<List<Business>> = _businesses.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _inventory = MutableStateFlow<Map<String, Inventory>>(emptyMap())
    val inventory: StateFlow<Map<String, Inventory>> = _inventory.asStateFlow()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _healthScore = MutableStateFlow<String>("")
    val healthScore: StateFlow<String> = _healthScore.asStateFlow()

    private val _currentCustomer = MutableStateFlow<Customer?>(null)
    val currentCustomer: StateFlow<Customer?> = _currentCustomer.asStateFlow()

    fun fetchCustomerDetails(profileId: String) {
        viewModelScope.launch {
            _currentCustomer.value = businessRepository.getCustomerByProfileId(profileId)
        }
    }

    fun fetchBusinesses() {
        viewModelScope.launch {
            try {
                _businesses.value = businessRepository.getBusinesses()
                if (_businesses.value.isNotEmpty()) {
                    val defaultBusiness = _businesses.value.first().id
                    fetchProducts(defaultBusiness)
                    generateHealthScore(defaultBusiness)
                    fetchOrders(defaultBusiness)
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun fetchProducts(businessId: String) {
        viewModelScope.launch {
            try {
                val fetchedProducts = businessRepository.getProducts(businessId)
                _products.value = fetchedProducts
                
                // Fetch initial inventory for these products
                val inventoryMap = mutableMapOf<String, Inventory>()
                for (product in fetchedProducts) {
                    val inv = inventoryRepository.getInventoryForProduct(product.id)
                    if (inv != null) {
                        inventoryMap[product.id] = inv
                    }
                }
                _inventory.value = inventoryMap
                observeProductChanges(businessId)
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    private var isObservingProducts = false
    private fun observeProductChanges(businessId: String) {
        if (isObservingProducts) return
        isObservingProducts = true
        viewModelScope.launch {
            businessRepository.observeProductChanges(businessId).collect {
                try {
                    val fetchedProducts = businessRepository.getProducts(businessId)
                    _products.value = fetchedProducts
                } catch (e: Exception) {
                    // handle error
                }
            }
        }
    }
    
    fun addProduct(businessId: String, name: String, price: Double, category: String, stock: Int, barcode: String? = null) {
        val role = authRepository.currentRole.value
        if (!RBACManager.hasPermission(role, Permission.CREATE_PRODUCT)) {
            android.util.Log.e("RBAC", "Unauthorized addProduct attempt by role $role")
            return
        }
        viewModelScope.launch {
            try {
                val newProduct = Product(
                    businessId = businessId, 
                    name = name, 
                    price = price, 
                    category = category,
                    barcode = barcode,
                    qrCode = barcode?.let { "QR-$it" }
                )
                val insertedProduct = businessRepository.addProduct(newProduct)
                // Initialize inventory for the new product
                inventoryRepository.updateInventoryQuantity(insertedProduct.id, stock)
                fetchProducts(businessId)
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun generateHealthScore(businessId: String) {
        val role = authRepository.currentRole.value
        if (!RBACManager.hasPermission(role, Permission.VIEW_ANALYTICS)) {
            android.util.Log.e("RBAC", "Unauthorized generateHealthScore attempt by role $role")
            return
        }
        viewModelScope.launch {
            _healthScore.value = "Analyzing..."
            _healthScore.value = aiRepository.generateBusinessHealthScore(businessId)
        }
    }
    
    fun observeInventoryChanges() {
        viewModelScope.launch {
            inventoryRepository.observeInventoryChanges().collect { updatedInventory ->
                // This will trigger whenever inventory changes in Supabase realtime!
                val currentMap = _inventory.value.toMutableMap()
                currentMap[updatedInventory.productId] = updatedInventory
                _inventory.value = currentMap
            }
        }
    }

    fun fetchOrders(businessId: String) {
        viewModelScope.launch {
            try {
                _orders.value = orderRepository.getOrders(businessId)
                observeOrderChanges()
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun updateOrderStatus(
        order: Order,
        newStatus: com.smartbiz.app.data.model.OrderStatus,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val role = authRepository.currentRole.value ?: com.smartbiz.app.data.model.UserRole.BUSINESS_OWNER
        viewModelScope.launch {
            val result = orderRepository.updateOrderStatus(order, newStatus, role)
            result.onSuccess { updated ->
                _orders.value = _orders.value.map { if (it.id == updated.id) updated else it }
                onResult(true, null)
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "Failed to update status")
            }
        }
    }

    private fun observeOrderChanges() {
        viewModelScope.launch {
            orderRepository.observeOrders().collect { newOrder ->
                val currentOrders = _orders.value.toMutableList()
                val existingIndex = currentOrders.indexOfFirst { it.id == newOrder.id }
                if (existingIndex >= 0) {
                    currentOrders[existingIndex] = newOrder
                } else {
                    currentOrders.add(0, newOrder)
                }
                _orders.value = currentOrders
            }
        }
    }



    private val _cartItems = MutableStateFlow<Map<Product, Int>>(emptyMap())
    val cartItems: StateFlow<Map<Product, Int>> = _cartItems.asStateFlow()

    fun addToCart(product: Product, quantity: Int = 1) {
        val current = _cartItems.value.toMutableMap()
        val existingQty = current[product] ?: 0
        current[product] = existingQty + quantity
        _cartItems.value = current
    }

    fun removeFromCart(product: Product) {
        val current = _cartItems.value.toMutableMap()
        current.remove(product)
        _cartItems.value = current
    }

    fun clearCart() {
        _cartItems.value = emptyMap()
    }

    fun updateProductDetails(updatedProduct: Product, onComplete: () -> Unit = {}) {
        val role = authRepository.currentRole.value
        if (!RBACManager.hasPermission(role, Permission.EDIT_PRODUCT)) {
            android.util.Log.e("RBAC", "Unauthorized updateProductDetails attempt by role $role")
            return
        }
        viewModelScope.launch {
            try {
                businessRepository.updateProduct(updatedProduct)
                val currentProducts = _products.value.toMutableList()
                val idx = currentProducts.indexOfFirst { it.id == updatedProduct.id }
                if (idx != -1) {
                    currentProducts[idx] = updatedProduct
                    _products.value = currentProducts
                }
                onComplete()
            } catch (e: Exception) {
                android.util.Log.e("PRODUCT_UPDATE", "Failed to update product details", e)
            }
        }
    }

    fun updateInventoryDetails(updatedInventory: Inventory, onComplete: () -> Unit = {}) {
        val role = authRepository.currentRole.value
        if (!RBACManager.hasPermission(role, Permission.ADD_STOCK)) {
            android.util.Log.e("RBAC", "Unauthorized updateInventoryDetails attempt by role $role")
            return
        }
        viewModelScope.launch {
            try {
                inventoryRepository.updateInventoryDetails(updatedInventory)
                val currentMap = _inventory.value.toMutableMap()
                currentMap[updatedInventory.productId] = updatedInventory
                _inventory.value = currentMap
                onComplete()
            } catch (e: Exception) {
                android.util.Log.e("INVENTORY_UPDATE", "Failed to update inventory details", e)
            }
        }
    }

    fun deleteProduct(productId: String, onComplete: () -> Unit = {}) {
        val role = authRepository.currentRole.value
        if (!RBACManager.hasPermission(role, Permission.DELETE_PRODUCT)) {
            android.util.Log.e("RBAC", "Unauthorized deleteProduct attempt by role $role")
            return
        }
        viewModelScope.launch {
            try {
                businessRepository.deleteProduct(productId)
                inventoryRepository.deleteInventoryForProduct(productId)
                
                _products.value = _products.value.filter { it.id != productId }
                val currentMap = _inventory.value.toMutableMap()
                currentMap.remove(productId)
                _inventory.value = currentMap
                
                onComplete()
            } catch (e: Exception) {
                android.util.Log.e("PRODUCT_DELETE", "Failed to delete product: $productId", e)
            }
        }
    }

    fun createInvoiceForProduct(
        product: Product,
        quantity: Int,
        totalPrice: Double,
        onSuccess: () -> Unit = {}
    ) {
        val bizId = _businesses.value.firstOrNull()?.id ?: product.businessId
        viewModelScope.launch {
            try {
                val newOrder = Order(
                    id = java.util.UUID.randomUUID().toString(),
                    businessId = bizId,
                    totalAmount = totalPrice,
                    status = com.smartbiz.app.data.model.OrderStatus.COMPLETED
                )
                val createdOrder = orderRepository.createOrder(newOrder)
                val orderItem = com.smartbiz.app.data.model.OrderItem(
                    id = java.util.UUID.randomUUID().toString(),
                    orderId = createdOrder.id,
                    productId = product.id,
                    quantity = quantity,
                    priceAtTime = product.price
                )
                orderRepository.createOrderItem(orderItem)
                
                // Deduct stock
                val currentInv = _inventory.value[product.id]
                val currentQty = currentInv?.quantity ?: 0
                val newQty = (currentQty - quantity).coerceAtLeast(0)
                if (currentInv != null) {
                    updateInventoryDetails(currentInv.copy(quantity = newQty))
                } else {
                    inventoryRepository.updateInventoryQuantity(product.id, newQty)
                }

                fetchOrders(bizId)
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("INVOICE_CREATE", "Failed to create invoice", e)
            }
        }
    }

    fun getSalesHistoryForProduct(
        productId: String,
        onResult: (unitsSold: Int, totalRevenue: Double, items: List<com.smartbiz.app.data.model.OrderItem>) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val items = orderRepository.getOrderItemsForProduct(productId)
                val units = items.sumOf { it.quantity }
                val revenue = items.sumOf { it.quantity * it.priceAtTime }
                onResult(units, revenue, items)
            } catch (e: Exception) {
                onResult(0, 0.0, emptyList())
            }
        }
    }

    fun searchProduct(query: String): Product? {
        val currentProducts = _products.value
        return currentProducts.find { product ->
            product.barcode == query || 
            product.qrCode == query || 
            product.productCode == query || 
            product.name.contains(query, ignoreCase = true) ||
            product.sku == query ||
            product.category?.contains(query, ignoreCase = true) == true ||
            product.brand?.contains(query, ignoreCase = true) == true
        }
    }
}
