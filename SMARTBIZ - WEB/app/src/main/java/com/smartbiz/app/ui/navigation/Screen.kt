package com.smartbiz.app.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object LanguageSelection : Screen("language_selection")
    object Login : Screen("login")
    object Register : Screen("register")
    object ForgotPassword : Screen("forgot_password")
    object ResetPassword : Screen("reset_password")
    object EmailVerification : Screen("email_verification")
    
    object OwnerDashboard : Screen("owner_dashboard")
    object WorkerDashboard : Screen("worker_dashboard")
    object CustomerDashboard : Screen("customer_dashboard")
}
