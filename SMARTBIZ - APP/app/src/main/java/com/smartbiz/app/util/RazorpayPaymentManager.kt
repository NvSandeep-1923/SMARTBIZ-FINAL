package com.smartbiz.app.util

import android.app.Activity
import android.util.Log
import com.razorpay.Checkout
import com.smartbiz.app.BuildConfig
import org.json.JSONObject

object RazorpayPaymentManager {

    fun startPayment(
        activity: Activity,
        orderId: String,
        amount: Double,
        customerName: String,
        customerEmail: String?,
        customerPhone: String?
    ) {
        val checkout = Checkout()
        checkout.setKeyID(BuildConfig.RAZORPAY_KEY_ID)

        try {
            val options = JSONObject().apply {
                put("name", "SmartBiz Retail")
                put("description", "Order Payment #${orderId.take(8)}")
                put("currency", "INR")
                put("amount", (amount * 100).toInt()) // Amount in paise

                val prefill = JSONObject().apply {
                    if (!customerEmail.isNullOrEmpty()) put("email", customerEmail)
                    if (!customerPhone.isNullOrEmpty()) put("contact", customerPhone)
                    put("name", customerName)
                    put("method", "upi")
                }
                put("prefill", prefill)

                // Enable UPI & UPI Intent explicitly for PhonePe, Google Pay, Paytm, BHIM
                val methodObj = JSONObject().apply {
                    put("upi", true)
                    put("upi_intent", true)
                    put("card", true)
                    put("netbanking", true)
                    put("wallet", true)
                }
                put("method", methodObj)

                val upiObj = JSONObject().apply {
                    put("flow", "intent")
                }
                put("upi", upiObj)

                val theme = JSONObject().apply {
                    put("color", "#0F4C81")
                }
                put("theme", theme)
            }

            checkout.open(activity, options)
        } catch (e: Exception) {
            Log.e("RAZORPAY", "Error starting Razorpay checkout flow", e)
            PaymentBus.postPaymentError(e.localizedMessage ?: "Razorpay initialization error")
        }
    }
}
