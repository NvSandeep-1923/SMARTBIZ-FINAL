package com.smartbiz.app.ui.screens.worker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartbiz.app.ui.theme.SuccessGreen
import com.smartbiz.app.ui.theme.ErrorRed
import com.smartbiz.app.ui.theme.WarningOrange
import com.smartbiz.app.ui.theme.SecondaryBlue
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartbiz.app.ui.viewmodel.DashboardViewModel
import com.smartbiz.app.ui.viewmodel.AuthViewModel
import com.smartbiz.app.ui.screens.owner.InventoryScreen
import com.smartbiz.app.ui.screens.owner.OrdersTabContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    onLogoutClick: (() -> Unit)? = null
) {
    var selectedTab by remember { mutableStateOf(0) }
    val currentUser by authViewModel.currentUser.collectAsState(initial = null)
    val orders by viewModel.orders.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchBusinesses()
        viewModel.observeInventoryChanges()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(24.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SmartBiz AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Translation/Language */ }) {
                        Icon(Icons.Default.Info, contentDescription = "Language")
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
                    onClick = { selectedTab = 0 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = "Customers") },
                    label = { Text("Customers", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Products") },
                    label = { Text("Products", style = MaterialTheme.typography.labelSmall) },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.List, contentDescription = "Orders") },
                    label = { Text("Orders", style = MaterialTheme.typography.labelSmall) },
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
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val products by viewModel.products.collectAsState()
            val inventoryMap by viewModel.inventory.collectAsState()
            
            when (selectedTab) {
                0 -> WorkerHomeTabContent(orders, products, inventoryMap, viewModel)
                1 -> com.smartbiz.app.ui.screens.finance.CustomerFinanceScreen(
                    viewModel = hiltViewModel<com.smartbiz.app.ui.viewmodel.CustomerFinanceViewModel>(),
                    isReadOnly = true
                )
                2 -> InventoryScreen(viewModel)
                3 -> OrdersTabContent(orders) { order, nextStatus, callback ->
                    viewModel.updateOrderStatus(order, nextStatus, callback)
                }
                4 -> com.smartbiz.app.ui.screens.owner.ProfileTabContent(onLogoutClick = onLogoutClick)
            }
        }
    }
}

@Composable
fun WorkerHomeTabContent(
    orders: List<com.smartbiz.app.data.model.Order>,
    products: List<com.smartbiz.app.data.model.Product>,
    inventoryMap: Map<String, com.smartbiz.app.data.model.Inventory>,
    viewModel: DashboardViewModel
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val todayOrders = orders.filter { it.createdAt?.contains(java.time.LocalDate.now().toString()) == true }
    val completedToday = todayOrders.count { it.status.name == "COMPLETED" }
    val pendingToday = todayOrders.count { it.status.name != "COMPLETED" }
    val lowStockCount = inventoryMap.values.count { it.quantity > 0 && it.quantity <= it.lowStockThreshold }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Good Morning!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Your shift started at 08:00 AM. You have $pendingToday tasks pending.", 
            style = MaterialTheme.typography.bodyMedium, 
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        com.smartbiz.app.ui.screens.ProductLookupWidget(
            onScanClick = {
                // Navigate to scanner
            },
            onManualSearch = { query ->
                val foundProduct = viewModel.searchProduct(query)
                if (foundProduct != null) {
                    android.widget.Toast.makeText(context, "Found: ${foundProduct.name}", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Product Not Found", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { /* POS */ }, 
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("POS Billing")
            }
            OutlinedButton(
                onClick = { /* Scan */ },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scan Item")
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Today's Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(12.dp)) {
                Text("$pendingToday Pending", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            com.smartbiz.app.ui.screens.owner.DashboardMetricCard(
                title = "COMPLETED",
                value = "$completedToday",
                trend = "Orders Today",
                isPositive = true,
                modifier = Modifier.weight(1f)
            )
            com.smartbiz.app.ui.screens.owner.DashboardMetricCard(
                title = "LOW STOCK",
                value = "$lowStockCount",
                trend = "Needs Action",
                isPositive = false,
                modifier = Modifier.weight(1f)
            )
        }
        
        val dynamicTasks = remember(products, inventoryMap, orders) {
            val list = mutableListOf<Triple<String, String, String>>()
            orders.filter { it.status.name == "PENDING" }.forEach { order ->
                list.add(Triple("Prepare Order #${order.id.take(8)}", "Pending order from customer needs preparation.", "Urgent"))
            }
            products.filter { prod ->
                val inv = inventoryMap[prod.id]
                inv != null && inv.quantity > 0 && inv.quantity <= inv.lowStockThreshold
            }.forEach { prod ->
                val qty = inventoryMap[prod.id]?.quantity ?: 0
                list.add(Triple("Restock ${prod.name}", "Stock is low ($qty units left). Minimum threshold is ${inventoryMap[prod.id]?.lowStockThreshold ?: 10}.", "High Priority"))
            }
            if (list.isEmpty()) {
                list.add(Triple("General Stock Inspection", "Walk around aisles and ensure items are properly tagged.", "Routine"))
                list.add(Triple("Verify Promotional Pricing", "Check aisle displays and update tags if expired.", "Routine"))
            }
            list
        }

        Spacer(modifier = Modifier.height(16.dp))

        dynamicTasks.forEach { task ->
            val (badgeBg, badgeColor) = when (task.third) {
                "Urgent" -> ErrorRed.copy(alpha = 0.1f) to ErrorRed
                "High Priority" -> ErrorRed.copy(alpha = 0.1f) to ErrorRed
                else -> SecondaryBlue.copy(alpha = 0.1f) to SecondaryBlue
            }
            WorkerTaskItem(task.first, task.second, task.third, badgeBg, badgeColor)
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CURRENT SHIFT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))
                Text("08:00 - 16:00", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(color = SuccessGreen.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(SuccessGreen, RoundedCornerShape(3.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Punched In", style = MaterialTheme.typography.labelSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun WorkerTaskItem(title: String, desc: String, badge: String, badgeBg: Color, badgeColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(checked = false, onCheckedChange = {})
        Column(modifier = Modifier.weight(1f).padding(top = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(color = badgeBg, shape = RoundedCornerShape(4.dp), modifier = Modifier.padding(start = 8.dp)) {
                    Text(badge, style = MaterialTheme.typography.labelSmall, color = badgeColor, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
        }
    }
}
