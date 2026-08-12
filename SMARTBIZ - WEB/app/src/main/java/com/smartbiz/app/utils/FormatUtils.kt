package com.smartbiz.app.utils

import java.text.NumberFormat
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import java.text.ParseException

object FormatUtils {
    
    // Format to Indian Rupee
    fun formatCurrency(amount: Double): String {
        val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        return format.format(amount)
    }

    // Format ISO Date String to DD/MM/YYYY
    fun formatDate(isoString: String?): String {
        if (isoString.isNullOrEmpty()) return "N/A"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val date = parser.parse(isoString)
            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale("en", "IN"))
            date?.let { formatter.format(it) } ?: "N/A"
        } catch (e: ParseException) {
            isoString.take(10) // fallback
        }
    }
}
