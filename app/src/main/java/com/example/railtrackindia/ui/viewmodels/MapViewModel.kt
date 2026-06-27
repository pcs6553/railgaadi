package com.example.railtrackindia.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.railtrackindia.data.network.LiveTrainStatus
import com.example.railtrackindia.data.network.TrainRouteGeometry
import com.example.railtrackindia.data.repository.TrainRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    private val repository: TrainRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val trainNumber: String = checkNotNull(savedStateHandle.get<String>("trainNumber"))
    
    private val _trainStatus = MutableStateFlow<LiveTrainStatus?>(null)
    val trainStatus: StateFlow<LiveTrainStatus?> = _trainStatus.asStateFlow()
    
    private val _routeGeometry = MutableStateFlow<TrainRouteGeometry?>(null)
    val routeGeometry: StateFlow<TrainRouteGeometry?> = _routeGeometry.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private var refreshJob: Job? = null
    
    init {
        loadMapData()
        startAutoRefresh()
    }
    
    private fun loadMapData() {
        viewModelScope.launch {
            _isLoading.value = true
            // Load route geometry
            repository.getTrainRouteGeometry(trainNumber)
                .onSuccess { _routeGeometry.value = it }
                .onFailure { _errorMessage.value = it.message }
            
            // Load train status
            repository.getLiveTrainStatus(trainNumber)
                .onSuccess { _trainStatus.value = it }
                .onFailure { _errorMessage.value = it.message }
            
            _isLoading.value = false
        }
    }
    
    private fun startAutoRefresh() {
        refreshJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000L) // 10 seconds
                repository.getLiveTrainStatus(trainNumber, forceRefresh = false)
                    .onSuccess { _trainStatus.value = it }
            }
        }
    }
    
    fun stopAutoRefresh() {
        refreshJob?.cancel()
    }
    
    override fun onCleared() {
        super.onCleared()
        stopAutoRefresh()
    }
}
