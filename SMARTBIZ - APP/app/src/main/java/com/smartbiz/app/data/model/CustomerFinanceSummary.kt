package com.smartbiz.app.data.model

data class CustomerFinanceSummary(
    val customer: Customer,
    val businessName: String? = null,
    val totalPurchasesAmount: Double = 0.0,
    val totalPaidAmount: Double = 0.0,
    val outstandingBalance: Double = 0.0,
    val ordersCount: Int = 0,
    val lastPaymentDate: String? = null,
    val lastPurchaseDate: String? = null,
    val dueDate: String? = null,
    val daysOverdue: Int = 0,
    val riskMetrics: CustomerRiskMetrics,
    val payments: List<CustomerPayment> = emptyList()
)
