package com.smartbiz.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class RiskLevel {
    @SerialName("LOW") LOW,
    @SerialName("MODERATE") MODERATE,
    @SerialName("HIGH") HIGH
}

@Serializable
data class CustomerRiskMetrics(
    @SerialName("id") val id: String = "",
    @SerialName("customer_id") val customerId: String,
    @SerialName("business_id") val businessId: String,
    @SerialName("credit_score") val creditScore: Int = 85, // 0 to 100
    @SerialName("risk_level") val riskLevel: RiskLevel = RiskLevel.LOW,
    @SerialName("avg_delay_days") val avgDelayDays: Double = 0.0,
    @SerialName("overdue_count") val overdueCount: Int = 0,
    @SerialName("on_time_ratio") val onTimeRatio: Double = 1.0,
    @SerialName("total_purchases") val totalPurchases: Double = 0.0,
    @SerialName("outstanding_balance") val outstandingBalance: Double = 0.0,
    @SerialName("last_assessment_date") val lastAssessmentDate: String? = null,
    val riskFactors: List<String> = emptyList()
)
