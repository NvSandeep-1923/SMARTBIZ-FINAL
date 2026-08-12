package com.smartbiz.app.ui.screens.owner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartbiz.app.ui.theme.SuccessGreen
import com.smartbiz.app.ui.theme.SuccessGreenBg
import com.smartbiz.app.ui.theme.WarningOrange
import com.smartbiz.app.ui.theme.WarningOrangeBg
import com.smartbiz.app.ui.theme.ErrorRed
import com.smartbiz.app.ui.theme.ErrorRedBg
import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.smartbiz.app.data.model.Product
import com.smartbiz.app.ui.viewmodel.DashboardViewModel

data class ProductItem(
    val id: String,
    val name: String,
    val category: String,
    val price: String,
    val stock: Int,
    val stockStatus: String // "In Stock", "Low Stock", "Out of Stock"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: DashboardViewModel,
    initialShowAddDialog: Boolean = false,
    onDialogHandled: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All Items") }
    
    val products by viewModel.products.collectAsState()
    val businesses by viewModel.businesses.collectAsState()
    val businessId = businesses.firstOrNull()?.id ?: ""
    
    val inventoryMap by viewModel.inventory.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var scannedBarcodeForNew by remember { mutableStateOf("") }
    var scannedProduct by remember { mutableStateOf<Product?>(null) }
    var showNotFoundDialog by remember { mutableStateOf(false) }
    var scannedBarcode by remember { mutableStateOf("") }
    
    if (scannedProduct != null) {
        ProductDetailsScreen(
            product = scannedProduct!!,
            inventory = inventoryMap[scannedProduct!!.id],
            onBack = { scannedProduct = null },
            viewModel = viewModel
        )
        return
    }
    
    LaunchedEffect(initialShowAddDialog) {
        if (initialShowAddDialog) {
            showAddDialog = true
            onDialogHandled()
        }
    }
    
    // Barcode scanner integration using ZXing
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            val code = result.contents
            // Search existing products by barcode or qr_code
            val existing = products.find { it.barcode == code || it.qrCode == code || it.sku == code }
            if (existing != null) {
                scannedProduct = existing
            } else {
                scannedBarcode = code
                showNotFoundDialog = true
            }
        } else {
            android.widget.Toast.makeText(context, "Scan cancelled", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    if (showNotFoundDialog) {
        AlertDialog(
            onDismissRequest = { showNotFoundDialog = false },
            title = { Text("Product Not Found") },
            text = { Text("The barcode/QR code '$scannedBarcode' was not found in your inventory database.") },
            confirmButton = {
                Button(onClick = {
                    scannedBarcodeForNew = scannedBarcode
                    showNotFoundDialog = false
                    showAddDialog = true
                }) {
                    Text("Create Product")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showNotFoundDialog = false 
                }) { Text("Cancel") }
            }
        )
    }
    
    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        var newPrice by remember { mutableStateOf("") }
        var newCategory by remember { mutableStateOf("") }
        var newStock by remember { mutableStateOf("") }
        var newBarcode by remember { mutableStateOf(scannedBarcodeForNew) }
        
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add New Product") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newBarcode, onValueChange = { newBarcode = it }, label = { Text("Barcode/QR") })
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Product Name") })
                    OutlinedTextField(value = newCategory, onValueChange = { newCategory = it }, label = { Text("Category") })
                    OutlinedTextField(value = newPrice, onValueChange = { newPrice = it }, label = { Text("Price") })
                    OutlinedTextField(value = newStock, onValueChange = { newStock = it }, label = { Text("Stock Quantity") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addProduct(
                        businessId = businessId,
                        name = newName,
                        price = newPrice.toDoubleOrNull() ?: 0.0,
                        category = newCategory,
                        stock = newStock.toIntOrNull() ?: 0,
                        barcode = newBarcode.takeIf { it.isNotBlank() }
                    )
                    showAddDialog = false
                    scannedBarcodeForNew = ""
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showAddDialog = false 
                    scannedBarcodeForNew = ""
                }) { Text("Cancel") }
            }
        )
    }
    
    val filters = remember(products) {
        listOf("All Items") + products.mapNotNull { it.category?.trim() }.filter { it.isNotBlank() }.distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search and Scan
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search inventory by name, category, brand, barcode, SKU...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = { 
                    val options = ScanOptions()
                    options.setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                    options.setPrompt("Scan a barcode to add or locate product in inventory")
                    options.setCameraId(0)
                    options.setBeepEnabled(true)
                    options.setBarcodeImageEnabled(true)
                    scanLauncher.launch(options)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Scan Barcode")
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Filter Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }

        val filteredProducts = products.filter { product ->
            val search = searchQuery.trim()
            val matchesSearch = search.isEmpty() ||
                                product.name.contains(search, ignoreCase = true) || 
                                (product.category?.contains(search, ignoreCase = true) == true) ||
                                (product.brand?.contains(search, ignoreCase = true) == true) ||
                                (product.barcode?.contains(search, ignoreCase = true) == true) ||
                                (product.qrCode?.contains(search, ignoreCase = true) == true) ||
                                (product.sku?.contains(search, ignoreCase = true) == true)
            val matchesFilter = selectedFilter == "All Items" || 
                                (product.category?.equals(selectedFilter, ignoreCase = true) == true)
            matchesSearch && matchesFilter
        }

        // Product List
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filteredProducts) { product ->
                ProductCard(
                    product = product, 
                    stockCount = inventoryMap[product.id]?.quantity ?: 0, 
                    lowStockThreshold = inventoryMap[product.id]?.lowStockThreshold ?: 10,
                    onClick = { scannedProduct = product }
                )
            }
            
            item {
                val authViewModel: com.smartbiz.app.ui.viewmodel.AuthViewModel = hiltViewModel()
                val userRole by authViewModel.currentRole.collectAsState(initial = null)
                if (com.smartbiz.app.security.RBACManager.hasPermission(userRole, com.smartbiz.app.security.Permission.VIEW_PROFIT_METRICS)) {
                    TotalInventoryValueCard(filteredProducts, inventoryMap)
                    Spacer(modifier = Modifier.height(16.dp))
                }
                if (com.smartbiz.app.security.RBACManager.hasPermission(userRole, com.smartbiz.app.security.Permission.CREATE_PRODUCT)) {
                    AddNewProductCard(onClick = { showAddDialog = true })
                }
            }
        }
    }
}

@Composable
fun ProductCard(product: Product, stockCount: Int, lowStockThreshold: Int, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color.LightGray)
            ) {
                // Stock Label
                val stockStatus = when {
                    stockCount <= 0 -> "Out of Stock"
                    stockCount <= lowStockThreshold -> "Low Stock"
                    else -> "In Stock"
                }
                
                val (bgColor, textColor) = when(stockStatus) {
                    "In Stock" -> SuccessGreenBg to SuccessGreen
                    "Low Stock" -> WarningOrangeBg to WarningOrange
                    else -> ErrorRedBg to ErrorRed
                }
                
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(bottomStart = 8.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "$stockStatus: $stockCount",
                        color = textColor,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = product.category ?: "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "₹${product.price}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    
                    IconButton(onClick = { /* Edit */ }) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TotalInventoryValueCard(products: List<Product>, inventoryMap: Map<String, com.smartbiz.app.data.model.Inventory>) {
    val totalValue = products.sumOf { it.price * (inventoryMap[it.id]?.quantity ?: 0) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = "Total Inventory Value",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Across all categories",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "₹$totalValue",
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "+12% from last month",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun AddNewProductCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(150.dp).clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Add New Product",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Manually enter a new item or scan a barcode to add it to your inventory.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )
        }
    }
}
