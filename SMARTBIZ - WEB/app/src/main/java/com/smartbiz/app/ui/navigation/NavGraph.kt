package com.smartbiz.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartbiz.app.ui.screens.auth.EmailVerificationScreen
import com.smartbiz.app.ui.screens.auth.ForgotPasswordScreen
import com.smartbiz.app.ui.screens.auth.ResetPasswordScreen
import com.smartbiz.app.ui.screens.auth.LoginScreen
import com.smartbiz.app.ui.screens.auth.RegisterScreen
import com.smartbiz.app.ui.screens.customer.CustomerDashboardScreen
import com.smartbiz.app.ui.screens.onboarding.LanguageSelectionScreen
import com.smartbiz.app.ui.screens.onboarding.SplashScreen
import com.smartbiz.app.ui.screens.onboarding.WelcomeScreen
import com.smartbiz.app.ui.screens.owner.OwnerDashboardScreen
import com.smartbiz.app.ui.screens.worker.WorkerDashboardScreen

import androidx.hilt.navigation.compose.hiltViewModel
import com.smartbiz.app.ui.viewmodel.AuthViewModel
import com.smartbiz.app.ui.viewmodel.DashboardViewModel
import com.smartbiz.app.ui.viewmodel.AuthState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import com.smartbiz.app.data.model.UserRole

import com.smartbiz.app.ui.localization.LocalizationViewModel

@Composable
fun SmartBizNavGraph(
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = hiltViewModel(),
    localizationViewModel: LocalizationViewModel = hiltViewModel()
) {
    var isDarkTheme by remember { mutableStateOf(false) }

    val currentUserState by authViewModel.currentUser.collectAsState(initial = null)

    LaunchedEffect(Unit) {
        com.smartbiz.app.util.DeepLinkBus.deepLinkEvents.collect { route ->
            navController.navigate(route) {
                popUpTo(Screen.Login.route)
            }
        }
    }

    LaunchedEffect(currentUserState) {
        if (currentUserState == null) {
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (currentRoute != null && 
                currentRoute != Screen.Splash.route && 
                currentRoute != Screen.Welcome.route && 
                currentRoute != Screen.Login.route && 
                currentRoute != Screen.Register.route &&
                currentRoute != Screen.EmailVerification.route &&
                currentRoute != Screen.ForgotPassword.route &&
                currentRoute != Screen.ResetPassword.route &&
                currentRoute != Screen.LanguageSelection.route
            ) {
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            val currentUser by authViewModel.currentUser.collectAsState(initial = null)
            val currentRole by authViewModel.currentRole.collectAsState(initial = null)
            
            SplashScreen(
                onSplashFinished = {
                    if (currentUser != null && currentRole != null) {
                        val route = when(currentRole) {
                            UserRole.BUSINESS_OWNER -> Screen.OwnerDashboard.route
                            UserRole.SHOP_WORKER -> Screen.WorkerDashboard.route
                            else -> Screen.CustomerDashboard.route
                        }
                        navController.navigate(route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.Welcome.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onNavigateToLanguage = { navController.navigate(Screen.LanguageSelection.route) },
                isDarkTheme = isDarkTheme,
                onThemeToggle = { isDarkTheme = it }
            )
        }

        composable(Screen.LanguageSelection.route) {
            LanguageSelectionScreen(
                onLanguageSelected = { lang ->
                    localizationViewModel.setLanguageByCode(lang.code)
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Login.route) {
            val authState by authViewModel.authState.collectAsState()
            
            LaunchedEffect(authState) {
                if (authState is AuthState.Success) {
                    val role = (authState as AuthState.Success).role
                    val route = when(role) {
                        UserRole.BUSINESS_OWNER -> Screen.OwnerDashboard.route
                        UserRole.SHOP_WORKER -> Screen.WorkerDashboard.route
                        else -> Screen.CustomerDashboard.route
                    }
                    navController.navigate(route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                }
            }

            LoginScreen(
                authState = authState,
                onLoginClick = { email, password ->
                    authViewModel.login(email, password)
                },
                onForgotPasswordClick = { navController.navigate(Screen.ForgotPassword.route) },
                onCreateAccountClick = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(Screen.Register.route) {
            val authState by authViewModel.authState.collectAsState()
            
            LaunchedEffect(authState) {
                if (authState is AuthState.EmailVerificationRequired) {
                    navController.navigate(Screen.EmailVerification.route)
                }
            }
        
            RegisterScreen(
                authState = authState,
                onRegisterClick = { email, password, fullName, role, phone, businessName -> 
                    authViewModel.register(email, password, fullName, role, phone, businessName)
                },
                onLoginClick = { navController.navigate(Screen.Login.route) {
                    popUpTo(Screen.Register.route) { inclusive = true }
                } }
            )
        }

        composable(Screen.EmailVerification.route) {
            val authState by authViewModel.authState.collectAsState()
            
            LaunchedEffect(authState) {
                if (authState is AuthState.Success) {
                    val role = (authState as AuthState.Success).role
                    val route = when(role) {
                        UserRole.BUSINESS_OWNER -> Screen.OwnerDashboard.route
                        UserRole.SHOP_WORKER -> Screen.WorkerDashboard.route
                        else -> Screen.CustomerDashboard.route
                    }
                    navController.navigate(route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                }
            }

            val context = androidx.compose.ui.platform.LocalContext.current
            EmailVerificationScreen(
                email = authViewModel.pendingEmail,
                onOpenMailApp = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                        addCategory(android.content.Intent.CATEGORY_APP_EMAIL)
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val chooser = android.content.Intent.createChooser(intent, "Open Email App")
                    if (intent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(chooser)
                    } else {
                        val fallbackIntent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                            data = android.net.Uri.parse("mailto:")
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val fallbackChooser = android.content.Intent.createChooser(fallbackIntent, "Open Email App")
                        if (fallbackIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(fallbackChooser)
                        } else {
                            android.widget.Toast.makeText(context, "No email app installed", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onChangeEmail = { navController.popBackStack() },
                onBackToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Welcome.route)
                    }
                }
            )
        }

        composable(Screen.ForgotPassword.route) {
            val authState by authViewModel.authState.collectAsState()
            ForgotPasswordScreen(
                authState = authState,
                onUpdatePasswordClick = { email, newPwd, confirmPwd ->
                    authViewModel.updatePasswordDirectly(email, newPwd, confirmPwd)
                },
                onBackToLogin = {
                    authViewModel.clearError()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.ResetPassword.route) {
            val authState by authViewModel.authState.collectAsState()
            ForgotPasswordScreen(
                authState = authState,
                onUpdatePasswordClick = { email, newPwd, confirmPwd ->
                    authViewModel.updatePasswordDirectly(email, newPwd, confirmPwd)
                },
                onBackToLogin = {
                    authViewModel.clearError()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.OwnerDashboard.route) {
            val currentRole by authViewModel.currentRole.collectAsState()
            RoleGuard(
                requiredPermission = com.smartbiz.app.security.Permission.VIEW_OWNER_DASHBOARD,
                currentRole = currentRole,
                onRedirectToDashboard = {
                    val safeRoute = when (currentRole) {
                        UserRole.SHOP_WORKER -> Screen.WorkerDashboard.route
                        UserRole.CUSTOMER -> Screen.CustomerDashboard.route
                        else -> Screen.Login.route
                    }
                    navController.navigate(safeRoute) { popUpTo(0) { inclusive = true } }
                }
            ) {
                OwnerDashboardScreen(
                    onLogoutClick = {
                        authViewModel.logout()
                        navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
                    }
                )
            }
        }
        
        composable(Screen.WorkerDashboard.route) {
            val currentRole by authViewModel.currentRole.collectAsState()
            RoleGuard(
                requiredPermission = com.smartbiz.app.security.Permission.VIEW_WORKER_DASHBOARD,
                currentRole = currentRole,
                onRedirectToDashboard = {
                    val safeRoute = when (currentRole) {
                        UserRole.BUSINESS_OWNER -> Screen.OwnerDashboard.route
                        UserRole.CUSTOMER -> Screen.CustomerDashboard.route
                        else -> Screen.Login.route
                    }
                    navController.navigate(safeRoute) { popUpTo(0) { inclusive = true } }
                }
            ) {
                WorkerDashboardScreen(
                    onLogoutClick = {
                        authViewModel.logout()
                        navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
                    }
                )
            }
        }
        
        composable(Screen.CustomerDashboard.route) {
            val currentRole by authViewModel.currentRole.collectAsState()
            RoleGuard(
                requiredPermission = com.smartbiz.app.security.Permission.VIEW_CUSTOMER_DASHBOARD,
                currentRole = currentRole,
                onRedirectToDashboard = {
                    val safeRoute = when (currentRole) {
                        UserRole.BUSINESS_OWNER -> Screen.OwnerDashboard.route
                        UserRole.SHOP_WORKER -> Screen.WorkerDashboard.route
                        else -> Screen.Login.route
                    }
                    navController.navigate(safeRoute) { popUpTo(0) { inclusive = true } }
                }
            ) {
                val customerViewModel = hiltViewModel<com.smartbiz.app.ui.viewmodel.CustomerViewModel>()
                CustomerDashboardScreen(
                    onLogoutClick = {
                        customerViewModel.clearAllState()
                        authViewModel.logout()
                        navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
                    }
                )
            }
        }
    }
}
