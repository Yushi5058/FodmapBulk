package com.fodmapbulk.app.data.remote

import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

interface GrokApi {
    /** xAI Responses API (and Ollama's compatible Responses endpoint). */
    @POST("responses")
    @Headers("Accept: application/json", "Content-Type: application/json")
    suspend fun createResponse(@Body request: GrokRequest): GrokResponse

    /** Ollama / OpenAI-compatible chat endpoint. Used for the free local provider. */
    @POST("chat/completions")
    @Headers("Accept: application/json", "Content-Type: application/json")
    suspend fun createChatCompletion(@Body request: ChatCompletionRequest): ChatCompletionResponse
}
