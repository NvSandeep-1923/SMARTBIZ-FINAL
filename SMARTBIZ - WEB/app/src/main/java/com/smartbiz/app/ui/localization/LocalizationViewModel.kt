package com.smartbiz.app.ui.localization

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

val Context.dataStore by preferencesDataStore(name = "settings")

@HiltViewModel
class LocalizationViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val LANGUAGE_KEY = stringPreferencesKey("app_language")

    private val _currentStrings = MutableStateFlow<SmartBizStrings>(EnglishStrings)
    val currentStrings: StateFlow<SmartBizStrings> = _currentStrings

    init {
        viewModelScope.launch {
            val savedLanguage = context.dataStore.data.map { preferences ->
                preferences[LANGUAGE_KEY] ?: "US"
            }.first()
            setLanguageByCode(savedLanguage)
        }
    }

    fun setLanguageByCode(code: String) {
        val strings = when (code) {
            "US" -> EnglishStrings
            "IN-te" -> TeluguStrings
            "IN-hi" -> HindiStrings
            "IN-ta" -> TamilStrings
            else -> EnglishStrings
        }
        _currentStrings.value = strings
        
        viewModelScope.launch {
            context.dataStore.edit { preferences ->
                preferences[LANGUAGE_KEY] = code
            }
        }
    }
}
