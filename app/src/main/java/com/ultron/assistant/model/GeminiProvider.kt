package com.ultron.assistant.model

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject

class GeminiProvider : ModelProvider {
    override fun turn(
        apiKey: String,
        model: String,
        system: String,
        contents: JSONArray,
        tools: JSONArray
    ): Flow<ModelEvent> {
        // Build the body now, so later changes to `contents` cannot affect this request.
        val instruction = JSONObject()
            .put("parts", JSONArray().put(JSONObject().put("text", system)))
        val body = JSONObject()
            .put("systemInstruction", instruction)
            .put("contents", contents)
            .apply {
                if (tools.length() > 0) {
                    put("tools", JSONArray().put(JSONObject().put("functionDeclarations", tools)))
                }
            }
            .toString()

        return flow<ModelEvent> {
            val url = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$model:streamGenerateContent?alt=sse"
            )
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 20_000
                connection.readTimeout = 60_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("x-goog-api-key", apiKey)
                connection.outputStream.use { it.write(body.toByteArray()) }

                val code = connection.responseCode
                if (code != 200) throw IOException(explain(code))

                val all = mutableListOf<JSONObject>()
                connection.inputStream.bufferedReader().use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        for (part in SseParser.partsFrom(line)) {
                            all.add(part)
                            val text = SseParser.visibleText(part)
                            if (text.isNotEmpty()) emit(ModelEvent.Text(text))
                        }
                    }
                }
                if (all.isEmpty()) throw IOException("Gemini kono uttor dey ni. Abar cheshta korun.")
                emit(ModelEvent.Done(all))
            } finally {
                connection.disconnect()
            }
        }.flowOn(Dispatchers.IO)
    }

    private fun explain(code: Int): String = when (code) {
        400, 401, 403 -> "Error $code: API key ba request thik nei. Key abar check korun."
        404 -> "Error 404: ei model pawa jay ni. Settings theke model naam bodlan."
        429 -> "Error 429: free limit sesh. Kichukkhon pore cheshta korun."
        else -> "Error $code: Gemini server-e somossa."
    }
}
