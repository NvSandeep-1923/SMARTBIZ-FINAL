package com.smartbiz.app.data.api

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmartBizApiClient @Inject constructor(
    private val supabaseClient: SupabaseClient
) {
    private val baseUrl = "http://10.0.2.2:5000/api"

    private suspend fun getAuthToken(): String? {
        return try {
            supabaseClient.auth.currentAccessTokenOrNull()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun post(path: String, jsonBody: String): Result<String> {
        return makeRequest("POST", path, jsonBody)
    }

    suspend fun put(path: String, jsonBody: String): Result<String> {
        return makeRequest("PUT", path, jsonBody)
    }

    suspend fun delete(path: String): Result<String> {
        return makeRequest("DELETE", path, null)
    }

    private suspend fun makeRequest(method: String, path: String, body: String?): Result<String> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL("$baseUrl$path")
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = method
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")

            val token = getAuthToken()
            if (!token.isNullOrBlank()) {
                connection.setRequestProperty("Authorization", "Bearer $token")
            }

            if (body != null && (method == "POST" || method == "PUT")) {
                connection.doOutput = true
                val writer = OutputStreamWriter(connection.outputStream, "UTF-8")
                writer.write(body)
                writer.flush()
                writer.close()
            }

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                Result.success(responseText)
            } else {
                val errorText = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP error $responseCode"
                android.util.Log.e("API_CLIENT", "API error: $method $path -> $responseCode: $errorText")
                Result.failure(Exception(errorText))
            }
        } catch (e: Exception) {
            android.util.Log.e("API_CLIENT", "API Exception: $method $path -> ${e.message}", e)
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}
