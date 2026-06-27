package com.example.railtrackindia.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.railtrackindia.data.network.LiveTrainStatus
import com.example.railtrackindia.data.repository.QuotaExhaustedException
import com.example.railtrackindia.data.repository.TrainRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrainDetailViewModel @Inject constructor(
    private val repository: TrainRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val trainNumber: String = checkNotNull(savedStateHandle.get<String>("trainNumber"))
    
    private val _trainStatus = MutableStateFlow<LiveTrainStatus?>(null)
    val trainStatus: StateFlow<LiveTrainStatus?> = _trainStatus.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private val _isCachedData = MutableStateFlow(false)
    val isCachedData: StateFlow<Boolean> = _isCachedData.asStateFlow()
    
    init {
        loadTrainStatus()
    }
    
    fun loadTrainStatus(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.getLiveTrainStatus(trainNumber, forceRefresh)
                .onSuccess { 
                    _trainStatus.value = it 
                    _isCachedData.value = false
                }
                .onFailure { 
                    if (it is QuotaExhaustedException) {
                        _isCachedData.value = true
                    }
                    _errorMessage.value = it.message 
                }
            _isLoading.value = false
        }
    }
}
