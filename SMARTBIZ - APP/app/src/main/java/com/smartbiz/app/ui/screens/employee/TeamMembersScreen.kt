package com.smartbiz.app.ui.screens.employee

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartbiz.app.ui.theme.SuccessGreen
import com.smartbiz.app.ui.theme.ErrorRed
import com.smartbiz.app.ui.theme.WarningOrange

data class Employee(val id: String, val name: String, val role: String, val isPresent: Boolean)

@Composable
fun TeamMembersScreen() {
    val employees = listOf(
        Employee("1", "Sarah Jenkins", "Manager", true),
        Employee("2", "David Chen", "Worker", true),
        Employee("3", "Marcus Johnson", "Worker", false)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Team Members", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Manage your workforce, track attendance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            Row {
                OutlinedButton(onClick = { /* Filter */ }) { Text("Filter") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { /* Add */ }) { Text("Add Employee") }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Stats
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Total Workforce", "24", "+2 this month", Modifier.weight(1f))
            StatCard("Present Today", "21", "87.5% attendance", Modifier.weight(1f))
            StatCard("Absent Today", "3", "Requires attention", Modifier.weight(1f), isAlert = true)
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // List
        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(employees) { employee ->
                EmployeeCard(employee)
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier, isAlert: Boolean = false) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = if (isAlert) ErrorRed else MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = if (isAlert) WarningOrange else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun EmployeeCard(employee: Employee) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(48.dp).background(Color.LightGray, RoundedCornerShape(24.dp)))
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(employee.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(4.dp)) {
                        Text(employee.role, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Attendance: ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    if (employee.isPresent) {
                        Text("Present", style = MaterialTheme.typography.bodySmall, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Absent", style = MaterialTheme.typography.bodySmall, color = ErrorRed, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row {
                    OutlinedButton(onClick = { /* Assign */ }, modifier = Modifier.height(32.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Assign", style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { /* Salary */ }, modifier = Modifier.height(32.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Salary", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
