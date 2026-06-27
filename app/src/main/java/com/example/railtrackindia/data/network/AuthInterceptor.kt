package com.example.railtrackindia.data.network

import com.example.railtrackindia.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val authenticatedRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer ${BuildConfig.RAILRADAR_API_KEY}")
            .build()
        return chain.proceed(authenticatedRequest)
    }
}
