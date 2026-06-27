package com.example.railtrackindia.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.railtrackindia.data.network.LiveTrainStatus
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
class GlobalMapViewModel @Inject constructor(
    private val repository: TrainRepository
) : ViewModel() {

    // A curated list of popular trains across categories (Rajdhani, Shatabdi, Superfast, Mail/Express)
    private val popularTrains = listOf(
        "12951", "12301", "22691", "12423", // Rajdhani
        "12004", "12001", "12009", // Shatabdi
        "12627", "12137", "12810", // Mail/Express
        "12834", "12841" // Superfast
    )

    private val _trainStatuses = MutableStateFlow<List<LiveTrainStatus>>(emptyList())
    val trainStatuses: StateFlow<List<LiveTrainStatus>> = _trainStatuses.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var refreshJob: Job? = null

    init {
        startAutoRefresh()
    }

    private fun startAutoRefresh() {
        refreshJob = viewModelScope.launch {
            while (isActive) {
                _isLoading.value = _trainStatuses.value.isEmpty()
                val statuses = mutableListOf<LiveTrainStatus>()
                
                // Fetch each train's live status sequentially
                for (trainNo in popularTrains) {
                    repository.getLiveTrainStatus(trainNo, forceRefresh = false)
                        .onSuccess { statuses.add(it) }
                }
                
                _trainStatuses.value = statuses
                _isLoading.value = false
                
                // Refresh every 30 seconds to be gentle on quota
                delay(30_000L)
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
