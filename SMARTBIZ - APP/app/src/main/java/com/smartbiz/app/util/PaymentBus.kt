package com.smartbiz.app.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class RazorpayResult {
    data class Success(val paymentId: String?) : RazorpayResult()
    data class Error(val message: String) : RazorpayResult()
}

object PaymentBus {
    private val _events = MutableSharedFlow<RazorpayResult>(extraBufferCapacity = 1)
    val events: SharedFlow<RazorpayResult> = _events.asSharedFlow()

    fun postPaymentSuccess(paymentId: String?) {
        _events.tryEmit(RazorpayResult.Success(paymentId))
    }

    fun postPaymentError(message: String) {
        _events.tryEmit(RazorpayResult.Error(message))
    }
}
