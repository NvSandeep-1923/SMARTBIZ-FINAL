package com.smartbiz.app.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartbiz.app.ui.components.SmartBizButton
import com.smartbiz.app.ui.components.SmartBizTextField

data class LanguageInfo(val code: String, val name: String, val nativeName: String)

@Composable
fun LanguageSelectionScreen(
    onLanguageSelected: (LanguageInfo) -> Unit
) {
    val languages = listOf(
        LanguageInfo("US", "English", "English"),
        LanguageInfo("IN-te", "Telugu", "తెలుగు"),
        LanguageInfo("IN-hi", "Hindi", "हिन्दी"),
        LanguageInfo("IN-ta", "Tamil", "தமிழ்")
    )
    
    var selectedLanguage by remember { mutableStateOf(languages.first()) }
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        val strings = com.smartbiz.app.ui.localization.LocalStrings.current
        
        Text(
            text = "SmartBiz AI",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))
        
        // Placeholder for image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("Global Network Image")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Choose Your Preferred Language",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Select a language to setup your SmartBiz dashboard. You can change this later in settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        SmartBizTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = "Search languages...",
            leadingIcon = { Text("Q", modifier = Modifier.padding(start = 12.dp)) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(languages.filter { it.name.contains(searchQuery, ignoreCase = true) }) { lang ->
                LanguageItem(
                    language = lang,
                    isSelected = selectedLanguage == lang,
                    onClick = { selectedLanguage = lang }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SmartBizButton(
            text = strings.continueBtn + " ->",
            onClick = { onLanguageSelected(selectedLanguage) }
        )
    }
}

@Composable
fun LanguageItem(
    language: LanguageInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language.code,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(end = 16.dp)
            )
            Column {
                Text(
                    text = language.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (language.name != language.nativeName) {
                    Text(
                        text = language.nativeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
