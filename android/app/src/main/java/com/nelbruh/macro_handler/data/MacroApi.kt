package com.nelbruh.macro_handler.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class ApiException(val code: Int, message: String) : Exception(message)

class MacroApi(baseUrl: String, private val token: String) {

    private val baseUrl = baseUrl.trimEnd('/')
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun listMacros(): List<MacroInfo> {
        val body = call(Request.Builder().url("$baseUrl/macros"))
        return json.decodeFromString<List<MacroInfo>>(body)
    }

    suspend fun runMacro(request: RunRequest): RunResult {
        val payload = json.encodeToString(request).toRequestBody("application/json".toMediaType())
        val body = call(Request.Builder().url("$baseUrl/macros").post(payload))
        return json.decodeFromString<RunResult>(body)
    }

    suspend fun listRuns(): List<Run> {
        val body = call(Request.Builder().url("$baseUrl/macros/runs"))
        return json.decodeFromString<List<Run>>(body)
    }

    suspend fun getRun(runId: String): Run {
        val body = call(Request.Builder().url("$baseUrl/macros/runs/$runId"))
        return json.decodeFromString<Run>(body)
    }

    suspend fun cancelRun(runId: String) {
        call(Request.Builder().url("$baseUrl/macros/runs/$runId/cancel").post("".toRequestBody()))
    }

    private suspend fun call(builder: Request.Builder): String = withContext(Dispatchers.IO) {
        val request = builder.header("Authorization", "Bearer $token").build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw ApiException(response.code, body)
            body
        }
    }
}