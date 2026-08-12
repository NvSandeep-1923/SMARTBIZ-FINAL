package com.smartbiz.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.smartbiz.app.ui.localization.LocalStrings
import com.smartbiz.app.ui.localization.LocalizationViewModel
import com.smartbiz.app.util.PaymentBus
import com.razorpay.PaymentResultListener
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.gotrue.auth

@AndroidEntryPoint
class MainActivity : ComponentActivity(), PaymentResultListener {
    private val localizationViewModel: LocalizationViewModel by viewModels()

    @javax.inject.Inject
    lateinit var supabaseClient: io.github.jan.supabase.SupabaseClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            com.smartbiz.app.ui.theme.SmartBizAITheme {
                val currentStrings by localizationViewModel.currentStrings.collectAsState()
                CompositionLocalProvider(LocalStrings provides currentStrings) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        com.smartbiz.app.ui.navigation.SmartBizNavGraph(
                            localizationViewModel = localizationViewModel
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent?) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: android.content.Intent?) {
        val uri = intent?.data ?: return
        val dataStr = uri.toString()
        android.util.Log.d("DEEPLINK", "Received deep link URI: $dataStr")

        if (dataStr.contains("reset-password", ignoreCase = true) ||
            dataStr.contains("type=recovery", ignoreCase = true) ||
            dataStr.contains("type=invite", ignoreCase = true)
        ) {
            com.smartbiz.app.util.DeepLinkBus.postDeepLink(com.smartbiz.app.ui.navigation.Screen.ResetPassword.route)
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        Toast.makeText(this, "Payment Successful! ID: $razorpayPaymentId", Toast.LENGTH_SHORT).show()
        PaymentBus.postPaymentSuccess(razorpayPaymentId)
    }

    override fun onPaymentError(code: Int, response: String?) {
        Toast.makeText(this, "Payment Cancelled / Error", Toast.LENGTH_SHORT).show()
        PaymentBus.postPaymentError(response ?: "Payment Error")
    }
}
