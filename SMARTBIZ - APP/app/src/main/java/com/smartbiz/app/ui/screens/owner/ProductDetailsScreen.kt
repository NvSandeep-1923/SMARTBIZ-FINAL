package com.smartbiz.app.ui.screens.owner

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartbiz.app.data.model.Inventory
import com.smartbiz.app.data.model.OrderItem
import com.smartbiz.app.data.model.Product
import com.smartbiz.app.ui.theme.SuccessGreen
import com.smartbiz.app.ui.theme.SuccessGreenBg
import com.smartbiz.app.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    product: Product,
    inventory: Inventory?,
    onBack: () -> Unit,
    viewModel: DashboardViewModel? = null
) {
    val context = LocalContext.current
    var currentProduct by remember { mutableStateOf(product) }
    var currentInventory by remember { mutableStateOf(inventory) }

    // Dialog Visibility States
    var showCreateInvoiceDialog by remember { mutableStateOf(false) }
    var showUpdateStockDialog by remember { mutableStateOf(false) }
    var showEditProductDialog by remember { mutableStateOf(false) }
    var showSalesHistoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Sales History State
    var unitsSoldState by remember { mutableIntStateOf(0) }
    var totalRevenueState by remember { mutableDoubleStateOf(0.0) }
    var salesItemsState by remember { mutableStateOf<List<OrderItem>>(emptyList()) }
    var isLoadingSalesHistory by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Product Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        currentProduct.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (!currentProduct.category.isNullOrBlank()) {
                        Text(
                            currentProduct.category!!,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            // Title and Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        currentProduct.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        currentProduct.brand ?: currentProduct.category ?: "No Category",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.Gray
                    )
                }
                Text(
                    "₹${currentProduct.price}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Inventory Status
            val stock = currentInventory?.quantity ?: 0
            val statusColor = if (stock > 0) SuccessGreen else Color.Red
            val statusBg = if (stock > 0) SuccessGreenBg else Color(0xFFFFEBEE)
            Surface(
                color = statusBg,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (stock > 0) "IN STOCK: $stock units" else "OUT OF STOCK",
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            HorizontalDivider()

            // Product Details Grid
            Text("Product Information", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            
            DetailRow("Barcode", currentProduct.barcode?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("QR Code", currentProduct.qrCode?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Product Code", currentProduct.productCode?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("SKU", currentProduct.sku?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Category", currentProduct.category?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Sub Category", currentProduct.subCategory?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Brand", currentProduct.brand?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Purchase Price", "₹${currentProduct.purchasePrice}")
            DetailRow("Selling Price", "₹${currentProduct.price}")
            DetailRow("GST", "${currentProduct.gst}%")
            DetailRow("Discount", "${currentProduct.discount}%")
            DetailRow("Description", currentProduct.description?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Unit", currentProduct.unit?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Weight", currentProduct.weight?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Color", currentProduct.color?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Size", currentProduct.size?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Warehouse Location", currentProduct.location?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Status", currentProduct.status)
            
            Spacer(modifier = Modifier.height(8.dp))
            Text("Inventory Details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            DetailRow("Stock Quantity", "${currentInventory?.quantity ?: 0}")
            DetailRow("Min Stock Threshold", "${currentInventory?.lowStockThreshold ?: 10}")
            DetailRow("Max Stock", "${currentInventory?.maximumStock?.toString() ?: "N/A"}")
            DetailRow("Batch Number", currentInventory?.batchNumber?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Manufacturing Date", currentInventory?.manufacturingDate?.takeIf { it.isNotBlank() } ?: "N/A")
            DetailRow("Expiry Date", currentInventory?.expiryDate?.takeIf { it.isNotBlank() } ?: "N/A")

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Button(
                onClick = {
                    viewModel?.addToCart(currentProduct, 1)
                    Toast.makeText(context, "Added '${currentProduct.name}' to Cart!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Add to Cart")
            }

            val authViewModel: com.smartbiz.app.ui.viewmodel.AuthViewModel = hiltViewModel()
            val userRole by authViewModel.currentRole.collectAsState(initial = null)

            if (com.smartbiz.app.security.RBACManager.hasPermission(userRole, com.smartbiz.app.security.Permission.CREATE_INVOICE)) {
                Button(
                    onClick = { showCreateInvoiceDialog = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Create Invoice")
                }
            }

            if (com.smartbiz.app.security.RBACManager.hasPermission(userRole, com.smartbiz.app.security.Permission.ADD_STOCK)) {
                OutlinedButton(
                    onClick = { showUpdateStockDialog = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Update Stock")
                }
            }

            if (com.smartbiz.app.security.RBACManager.hasPermission(userRole, com.smartbiz.app.security.Permission.EDIT_PRODUCT)) {
                OutlinedButton(
                    onClick = { showEditProductDialog = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Edit Product")
                }
            }

            if (com.smartbiz.app.security.RBACManager.hasPermission(userRole, com.smartbiz.app.security.Permission.VIEW_ANALYTICS)) {
                OutlinedButton(
                    onClick = {
                        isLoadingSalesHistory = true
                        showSalesHistoryDialog = true
                        viewModel?.getSalesHistoryForProduct(currentProduct.id) { units, revenue, items ->
                            unitsSoldState = units
                            totalRevenueState = revenue
                            salesItemsState = items
                            isLoadingSalesHistory = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("View Sales History")
                }
            }

            if (com.smartbiz.app.security.RBACManager.hasPermission(userRole, com.smartbiz.app.security.Permission.DELETE_PRODUCT)) {
                Button(
                    onClick = { showDeleteConfirmDialog = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete Product")
                }
            }
        }
    }

    // ----------------------------------------------------
    // DIALOG 1: Create Invoice Dialog
    // ----------------------------------------------------
    if (showCreateInvoiceDialog) {
        var qtyStr by remember { mutableStateOf("1") }
        val qty = qtyStr.toIntOrNull() ?: 1
        val totalPrice = currentProduct.price * qty

        AlertDialog(
            onDismissRequest = { showCreateInvoiceDialog = false },
            title = { Text("Create Invoice for ${currentProduct.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Unit Price: ₹${currentProduct.price}", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Total Amount: ₹$totalPrice",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel?.createInvoiceForProduct(currentProduct, qty, totalPrice) {
                        Toast.makeText(context, "Invoice created successfully!", Toast.LENGTH_LONG).show()
                    }
                    showCreateInvoiceDialog = false
                }) {
                    Text("Confirm & Create Invoice")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateInvoiceDialog = false }) { Text("Cancel") }
            }
        )
    }

    // ----------------------------------------------------
    // DIALOG 2: Update Stock Dialog
    // ----------------------------------------------------
    if (showUpdateStockDialog) {
        var qtyStr by remember { mutableStateOf((currentInventory?.quantity ?: 0).toString()) }
        var lowStockStr by remember { mutableStateOf((currentInventory?.lowStockThreshold ?: 10).toString()) }
        var maxStockStr by remember { mutableStateOf(currentInventory?.maximumStock?.toString() ?: "") }
        var batchNumStr by remember { mutableStateOf(currentInventory?.batchNumber ?: "") }
        var mfdStr by remember { mutableStateOf(currentInventory?.manufacturingDate ?: "") }
        var expStr by remember { mutableStateOf(currentInventory?.expiryDate ?: "") }

        AlertDialog(
            onDismissRequest = { showUpdateStockDialog = false },
            title = { Text("Update Inventory / Stock Details") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text("Stock Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = lowStockStr,
                        onValueChange = { lowStockStr = it },
                        label = { Text("Low Stock Threshold") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = maxStockStr,
                        onValueChange = { maxStockStr = it },
                        label = { Text("Maximum Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = batchNumStr,
                        onValueChange = { batchNumStr = it },
                        label = { Text("Batch Number") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mfdStr,
                        onValueChange = { mfdStr = it },
                        label = { Text("Manufacturing Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expStr,
                        onValueChange = { expStr = it },
                        label = { Text("Expiry Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newInv = Inventory(
                        id = currentInventory?.id ?: java.util.UUID.randomUUID().toString(),
                        productId = currentProduct.id,
                        quantity = qtyStr.toIntOrNull() ?: 0,
                        lowStockThreshold = lowStockStr.toIntOrNull() ?: 10,
                        maximumStock = maxStockStr.toIntOrNull(),
                        batchNumber = batchNumStr.takeIf { it.isNotBlank() },
                        manufacturingDate = mfdStr.takeIf { it.isNotBlank() },
                        expiryDate = expStr.takeIf { it.isNotBlank() }
                    )
                    currentInventory = newInv
                    viewModel?.updateInventoryDetails(newInv) {
                        Toast.makeText(context, "Stock details updated!", Toast.LENGTH_SHORT).show()
                    }
                    showUpdateStockDialog = false
                }) {
                    Text("Save Stock Details")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateStockDialog = false }) { Text("Cancel") }
            }
        )
    }

    // ----------------------------------------------------
    // DIALOG 3: Edit Product Dialog
    // ----------------------------------------------------
    if (showEditProductDialog) {
        var nameStr by remember { mutableStateOf(currentProduct.name) }
        var categoryStr by remember { mutableStateOf(currentProduct.category ?: "") }
        var subCatStr by remember { mutableStateOf(currentProduct.subCategory ?: "") }
        var brandStr by remember { mutableStateOf(currentProduct.brand ?: "") }
        var priceStr by remember { mutableStateOf(currentProduct.price.toString()) }
        var purchasePriceStr by remember { mutableStateOf(currentProduct.purchasePrice.toString()) }
        var barcodeStr by remember { mutableStateOf(currentProduct.barcode ?: "") }
        var skuStr by remember { mutableStateOf(currentProduct.sku ?: "") }
        var descriptionStr by remember { mutableStateOf(currentProduct.description ?: "") }
        var unitStr by remember { mutableStateOf(currentProduct.unit ?: "") }
        var gstStr by remember { mutableStateOf(currentProduct.gst.toString()) }
        var discountStr by remember { mutableStateOf(currentProduct.discount.toString()) }
        var locationStr by remember { mutableStateOf(currentProduct.location ?: "") }

        AlertDialog(
            onDismissRequest = { showEditProductDialog = false },
            title = { Text("Edit Product Details") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = nameStr, onValueChange = { nameStr = it }, label = { Text("Product Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = categoryStr, onValueChange = { categoryStr = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subCatStr, onValueChange = { subCatStr = it }, label = { Text("Sub Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = brandStr, onValueChange = { brandStr = it }, label = { Text("Brand") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = priceStr, 
                        onValueChange = { priceStr = it }, 
                        label = { Text("Selling Price (₹)") }, 
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = purchasePriceStr, 
                        onValueChange = { purchasePriceStr = it }, 
                        label = { Text("Purchase Price (₹)") }, 
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = barcodeStr, onValueChange = { barcodeStr = it }, label = { Text("Barcode") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = skuStr, onValueChange = { skuStr = it }, label = { Text("SKU") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = gstStr, onValueChange = { gstStr = it }, label = { Text("GST (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = discountStr, onValueChange = { discountStr = it }, label = { Text("Discount (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = unitStr, onValueChange = { unitStr = it }, label = { Text("Unit (e.g. Kg, Pcs)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = locationStr, onValueChange = { locationStr = it }, label = { Text("Warehouse Location") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = descriptionStr, onValueChange = { descriptionStr = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val updatedProd = currentProduct.copy(
                        name = nameStr,
                        category = categoryStr.takeIf { it.isNotBlank() },
                        subCategory = subCatStr.takeIf { it.isNotBlank() },
                        brand = brandStr.takeIf { it.isNotBlank() },
                        price = priceStr.toDoubleOrNull() ?: currentProduct.price,
                        purchasePrice = purchasePriceStr.toDoubleOrNull() ?: currentProduct.purchasePrice,
                        barcode = barcodeStr.takeIf { it.isNotBlank() },
                        sku = skuStr.takeIf { it.isNotBlank() },
                        gst = gstStr.toDoubleOrNull() ?: currentProduct.gst,
                        discount = discountStr.toDoubleOrNull() ?: currentProduct.discount,
                        unit = unitStr.takeIf { it.isNotBlank() },
                        location = locationStr.takeIf { it.isNotBlank() },
                        description = descriptionStr.takeIf { it.isNotBlank() }
                    )
                    currentProduct = updatedProd
                    viewModel?.updateProductDetails(updatedProd) {
                        Toast.makeText(context, "Product details updated!", Toast.LENGTH_SHORT).show()
                    }
                    showEditProductDialog = false
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProductDialog = false }) { Text("Cancel") }
            }
        )
    }

    // ----------------------------------------------------
    // DIALOG 4: View Sales History Dialog
    // ----------------------------------------------------
    if (showSalesHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showSalesHistoryDialog = false },
            title = { Text("Sales History - ${currentProduct.name}") },
            text = {
                if (isLoadingSalesHistory) {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Total Units Sold: $unitsSoldState", fontWeight = FontWeight.Bold)
                                Text("Total Sales Revenue: ₹$totalRevenueState", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Recent Order Transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        if (salesItemsState.isEmpty()) {
                            Text("No recorded sales history for this product yet.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        } else {
                            salesItemsState.forEach { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Qty Sold: ${item.quantity} units", fontWeight = FontWeight.Medium)
                                            Text("Price/Unit: ₹${item.priceAtTime}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                        Text(
                                            "₹${item.quantity * item.priceAtTime}",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showSalesHistoryDialog = false }) { Text("Close") }
            }
        )
    }

    // ----------------------------------------------------
    // DIALOG 5: Delete Product Dialog
    // ----------------------------------------------------
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Product") },
            text = { Text("Are you sure you want to delete '${currentProduct.name}'? This action will permanently remove the product and its inventory record.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel?.deleteProduct(currentProduct.id) {
                            Toast.makeText(context, "Product '${currentProduct.name}' deleted successfully", Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                        showDeleteConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, style = MaterialTheme.typography.bodyLarge)
        Text(value, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
    }
}
