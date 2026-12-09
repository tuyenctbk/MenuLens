package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ByokHttpException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

/**
 * Direct pass-through Gemini REST client used ONLY when an end user explicitly provides
 * their own Gemini API key (BYOK Mode). Dev builds never embed or ship any API key.
 */
object ByokGeminiClient {

    private val SAFE_MODEL_NAME_REGEX = Regex("^[a-zA-Z0-9._-]+$")

    /**
     * Strips optional markdown code fences or prose around JSON objects returned by LLMs.
     */
    fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    suspend fun generateStructuredJson(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        promptText: String,
        bitmap: Bitmap? = null,
        maxOutputTokens: Int = AiModelConfig.MENU_MAX_OUTPUT_TOKENS,
        timeoutMs: Int = 25_000
    ): String = withContext(Dispatchers.IO) {
        require(SAFE_MODEL_NAME_REGEX.matches(modelName)) { "Invalid Gemini model identifier" }
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey.trim())
        }

        try {
            val parts = JSONArray()
            if (bitmap != null) {
                val jpegBytes = ByteArrayOutputStream().use { baos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                    baos.toByteArray()
                }
                parts.put(
                    JSONObject().apply {
                        put(
                            "inline_data",
                            JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", Base64.encodeToString(jpegBytes, Base64.NO_WRAP))
                            }
                        )
                    }
                )
            }
            parts.put(JSONObject().apply { put("text", promptText) })

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().apply {
                        put("parts", JSONArray().apply { put(JSONObject().put("text", systemInstruction)) })
                    }
                )
                put(
                    "contents",
                    JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("parts", parts)
                        })
                    }
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("responseMimeType", "application/json")
                        put("maxOutputTokens", maxOutputTokens)
                    }
                )
            }

            connection.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(responseBody).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { "HTTP $status from Gemini API" }
                throw ByokHttpException(status, "HTTP $status: $errMsg")
            }

            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates") ?: return@withContext ""
            val first = candidates.optJSONObject(0) ?: return@withContext ""
            val contentParts = first.optJSONObject("content")?.optJSONArray("parts") ?: return@withContext ""
            buildString {
                for (i in 0 until contentParts.length()) {
                    append(contentParts.optJSONObject(i)?.optString("text").orEmpty())
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
