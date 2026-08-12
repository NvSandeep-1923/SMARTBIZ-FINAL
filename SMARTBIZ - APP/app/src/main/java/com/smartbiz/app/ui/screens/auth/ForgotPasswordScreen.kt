package com.smartbiz.app.ui.screens.auth

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartbiz.app.ui.components.SmartBizButton
import com.smartbiz.app.ui.components.SmartBizTextField
import com.smartbiz.app.ui.viewmodel.AuthState

@Composable
fun ForgotPasswordScreen(
    authState: AuthState = AuthState.Idle,
    onUpdatePasswordClick: (email: String, newPassword: String, confirmPassword: String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val context = LocalContext.current
    val isLoading = authState is AuthState.Loading

    LaunchedEffect(authState) {
        if (authState is AuthState.PasswordUpdateSuccess) {
            Toast.makeText(context, "Password updated successfully! Please sign in with your new password.", Toast.LENGTH_LONG).show()
            onBackToLogin()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = "SmartBiz AI",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Reset Password",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Enter your registered email address and your new password below.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (authState is AuthState.Error) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = authState.message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        SmartBizTextField(
            value = email,
            onValueChange = { email = it },
            label = "Registered Email Address"
        )

        Spacer(modifier = Modifier.height(16.dp))

        SmartBizTextField(
            value = newPassword,
            onValueChange = { newPassword = it },
            label = "New Password",
            isPasswordField = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        SmartBizTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = "Confirm Password",
            isPasswordField = true
        )

        Spacer(modifier = Modifier.height(28.dp))

        SmartBizButton(
            text = if (isLoading) "Updating Password..." else "UPDATE PASSWORD",
            enabled = !isLoading && email.isNotBlank() && newPassword.isNotBlank() && confirmPassword.isNotBlank(),
            onClick = { onUpdatePasswordClick(email.trim(), newPassword, confirmPassword) }
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Back to Login",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onBackToLogin() }
        )
    }
}
