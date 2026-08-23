package com.smartbiz.app.ui.screens.customer

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderStatus
import com.smartbiz.app.data.model.Product
import com.smartbiz.app.data.repository.CartItem
import com.smartbiz.app.ui.viewmodel.AuthViewModel
import com.smartbiz.app.ui.viewmodel.CustomerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDashboardScreen(
    customerViewModel: CustomerViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    onLogoutClick: (() -> Unit)? = null
) {
    var selectedTab by remember { mutableStateOf(0) }
    val currentUser by authViewModel.currentUser.collectAsState(initial = null)
    val context = LocalContext.current

    val customer by customerViewModel.currentCustomer.collectAsState()
    val profile by customerViewModel.currentProfile.collectAsState()
    val products by customerViewModel.products.collectAsState()
    val inventoryMap by customerViewModel.inventory.collectAsState()
    val cartItems by customerViewModel.cartItems.collectAsState()
    val orders by customerViewModel.customerOrders.collectAsState()
    val isLoading by customerViewModel.isLoading.collectAsState()

    var showCartSheet by remember { mutableStateOf(false) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }
    var showPayCreditDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var orderSuccessId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentUser) {
        currentUser?.id?.let {
            customerViewModel.loadCustomerData(it)
        }
    }

    val totalCartCount = cartItems.sumOf { it.quantity }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { authViewModel.logout() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back / Logout"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "SmartBiz Retail",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Welcome, ${profile?.fullName ?: customer?.name ?: "Customer"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCartSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (totalCartCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text("$totalCartCount")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.LocalShipping, contentDescription = "Deliveries") },
                    label = { Text("Deliveries", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Store, contentDescription = "Products") },
                    label = { Text("Products", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Reports") },
                    label = { Text("Reports", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (isLoading && products.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                when (selectedTab) {
                    0 -> CustomerHomeTab(
                        customerViewModel = customerViewModel,
                        customer = customer,
                        products = products,
                        onProductClick = { selectedProductForDetail = it },
                        onPayCreditClick = { showPayCreditDialog = true },
                        onNavigateToDeliveries = { selectedTab = 1 },
                        onNavigateToReports = { selectedTab = 3 }
                    )
                    1 -> CustomerDeliveriesTab(orders = orders, customerViewModel = customerViewModel)
                    2 -> CustomerProductsTab(
                        customerViewModel = customerViewModel,
                        onProductClick = { selectedProductForDetail = it }
                    )
                    3 -> CustomerReportsTab(
                        orders = orders,
                        customerViewModel = customerViewModel
                    )
                    4 -> CustomerProfileTab(
                        customer = customer,
                        profile = profile,
                        ordersCount = orders.size,
                        totalSpent = orders.sumOf { it.totalAmount },
                        onEditProfileClick = { showEditProfileDialog = true },
                        onLogoutClick = {
                            customerViewModel.clearAllState()
                            authViewModel.logout()
                            onLogoutClick?.invoke()
                        }
                    )
                }
            }
        }
    }

    // Product Detail Modal
    selectedProductForDetail?.let { product ->
        val inv = inventoryMap[product.id]
        CustomerProductDetailDialog(
            product = product,
            inventory = inv,
            isWishlisted = customerViewModel.wishlist.collectAsState().value.contains(product.id),
            onDismiss = { selectedProductForDetail = null },
            onAddToCart = { qty ->
                customerViewModel.addToCart(product, qty)
                Toast.makeText(context, "Added ${product.name} to Cart", Toast.LENGTH_SHORT).show()
                selectedProductForDetail = null
            },
            onBuyNow = { qty ->
                customerViewModel.addToCart(product, qty)
                selectedProductForDetail = null
                showCartSheet = true
            },
            onToggleWishlist = {
                customerViewModel.toggleWishlist(product.id)
            }
        )
    }

    // Cart Sheet
    if (showCartSheet) {
        CustomerCartBottomSheet(
            cartItems = cartItems,
            onDismiss = { showCartSheet = false },
            onUpdateQuantity = { id, delta -> customerViewModel.updateCartQuantity(id, delta) },
            onRemoveItem = { id -> customerViewModel.removeFromCart(id) },
            onClearCart = { customerViewModel.clearCart() },
            onCheckoutClick = {
                showCartSheet = false
                showCheckoutDialog = true
            }
        )
    }

    LaunchedEffect(Unit) {
        com.smartbiz.app.util.PaymentBus.events.collect { result ->
            when (result) {
                is com.smartbiz.app.util.RazorpayResult.Success -> {
                    val pId = result.paymentId ?: "TXN_${System.currentTimeMillis()}"
                    Toast.makeText(context, "Payment Successful! Processing Order...", Toast.LENGTH_SHORT).show()
                    customerViewModel.checkout("Razorpay ($pId)") { success, orderId ->
                        if (success) {
                            orderSuccessId = orderId
                        } else {
                            Toast.makeText(context, "Payment success, but order creation failed.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                is com.smartbiz.app.util.RazorpayResult.Error -> {
                    Toast.makeText(context, "Payment Cancelled / Failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Checkout Confirmation Dialog
    if (showCheckoutDialog) {
        CustomerCheckoutDialog(
            cartItems = cartItems,
            onDismiss = { showCheckoutDialog = false },
            onConfirmCheckout = { paymentMethod ->
                customerViewModel.checkout(paymentMethod) { success, resultMsg ->
                    showCheckoutDialog = false
                    if (success) {
                        orderSuccessId = resultMsg
                    } else {
                        Toast.makeText(context, resultMsg ?: "Order failed. Please try again.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    // Order Success Dialog
    orderSuccessId?.let { oId ->
        AlertDialog(
            onDismissRequest = { orderSuccessId = null },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp)) },
            title = { Text("Order Placed Successfully!") },
            text = { Text("Thank you for your purchase. Order ID: ${oId.take(8).uppercase()}\nStock has been updated.") },
            confirmButton = {
                Button(onClick = { orderSuccessId = null }) {
                    Text("OK")
                }
            }
        )
    }

    // Pay Credit Balance Dialog
    if (showPayCreditDialog && customer != null) {
        CustomerPayCreditDialog(
            currentBalance = customer?.creditBalance ?: 0.0,
            onDismiss = { showPayCreditDialog = false },
            onPayConfirm = { amount ->
                customerViewModel.payCredit(amount) { success ->
                    showPayCreditDialog = false
                    if (success) {
                        Toast.makeText(context, "Credit balance updated!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to update credit balance", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        CustomerEditProfileDialog(
            currentName = profile?.fullName ?: customer?.name ?: "",
            currentPhone = profile?.phoneNumber ?: customer?.phone ?: "",
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, phone ->
                customerViewModel.updateProfile(name, phone) { success ->
                    showEditProfileDialog = false
                    if (success) {
                        Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to update profile", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

@Composable
fun CustomerHomeTab(
    customerViewModel: CustomerViewModel,
    customer: Customer?,
    products: List<Product>,
    onProductClick: (Product) -> Unit,
    onPayCreditClick: () -> Unit,
    onNavigateToDeliveries: () -> Unit,
    onNavigateToReports: () -> Unit
) {
    val context = LocalContext.current
    val aiInsights by customerViewModel.aiInsights.collectAsState()
    var searchResultProduct by remember { mutableStateOf<Product?>(null) }
    var showNotFoundAlert by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Customer Product Search Bar (No barcode scanner)
        var searchQueryText by remember { mutableStateOf("") }
        OutlinedTextField(
            value = searchQueryText,
            onValueChange = { query ->
                searchQueryText = query
                if (query.isNotBlank()) {
                    val match = customerViewModel.searchProduct(query)
                    if (match != null) {
                        searchResultProduct = match
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search products by name or category...", style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            trailingIcon = {
                if (searchQueryText.isNotEmpty()) {
                    IconButton(onClick = { searchQueryText = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // AI Shopping Assistant Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "AI SHOPPING ASSISTANT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                aiInsights.forEach { insight ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(insight, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Outstanding Credit Card
        val credit = customer?.creditBalance ?: 0.0
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "OUTSTANDING CREDIT BALANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "₹${String.format("%.2f", credit)}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (credit > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    if (credit > 0) {
                        Button(onClick = onPayCreditClick, shape = RoundedCornerShape(8.dp)) {
                            Text("Pay Now")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Loyalty Points Card
        val points = customer?.loyaltyPoints ?: 0
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CardMembership, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("LOYALTY REWARDS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("$points pts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (points % 100) / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${100 - (points % 100)} points until next reward voucher",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Navigation Links
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onNavigateToReports,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Purchase History", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onNavigateToDeliveries,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Order Tracker", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Recommended Products Section
        Text(
            "Recommended for You",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (products.isEmpty()) {
            Text(
                "No products available currently.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        } else {
            products.take(6).forEach { prod ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onProductClick(prod) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(prod.category ?: "General", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            Text("₹${String.format("%.2f", prod.price)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = {
                            customerViewModel.addToCart(prod, 1)
                            Toast.makeText(context, "Added to cart", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = "Add to Cart", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    searchResultProduct?.let { found ->
        CustomerProductDetailDialog(
            product = found,
            inventory = customerViewModel.inventory.collectAsState().value[found.id],
            isWishlisted = customerViewModel.wishlist.collectAsState().value.contains(found.id),
            onDismiss = { searchResultProduct = null },
            onAddToCart = { qty ->
                customerViewModel.addToCart(found, qty)
                Toast.makeText(context, "Added ${found.name} to Cart", Toast.LENGTH_SHORT).show()
                searchResultProduct = null
            },
            onBuyNow = { qty ->
                customerViewModel.addToCart(found, qty)
                searchResultProduct = null
            },
            onToggleWishlist = { customerViewModel.toggleWishlist(found.id) }
        )
    }

    if (showNotFoundAlert) {
        AlertDialog(
            onDismissRequest = { showNotFoundAlert = false },
            title = { Text("Product Not Found") },
            text = { Text("No matching product was found in the store catalog for your search query.") },
            confirmButton = {
                TextButton(onClick = { showNotFoundAlert = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun CustomerProductsTab(
    customerViewModel: CustomerViewModel,
    onProductClick: (Product) -> Unit
) {
    val products by customerViewModel.products.collectAsState()
    val searchQuery by customerViewModel.searchQuery.collectAsState()
    val selectedCategory by customerViewModel.selectedCategory.collectAsState()
    val wishlist by customerViewModel.wishlist.collectAsState()

    val categories = remember(products) {
        listOf("All") + products.mapNotNull { it.category }
            .filterNot { 
                it.contains("Electronics", ignoreCase = true) || 
                it.contains("Pet", ignoreCase = true) || 
                it.contains("Phone", ignoreCase = true) 
            }
            .distinct()
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { p ->
            val cat = p.category ?: ""
            val isSupermarket = !cat.contains("Electronics", ignoreCase = true) && !cat.contains("Pet", ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() || p.name.contains(searchQuery, ignoreCase = true) || (p.category?.contains(searchQuery, ignoreCase = true) == true)
            val matchesCat = selectedCategory == null || selectedCategory == "All" || p.category == selectedCategory
            isSupermarket && matchesSearch && matchesCat
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { customerViewModel.setSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search product catalog...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                { IconButton(onClick = { customerViewModel.setSearchQuery("") }) { Icon(Icons.Default.Clear, contentDescription = null) } }
            } else null,
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                val isSelected = (selectedCategory == null && cat == "All") || selectedCategory == cat
                FilterChip(
                    selected = isSelected,
                    onClick = { customerViewModel.setSelectedCategory(if (cat == "All") null else cat) },
                    label = { Text(cat) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredProducts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matching products found.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredProducts) { product ->
                    val isWish = wishlist.contains(product.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProductClick(product) },
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                IconButton(
                                    onClick = { customerViewModel.toggleWishlist(product.id) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(
                                        if (isWish) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = null,
                                        tint = if (isWish) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(product.category ?: "General", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("₹${String.format("%.2f", product.price)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                IconButton(
                                    onClick = { customerViewModel.addToCart(product, 1) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.AddShoppingCart, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerDeliveriesTab(
    orders: List<Order>,
    customerViewModel: CustomerViewModel
) {
    var filterStatus by remember { mutableStateOf<String>("All") }
    val context = LocalContext.current

    val filteredOrders = remember(orders, filterStatus) {
        val target = filterStatus.uppercase().trim()
        if (target == "ALL") {
            orders
        } else {
            orders.filter { order ->
                val st = order.status.name.uppercase()
                when (target) {
                    "PLACED" -> st == "PLACED" || st == "PENDING"
                    "CONFIRMED" -> st == "CONFIRMED"
                    "PACKED" -> st == "PACKED"
                    "SHIPPED" -> st == "SHIPPED"
                    "OUT_FOR_DELIVERY", "OUT FOR DELIVERY" -> st == "OUT_FOR_DELIVERY"
                    "DELIVERED" -> st == "DELIVERED"
                    "COMPLETED" -> st == "COMPLETED"
                    "CANCELLED" -> st == "CANCELLED"
                    else -> st == target
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Order Deliveries & Tracking", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "PLACED", "CONFIRMED", "PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED")) { st ->
                FilterChip(
                    selected = filterStatus == st,
                    onClick = { filterStatus = st },
                    label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No orders found matching '$filterStatus'.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(filteredOrders) { order ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Order #${order.id.take(8).uppercase()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Placed: ${order.createdAt?.take(10) ?: "Today"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when (order.status) {
                                        OrderStatus.DELIVERED, OrderStatus.COMPLETED -> Color(0xFFE8F5E9)
                                        OrderStatus.CANCELLED -> Color(0xFFFFEBEE)
                                        else -> Color(0xFFFFF3E0)
                                    }
                                ) {
                                    Text(
                                        order.status.name,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (order.status) {
                                            OrderStatus.DELIVERED, OrderStatus.COMPLETED -> Color(0xFF2E7D32)
                                            OrderStatus.CANCELLED -> Color(0xFFC62828)
                                            else -> Color(0xFFE65100)
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Amount: ₹${String.format("%.2f", order.totalAmount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Payment: ${order.paymentStatus} (${order.paymentMethod ?: "Online"})", style = MaterialTheme.typography.bodySmall, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            val deliveryEstimate = if (order.status == OrderStatus.DELIVERED || order.status == OrderStatus.COMPLETED) {
                                "Delivered"
                            } else if (order.status == OrderStatus.CANCELLED) {
                                "Order Cancelled"
                            } else if (order.status == OrderStatus.PLACED) {
                                "Delivery time will be updated after confirmation."
                            } else {
                                "Expected Delivery: Within 24-48 hours"
                            }
                            Text(deliveryEstimate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            Spacer(modifier = Modifier.height(12.dp))

                            // 6-Step Delivery Progress Tracker
                            Text("Delivery Tracking Timeline", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))

                            val steps = listOf("Placed", "Confirmed", "Packed", "Shipped", "Out for Delivery", "Delivered")
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                steps.forEach { step ->
                                    val isDone = isDeliveryStepDone(order.status, step)
                                    TimelineStep(step, isDone = isDone)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { customerViewModel.generatePdfInvoice(context, order) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Invoice / PDF", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun isDeliveryStepDone(status: OrderStatus, step: String): Boolean {
    val rank = when (status) {
        OrderStatus.PLACED, OrderStatus.PENDING -> 1
        OrderStatus.CONFIRMED -> 2
        OrderStatus.PACKED -> 3
        OrderStatus.SHIPPED -> 4
        OrderStatus.OUT_FOR_DELIVERY -> 5
        OrderStatus.DELIVERED, OrderStatus.COMPLETED -> 6
        OrderStatus.CANCELLED -> 0
    }
    val requiredRank = when (step) {
        "Placed" -> 1
        "Confirmed" -> 2
        "Packed" -> 3
        "Shipped" -> 4
        "Out for Delivery" -> 5
        "Delivered" -> 6
        else -> 99
    }
    return rank >= requiredRank
}

@Composable
fun TimelineStep(label: String, isDone: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(
                    if (isDone) MaterialTheme.colorScheme.primary else Color.LightGray,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = if (isDone) MaterialTheme.colorScheme.primary else Color.Gray)
    }
}

@Composable
fun CustomerReportsTab(
    orders: List<Order>,
    customerViewModel: CustomerViewModel
) {
    val context = LocalContext.current
    val profile by customerViewModel.currentProfile.collectAsState()
    
    LaunchedEffect(profile?.id) {
        profile?.id?.let { customerViewModel.loadCustomerData(it) }
    }

    val totalSpent = orders.sumOf { it.totalAmount }
    val totalOrders = orders.size
    val estimatedSavings = totalSpent * 0.05 // 5% promotional savings estimate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Customer Spending & Reports", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Spent", style = MaterialTheme.typography.labelSmall)
                    Text("₹${String.format("%.2f", totalSpent)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Orders", style = MaterialTheme.typography.labelSmall)
                    Text("$totalOrders", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Total Savings from Discounts", style = MaterialTheme.typography.labelSmall)
                    Text("₹${String.format("%.2f", estimatedSavings)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Invoices & Receipts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        if (orders.isEmpty()) {
            Text("No order invoices available.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        } else {
            orders.forEach { order ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Invoice #${order.id.take(8).uppercase()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Amount: ₹${String.format("%.2f", order.totalAmount)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        OutlinedButton(onClick = {
                            customerViewModel.generatePdfInvoice(context, order)
                        }, shape = RoundedCornerShape(8.dp)) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProfileTab(
    customer: Customer?,
    profile: com.smartbiz.app.data.model.Profile?,
    ordersCount: Int,
    totalSpent: Double = 0.0,
    onEditProfileClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    var notificationsEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(80.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                (profile?.fullName ?: customer?.name ?: "C").take(1).uppercase(),
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(profile?.fullName ?: customer?.name ?: "Customer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(customer?.email ?: "Registered Customer", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(profile?.phoneNumber ?: customer?.phone ?: "No phone added", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onEditProfileClick, shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Edit Profile Details")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ACCOUNT SUMMARY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Purchases")
                    Text("$ordersCount Orders (₹${String.format("%.2f", totalSpent)})", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Loyalty Points")
                    Text("${customer?.loyaltyPoints ?: 0} Pts", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Credit Balance")
                    Text("₹${String.format("%.2f", customer?.creditBalance ?: 0.0)}", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("PREFERENCES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Push Notifications")
                    Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onLogoutClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Logout of SmartBiz")
        }
    }
}

@Composable
fun CustomerProductDetailDialog(
    product: Product,
    inventory: com.smartbiz.app.data.model.Inventory?,
    isWishlisted: Boolean,
    onDismiss: () -> Unit,
    onAddToCart: (Int) -> Unit,
    onBuyNow: (Int) -> Unit,
    onToggleWishlist: () -> Unit
) {
    var quantity by remember { mutableStateOf(1) }
    val stockQty = inventory?.quantity ?: 10

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {},
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(product.category ?: "General", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = onToggleWishlist) {
                        Icon(
                            if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isWishlisted) Color.Red else Color.Gray
                        )
                    }
                }

                Text(product.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (!product.brand.isNullOrEmpty()) {
                    Text("Brand: ${product.brand}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("₹${String.format("%.2f", product.price)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    if (product.gst > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("+ ${product.gst}% GST", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Text("Product Details", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(product.description ?: "High-quality retail product available for instant order.", style = MaterialTheme.typography.bodyMedium)

                Spacer(modifier = Modifier.height(12.dp))
                Text("Stock Status: ${if (stockQty > 0) "$stockQty items available in store" else "Out of Stock"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = if (stockQty > 0) Color(0xFF2E7D32) else Color.Red)
                if (!inventory?.batchNumber.isNullOrEmpty()) {
                    Text("Batch: ${inventory?.batchNumber}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                if (!inventory?.expiryDate.isNullOrEmpty()) {
                    Text("Expiry Date: ${inventory?.expiryDate}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Quantity: ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    OutlinedIconButton(onClick = { if (quantity > 1) quantity-- }, modifier = Modifier.size(32.dp)) {
                        Text("-")
                    }
                    Text("$quantity", modifier = Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedIconButton(onClick = { if (quantity < stockQty) quantity++ }, modifier = Modifier.size(32.dp)) {
                        Text("+")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onAddToCart(quantity) }, modifier = Modifier.weight(1f)) {
                        Text("Add to Cart")
                    }
                    Button(onClick = { onBuyNow(quantity) }, modifier = Modifier.weight(1f)) {
                        Text("Buy Now")
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerCartBottomSheet(
    cartItems: List<CartItem>,
    onDismiss: () -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onCheckoutClick: () -> Unit
) {
    val subtotal = cartItems.sumOf { it.product.price * it.quantity }
    val totalGst = cartItems.sumOf { (it.product.price * it.quantity) * (it.product.gst / 100.0) }
    val grandTotal = subtotal + totalGst

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Shopping Cart", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (cartItems.isNotEmpty()) {
                    TextButton(onClick = onClearCart) { Text("Clear All") }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            if (cartItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    Text("Your cart is empty.", color = Color.Gray)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(cartItems) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("₹${String.format("%.2f", item.product.price)} x ${item.quantity}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                            OutlinedIconButton(onClick = { onUpdateQuantity(item.product.id, -1) }, modifier = Modifier.size(28.dp)) { Text("-") }
                            Text("${item.quantity}", modifier = Modifier.padding(horizontal = 8.dp), fontWeight = FontWeight.Bold)
                            OutlinedIconButton(onClick = { onUpdateQuantity(item.product.id, 1) }, modifier = Modifier.size(28.dp)) { Text("+") }
                            IconButton(onClick = { onRemoveItem(item.product.id) }) { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red) }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal")
                    Text("₹${String.format("%.2f", subtotal)}")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Estimated GST")
                    Text("₹${String.format("%.2f", totalGst)}")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Grand Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("₹${String.format("%.2f", grandTotal)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = onCheckoutClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Text("Proceed to Checkout (₹${String.format("%.2f", grandTotal)})")
                }
            }
        }
    }
}

@Composable
fun CustomerCheckoutDialog(
    cartItems: List<CartItem>,
    onDismiss: () -> Unit,
    onConfirmCheckout: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPayment by remember { mutableStateOf("Razorpay Payment Gateway") }
    val grandTotal = cartItems.sumOf { (it.product.price * it.quantity) * (1.0 + it.product.gst / 100.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Checkout Order") },
        text = {
            Column {
                Text("Total Payable: ₹${String.format("%.2f", grandTotal)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Select Payment Method:", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(8.dp))
                listOf("Razorpay Payment Gateway", "UPI / Instant Pay", "Cash on Delivery", "Store Credit Balance").forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPayment = mode }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedPayment == mode, onClick = { selectedPayment = mode })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(mode)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (selectedPayment == "Razorpay Payment Gateway" && context is android.app.Activity) {
                    val tempOrderId = java.util.UUID.randomUUID().toString()
                    com.smartbiz.app.util.RazorpayPaymentManager.startPayment(
                        activity = context,
                        orderId = tempOrderId,
                        amount = grandTotal,
                        customerName = "SmartBiz Customer",
                        customerEmail = "customer@smartbiz.com",
                        customerPhone = "9876543210"
                    )
                    onDismiss()
                } else {
                    onConfirmCheckout(selectedPayment)
                }
            }) {
                Text(if (selectedPayment == "Razorpay Payment Gateway") "Pay with Razorpay" else "Place Order")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CustomerPayCreditDialog(
    currentBalance: Double,
    onDismiss: () -> Unit,
    onPayConfirm: (Double) -> Unit
) {
    var amountText by remember { mutableStateOf(String.format("%.2f", currentBalance)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay Outstanding Credit") },
        text = {
            Column {
                Text("Current Credit Balance: ₹${String.format("%.2f", currentBalance)}")
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Payment Amount (₹)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt > 0) onPayConfirm(amt)
            }) {
                Text("Pay Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CustomerEditProfileDialog(
    currentName: String,
    currentPhone: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var phone by remember { mutableStateOf(currentPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Customer Profile") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name, phone) }) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
