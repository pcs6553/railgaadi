package com.example.railtrackindia.ui.viewmodels

sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T, val isCached: Boolean = false) : UiState<T>()
    data class Error(val message: String, val cachedData: Any? = null) : UiState<Nothing>()
}
