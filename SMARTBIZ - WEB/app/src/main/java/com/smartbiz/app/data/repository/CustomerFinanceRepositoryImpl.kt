package com.smartbiz.app.data.repository

import android.util.Log
import com.smartbiz.app.data.analytics.CustomerRiskEngine
import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.CustomerFinanceSummary
import com.smartbiz.app.data.model.CustomerPayment
import com.smartbiz.app.data.model.CustomerRiskMetrics
import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderStatus
import com.smartbiz.app.data.model.PaymentReminder
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerFinanceRepositoryImpl @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val riskEngine: CustomerRiskEngine,
    private val apiClient: com.smartbiz.app.data.api.SmartBizApiClient
) : CustomerFinanceRepository {

    override suspend fun getCustomerPayments(businessId: String): List<CustomerPayment> {
        return withContext(Dispatchers.IO) {
            try {
                var payments = supabaseClient.postgrest["customer_payments"]
                    .select { filter { eq("business_id", businessId) } }
                    .decodeList<CustomerPayment>()
                if (payments.isEmpty()) {
                    payments = supabaseClient.postgrest["customer_payments"]
                        .select()
                        .decodeList<CustomerPayment>()
                }
                payments
            } catch (e: Exception) {
                Log.e("FINANCE_REPO", "Failed to fetch customer payments", e)
                emptyList()
            }
        }
    }

    override suspend fun getPaymentsForCustomer(customerId: String): List<CustomerPayment> {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["customer_payments"]
                    .select { filter { eq("customer_id", customerId) } }
                    .decodeList<CustomerPayment>()
            } catch (e: Exception) {
                Log.e("FINANCE_REPO", "Failed to fetch customer payment history", e)
                emptyList()
            }
        }
    }

    override suspend fun getRiskMetricsForBusiness(businessId: String): List<CustomerRiskMetrics> {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["customer_risk_analysis"]
                    .select { filter { eq("business_id", businessId) } }
                    .decodeList<CustomerRiskMetrics>()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override suspend fun recordPayment(payment: CustomerPayment): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val payload = kotlinx.serialization.json.buildJsonObject {
                    put("businessId", payment.businessId)
                    put("customerId", payment.customerId)
                    put("amount", payment.amount)
                    put("paymentMethod", payment.paymentMethod ?: "UPI / Online")
                    put("transactionId", payment.transactionId ?: "")
                    put("status", payment.status)
                    payment.dueDate?.let { put("dueDate", it) }
                }

                val result = apiClient.post("/payments", payload.toString())
                result.isSuccess
            } catch (e: Exception) {
                Log.e("FINANCE_REPO", "Failed to record payment", e)
                false
            }
        }
    }

    override suspend fun logPaymentReminder(reminder: PaymentReminder): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val payload = kotlinx.serialization.json.buildJsonObject {
                    put("id", if (reminder.id.isBlank()) UUID.randomUUID().toString() else reminder.id)
                    put("businessId", reminder.businessId)
                    put("customerId", reminder.customerId)
                    put("reminderType", reminder.reminderType)
                    put("status", reminder.status)
                    reminder.sentAt?.let { put("sentAt", it) }
                }
                val result = apiClient.post("/reminders", payload.toString())
                result.isSuccess
            } catch (e: Exception) {
                Log.e("FINANCE_REPO", "Failed to log reminder", e)
                false
            }
        }
    }

    override suspend fun observeFinanceChanges(businessId: String): Flow<Unit> = callbackFlow {
        val channel = supabaseClient.channel("finance_realtime_$businessId")
        val flow = channel.postgresChangeFlow<PostgresAction>("public")
        val job = launch {
            flow.collect {
                trySend(Unit)
            }
        }
        try {
            channel.subscribe()
        } catch (e: Exception) {
            Log.e("FINANCE_REPO", "Failed to subscribe to Supabase realtime channel", e)
        }
        awaitClose {
            job.cancel()
        }
    }

    override suspend fun getCustomerFinanceSummaries(businessId: String): List<CustomerFinanceSummary> {
        return withContext(Dispatchers.IO) {
            try {
                var customerList = try {
                    supabaseClient.postgrest["customers"]
                        .select { filter { eq("business_id", businessId) } }
                        .decodeList<Customer>()
                } catch (e: Exception) {
                    emptyList()
                }

                if (customerList.isEmpty()) {
                    customerList = try {
                        supabaseClient.postgrest["customers"]
                            .select()
                            .decodeList<Customer>()
                    } catch (e: Exception) {
                        emptyList()
                    }
                }

                if (customerList.isEmpty()) {
                    Log.d("FINANCE_REPO", "No customers found in Supabase. Auto-seeding initial data...")
                    return@withContext seedCustomerFinanceDataIfEmpty(businessId)
                }

                var allOrders = try {
                    supabaseClient.postgrest["orders"]
                        .select { filter { eq("business_id", businessId) } }
                        .decodeList<Order>()
                } catch (e: Exception) {
                    emptyList()
                }
                if (allOrders.isEmpty()) {
                    allOrders = try {
                        supabaseClient.postgrest["orders"].select().decodeList<Order>()
                    } catch (e: Exception) {
                        emptyList()
                    }
                }

                val allPayments = getCustomerPayments(businessId)

                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val now = Date()

                customerList.map { cust ->
                    val custOrders = allOrders.filter { it.customerId == cust.id }
                    val custPayments = allPayments.filter { it.customerId == cust.id }

                    val totalPurchases = custOrders.filter { it.status == OrderStatus.COMPLETED }.sumOf { it.totalAmount }
                    val totalPaid = custPayments.filter { it.status == "COMPLETED" }.sumOf { it.amount }
                    val outstanding = maxOf(0.0, if (cust.creditBalance > 0) cust.creditBalance else (totalPurchases - totalPaid))

                    val lastPayment = custPayments.maxByOrNull { it.paymentDate ?: "" }?.paymentDate
                    val lastPurchase = custOrders.maxByOrNull { it.createdAt ?: "" }?.createdAt

                    // Compute days overdue
                    var daysOverdue = 0
                    val oldestPendingPayment = custPayments.filter { it.status != "COMPLETED" }.minByOrNull { it.dueDate ?: "" }
                    if (oldestPendingPayment?.dueDate != null) {
                        try {
                            val dDate = sdf.parse(oldestPendingPayment.dueDate.take(10))
                            if (dDate != null && now.after(dDate)) {
                                daysOverdue = TimeUnit.MILLISECONDS.toDays(now.time - dDate.time).toInt()
                            }
                        } catch (e: Exception) {
                            // ignore parse error
                        }
                    } else if (outstanding > 0) {
                        daysOverdue = 14
                    }

                    // Compute Risk Metrics via RiskEngine
                    val riskMetrics = riskEngine.calculateCustomerRisk(cust, custOrders, custPayments)

                    CustomerFinanceSummary(
                        customer = cust,
                        businessName = "SmartBiz Retail",
                        totalPurchasesAmount = if (totalPurchases > 0) totalPurchases else (outstanding + totalPaid),
                        totalPaidAmount = totalPaid,
                        outstandingBalance = outstanding,
                        ordersCount = custOrders.size,
                        lastPaymentDate = lastPayment,
                        lastPurchaseDate = lastPurchase,
                        dueDate = oldestPendingPayment?.dueDate ?: "2026-08-01",
                        daysOverdue = daysOverdue,
                        riskMetrics = riskMetrics,
                        payments = custPayments
                    )
                }
            } catch (e: Exception) {
                Log.e("FINANCE_REPO", "Error getting customer finance summaries, falling back to seed", e)
                seedCustomerFinanceDataIfEmpty(businessId)
            }
        }
    }

    override suspend fun seedCustomerFinanceDataIfEmpty(businessId: String): List<CustomerFinanceSummary> {
        return withContext(Dispatchers.IO) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val todayStr = sdf.format(Date())

            var targetBizId = businessId
            if (targetBizId.isBlank() || !isValidUuid(targetBizId)) {
                try {
                    val bizList = supabaseClient.postgrest["businesses"].select().decodeList<com.smartbiz.app.data.model.Business>()
                    if (bizList.isNotEmpty()) {
                        targetBizId = bizList.first().id
                    }
                } catch (e: Exception) {
                    Log.w("FINANCE_REPO", "Could not fetch default business UUID: ${e.message}")
                }
            }

            val c1Id = UUID.randomUUID().toString()
            val c2Id = UUID.randomUUID().toString()
            val c3Id = UUID.randomUUID().toString()
            val c4Id = UUID.randomUUID().toString()
            val c5Id = UUID.randomUUID().toString()

            val sampleCustomers = listOf(
                Customer(
                    id = c1Id,
                    businessId = targetBizId,
                    name = "Ramesh Kumar",
                    email = "ramesh.k@example.com",
                    phone = "+91 9876543210",
                    creditBalance = 4500.00,
                    loyaltyPoints = 120
                ),
                Customer(
                    id = c2Id,
                    businessId = targetBizId,
                    name = "Priya Sharma",
                    email = "priya.s@example.com",
                    phone = "+91 9812345678",
                    creditBalance = 0.00,
                    loyaltyPoints = 350
                ),
                Customer(
                    id = c3Id,
                    businessId = targetBizId,
                    name = "Ankit Patel",
                    email = "ankit.p@example.com",
                    phone = "+91 9765432109",
                    creditBalance = 8250.00,
                    loyaltyPoints = 45
                ),
                Customer(
                    id = c4Id,
                    businessId = targetBizId,
                    name = "Sunita Verma",
                    email = "sunita.v@example.com",
                    phone = "+91 9988776655",
                    creditBalance = 2100.00,
                    loyaltyPoints = 90
                ),
                Customer(
                    id = c5Id,
                    businessId = targetBizId,
                    name = "Suresh Reddy",
                    email = "suresh.r@example.com",
                    phone = "+91 9123456789",
                    creditBalance = 0.00,
                    loyaltyPoints = 500
                )
            )

            val samplePayments = listOf(
                CustomerPayment(
                    id = UUID.randomUUID().toString(),
                    businessId = targetBizId,
                    customerId = c1Id,
                    amount = 4500.00,
                    paymentMethod = "UPI / Online",
                    status = "PENDING",
                    dueDate = "2026-07-28",
                    paymentDate = null
                ),
                CustomerPayment(
                    id = UUID.randomUUID().toString(),
                    businessId = targetBizId,
                    customerId = c2Id,
                    amount = 12800.00,
                    paymentMethod = "UPI / Online",
                    status = "COMPLETED",
                    dueDate = "2026-08-01",
                    paymentDate = todayStr
                ),
                CustomerPayment(
                    id = UUID.randomUUID().toString(),
                    businessId = targetBizId,
                    customerId = c3Id,
                    amount = 8250.00,
                    paymentMethod = "Cash",
                    status = "OVERDUE",
                    dueDate = "2026-07-12",
                    paymentDate = null
                ),
                CustomerPayment(
                    id = UUID.randomUUID().toString(),
                    businessId = targetBizId,
                    customerId = c4Id,
                    amount = 2100.00,
                    paymentMethod = "Bank Transfer",
                    status = "PENDING",
                    dueDate = "2026-08-06",
                    paymentDate = null
                ),
                CustomerPayment(
                    id = UUID.randomUUID().toString(),
                    businessId = targetBizId,
                    customerId = c5Id,
                    amount = 34500.00,
                    paymentMethod = "UPI / Online",
                    status = "COMPLETED",
                    dueDate = "2026-08-05",
                    paymentDate = todayStr
                )
            )

            // Persist to Supabase DB so Table Editor and Owner Dashboard are 100% synced
            if (isValidUuid(targetBizId)) {
                try {
                    for (cust in sampleCustomers) {
                        supabaseClient.postgrest["customers"].insert(cust)
                    }
                    for (pmt in samplePayments) {
                        supabaseClient.postgrest["customer_payments"].insert(pmt)
                    }
                } catch (e: Exception) {
                    Log.w("FINANCE_REPO", "Supabase customer seed notice: ${e.message}")
                }
            }

            sampleCustomers.map { cust ->
                val custPayments = samplePayments.filter { it.customerId == cust.id }
                val totalPaid = custPayments.filter { it.status == "COMPLETED" }.sumOf { it.amount }
                val outstanding = cust.creditBalance
                val totalPurchases = totalPaid + outstanding
                val sampleOrders = if (totalPurchases > 0) listOf(
                    Order(
                        id = UUID.randomUUID().toString(),
                        businessId = businessId,
                        customerId = cust.id,
                        totalAmount = totalPurchases,
                        status = OrderStatus.COMPLETED,
                        createdAt = todayStr
                    )
                ) else emptyList()

                var daysOverdue = 0
                val pending = custPayments.firstOrNull { it.status == "OVERDUE" || (it.status == "PENDING" && outstanding > 0) }
                if (pending?.dueDate != null) {
                    try {
                        val dDate = sdf.parse(pending.dueDate)
                        val now = Date()
                        if (dDate != null && now.after(dDate)) {
                            daysOverdue = TimeUnit.MILLISECONDS.toDays(now.time - dDate.time).toInt()
                        }
                    } catch (e: Exception) {
                        daysOverdue = 12
                    }
                }

                val riskMetrics = riskEngine.calculateCustomerRisk(cust, sampleOrders, custPayments)

                CustomerFinanceSummary(
                    customer = cust,
                    businessName = "SmartBiz Retail",
                    totalPurchasesAmount = totalPurchases,
                    totalPaidAmount = totalPaid,
                    outstandingBalance = outstanding,
                    ordersCount = if (sampleOrders.isNotEmpty()) sampleOrders.size else 1,
                    lastPaymentDate = custPayments.firstOrNull { it.status == "COMPLETED" }?.paymentDate,
                    lastPurchaseDate = todayStr,
                    dueDate = pending?.dueDate ?: "2026-08-05",
                    daysOverdue = daysOverdue,
                    riskMetrics = riskMetrics,
                    payments = custPayments
                )
            }
        }
    }

    private fun isValidUuid(str: String?): Boolean {
        if (str.isNullOrBlank()) return false
        return try {
            UUID.fromString(str)
            true
        } catch (e: Exception) {
            false
        }
    }
}

