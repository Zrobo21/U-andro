package com.ultron.assistant.tools

data class LocalCommand(val tool: String, val args: Map<String, Any> = emptyMap())

/** Commands understood on the phone itself. Whatever matches here is never sent to Gemini. */
object LocalCommands {
    private val rules: List<Pair<Regex, (List<String>) -> LocalCommand>> = listOf(
        rule("(?:flashlight|torch) (on|off)(?: koro)?") { LocalCommand("flashlight", mapOf("on" to (it[1].lowercase() == "on"))) },
        rule("battery(?: koto)?") { LocalCommand("battery") },
        rule("(?:sms|message) (?:porao|dekhao|inbox)") { LocalCommand("read_sms") },
        rule("sms (\\+?\\d{5,15}) (.+)") { LocalCommand("draft_sms", mapOf("number" to it[1], "text" to it[2])) },
        rule("call (\\+?\\d{3,15})") { LocalCommand("dial", mapOf("number" to it[1])) },
        rule("expense (\\d{1,7}) (.+)") { LocalCommand("my_expense", mapOf("amount" to it[1].toInt(), "what" to it[2])) },
        rule("expense list") { LocalCommand("my_expenses") },
        rule("habit list") { LocalCommand("my_habits") },
        rule("habit (.+)") { LocalCommand("my_habit", mapOf("name" to it[1])) },
        rule("vault save (.+)") { LocalCommand("my_vault_save", mapOf("text" to it[1])) },
        rule("vault (?:dekhao|list)") { LocalCommand("my_vault") },
        rule("relation (\\S+) (\\+?\\d{3,15})") { LocalCommand("my_relation", mapOf("name" to it[1], "number" to it[2])) },
        rule("sos number (\\+?\\d{3,15})") { LocalCommand("my_relation", mapOf("name" to "sos", "number" to it[1])) },
        rule("sos") { LocalCommand("my_sos") },
        rule("call (\\S+)") { LocalCommand("my_call", mapOf("name" to it[1])) },
        rule("([\\d.]{1,10}) (km|mile|kg|lb|c|f)") { LocalCommand("my_convert", mapOf("value" to it[1], "unit" to it[2].lowercase())) },
        rule("contact (.+)") { LocalCommand("find_contact", mapOf("name" to it[1])) },
        rule("timer (\\d{1,4}) (?:min|minute)") { LocalCommand("set_timer", mapOf("seconds" to it[1].toInt() * 60, "label" to "")) },
        rule("open (.+)") { LocalCommand("open_app", mapOf("name" to it[1])) }
    )

    private fun rule(pattern: String, build: (List<String>) -> LocalCommand) =
        Regex(pattern, RegexOption.IGNORE_CASE) to build

    fun parse(text: String): LocalCommand? {
        val clean = text.trim().trimEnd('.', '?', '!')
        for ((regex, build) in rules) {
            val match = regex.matchEntire(clean) ?: continue
            return build(match.groupValues)
        }
        return null
    }

    /** Hides codes such as OTPs when messages are shown. */
    fun maskCodes(text: String): String = text.replace(Regex("\\d{4,8}"), "••••")
}

fun convert(value: Double, unit: String): String {
    val (result, to) = when (unit) {
        "km" -> value * 0.621371 to "mile"
        "mile" -> value * 1.609344 to "km"
        "kg" -> value * 2.20462 to "lb"
        "lb" -> value * 0.453592 to "kg"
        "c" -> value * 9 / 5 + 32 to "F"
        else -> (value - 32) * 5 / 9 to "C"
    }
    return "$value $unit = ${Math.round(result * 100) / 100.0} $to"
}
