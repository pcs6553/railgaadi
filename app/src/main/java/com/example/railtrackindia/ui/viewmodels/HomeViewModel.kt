package com.example.railtrackindia.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.railtrackindia.data.local.RecentSearchEntity
import com.example.railtrackindia.data.repository.TrainRepository
import com.example.railtrackindia.data.repository.StationSearchResult
import com.example.railtrackindia.data.repository.TrainSearchResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TrainRepository
) : ViewModel() {
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    
    private val _searchResults = MutableStateFlow<List<TrainSearchResult>>(emptyList())
    val searchResults: StateFlow<List<TrainSearchResult>> = _searchResults.asStateFlow()
    
    private val _fromStationQuery = MutableStateFlow("")
    val fromStationQuery: StateFlow<String> = _fromStationQuery.asStateFlow()
    
    private val _fromStationResults = MutableStateFlow<List<StationSearchResult>>(emptyList())
    val fromStationResults: StateFlow<List<StationSearchResult>> = _fromStationResults.asStateFlow()
    
    private val _toStationQuery = MutableStateFlow("")
    val toStationQuery: StateFlow<String> = _toStationQuery.asStateFlow()
    
    private val _toStationResults = MutableStateFlow<List<StationSearchResult>>(emptyList())
    val toStationResults: StateFlow<List<StationSearchResult>> = _toStationResults.asStateFlow()
    
    private val _routeSearchResults = MutableStateFlow<List<TrainSearchResult>>(emptyList())
    val routeSearchResults: StateFlow<List<TrainSearchResult>> = _routeSearchResults.asStateFlow()
    
    val recentSearches: StateFlow<List<RecentSearchEntity>> = repository.getRecentSearches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    
    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private val _showDisclaimer = MutableStateFlow(false)
    val showDisclaimer: StateFlow<Boolean> = _showDisclaimer.asStateFlow()
    
    init {
        checkDisclaimer()
    }
    
    private fun checkDisclaimer() {
        viewModelScope.launch {
            if (!repository.hasSeenDisclaimer()) {
                _showDisclaimer.value = true
            }
        }
    }
    
    fun dismissDisclaimer() {
        viewModelScope.launch {
            repository.setHasSeenDisclaimer()
            _showDisclaimer.value = false
        }
    }
    
    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.length >= 2) {
            searchTrains(query)
        } else {
            _searchResults.value = emptyList()
        }
    }
    
    private fun searchTrains(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            repository.searchTrains(query)
                .onSuccess { _searchResults.value = it }
                .onFailure { _errorMessage.value = it.message }
            _isSearching.value = false
        }
    }
    
    fun onTrainSelected(trainNumber: String, trainName: String) {
        viewModelScope.launch {
            repository.addRecentSearch(trainNumber, trainName)
        }
    }
    
    fun onFromStationQueryChanged(query: String) {
        _fromStationQuery.value = query
        if (query.length >= 2) {
            viewModelScope.launch {
                repository.searchStations(query)
                    .onSuccess { _fromStationResults.value = it }
            }
        } else {
            _fromStationResults.value = emptyList()
        }
    }
    
    fun onToStationQueryChanged(query: String) {
        _toStationQuery.value = query
        if (query.length >= 2) {
            viewModelScope.launch {
                repository.searchStations(query)
                    .onSuccess { _toStationResults.value = it }
            }
        } else {
            _toStationResults.value = emptyList()
        }
    }
    
    fun setFromStation(station: StationSearchResult) {
        _fromStationQuery.value = "${station.code} - ${station.name}"
        _fromStationResults.value = emptyList()
    }
    
    fun setToStation(station: StationSearchResult) {
        _toStationQuery.value = "${station.code} - ${station.name}"
        _toStationResults.value = emptyList()
    }
    
    fun searchTrainsBetweenStations() {
        // Since there is no API endpoint for trains between stations,
        // we'll provide a curated list of mock results.
        viewModelScope.launch {
            _isSearching.value = true
            kotlinx.coroutines.delay(1000) // Simulate network delay
            _routeSearchResults.value = listOf(
                TrainSearchResult("12951", "Mumbai Rajdhani"),
                TrainSearchResult("12301", "Howrah Rajdhani"),
                TrainSearchResult("12004", "Shatabdi Express"),
                TrainSearchResult("12627", "Karnataka Express"),
                TrainSearchResult("12810", "Howrah Mail")
            )
            _isSearching.value = false
        }
    }
}
