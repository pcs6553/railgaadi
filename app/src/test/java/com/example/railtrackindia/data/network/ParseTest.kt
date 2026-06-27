package com.example.railtrackindia.data.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import org.junit.Test
import java.io.File

class ParseTest {
    @Test
    fun testParse() {
        val file = File("src/test/resources/live_train_12951.json")
        val jsonString = file.readText()
        
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            explicitNulls = false
        }
        
        try {
            val response = json.decodeFromString<ApiResponse<LiveTrainStatus>>(jsonString)
            println("Parsed successfully: ${response.success}")
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }
}
