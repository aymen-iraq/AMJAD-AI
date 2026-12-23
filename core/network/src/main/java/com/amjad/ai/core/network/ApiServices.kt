package com.amjad.ai.core.network

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GeminiGenerateRequest
    ): GeminiGenerateResponse
}

interface BackendProxyApiService {
    @POST
    suspend fun chat(
        @Url fullUrl: String,
        @Body request: ProxyChatRequest
    ): ProxyChatResponse
}
