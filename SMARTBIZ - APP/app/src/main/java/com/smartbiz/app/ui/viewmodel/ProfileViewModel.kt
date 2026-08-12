package com.smartbiz.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartbiz.app.data.model.Profile
import com.smartbiz.app.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _profile = MutableStateFlow<Profile?>(null)
    val profile: StateFlow<Profile?> = _profile.asStateFlow()

    fun fetchProfile(userId: String) {
        viewModelScope.launch {
            try {
                _profile.value = profileRepository.getProfile(userId)
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun updateProfile(userId: String, fullName: String, phoneNumber: String?) {
        viewModelScope.launch {
            try {
                profileRepository.updateProfile(userId, fullName, phoneNumber)
                fetchProfile(userId)
            } catch (e: Exception) {
                // handle error
            }
        }
    }
}
