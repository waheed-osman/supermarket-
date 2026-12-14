package com.example.data.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class WebSyncResponse {
    data class SuccessWithPayload(val payloadJson: String, val httpCode: Int) : WebSyncResponse()
    data class SuccessAck(val httpCode: Int) : WebSyncResponse()
    data class Error(val message: String) : WebSyncResponse()
}

class WebSyncClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    suspend fun pushAndPull(
        endpointUrl: String,
        bearerToken: String,
        payloadJson: String
    ): WebSyncResponse = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext WebSyncResponse.Error("Invalid Web Sync URL (must start with http:// or https://)")
        }

        try {
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBuilder = Request.Builder()
                .url(cleanUrl)
                .post(payloadJson.toRequestBody(mediaType))
                .addHeader("Accept", "application/json")
                .addHeader("X-ERP-Schema", "v2")

            if (bearerToken.isNotBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer ${bearerToken.trim()}")
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext WebSyncResponse.Error("HTTP ${response.code}: ${response.message}")
                }
                if (bodyText.isNotBlank()) {
                    val parsed = runCatching { JSONObject(bodyText) }.getOrNull()
                    if (parsed != null && (
                            parsed.has("departments") ||
                                parsed.has("products") ||
                                parsed.has("employees") ||
                                parsed.has("orders") ||
                                parsed.has("presetShifts") ||
                                parsed.has("settings")
                            )
                    ) {
                        return@withContext WebSyncResponse.SuccessWithPayload(bodyText, response.code)
                    }
                }
                WebSyncResponse.SuccessAck(response.code)
            }
        } catch (e: Exception) {
            WebSyncResponse.Error(e.message ?: "Network error")
        }
    }
}
