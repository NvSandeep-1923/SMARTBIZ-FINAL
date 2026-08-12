package com.smartbiz.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartbiz.app.data.model.Notification
import com.smartbiz.app.data.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    val notifications: StateFlow<List<Notification>> = _notifications.asStateFlow()

    fun fetchAndObserveNotifications(userId: String) {
        viewModelScope.launch {
            try {
                // Fetch initial notifications
                _notifications.value = notificationRepository.getNotifications(userId)
                
                // Observe for realtime changes
                notificationRepository.observeNotifications(userId).collect { newNotif ->
                    val current = _notifications.value.toMutableList()
                    current.add(0, newNotif) // Add to top
                    _notifications.value = current
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }
    
    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                notificationRepository.markAsRead(notificationId)
                val current = _notifications.value.toMutableList()
                val index = current.indexOfFirst { it.id == notificationId }
                if (index != -1) {
                    current[index] = current[index].copy(isRead = true)
                    _notifications.value = current
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }
}
