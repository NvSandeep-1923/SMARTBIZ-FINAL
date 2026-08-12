package com.smartbiz.app.data.repository

import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.CustomerFinanceSummary
import com.smartbiz.app.data.model.CustomerPayment
import com.smartbiz.app.data.model.CustomerRiskMetrics
import com.smartbiz.app.data.model.PaymentReminder

import kotlinx.coroutines.flow.Flow

interface CustomerFinanceRepository {
    suspend fun getCustomerPayments(businessId: String): List<CustomerPayment>
    suspend fun getPaymentsForCustomer(customerId: String): List<CustomerPayment>
    suspend fun getRiskMetricsForBusiness(businessId: String): List<CustomerRiskMetrics>
    suspend fun recordPayment(payment: CustomerPayment): Boolean
    suspend fun logPaymentReminder(reminder: PaymentReminder): Boolean
    suspend fun getCustomerFinanceSummaries(businessId: String): List<CustomerFinanceSummary>
    suspend fun seedCustomerFinanceDataIfEmpty(businessId: String): List<CustomerFinanceSummary>
    suspend fun observeFinanceChanges(businessId: String): Flow<Unit>
}

