package com.bhupendra.flashquiz.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.preferences.AppThemeMode
import com.bhupendra.flashquiz.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val themePreferencesRepository: ThemePreferencesRepository
) : ViewModel() {

    val themeMode: StateFlow<AppThemeMode> = themePreferencesRepository.themeModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppThemeMode.SYSTEM
        )

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>()
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    fun selectThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            val result = themePreferencesRepository.setThemeMode(mode)
            if (result.isFailure) {
                _snackbarEvents.emit(
                    SnackbarEvent(
                        messageResId = R.string.error_theme_save_failed,
                        isError = true
                    )
                )
            }
        }
    }

    fun onBrowserLaunchFailed() {
        viewModelScope.launch {
            _snackbarEvents.emit(
                SnackbarEvent(
                    messageResId = R.string.error_no_browser_available,
                    isError = true
                )
            )
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val repository = ThemePreferencesRepository(application)
            return SettingsViewModel(repository) as T
        }
    }
}
