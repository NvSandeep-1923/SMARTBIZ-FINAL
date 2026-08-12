package com.smartbiz.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Inventory
import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderItem
import com.smartbiz.app.data.model.OrderStatus
import com.smartbiz.app.data.model.Product
import com.smartbiz.app.data.model.Profile
import com.smartbiz.app.data.repository.AIRepository
import com.smartbiz.app.data.repository.BusinessRepository
import com.smartbiz.app.data.repository.CartItem
import com.smartbiz.app.data.repository.CustomerRepository
import com.smartbiz.app.data.repository.InventoryRepository
import com.smartbiz.app.util.PdfInvoiceGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomerViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    private val businessRepository: BusinessRepository,
    private val inventoryRepository: InventoryRepository,
    private val aiRepository: AIRepository
) : ViewModel() {

    private val _currentCustomer = MutableStateFlow<Customer?>(null)
    val currentCustomer: StateFlow<Customer?> = _currentCustomer.asStateFlow()

    private val _currentProfile = MutableStateFlow<Profile?>(null)
    val currentProfile: StateFlow<Profile?> = _currentProfile.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _inventory = MutableStateFlow<Map<String, Inventory>>(emptyMap())
    val inventory: StateFlow<Map<String, Inventory>> = _inventory.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _customerOrders = MutableStateFlow<List<Order>>(emptyList())
    val customerOrders: StateFlow<List<Order>> = _customerOrders.asStateFlow()

    private val _orderItemsMap = MutableStateFlow<Map<String, List<OrderItem>>>(emptyMap())
    val orderItemsMap: StateFlow<Map<String, List<OrderItem>>> = _orderItemsMap.asStateFlow()

    private val _wishlist = MutableStateFlow<Set<String>>(emptySet())
    val wishlist: StateFlow<Set<String>> = _wishlist.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _aiInsights = MutableStateFlow<List<String>>(emptyList())
    val aiInsights: StateFlow<List<String>> = _aiInsights.asStateFlow()

    fun loadCustomerData(profileId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val profile = customerRepository.getProfileById(profileId)
                _currentProfile.value = profile

                var customer = customerRepository.getCustomerByProfileId(profileId)
                if (customer == null && profile != null) {
                    customer = Customer(
                        id = profile.id,
                        businessId = profile.businessId ?: "",
                        name = profile.fullName,
                        email = null,
                        phone = profile.phoneNumber,
                        creditBalance = 0.0,
                        loyaltyPoints = 50
                    )
                }
                _currentCustomer.value = customer

                val businessList = businessRepository.getBusinesses()
                if (businessList.isNotEmpty()) {
                    val defaultBusinessId = businessList.first().id
                    val prodList = businessRepository.getProducts(defaultBusinessId)
                    _products.value = prodList

                    val invMap = mutableMapOf<String, Inventory>()
                    for (p in prodList) {
                        val inv = inventoryRepository.getInventoryForProduct(p.id)
                        if (inv != null) invMap[p.id] = inv
                    }
                    _inventory.value = invMap

                    // Load AI Recommendations based on real catalog
                    generateCustomerAIInsights(customer, prodList)
                }

                if (customer != null) {
                    val orders = customerRepository.getOrdersForCustomer(customer.id)
                    _customerOrders.value = orders.sortedByDescending { it.createdAt }

                    val itemMap = mutableMapOf<String, List<OrderItem>>()
                    for (o in orders) {
                        val items = customerRepository.getOrderItemsForOrder(o.id)
                        itemMap[o.id] = items
                    }
                    _orderItemsMap.value = itemMap
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load catalog: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun generateCustomerAIInsights(customer: Customer?, prodList: List<Product>) {
        val insights = mutableListOf<String>()
        val name = customer?.name ?: "Customer"
        insights.add("Hello $name! Here are your personal shopping highlights.")
        if (prodList.isNotEmpty()) {
            val topCategory = prodList.mapNotNull { it.category }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            if (topCategory != null) {
                insights.add("Popular category in store today: $topCategory")
            }
            val discounted = prodList.filter { it.discount > 0 }
            if (discounted.isNotEmpty()) {
                insights.add("${discounted.size} items are currently on special discount!")
            }
        }
        if ((customer?.creditBalance ?: 0.0) > 0) {
            insights.add("You have ₹${String.format("%.2f", customer?.creditBalance)} pending credit due.")
        }
        _aiInsights.value = insights
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun toggleWishlist(productId: String) {
        val current = _wishlist.value.toMutableSet()
        if (current.contains(productId)) {
            current.remove(productId)
        } else {
            current.add(productId)
        }
        _wishlist.value = current
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        val currentList = _cartItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            val existing = currentList[index]
            currentList[index] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            currentList.add(CartItem(product = product, quantity = quantity))
        }
        _cartItems.value = currentList
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        val currentList = _cartItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == productId }
        if (index >= 0) {
            val existing = currentList[index]
            val newQty = existing.quantity + delta
            if (newQty <= 0) {
                currentList.removeAt(index)
            } else {
                currentList[index] = existing.copy(quantity = newQty)
            }
            _cartItems.value = currentList
        }
    }

    fun removeFromCart(productId: String) {
        _cartItems.value = _cartItems.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun checkout(paymentMethod: String, onComplete: (Boolean, String?) -> Unit) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            onComplete(false, "Cart is empty")
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val defaultBusinessId = items.first().product.businessId
                val customerId = _currentCustomer.value?.id

                var subtotal = 0.0
                var totalGst = 0.0

                val orderItems = items.map { cartItem ->
                    val lineSub = cartItem.product.price * cartItem.quantity
                    val lineGst = lineSub * (cartItem.product.gst / 100.0)
                    subtotal += lineSub
                    totalGst += lineGst

                    OrderItem(
                        orderId = "",
                        productId = cartItem.product.id,
                        quantity = cartItem.quantity,
                        priceAtTime = cartItem.product.price
                    )
                }

                val grandTotal = subtotal + totalGst
                val isCod = paymentMethod.contains("Cash", ignoreCase = true) || paymentMethod.contains("COD", ignoreCase = true)
                val computedPaymentStatus = if (isCod) "UNPAID (COD)" else "PAID"

                val order = Order(
                    businessId = defaultBusinessId,
                    customerId = customerId ?: _currentProfile.value?.id,
                    totalAmount = grandTotal,
                    status = OrderStatus.PLACED,
                    paymentStatus = computedPaymentStatus,
                    paymentMethod = paymentMethod
                )

                val createdOrder = customerRepository.createOrder(order, orderItems)
                if (createdOrder != null) {
                    // Deduct stock in Supabase for each purchased product
                    for (ci in items) {
                        val currentInv = _inventory.value[ci.product.id]
                        val currentQty = currentInv?.quantity ?: 0
                        val newQty = maxOf(0, currentQty - ci.quantity)
                        inventoryRepository.updateInventoryQuantity(ci.product.id, newQty)
                    }

                    // Append created order immediately to customerOrders state flow
                    val currentList = _customerOrders.value.toMutableList()
                    currentList.removeAll { it.id == createdOrder.id }
                    currentList.add(0, createdOrder)
                    _customerOrders.value = currentList
                    _orderItemsMap.value = _orderItemsMap.value + (createdOrder.id to orderItems)

                    // Reload fresh customer data & clear cart
                    _currentProfile.value?.id?.let { loadCustomerData(it) }
                    clearCart()
                    onComplete(true, createdOrder.id)
                } else {
                    onComplete(false, "Database persistence failed. Order not recorded.")
                }
            } catch (e: Exception) {
                android.util.Log.e("CHECKOUT_VM", "[CHECKOUT_EXCEPTION] ${e.message}", e)
                onComplete(false, e.localizedMessage ?: "Checkout error")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearAllState() {
        _currentCustomer.value = null
        _currentProfile.value = null
        _cartItems.value = emptyList()
        _customerOrders.value = emptyList()
        _orderItemsMap.value = emptyMap()
        _wishlist.value = emptySet()
        _searchQuery.value = ""
        _selectedCategory.value = null
        _aiInsights.value = emptyList()
    }

    fun payCredit(amount: Double, onResult: (Boolean) -> Unit) {
        val custId = _currentCustomer.value?.id ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val success = customerRepository.payCustomerCredit(custId, amount)
            if (success) {
                _currentProfile.value?.id?.let { loadCustomerData(it) }
            }
            _isLoading.value = false
            onResult(success)
        }
    }

    fun updateProfile(name: String, phone: String, onResult: (Boolean) -> Unit) {
        val profileId = _currentProfile.value?.id ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val success = customerRepository.updateCustomerProfile(profileId, name, phone)
            if (success) {
                loadCustomerData(profileId)
            }
            _isLoading.value = false
            onResult(success)
        }
    }

    fun generatePdfInvoice(context: Context, order: Order) {
        val items = _orderItemsMap.value[order.id] ?: emptyList()
        val productsMap = _products.value.associateBy { it.id }
        PdfInvoiceGenerator.generateAndOpenInvoice(
            context = context,
            order = order,
            items = items,
            productsMap = productsMap,
            customer = _currentCustomer.value
        )
    }

    fun searchProduct(query: String): Product? {
        val clean = query.trim()
        if (clean.isEmpty()) return null
        return _products.value.find { p ->
            p.barcode.equals(clean, ignoreCase = true) ||
            p.qrCode.equals(clean, ignoreCase = true) ||
            p.productCode.equals(clean, ignoreCase = true) ||
            p.sku.equals(clean, ignoreCase = true) ||
            p.name.contains(clean, ignoreCase = true)
        }
    }
}
