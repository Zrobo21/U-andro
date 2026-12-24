package com.ultron.assistant.tools

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

/** Live information from free public services. Only the typed word or city is sent. */
object Live {
    val names = listOf("weather", "taka", "namaz", "define", "wiki")

    private fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", "UltronAssistant/1.0")
            if (connection.responseCode != 200) throw IOException("Pawa jay ni (${connection.responseCode})")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(text: String) = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

    /** Call off the main thread. */
    fun run(name: String, arg: String): String = when (name) {
        "weather" -> weather(arg.ifBlank { "Dhaka" })
        "taka" -> taka(arg)
        "namaz" -> namaz(arg.ifBlank { "Dhaka" })
        "define" -> define(arg)
        else -> wiki(arg)
    }

    private fun weather(city: String): String {
        val found = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=1&name=${encode(city)}"))
            .optJSONArray("results")?.optJSONObject(0) ?: return "Jayga pawa jay ni."
        val data = JSONObject(
            get(
                "https://api.open-meteo.com/v1/forecast?latitude=${found.getDouble("latitude")}" +
                    "&longitude=${found.getDouble("longitude")}&current=temperature_2m,relative_humidity_2m" +
                    "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&forecast_days=1&timezone=auto"
            )
        )
        val now = data.getJSONObject("current")
        val day = data.getJSONObject("daily")
        return "${found.getString("name")}: ${now.get("temperature_2m")}°C, humidity ${now.get("relative_humidity_2m")}%\n" +
            "Aj ${day.getJSONArray("temperature_2m_min").get(0)}–${day.getJSONArray("temperature_2m_max").get(0)}°C, " +
            "brishtir shombhabona ${day.getJSONArray("precipitation_probability_max").get(0)}%\n(Open-Meteo)"
    }

    private fun taka(arg: String): String {
        val words = arg.split(" ").filter { it.isNotBlank() }
        val amount = words.getOrNull(0)?.toDoubleOrNull() ?: 1.0
        val from = words.getOrNull(1)?.uppercase() ?: "USD"
        val rates = JSONObject(get("https://open.er-api.com/v6/latest/${encode(from)}")).getJSONObject("rates")
        val result = Math.round(amount * rates.getDouble("BDT") * 100) / 100.0
        return "$amount $from = $result taka (ajker ashe-pashe rate, open.er-api.com)"
    }

    private fun namaz(city: String): String {
        val url = "https://api.aladhan.com/v1/timingsByCity?country=Bangladesh&method=1&city=${encode(city)}"
        val times = JSONObject(get(url)).getJSONObject("data").getJSONObject("timings")
        val list = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
            .joinToString("\n") { "$it: ${times.getString(it)}" }
        return "$city\n$list\n(AlAdhan, sthaniyo somoy miliye nin)"
    }

    private fun define(word: String): String {
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/${encode(word.trim())}"
        val meanings = JSONArray(get(url)).getJSONObject(0).getJSONArray("meanings")
        return (0 until minOf(meanings.length(), 3)).joinToString("\n") {
            val meaning = meanings.getJSONObject(it)
            val first = meaning.getJSONArray("definitions").getJSONObject(0).getString("definition")
            "${meaning.getString("partOfSpeech")}: $first"
        }
    }

    private fun wiki(topic: String): String {
        val title = encode(topic.trim().replace(" ", "_"))
        val page = JSONObject(get("https://en.wikipedia.org/api/rest_v1/page/summary/$title"))
        return page.optString("extract").ifEmpty { "Kichu pawa jay ni." } + "\n(Wikipedia)"
    }
}
