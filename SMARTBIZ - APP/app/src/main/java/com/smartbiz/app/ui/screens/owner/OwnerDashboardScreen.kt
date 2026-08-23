package com.smartbiz.app.ui.screens.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartbiz.app.ui.theme.*

import androidx.hilt.navigation.compose.hiltViewModel
import com.smartbiz.app.ui.viewmodel.DashboardViewModel
import com.smartbiz.app.ui.viewmodel.NotificationViewModel
import com.smartbiz.app.ui.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    onLogoutClick: (() -> Unit)? = null
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showNotifications by remember { mutableStateOf(false) }
    
    val currentUser by authViewModel.currentUser.collectAsState(initial = null)
    val notifications by notificationViewModel.notifications.collectAsState()
    val unreadCount = notifications.count { !it.isRead }
    
    LaunchedEffect(Unit) {
        viewModel.fetchBusinesses()
        viewModel.observeInventoryChanges()
    }
    
    LaunchedEffect(currentUser) {
        currentUser?.id?.let { notificationViewModel.fetchAndObserveNotifications(it) }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1) {
            val bizId = viewModel.businesses.value.firstOrNull()?.id
            if (bizId != null) {
                viewModel.fetchOrders(bizId)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(32.dp))
                        Text(
                            text = "SmartBiz AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { /* Open Drawer */ }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showNotifications = true }) {
                            if (unreadCount > 0) {
                                BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                                }
                            } else {
                                Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                            }
                        }
                        
                        DropdownMenu(
                            expanded = showNotifications,
                            onDismissRequest = { showNotifications = false },
                            modifier = Modifier.width(300.dp).heightIn(max = 400.dp)
                        ) {
                            Text("Notifications", modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Bold)
                            HorizontalDivider()
                            if (notifications.isEmpty()) {
                                DropdownMenuItem(text = { Text("No notifications.") }, onClick = {})
                            } else {
                                notifications.forEach { notif ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(notif.title, fontWeight = if (notif.isRead) FontWeight.Normal else FontWeight.Bold)
                                                Text(notif.body, style = MaterialTheme.typography.bodySmall)
                                            }
                                        },
                                        onClick = {
                                            notificationViewModel.markAsRead(notif.id)
                                        }
                                    )
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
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
                    onClick = { selectedTab = 0 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.List, contentDescription = "Orders") },
                    label = { Text("Orders", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Products") },
                    label = { Text("Products", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Reports") },
                    label = { Text("Reports", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.AccountBalance, contentDescription = "Finance") },
                    label = { Text("Finance", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 5,
                    onClick = { selectedTab = 5 },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val aiInsight by viewModel.healthScore.collectAsState()
            val orders by viewModel.orders.collectAsState()
            
            var showAddProductDialog by remember { mutableStateOf(false) }
            
            when (selectedTab) {
                0 -> HomeTabContent(
                    aiInsight = aiInsight, 
                    orders = orders,
                    products = viewModel.products.collectAsState().value,
                    inventoryMap = viewModel.inventory.collectAsState().value,
                    viewModel = viewModel,
                    onAddStock = { 
                        selectedTab = 2
                        showAddProductDialog = true 
                    }
                )
                1 -> OrdersTabContent(orders) { order, nextStatus, callback ->
                    viewModel.updateOrderStatus(order, nextStatus, callback)
                }
                2 -> ProductsTabContent(viewModel, showAddProductDialog) { showAddProductDialog = false }
                3 -> ReportsTabContent(aiInsight, orders)
                4 -> com.smartbiz.app.ui.screens.finance.CustomerFinanceScreen(
                    viewModel = hiltViewModel<com.smartbiz.app.ui.viewmodel.CustomerFinanceViewModel>(),
                    isReadOnly = false
                )
                5 -> ProfileTabContent(onLogoutClick = onLogoutClick)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTabContent(
    aiInsight: String, 
    orders: List<com.smartbiz.app.data.model.Order>,
    products: List<com.smartbiz.app.data.model.Product>,
    inventoryMap: Map<String, com.smartbiz.app.data.model.Inventory>,
    viewModel: DashboardViewModel,
    onAddStock: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Derived Real-time metrics
    val totalRevenue = orders.filter { it.status.name == "COMPLETED" }.sumOf { it.totalAmount }
    val todayOrders = orders.filter { it.status.name == "COMPLETED" && it.createdAt?.contains(java.time.LocalDate.now().toString()) == true }
    val todaySales = todayOrders.sumOf { it.totalAmount }
    val averageMargin = if (products.isNotEmpty()) {
        products.map { (it.price - it.purchasePrice) / it.price.coerceAtLeast(1.0) }
            .average()
            .coerceIn(0.0, 1.0)
    } else {
        0.45
    }
    val todayProfit = todaySales * averageMargin
    val monthlyProfit = totalRevenue * averageMargin
    val inventoryValue = products.sumOf { it.price * (inventoryMap[it.id]?.quantity ?: 0) }
    
    val lowStockCount = inventoryMap.values.count { it.quantity > 0 && it.quantity <= it.lowStockThreshold }
    val outOfStockCount = inventoryMap.values.count { it.quantity == 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Embed Product Lookup Widget
        com.smartbiz.app.ui.screens.ProductLookupWidget(
            onScanClick = {
                // Since this uses the camera, we would navigate to a scanner screen
                // or invoke the scanner contract here. We'll simplify and say it launches the scanner.
                // Navigation to InventoryScreen which has scanner will work for now,
                // but the requested widget is added.
                onAddStock() // reuse for navigation for now
            },
            onManualSearch = { query ->
                val foundProduct = viewModel.searchProduct(query)
                if (foundProduct != null) {
                    // In a full navigation setup, we'd navigate to ProductDetailsScreen passing the product id
                    android.widget.Toast.makeText(context, "Found: ${foundProduct.name}", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Product Not Found", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text("Business Overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        
    var showCreateInvoiceDialog by remember { mutableStateOf(false) }
    var selectedProductForInvoice by remember { mutableStateOf(products.firstOrNull()) }
    var invoiceQtyStr by remember { mutableStateOf("1") }
    var customerNameStr by remember { mutableStateOf("Walk-in Customer") }
    var customerPhoneStr by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("Cash") }

    LaunchedEffect(products) {
        if (selectedProductForInvoice == null && products.isNotEmpty()) {
            selectedProductForInvoice = products.first()
        }
    }

    if (showCreateInvoiceDialog) {
        val qty = invoiceQtyStr.toIntOrNull() ?: 1
        val selectedProd = selectedProductForInvoice
        val unitPrice = selectedProd?.price ?: 0.0
        val subtotal = unitPrice * qty
        val gstAmount = subtotal * 0.18
        val netTotal = subtotal + gstAmount

        AlertDialog(
            onDismissRequest = { showCreateInvoiceDialog = false },
            title = { Text("Generate New Invoice", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Select Product:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    if (products.isEmpty()) {
                        Text("No products in inventory. Please add products first.", color = Color.Red, style = MaterialTheme.typography.bodySmall)
                    } else {
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = selectedProd?.name ?: "Select Product",
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                products.forEach { prod ->
                                    DropdownMenuItem(
                                        text = { Text("${prod.name} (₹${prod.price})") },
                                        onClick = {
                                            selectedProductForInvoice = prod
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = invoiceQtyStr,
                        onValueChange = { invoiceQtyStr = it },
                        label = { Text("Quantity") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = customerNameStr,
                        onValueChange = { customerNameStr = it },
                        label = { Text("Customer Name") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = customerPhoneStr,
                        onValueChange = { customerPhoneStr = it },
                        label = { Text("Customer Phone (Optional)") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Payment Method:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Cash", "UPI", "Card").forEach { mode ->
                            FilterChip(
                                selected = paymentMode == mode,
                                onClick = { paymentMode = mode },
                                label = { Text(mode) }
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtotal:", style = MaterialTheme.typography.bodyMedium)
                        Text("₹${String.format("%.2f", subtotal)}", fontWeight = FontWeight.Medium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("GST (18%):", style = MaterialTheme.typography.bodyMedium)
                        Text("₹${String.format("%.2f", gstAmount)}", fontWeight = FontWeight.Medium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Amount:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("₹${String.format("%.2f", netTotal)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val prod = selectedProductForInvoice
                        if (prod != null) {
                            viewModel.createInvoiceForProduct(prod, qty, netTotal) {
                                try {
                                    val doc = android.graphics.pdf.PdfDocument()
                                    val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(400, 650, 1).create()
                                    val page = doc.startPage(pageInfo)
                                    val canvas = page.canvas
                                    val paint = android.graphics.Paint()

                                    paint.textSize = 18f
                                    paint.isFakeBoldText = true
                                    var y = 50f
                                    canvas.drawText("SmartBiz AI - INVOICE", 20f, y, paint)

                                    y += 25f
                                    paint.textSize = 11f
                                    paint.isFakeBoldText = false
                                    val invNo = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
                                    canvas.drawText("Invoice #: $invNo", 20f, y, paint)
                                    y += 18f
                                    canvas.drawText("Date: ${java.time.LocalDate.now()}", 20f, y, paint)
                                    y += 18f
                                    canvas.drawText("Customer: $customerNameStr ${if (customerPhoneStr.isNotBlank()) "($customerPhoneStr)" else ""}", 20f, y, paint)
                                    y += 18f
                                    canvas.drawText("Payment Mode: $paymentMode", 20f, y, paint)

                                    y += 30f
                                    paint.textSize = 14f
                                    paint.isFakeBoldText = true
                                    canvas.drawText("Item Details", 20f, y, paint)

                                    y += 20f
                                    paint.textSize = 12f
                                    paint.isFakeBoldText = false
                                    canvas.drawText("${prod.name}  x $qty", 20f, y, paint)
                                    canvas.drawText("Rs. ${String.format("%.2f", subtotal)}", 260f, y, paint)

                                    y += 25f
                                    canvas.drawLine(20f, y, 380f, y, paint)
                                    y += 20f
                                    canvas.drawText("GST (18%): Rs. ${String.format("%.2f", gstAmount)}", 20f, y, paint)
                                    y += 20f
                                    paint.isFakeBoldText = true
                                    canvas.drawText("Total Net Amount: Rs. ${String.format("%.2f", netTotal)}", 20f, y, paint)

                                    doc.finishPage(page)

                                    val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                                    if (!dir.exists()) dir.mkdirs()
                                    val file = java.io.File(dir, "${invNo}.pdf")
                                    doc.writeTo(java.io.FileOutputStream(file))
                                    doc.close()

                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.provider",
                                        file
                                    )
                                    val openIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    val chooser = android.content.Intent.createChooser(openIntent, "Open Invoice PDF")
                                    context.startActivity(chooser)
                                    android.widget.Toast.makeText(context, "Invoice $invNo generated & opening!", android.widget.Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(context, "Invoice created successfully!", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        showCreateInvoiceDialog = false
                    },
                    enabled = selectedProd != null
                ) {
                    Text("Generate & Open Invoice")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateInvoiceDialog = false }) { Text("Cancel") }
            }
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = { showCreateInvoiceDialog = true }, 
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("New Invoice")
        }
        OutlinedButton(
            onClick = onAddStock,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Stock")
        }
    }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Key Metrics Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetricCard(
                title = "TODAY'S SALES",
                value = "₹${String.format("%.2f", todaySales)}",
                trend = "+12.5%",
                isPositive = true,
                modifier = Modifier.weight(1f)
            )
            DashboardMetricCard(
                title = "TODAY'S PROFIT",
                value = "₹${String.format("%.2f", todayProfit)}",
                trend = "+5.2%",
                isPositive = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetricCard(
                title = "TOTAL REVENUE (MTD)",
                value = "₹${String.format("%.2f", totalRevenue)}",
                trend = "+Live Data",
                isPositive = true,
                modifier = Modifier.weight(1f)
            )
            DashboardMetricCard(
                title = "TOTAL PROFIT (MTD)",
                value = "₹${String.format("%.2f", monthlyProfit)}",
                trend = "+Live Data",
                isPositive = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetricCard(
                title = "TOTAL PRODUCTS",
                value = "${products.size}",
                trend = "Active",
                isPositive = true,
                modifier = Modifier.weight(1f)
            )
            DashboardMetricCard(
                title = "INVENTORY VALUE",
                value = "₹${String.format("%.2f", inventoryValue)}",
                trend = "Capital",
                isPositive = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetricCard(
                title = "LOW STOCK",
                value = "$lowStockCount",
                trend = "Attention",
                isPositive = false,
                modifier = Modifier.weight(1f)
            )
            DashboardMetricCard(
                title = "OUT OF STOCK",
                value = "$outOfStockCount",
                trend = "Critical",
                isPositive = false,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Sales Trends Card
        Card(
            modifier = Modifier.fillMaxWidth().height(200.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sales Trends", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text("This Week", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.fillMaxSize().background(Color.LightGray.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    Text("Interactive Line Chart visualization")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // SmartBiz AI Insights
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SmartBiz AI Insights", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("PROJECTED NEXT WEEK GROWTH", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("12%", style = MaterialTheme.typography.displayMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = SuccessGreen, modifier = Modifier.padding(bottom = 8.dp).size(24.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    if (aiInsight.isEmpty()) "Loading AI insights..." else aiInsight,
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("View Detailed Analysis ->", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.weight(1f))
                    Box(modifier = Modifier.size(32.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun DashboardMetricCard(title: String, value: String, trend: String, isPositive: Boolean, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Icon(
                    Icons.Default.Info, // placeholder for actual icons (printer, money, bag etc)
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (isPositive) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (isPositive) SuccessGreen else ErrorRed,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    trend,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPositive) SuccessGreen else ErrorRed
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersTabContent(
    orders: List<com.smartbiz.app.data.model.Order>,
    onUpdateStatus: ((com.smartbiz.app.data.model.Order, com.smartbiz.app.data.model.OrderStatus, (Boolean, String?) -> Unit) -> Unit)? = null
) {
    var filterStatus by remember { mutableStateOf("ALL") }
    var updatingOrderIds by remember { mutableStateOf(setOf<String>()) }

    val statusTabs = listOf("ALL", "PLACED", "CONFIRMED", "PACKED", "SHIPPED", "OUT FOR DELIVERY", "DELIVERED", "COMPLETED", "CANCELLED")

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
                    "OUT FOR DELIVERY", "OUT_FOR_DELIVERY" -> st == "OUT_FOR_DELIVERY"
                    "DELIVERED" -> st == "DELIVERED"
                    "COMPLETED" -> st == "COMPLETED"
                    "CANCELLED" -> st == "CANCELLED"
                    else -> st == target
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Manage Store Orders", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(statusTabs.size) { idx ->
                val tabName = statusTabs[idx]
                FilterChip(
                    selected = filterStatus.equals(tabName, ignoreCase = true),
                    onClick = { filterStatus = tabName },
                    label = { Text(tabName, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 40.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inbox,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (filterStatus.equals("ALL", ignoreCase = true)) "No orders found" else "No ${filterStatus.uppercase()} orders found",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders.size) { index ->
                    val order = filteredOrders[index]
                    val isUpdating = updatingOrderIds.contains(order.id)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Order #${order.id.take(8).uppercase()}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text("Date: ${order.createdAt?.take(10) ?: "Today"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                                Surface(
                                    color = when (order.status) {
                                        com.smartbiz.app.data.model.OrderStatus.DELIVERED, com.smartbiz.app.data.model.OrderStatus.COMPLETED -> SuccessGreen.copy(alpha = 0.1f)
                                        com.smartbiz.app.data.model.OrderStatus.CANCELLED -> ErrorRed.copy(alpha = 0.1f)
                                        else -> WarningOrange.copy(alpha = 0.1f)
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        order.status.displayLabel,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (order.status) {
                                            com.smartbiz.app.data.model.OrderStatus.DELIVERED, com.smartbiz.app.data.model.OrderStatus.COMPLETED -> SuccessGreen
                                            com.smartbiz.app.data.model.OrderStatus.CANCELLED -> ErrorRed
                                            else -> WarningOrange
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Amount: ₹${String.format("%.2f", order.totalAmount)}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("Payment: ${order.paymentStatus}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            Spacer(modifier = Modifier.height(12.dp))

                            if (order.status != com.smartbiz.app.data.model.OrderStatus.COMPLETED &&
                                order.status != com.smartbiz.app.data.model.OrderStatus.CANCELLED) {
                                Text("Update Status:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val nextStatus = when (order.status) {
                                    com.smartbiz.app.data.model.OrderStatus.PLACED, com.smartbiz.app.data.model.OrderStatus.PENDING -> com.smartbiz.app.data.model.OrderStatus.CONFIRMED
                                    com.smartbiz.app.data.model.OrderStatus.CONFIRMED -> com.smartbiz.app.data.model.OrderStatus.PACKED
                                    com.smartbiz.app.data.model.OrderStatus.PACKED -> com.smartbiz.app.data.model.OrderStatus.SHIPPED
                                    com.smartbiz.app.data.model.OrderStatus.SHIPPED -> com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY
                                    com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY -> com.smartbiz.app.data.model.OrderStatus.DELIVERED
                                    com.smartbiz.app.data.model.OrderStatus.DELIVERED -> com.smartbiz.app.data.model.OrderStatus.COMPLETED
                                    else -> null
                                }

                                val nextButtonLabel = when (nextStatus) {
                                    com.smartbiz.app.data.model.OrderStatus.CONFIRMED -> "Mark as CONFIRMED"
                                    com.smartbiz.app.data.model.OrderStatus.PACKED -> "Mark as PACKED"
                                    com.smartbiz.app.data.model.OrderStatus.SHIPPED -> "Mark as SHIPPED"
                                    com.smartbiz.app.data.model.OrderStatus.OUT_FOR_DELIVERY -> "Mark as OUT FOR DELIVERY"
                                    com.smartbiz.app.data.model.OrderStatus.DELIVERED -> "Mark as DELIVERED"
                                    com.smartbiz.app.data.model.OrderStatus.COMPLETED -> "Mark as COMPLETED"
                                    else -> "Update Status"
                                }

                                if (nextStatus != null && onUpdateStatus != null) {
                                    Button(
                                        onClick = {
                                            updatingOrderIds = updatingOrderIds + order.id
                                            onUpdateStatus(order, nextStatus) { _, _ ->
                                                updatingOrderIds = updatingOrderIds - order.id
                                            }
                                        },
                                        enabled = !isUpdating,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        if (isUpdating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Updating...", style = MaterialTheme.typography.labelSmall)
                                        } else {
                                            Text(nextButtonLabel, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }

                                if (order.status != com.smartbiz.app.data.model.OrderStatus.DELIVERED &&
                                    order.status != com.smartbiz.app.data.model.OrderStatus.COMPLETED &&
                                    order.status != com.smartbiz.app.data.model.OrderStatus.CANCELLED &&
                                    onUpdateStatus != null
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            updatingOrderIds = updatingOrderIds + order.id
                                            onUpdateStatus(order, com.smartbiz.app.data.model.OrderStatus.CANCELLED) { _, _ ->
                                                updatingOrderIds = updatingOrderIds - order.id
                                            }
                                        },
                                        enabled = !isUpdating,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                                    ) {
                                        Text("Cancel", style = MaterialTheme.typography.labelSmall)
                                    }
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
fun ProductsTabContent(
    viewModel: DashboardViewModel, 
    initialShowAddDialog: Boolean = false,
    onDialogHandled: () -> Unit = {}
) {
    InventoryScreen(viewModel, initialShowAddDialog, onDialogHandled)
}

@Composable
fun ReportsTabContent(aiInsight: String, orders: List<com.smartbiz.app.data.model.Order>) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val totalRevenue = orders.filter { it.status.name == "COMPLETED" }.sumOf { it.totalAmount }
    val totalOrders = orders.size
    
    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("AI & Financial Reports", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Business Health Score", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    if (aiInsight.isEmpty()) "Loading AI insights from Gemini..." else aiInsight,
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text("Sales Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        DashboardMetricCard("Total Revenue", "₹${String.format("%.2f", totalRevenue)}", "+Live", true)
        Spacer(modifier = Modifier.height(8.dp))
        DashboardMetricCard("Total Orders", "$totalOrders", "+Live", true)
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(onClick = { 
            try {
                val document = android.graphics.pdf.PdfDocument()
                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(400, 650, 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                val paint = android.graphics.Paint()
                
                paint.textSize = 18f
                paint.isFakeBoldText = true
                var y = 50f
                canvas.drawText("SmartBiz AI - Sales Report", 20f, y, paint)
                
                y += 30f
                paint.textSize = 12f
                paint.isFakeBoldText = false
                canvas.drawText("Date: ${java.time.LocalDate.now()}", 20f, y, paint)
                
                y += 25f
                paint.textSize = 14f
                paint.isFakeBoldText = true
                canvas.drawText("Sales Overview", 20f, y, paint)
                
                y += 25f
                paint.textSize = 12f
                paint.isFakeBoldText = false
                val revenue = orders.filter { it.status.name == "COMPLETED" }.sumOf { it.totalAmount }
                canvas.drawText("Total Orders: ${orders.size}", 20f, y, paint)
                y += 20f
                canvas.drawText("Total Revenue: Rs. ${String.format("%.2f", revenue)}", 20f, y, paint)
                
                y += 30f
                paint.textSize = 14f
                paint.isFakeBoldText = true
                canvas.drawText("Recent Transactions Summary", 20f, y, paint)
                
                y += 20f
                paint.textSize = 11f
                paint.isFakeBoldText = false
                orders.take(10).forEach { order ->
                    y += 18f
                    canvas.drawText("• Order #${order.id.take(8)} - Rs. ${String.format("%.2f", order.totalAmount)} (${order.status})", 20f, y, paint)
                }
                
                document.finishPage(page)
                
                val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                if (!dir.exists()) dir.mkdirs()
                val file = java.io.File(dir, "SalesReport_${System.currentTimeMillis()}.pdf")
                document.writeTo(java.io.FileOutputStream(file))
                document.close()
                
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    file
                )
                val openIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = android.content.Intent.createChooser(openIntent, "Open Sales Report PDF")
                context.startActivity(chooser)
                android.widget.Toast.makeText(context, "Sales report saved & opening...", android.widget.Toast.LENGTH_SHORT).show()
            } catch(e: Exception) {
                android.util.Log.e("PDF_OPEN", "Error opening PDF", e)
                android.widget.Toast.makeText(context, "Saved PDF to Downloads (${e.message})", android.widget.Toast.LENGTH_LONG).show()
            }
        }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export Sales Report (PDF)")
        }
    }
}

@Composable
fun ProfileTabContent(
    profileViewModel: com.smartbiz.app.ui.viewmodel.ProfileViewModel = hiltViewModel(),
    authViewModel: com.smartbiz.app.ui.viewmodel.AuthViewModel = hiltViewModel(),
    onLogoutClick: (() -> Unit)? = null
) {
    val currentUser by authViewModel.currentUser.collectAsState(initial = null)
    val profile by profileViewModel.profile.collectAsState()
    
    var isEditing by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    
    LaunchedEffect(currentUser) {
        currentUser?.id?.let { profileViewModel.fetchProfile(it) }
    }
    
    LaunchedEffect(profile) {
        if (profile != null && !isEditing) {
            editName = profile?.fullName ?: ""
            editPhone = profile?.phoneNumber ?: ""
        }
    }
    
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text("Profile Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))
        
        if (profile == null) {
            CircularProgressIndicator()
        } else {
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                label = { Text("Full Name") },
                enabled = isEditing,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = editPhone,
                onValueChange = { editPhone = it },
                label = { Text("Phone Number") },
                enabled = isEditing,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            if (isEditing) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedButton(onClick = { isEditing = false }, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(onClick = {
                        currentUser?.id?.let {
                            profileViewModel.updateProfile(it, editName, editPhone.ifEmpty { null })
                        }
                        isEditing = false
                    }, modifier = Modifier.weight(1f)) {
                        Text("Save")
                    }
                }
            } else {
                Button(onClick = { isEditing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Edit Profile")
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = {
                    if (onLogoutClick != null) {
                        onLogoutClick()
                    } else {
                        authViewModel.logout()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Log Out")
            }
        }
    }
}
