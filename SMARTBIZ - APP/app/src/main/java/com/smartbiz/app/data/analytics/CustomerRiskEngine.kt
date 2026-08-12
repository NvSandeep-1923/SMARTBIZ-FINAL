package com.smartbiz.app.data.analytics

import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.CustomerPayment
import com.smartbiz.app.data.model.CustomerRiskMetrics
import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderStatus
import com.smartbiz.app.data.model.RiskLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerRiskEngine @Inject constructor() {

    fun calculateCustomerRisk(
        customer: Customer,
        orders: List<Order>,
        payments: List<CustomerPayment>
    ): CustomerRiskMetrics {
        val totalPurchases = orders.filter { it.status == OrderStatus.COMPLETED }.sumOf { it.totalAmount }
        val totalPaid = payments.filter { it.status == "COMPLETED" }.sumOf { it.amount }
        val outstandingBalance = maxOf(0.0, if (customer.creditBalance > 0) customer.creditBalance else (totalPurchases - totalPaid))
        val cancelledOrdersCount = orders.count { it.status == OrderStatus.CANCELLED }

        // Calculate average payment delay days
        val delays = mutableListOf<Long>()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val now = Date()

        var overdueCount = 0
        var onTimeCount = 0

        for (p in payments) {
            val pDate = parseDate(p.paymentDate, sdf) ?: now
            val dDate = parseDate(p.dueDate, sdf)

            if (dDate != null) {
                val diffInMillis = pDate.time - dDate.time
                val delayDays = TimeUnit.MILLISECONDS.toDays(diffInMillis)
                if (delayDays > 0) {
                    delays.add(delayDays)
                    overdueCount++
                } else {
                    delays.add(0L)
                    onTimeCount++
                }
            }
        }

        val avgDelayDays = if (delays.isNotEmpty()) delays.average() else 0.0
        val totalRecordedPayments = payments.size
        val onTimeRatio = if (totalRecordedPayments > 0) onTimeCount.toDouble() / totalRecordedPayments else 1.0

        // Base Score Calculation (0 - 100)
        var score = 100

        // Deductions based on average delay
        score -= when {
            avgDelayDays <= 3.0 -> 0
            avgDelayDays <= 15.0 -> ((avgDelayDays - 3) * 2.5).toInt()
            else -> minOf(50, 30 + ((avgDelayDays - 15) * 3.0).toInt())
        }

        // Deductions based on overdue count
        score -= when {
            overdueCount == 0 -> 0
            overdueCount in 1..2 -> 15
            else -> 30
        }

        // Adjustment based on on-time ratio
        score += when {
            onTimeRatio >= 0.95 -> 5
            onTimeRatio >= 0.70 -> -10
            else -> -25
        }

        // Credit utilization penalty
        if (totalPurchases > 0) {
            val utilization = outstandingBalance / totalPurchases
            if (utilization > 0.8) {
                score -= 25
            } else if (utilization > 0.5) {
                score -= 15
            }
        }

        // Cancelled orders penalty
        if (cancelledOrdersCount > 0) {
            score -= (cancelledOrdersCount * 5)
        }

        // Clamp score between 0 and 100
        val finalScore = score.coerceIn(0, 100)

        // Classify Risk Level
        val riskLevel = when {
            finalScore >= 80 && avgDelayDays <= 3.0 && overdueCount == 0 -> RiskLevel.LOW
            finalScore >= 60 && avgDelayDays <= 15.0 -> RiskLevel.MODERATE
            else -> RiskLevel.HIGH
        }

        // Risk factors breakdown
        val factors = mutableListOf<String>()
        if (avgDelayDays > 3.0) factors.add("Average payment delay of ${String.format("%.1f", avgDelayDays)} days")
        if (overdueCount > 0) factors.add("$overdueCount overdue invoices recorded")
        if (onTimeRatio < 0.70) factors.add("Low on-time payment ratio (${(onTimeRatio * 100).toInt()}%)")
        if (outstandingBalance > 5000.0) factors.add("Large outstanding balance (₹${String.format("%.2f", outstandingBalance)})")
        if (cancelledOrdersCount > 0) factors.add("$cancelledOrdersCount cancelled order history")
        if (factors.isEmpty()) factors.add("Punctual payment history and excellent credit score")

        return CustomerRiskMetrics(
            customerId = customer.id,
            businessId = customer.businessId,
            creditScore = finalScore,
            riskLevel = riskLevel,
            avgDelayDays = avgDelayDays,
            overdueCount = overdueCount,
            onTimeRatio = onTimeRatio,
            totalPurchases = totalPurchases,
            outstandingBalance = outstandingBalance,
            riskFactors = factors
        )
    }

    private fun parseDate(dateStr: String?, sdf: SimpleDateFormat): Date? {
        if (dateStr.isNullOrBlank()) return null
        return try {
            sdf.parse(dateStr.take(10))
        } catch (e: Exception) {
            null
        }
    }
}
