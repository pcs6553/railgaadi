package com.example.railtrackindia.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.railtrackindia.data.repository.TrainRepository
import com.example.railtrackindia.data.repository.TrainSearchResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LiveTrainsViewModel @Inject constructor(
    private val repository: TrainRepository
) : ViewModel() {
    
    private val _trains = MutableStateFlow<List<TrainSearchResult>>(emptyList())
    val trains: StateFlow<List<TrainSearchResult>> = _trains.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    init {
        loadTrains()
    }
    
    fun loadTrains() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.searchTrains("") // Load all available trains from lookup
                .onSuccess { _trains.value = it }
                .onFailure { _errorMessage.value = it.message }
            _isLoading.value = false
        }
    }
}
