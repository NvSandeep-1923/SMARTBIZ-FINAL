package com.smartbiz.app.util

import android.util.Log

object AuthErrorMapper {

    /**
     * Sanitizes and maps technical exceptions into safe, user-facing error messages.
     * Prevents raw HTTP headers, Bearer JWT tokens, API keys, Ktor dumps, or URLs
     * from ever surfacing to the Compose UI.
     */
    fun mapException(e: Throwable): String {
        val rawMessage = e.message ?: ""
        val lowercaseMsg = rawMessage.lowercase()

        // Safely log first line of technical error for debugging without leaking tokens or headers
        val safeLogSummary = rawMessage.lines().firstOrNull()?.take(150) ?: "Unknown exception"
        Log.e("AuthErrorMapper", "Sanitized error trace: $safeLogSummary")

        return when {
            lowercaseMsg.contains("rate limit") || lowercaseMsg.contains("too many requests") || lowercaseMsg.contains("429") -> {
                "Too many registration emails have been requested recently. Please wait a while before trying again."
            }
            lowercaseMsg.contains("already registered") || lowercaseMsg.contains("already exists") || lowercaseMsg.contains("user_already_exists") -> {
                "An account with this email already exists. Please sign in."
            }
            lowercaseMsg.contains("email not confirmed") || lowercaseMsg.contains("unconfirmed") -> {
                "Please verify your email address using the confirmation link sent to your inbox before signing in."
            }
            lowercaseMsg.contains("invalid login credentials") || lowercaseMsg.contains("invalid_credentials") || lowercaseMsg.contains("invalid_grant") || lowercaseMsg.contains("wrong password") -> {
                "Invalid email or password. Please check your credentials and try again."
            }
            lowercaseMsg.contains("weak password") || lowercaseMsg.contains("password should be at least") -> {
                "Password does not meet security requirements. Please use at least 6 characters."
            }
            lowercaseMsg.contains("unable to resolve host") || lowercaseMsg.contains("connectexception") || lowercaseMsg.contains("network_error") || lowercaseMsg.contains("timeout") -> {
                "Unable to connect to server. Please check your internet connection and try again."
            }
            else -> {
                "Registration or sign-in could not be completed. Please try again."
            }
        }
    }
}
