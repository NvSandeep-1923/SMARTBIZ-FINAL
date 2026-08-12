package com.smartbiz.app.ui.screens.finance

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartbiz.app.data.model.CustomerFinanceSummary
import com.smartbiz.app.data.model.CustomerPayment
import com.smartbiz.app.data.model.RiskLevel
import com.smartbiz.app.ui.viewmodel.CustomerFinanceViewModel
import com.smartbiz.app.ui.viewmodel.FinanceSortOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerFinanceScreen(
    viewModel: CustomerFinanceViewModel,
    isReadOnly: Boolean = false
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadFinanceData()
    }

    val summaries by viewModel.summaries.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val statusFilter by viewModel.statusFilter.collectAsState()
    val riskFilter by viewModel.riskFilter.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSummaryForDetail by remember { mutableStateOf<CustomerFinanceSummary?>(null) }

    // Filter & Sort Logic
    val filteredSummaries = remember(summaries, searchQuery, statusFilter, riskFilter, sortOption) {
        summaries.filter { s ->
            val c = s.customer
            val matchesSearch = searchQuery.isBlank() ||
                    c.name.contains(searchQuery, ignoreCase = true) ||
                    (c.phone?.contains(searchQuery, ignoreCase = true) == true) ||
                    (c.email?.contains(searchQuery, ignoreCase = true) == true)

            val matchesStatus = when (statusFilter) {
                "Paid" -> s.outstandingBalance == 0.0
                "Pending" -> s.outstandingBalance > 0.0
                "Overdue" -> s.daysOverdue > 0
                else -> true
            }

            val matchesRisk = when (riskFilter) {
                "Low" -> s.riskMetrics.riskLevel == RiskLevel.LOW
                "Moderate" -> s.riskMetrics.riskLevel == RiskLevel.MODERATE
                "High" -> s.riskMetrics.riskLevel == RiskLevel.HIGH
                else -> true
            }

            matchesSearch && matchesStatus && matchesRisk
        }.let { filtered ->
            when (sortOption) {
                FinanceSortOption.OUTSTANDING_DESC -> filtered.sortedByDescending { it.outstandingBalance }
                FinanceSortOption.OUTSTANDING_ASC -> filtered.sortedBy { it.outstandingBalance }
                FinanceSortOption.CREDIT_SCORE_DESC -> filtered.sortedByDescending { it.riskMetrics.creditScore }
                FinanceSortOption.CREDIT_SCORE_ASC -> filtered.sortedBy { it.riskMetrics.creditScore }
                FinanceSortOption.NAME_ASC -> filtered.sortedBy { it.customer.name.lowercase() }
                FinanceSortOption.DUE_DATE_ASC -> filtered.sortedBy { it.daysOverdue }
                FinanceSortOption.RISK_DESC -> filtered.sortedByDescending { it.riskMetrics.riskLevel.ordinal }
                FinanceSortOption.LAST_PAYMENT_DESC -> filtered.sortedByDescending { it.lastPaymentDate ?: "" }
            }
        }
    }

    val totalOutstanding = summaries.sumOf { it.outstandingBalance }
    val totalOverdue = summaries.filter { it.daysOverdue > 0 }.sumOf { it.outstandingBalance }
    val collectionEfficiency = if (summaries.isNotEmpty()) {
        val totalPurchases = summaries.sumOf { it.totalPurchasesAmount }
        val totalPaid = summaries.sumOf { it.totalPaidAmount }
        if (totalPurchases > 0) (totalPaid / totalPurchases * 100).toInt() else 100
    } else 100

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Customer Finance & AI Risk Analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(if (isReadOnly) "Worker Mode (Read-Only)" else "Owner Financial Management", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadFinanceData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Header Stats Overview
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Outstanding", style = MaterialTheme.typography.labelSmall)
                        Text("₹${String.format("%.2f", totalOutstanding)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Overdue", style = MaterialTheme.typography.labelSmall)
                        Text("₹${String.format("%.2f", totalOverdue)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Efficiency", style = MaterialTheme.typography.labelSmall)
                        Text("$collectionEfficiency%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }

            // Search Bar & Filter Chips
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search by name, phone, email, invoice...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        { IconButton(onClick = { viewModel.setSearchQuery("") }) { Icon(Icons.Default.Clear, contentDescription = null) } }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text("Filter:", style = MaterialTheme.typography.labelSmall)
                    }
                    items(listOf("All", "Pending", "Overdue", "Paid")) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { viewModel.setStatusFilter(st) },
                            label = { Text(st) }
                        )
                    }
                    items(listOf("Low Risk", "Moderate Risk", "High Risk")) { r ->
                        val rKey = r.split(" ")[0]
                        FilterChip(
                            selected = riskFilter == rKey,
                            onClick = { viewModel.setRiskFilter(if (riskFilter == rKey) "All" else rKey) },
                            label = { Text(r) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Navigation Tabs
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                    Text("History", modifier = Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.labelMedium)
                }
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                    Text("Pending", modifier = Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.labelMedium)
                }
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }) {
                    Text("AI Risk", modifier = Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.labelMedium)
                }
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }) {
                    Text("Analytics", modifier = Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.labelMedium)
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filteredSummaries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No customer records found matching filter criteria.", color = Color.Gray)
                }
            } else {
                when (selectedTab) {
                    0 -> CustomerPaymentHistoryList(filteredSummaries, isReadOnly, onCustomerClick = { selectedSummaryForDetail = it })
                    1 -> CustomerPendingPaymentsList(filteredSummaries, isReadOnly, context, viewModel)
                    2 -> CustomerAIRiskAnalysisList(filteredSummaries, context, viewModel)
                    3 -> CustomerRecoveryAnalyticsView(filteredSummaries)
                }
            }
        }
    }

    // Detail Dialog
    selectedSummaryForDetail?.let { summary ->
        CustomerFinanceDetailDialog(
            summary = summary,
            context = context,
            viewModel = viewModel,
            onDismiss = { selectedSummaryForDetail = null }
        )
    }
}

// ----------------------------------------------------
// TAB 1: PAYMENT HISTORY LIST
// ----------------------------------------------------
@Composable
fun CustomerPaymentHistoryList(
    summaries: List<CustomerFinanceSummary>,
    isReadOnly: Boolean,
    onCustomerClick: (CustomerFinanceSummary) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(summaries) { s ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCustomerClick(s) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(s.customer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("ID: ${s.customer.id.take(8).uppercase()}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                        RiskBadge(s.riskMetrics.riskLevel)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Total Paid", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            Text("₹${String.format("%.2f", s.totalPaidAmount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        }
                        Column {
                            Text("Outstanding", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            Text("₹${String.format("%.2f", s.outstandingBalance)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = if (s.outstandingBalance > 0) Color(0xFFC62828) else Color.DarkGray)
                        }
                        Column {
                            Text("Orders", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            Text("${s.ordersCount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 2: PENDING PAYMENTS LIST WITH 1-TAP REMINDERS
// ----------------------------------------------------
@Composable
fun CustomerPendingPaymentsList(
    summaries: List<CustomerFinanceSummary>,
    isReadOnly: Boolean,
    context: Context,
    viewModel: CustomerFinanceViewModel
) {
    val pendingSummaries = summaries.filter { it.outstandingBalance > 0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(pendingSummaries) { s ->
            val cust = s.customer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(cust.phone ?: "No Phone", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (s.daysOverdue > 0) Color(0xFFFFEBEE) else Color(0xFFFFF3E0)
                        ) {
                            Text(
                                if (s.daysOverdue > 0) "${s.daysOverdue} Days Overdue" else "Pending",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (s.daysOverdue > 0) Color(0xFFC62828) else Color(0xFFE65100)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Outstanding Amount:", style = MaterialTheme.typography.bodyMedium)
                        Text("₹${String.format("%.2f", s.outstandingBalance)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))

                    // Quick Actions Row (Call, WhatsApp, Statement PDF)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Call Action
                            IconButton(onClick = {
                                cust.phone?.let { p ->
                                    viewModel.logReminder(cust.id, "CALL")
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$p"))
                                    context.startActivity(intent)
                                } ?: Toast.makeText(context, "No phone number available", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Phone, contentDescription = "Call", tint = MaterialTheme.colorScheme.primary)
                            }

                            // WhatsApp Action
                            IconButton(onClick = {
                                cust.phone?.let { p ->
                                    viewModel.logReminder(cust.id, "WHATSAPP")
                                    val cleanPhone = p.replace("+", "").replace(" ", "")
                                    val msg = "Dear ${cust.name}, this is a gentle reminder regarding your outstanding balance of ₹${String.format("%.2f", s.outstandingBalance)} with SmartBiz Retail. Please clear your dues at the earliest."
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(msg)}"))
                                    context.startActivity(intent)
                                } ?: Toast.makeText(context, "No phone number available", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Send, contentDescription = "WhatsApp", tint = Color(0xFF25D366))
                            }

                            // PDF Statement Action
                            IconButton(onClick = {
                                viewModel.exportStatementPdf(context, s)
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF Statement", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 3: AI RISK ANALYSIS LIST
// ----------------------------------------------------
@Composable
fun CustomerAIRiskAnalysisList(
    summaries: List<CustomerFinanceSummary>,
    context: Context,
    viewModel: CustomerFinanceViewModel
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(summaries) { s ->
            val risk = s.riskMetrics
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(s.customer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Credit Score Evaluation", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                        RiskBadge(risk.riskLevel)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Circular Credit Score Meter
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            CircularProgressIndicator(
                                progress = { (risk.creditScore / 100f) },
                                modifier = Modifier.fillMaxSize(),
                                color = when (risk.riskLevel) {
                                    RiskLevel.LOW -> Color(0xFF2E7D32)
                                    RiskLevel.MODERATE -> Color(0xFFE65100)
                                    RiskLevel.HIGH -> Color(0xFFC62828)
                                },
                                trackColor = Color.LightGray.copy(alpha = 0.3f),
                                strokeWidth = 6.dp
                            )
                            Text("${risk.creditScore}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            Text("Avg Delay: ${String.format("%.1f", risk.avgDelayDays)} days", style = MaterialTheme.typography.bodySmall)
                            Text("Overdue Records: ${risk.overdueCount}", style = MaterialTheme.typography.bodySmall)
                            Text("On-Time Ratio: ${(risk.onTimeRatio * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Risk Factors:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    risk.riskFactors.forEach { factor ->
                        Text("• $factor", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { viewModel.exportStatementPdf(context, s) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export AI Risk Statement PDF")
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 4: RECOVERY ANALYTICS VIEW
// ----------------------------------------------------
@Composable
fun CustomerRecoveryAnalyticsView(summaries: List<CustomerFinanceSummary>) {
    val topPaying = summaries.sortedByDescending { it.totalPaidAmount }.take(3)
    val highRisk = summaries.filter { it.riskMetrics.riskLevel == RiskLevel.HIGH }
    val highestOutstanding = summaries.sortedByDescending { it.outstandingBalance }.take(3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Collection & Recovery Analytics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        // High Risk Customers Alert
        if (highRisk.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFC62828))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${highRisk.size} High Risk Customers Identified", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    highRisk.forEach { hr ->
                        Text("• ${hr.customer.name} - ₹${String.format("%.2f", hr.outstandingBalance)} Outstanding", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC62828))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Top Paying Customers
        Text("Top Paying Customers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        topPaying.forEach { tp ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tp.customer.name, style = MaterialTheme.typography.bodyMedium)
                Text("₹${String.format("%.2f", tp.totalPaidAmount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Highest Outstanding
        Text("Highest Outstanding Balances", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        highestOutstanding.forEach { ho ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ho.customer.name, style = MaterialTheme.typography.bodyMedium)
                Text("₹${String.format("%.2f", ho.outstandingBalance)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
            }
        }
    }
}

// ----------------------------------------------------
// UI HELPERS & DIALOGS
// ----------------------------------------------------
@Composable
fun RiskBadge(riskLevel: RiskLevel) {
    val (label, bg, fg) = when (riskLevel) {
        RiskLevel.LOW -> Triple("🟢 LOW RISK", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        RiskLevel.MODERATE -> Triple("🟡 MODERATE RISK", Color(0xFFFFF3E0), Color(0xFFE65100))
        RiskLevel.HIGH -> Triple("🔴 HIGH RISK", Color(0xFFFFEBEE), Color(0xFFC62828))
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg)
    }
}



@Composable
fun CustomerFinanceDetailDialog(
    summary: CustomerFinanceSummary,
    context: Context,
    viewModel: CustomerFinanceViewModel,
    onDismiss: () -> Unit
) {
    val cust = summary.customer
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customer Finance Ledger") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Customer ID: ${cust.id}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                Text("Phone: ${cust.phone ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                Text("Email: ${cust.email ?: "N/A"}", style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Text("Financial Summary", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("Total Purchases: ₹${String.format("%.2f", summary.totalPurchasesAmount)}")
                Text("Total Paid: ₹${String.format("%.2f", summary.totalPaidAmount)}")
                Text("Outstanding Balance: ₹${String.format("%.2f", summary.outstandingBalance)}", fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                Text("Credit Score: ${summary.riskMetrics.creditScore}/100")

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.exportStatementPdf(context, summary) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Statement PDF")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
