package com.smartbiz.app.ui.screens.auth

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartbiz.app.ui.components.SmartBizButton
import com.smartbiz.app.ui.components.SmartBizOutlinedButton
import com.smartbiz.app.ui.components.SmartBizTextField

import com.smartbiz.app.data.model.UserRole
import com.smartbiz.app.ui.viewmodel.AuthState
import android.util.Patterns
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    authState: AuthState = AuthState.Idle,
    onRegisterClick: (String, String, String, UserRole, String?, String?) -> Unit,
    onLoginClick: () -> Unit
) {
    var selectedRole by remember { mutableStateOf(UserRole.BUSINESS_OWNER) }
    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var agreeToTerms by remember { mutableStateOf(false) }
    
    val snackbarHostState = remember { SnackbarHostState() }
    val isLoading = authState is AuthState.Loading

    LaunchedEffect(authState) {
        if (authState is AuthState.Error) {
            snackbarHostState.showSnackbar(authState.message)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(24.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("S", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "SmartBiz AI",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Create Account",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "Enter your details to get started.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "I am registering as a...", style = MaterialTheme.typography.bodyMedium)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RoleChip(
                text = "Business Owner",
                isSelected = selectedRole == UserRole.BUSINESS_OWNER,
                onClick = { selectedRole = UserRole.BUSINESS_OWNER },
                modifier = Modifier.weight(1f)
            )
            RoleChip(
                text = "Shop Worker",
                isSelected = selectedRole == UserRole.SHOP_WORKER,
                onClick = { selectedRole = UserRole.SHOP_WORKER },
                modifier = Modifier.weight(1f)
            )
            RoleChip(
                text = "Customer",
                isSelected = selectedRole == UserRole.CUSTOMER,
                onClick = { selectedRole = UserRole.CUSTOMER },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        SmartBizTextField(value = fullName, onValueChange = { fullName = it }, label = "Full Name")
        Spacer(modifier = Modifier.height(16.dp))
        
        if (selectedRole == UserRole.BUSINESS_OWNER) {
            SmartBizTextField(value = businessName, onValueChange = { businessName = it }, label = "Business Name")
            Spacer(modifier = Modifier.height(16.dp))
        }

        SmartBizTextField(value = email, onValueChange = { email = it }, label = "Email Address")
        Spacer(modifier = Modifier.height(16.dp))
        
        SmartBizTextField(value = phone, onValueChange = { phone = it }, label = "Phone Number")
        Spacer(modifier = Modifier.height(16.dp))
        
        SmartBizTextField(value = password, onValueChange = { password = it }, label = "Password", isPasswordField = true)
        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = agreeToTerms, onCheckedChange = { agreeToTerms = it })
            Text(
                text = "By registering, you agree to our Terms of Service and Privacy Policy.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(end = 16.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        val scope = rememberCoroutineScope()

        SmartBizButton(
            text = if (isLoading) "Creating Account..." else "Create Account ->",
            enabled = !isLoading,
            onClick = {
                scope.launch {
                    if (fullName.isBlank()) {
                        snackbarHostState.showSnackbar("Please enter your full name")
                        return@launch
                    }
                    if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        snackbarHostState.showSnackbar("Please enter a valid email address")
                        return@launch
                    }
                    if (password.length < 6) {
                        snackbarHostState.showSnackbar("Password must be at least 6 characters")
                        return@launch
                    }
                    if (selectedRole == UserRole.BUSINESS_OWNER && businessName.isBlank()) {
                        snackbarHostState.showSnackbar("Business Name is required")
                        return@launch
                    }
                    if (!agreeToTerms) {
                        snackbarHostState.showSnackbar("You must agree to the Terms of Service")
                        return@launch
                    }
                    
                    onRegisterClick(email, password, fullName, selectedRole, phone.ifEmpty { null }, businessName.ifEmpty { null })
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text("Already have an account? ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Text(
                text = "Log in",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onLoginClick() }
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
    }
}

@Composable
fun RoleChip(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) 
                 else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
