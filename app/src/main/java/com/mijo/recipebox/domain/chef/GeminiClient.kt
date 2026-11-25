package com.mijo.recipebox.domain.chef

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** One message of the conversation, in Gemini's vocabulary ("user" or "model"). */
data class ChatTurn(val role: String, val text: String)

/**
 * Minimal Gemini REST client (no extra library). Only used when the local brain
 * does not understand AND a key is set in local.properties. Returns null on any failure,
 * so the app keeps working offline.
 */
class GeminiClient(private val apiKey: String, private val model: String) {

    val isEnabled: Boolean get() = apiKey.isNotBlank()

    suspend fun reply(systemPrompt: String, history: List<ChatTurn>): String? = withContext(Dispatchers.IO) {
        if (!isEnabled) return@withContext null
        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("x-goog-api-key", apiKey)
            }
            val body = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                .put("contents", JSONArray().apply {
                    history.takeLast(12).forEach { turn ->
                        put(JSONObject().put("role", turn.role).put("parts", JSONArray().put(JSONObject().put("text", turn.text))))
                    }
                })
                .put("generationConfig", JSONObject().put("temperature", 0.7))
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                Log.w(TAG, "Gemini HTTP $code: ${response.take(300)}")
                return@withContext null
            }
            val parts = JSONObject(response)
                .getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
            buildString {
                for (i in 0 until parts.length()) {
                    val part = parts.getJSONObject(i)
                    if (!part.optBoolean("thought", false)) append(part.optString("text"))
                }
            }.trim().ifBlank { null }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini call failed", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val TAG = "GeminiClient"
    }
}
