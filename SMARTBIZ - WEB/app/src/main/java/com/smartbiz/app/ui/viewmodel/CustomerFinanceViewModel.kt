package com.smartbiz.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartbiz.app.data.model.CustomerFinanceSummary
import com.smartbiz.app.data.model.CustomerPayment
import com.smartbiz.app.data.model.PaymentReminder
import com.smartbiz.app.data.repository.BusinessRepository
import com.smartbiz.app.data.repository.CustomerFinanceRepository
import com.smartbiz.app.util.CustomerStatementPdfGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class FinanceSortOption {
    NAME_ASC,
    OUTSTANDING_DESC,
    OUTSTANDING_ASC,
    CREDIT_SCORE_DESC,
    CREDIT_SCORE_ASC,
    DUE_DATE_ASC,
    RISK_DESC,
    LAST_PAYMENT_DESC
}

@HiltViewModel
class CustomerFinanceViewModel @Inject constructor(
    private val financeRepository: CustomerFinanceRepository,
    private val businessRepository: BusinessRepository
) : ViewModel() {

    private val _summaries = MutableStateFlow<List<CustomerFinanceSummary>>(emptyList())
    val summaries: StateFlow<List<CustomerFinanceSummary>> = _summaries.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow("All") // All, Paid, Pending, Partial, Overdue
    val statusFilter: StateFlow<String> = _statusFilter.asStateFlow()

    private val _riskFilter = MutableStateFlow("All") // All, Low, Moderate, High
    val riskFilter: StateFlow<String> = _riskFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(FinanceSortOption.OUTSTANDING_DESC)
    val sortOption: StateFlow<FinanceSortOption> = _sortOption.asStateFlow()

    private var isObserving = false

    fun loadFinanceData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val businesses = businessRepository.getBusinesses()
                val defaultBusinessId = if (businesses.isNotEmpty()) businesses.first().id else "b0000000-0000-0000-0000-000000000001"
                
                val data = financeRepository.getCustomerFinanceSummaries(defaultBusinessId)
                _summaries.value = data

                if (!isObserving) {
                    isObserving = true
                    viewModelScope.launch {
                        try {
                            financeRepository.observeFinanceChanges(defaultBusinessId).collect {
                                val updatedData = financeRepository.getCustomerFinanceSummaries(defaultBusinessId)
                                _summaries.value = updatedData
                            }
                        } catch (e: Exception) {
                            // Silently swallow realtime channel errors
                        }
                    }
                }
            } catch (e: Exception) {
                _summaries.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(filter: String) {
        _statusFilter.value = filter
    }

    fun setRiskFilter(filter: String) {
        _riskFilter.value = filter
    }

    fun setSortOption(option: FinanceSortOption) {
        _sortOption.value = option
    }

    fun recordCustomerPayment(customerId: String, amount: Double, method: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val businesses = businessRepository.getBusinesses()
            val defaultBusinessId = if (businesses.isNotEmpty()) businesses.first().id else "b0000000-0000-0000-0000-000000000001"
            val payment = CustomerPayment(
                id = UUID.randomUUID().toString(),
                businessId = defaultBusinessId,
                customerId = customerId,
                amount = amount,
                paymentMethod = method,
                status = "COMPLETED",
                paymentDate = java.time.LocalDate.now().toString()
            )
            val success = financeRepository.recordPayment(payment)
            if (success) {
                loadFinanceData()
            }
            onResult(success)
        }
    }

    fun logReminder(customerId: String, reminderType: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val businesses = businessRepository.getBusinesses()
            val defaultBusinessId = if (businesses.isNotEmpty()) businesses.first().id else "b0000000-0000-0000-0000-000000000001"
            val reminder = PaymentReminder(
                id = UUID.randomUUID().toString(),
                businessId = defaultBusinessId,
                customerId = customerId,
                reminderType = reminderType,
                status = "SENT",
                sentAt = java.time.LocalDate.now().toString()
            )
            val success = financeRepository.logPaymentReminder(reminder)
            onResult(success)
        }
    }

    fun exportStatementPdf(context: Context, summary: CustomerFinanceSummary) {
        CustomerStatementPdfGenerator.generateAndOpenStatement(context, summary)
    }
}

