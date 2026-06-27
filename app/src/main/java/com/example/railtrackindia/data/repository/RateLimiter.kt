package com.example.railtrackindia.data.repository

import com.example.railtrackindia.data.local.AppPreferencesDao
import com.example.railtrackindia.data.local.AppPreferencesEntity
import javax.inject.Inject

class RateLimiter @Inject constructor(
    private val preferencesDao: AppPreferencesDao
) {
    companion object {
        private const val KEY_REQUEST_COUNT = "api_request_count"
        private const val KEY_WINDOW_START = "api_window_start"
        private const val MAX_REQUESTS_PER_DAY = 300
        private const val WINDOW_DURATION_MS = 24 * 60 * 60 * 1000L // 24 hours
    }
    
    suspend fun canMakeRequest(): Boolean {
        val now = System.currentTimeMillis()
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: 0L
        
        // Reset window if 24 hours have passed
        if (now - windowStart >= WINDOW_DURATION_MS) {
            resetWindow(now)
            return true
        }
        
        val requestCount = preferencesDao.getValue(KEY_REQUEST_COUNT)?.toIntOrNull() ?: 0
        return requestCount < MAX_REQUESTS_PER_DAY
    }
    
    suspend fun recordRequest() {
        val now = System.currentTimeMillis()
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: now
        
        if (now - windowStart >= WINDOW_DURATION_MS) {
            resetWindow(now)
        }
        
        val currentCount = preferencesDao.getValue(KEY_REQUEST_COUNT)?.toIntOrNull() ?: 0
        preferencesDao.setValue(AppPreferencesEntity(KEY_REQUEST_COUNT, (currentCount + 1).toString()))
    }
    
    suspend fun getRemainingRequests(): Int {
        val now = System.currentTimeMillis()
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: 0L
        
        if (now - windowStart >= WINDOW_DURATION_MS) {
            return MAX_REQUESTS_PER_DAY
        }
        
        val requestCount = preferencesDao.getValue(KEY_REQUEST_COUNT)?.toIntOrNull() ?: 0
        return MAX_REQUESTS_PER_DAY - requestCount
    }
    
    suspend fun getWindowResetTime(): Long {
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: System.currentTimeMillis()
        return windowStart + WINDOW_DURATION_MS
    }
    
    private suspend fun resetWindow(now: Long) {
        preferencesDao.setValue(AppPreferencesEntity(KEY_WINDOW_START, now.toString()))
        preferencesDao.setValue(AppPreferencesEntity(KEY_REQUEST_COUNT, "0"))
    }
}
