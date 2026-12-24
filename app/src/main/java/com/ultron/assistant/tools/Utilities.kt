package com.ultron.assistant.tools

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import java.util.Base64
import kotlin.math.pow
import kotlin.math.sqrt

data class Utility(val name: String, val example: String, val action: (String) -> String)

/** Offline slash tools. Nothing here uses the network. */
object Utilities {
    private val random = SecureRandom()
    private val morse = (
        ".- -... -.-. -.. . ..-. --. .... .. .--- -.- .-.. -- -. --- .--. --.- .-. ... - ..- ...- .-- -..- -.-- --.."
        ).split(" ")

    private fun fmt(x: Double): String {
        require(x.isFinite())
        return BigDecimal.valueOf(x).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }

    private fun numbers(arg: String) = arg.split(' ', ',').filter { it.isNotBlank() }.map { it.toDouble() }

    private fun whole(arg: String) = arg.split(' ', ',').filter { it.isNotBlank() }.map { it.toLong() }

    private fun math(name: String, args: String, count: Int, f: (List<Double>) -> Double) =
        Utility(name, "/$name $args") {
            val n = numbers(it)
            require(n.size == count)
            fmt(f(n))
        }

    private fun many(name: String, f: (List<Double>) -> Double) = Utility(name, "/$name 4 8 15") {
        val n = numbers(it)
        require(n.isNotEmpty())
        fmt(f(n))
    }

    private fun unit(name: String, factor: Double, to: String) = Utility(name, "/$name 10") {
        fmt(it.toDouble() * factor) + " " + to
    }

    private fun text(name: String, sample: String, f: (String) -> String) = Utility(name, "/$name $sample") {
        require(it.isNotBlank())
        f(it)
    }

    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

    private fun password(length: Int, chars: String) =
        (1..length).map { chars[random.nextInt(chars.length)] }.joinToString("")

    val all: List<Utility> = listOf(
        math("percent", "15 2000", 2) { it[0] * it[1] / 100 },
        math("discount", "1200 25", 2) { it[0] * (100 - it[1]) / 100 },
        math("vat", "1000 15", 2) { it[0] * (100 + it[1]) / 100 },
        math("tip", "800 10", 2) { it[0] * it[1] / 100 },
        math("split", "1500 4", 2) { it[0] / it[1] },
        math("emi", "100000 12 24", 3) {
            val r = it[1] / 1200
            val g = (1 + r).pow(it[2])
            it[0] * r * g / (g - 1)
        },
        math("interest", "10000 8 2", 3) { it[0] * it[1] * it[2] / 100 },
        math("compound", "10000 8 2", 3) { it[0] * (1 + it[1] / 100).pow(it[2]) },
        math("profit", "500 650", 2) { (it[1] - it[0]) / it[0] * 100 },
        math("bmi", "60 1.7", 2) { it[0] / (it[1] * it[1]) },
        math("power", "2 10", 2) { it[0].pow(it[1]) },
        math("sqrt", "144", 1) { sqrt(it[0]) },
        math("circle", "7", 1) { Math.PI * it[0] * it[0] },
        math("rectangle", "5 8", 2) { it[0] * it[1] },
        math("triangle", "6 4", 2) { it[0] * it[1] / 2 },
        many("sum") { it.sum() },
        many("avg") { it.average() },
        many("max") { n -> n.fold(n[0]) { a, b -> maxOf(a, b) } },
        many("min") { n -> n.fold(n[0]) { a, b -> minOf(a, b) } },
        many("median") {
            val s = it.sorted()
            (s[(s.size - 1) / 2] + s[s.size / 2]) / 2
        },
        Utility("factorial", "/factorial 5") {
            val n = it.toInt()
            require(n in 0..20)
            (1..n).fold(1L) { a, b -> a * b }.toString()
        },
        Utility("prime", "/prime 97") {
            val n = it.toLong()
            require(n in 0L..1_000_000_000_000L)
            val prime = n >= 2 && (2L..sqrt(n.toDouble()).toLong()).none { d -> n % d == 0L }
            if (prime) "$n prime" else "$n prime na"
        },
        Utility("gcd", "/gcd 24 36") {
            val (a, b) = whole(it)
            gcd(a, b).toString()
        },
        Utility("lcm", "/lcm 4 6") {
            val (a, b) = whole(it)
            (a / gcd(a, b) * b).toString()
        },
        Utility("table", "/table 7") {
            val n = it.toLong()
            (1..10).joinToString("\n") { i -> "$n x $i = ${n * i}" }
        },
        unit("cm2in", 0.393701, "inch"),
        unit("in2cm", 2.54, "cm"),
        unit("m2ft", 3.28084, "ft"),
        unit("ft2m", 0.3048, "m"),
        unit("g2oz", 0.035274, "oz"),
        unit("oz2g", 28.3495, "g"),
        unit("l2gal", 0.264172, "US gallon"),
        unit("gal2l", 3.78541, "litre"),
        unit("kmh2mph", 0.621371, "mph"),
        unit("mph2kmh", 1.609344, "km/h"),
        unit("mb2gb", 1.0 / 1024, "GB"),
        unit("gb2mb", 1024.0, "MB"),
        unit("min2hr", 1.0 / 60, "hour"),
        unit("bigha2sqft", 14400.0, "sq ft"),
        unit("katha2sqft", 720.0, "sq ft"),
        unit("vori2gram", 11.664, "gram"),
        unit("gram2vori", 1.0 / 11.664, "vori"),
        Utility("age", "/age 2000-01-15") {
            "${Period.between(LocalDate.parse(it), LocalDate.now()).years} bochor"
        },
        Utility("daysuntil", "/daysuntil 2027-12-16") {
            "${ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(it))} din"
        },
        Utility("daysbetween", "/daysbetween 2027-01-01 2027-03-01") {
            val (a, b) = it.split(" ")
            "${ChronoUnit.DAYS.between(LocalDate.parse(a), LocalDate.parse(b))} din"
        },
        Utility("weekday", "/weekday 2027-03-26") { LocalDate.parse(it).dayOfWeek.name },
        Utility("leap", "/leap 2028") {
            if (LocalDate.of(it.toInt(), 1, 1).isLeapYear) "Leap year" else "Leap year na"
        },
        text("upper", "ultron") { it.uppercase() },
        text("lower", "ULTRON") { it.lowercase() },
        text("title", "hello boss") {
            it.split(" ").joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } }
        },
        text("reverse", "ultron") { it.reversed() },
        text("words", "ami bhalo achi") { "${it.trim().split(Regex("\\s+")).size} word" },
        text("chars", "hello") { "${it.length} character" },
        text("nospace", "a b c") { it.filterNot { c -> c.isWhitespace() } },
        text("sort", "kola am jam") { it.split(" ").sorted().joinToString(" ") },
        text("unique", "a b a") { it.split(" ").distinct().joinToString(" ") },
        text("shuffle", "a b c d") { it.split(" ").shuffled().joinToString(" ") },
        text("base64", "hello") { Base64.getEncoder().encodeToString(it.toByteArray()) },
        text("unbase64", "aGVsbG8=") { String(Base64.getDecoder().decode(it)) },
        text("binary", "Hi") {
            it.toByteArray().joinToString(" ") { b -> (b.toInt() and 255).toString(2).padStart(8, '0') }
        },
        text("morse", "sos") {
            it.lowercase().map { c -> if (c in 'a'..'z') morse[c - 'a'] else "/" }.joinToString(" ")
        },
        text("sha256", "hello") {
            MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).joinToString("") { b -> "%02x".format(b) }
        },
        text("strength", "Abc@12345xyz") {
            val score = listOf(
                it.length >= 12,
                it.any { c -> c.isUpperCase() },
                it.any { c -> c.isLowerCase() },
                it.any { c -> c.isDigit() },
                it.any { c -> !c.isLetterOrDigit() }
            ).count { ok -> ok }
            "Password score: $score/5"
        },
        text("bn", "2027") {
            it.map { c -> if (c in '0'..'9') '০' + (c - '0') else c }.joinToString("")
        },
        text("en", "১২৩") {
            it.map { c -> if (c in '০'..'৯') '0' + (c - '০') else c }.joinToString("")
        },
        Utility("password", "/password 16") {
            val length = it.ifEmpty { "16" }.toInt()
            require(length in 8..64)
            password(length, "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789@#%&*!")
        },
        Utility("pin", "/pin") { password(6, "0123456789") },
        Utility("uuid", "/uuid") { java.util.UUID.randomUUID().toString() },
        Utility("coin", "/coin") { if (random.nextBoolean()) "Head" else "Tail" },
        Utility("dice", "/dice") { "${random.nextInt(6) + 1}" },
        Utility("random", "/random 1 100") {
            val (a, b) = whole(it)
            require(a in -1_000_000L..b && b <= 1_000_000L)
            (a + random.nextInt((b - a + 1).toInt())).toString()
        },
        text("pick", "cha, coffee") {
            val options = it.split(",").map { o -> o.trim() }.filter { o -> o.isNotEmpty() }
            options[random.nextInt(options.size)]
        }
    )

    fun run(input: String): String {
        val name = input.removePrefix("/").substringBefore(' ').lowercase()
        val arg = input.substringAfter(' ', "").trim()
        val utility = all.firstOrNull { it.name == name }
            ?: return "Ei tool nei. / likhe list dekhun."
        return runCatching { utility.action(arg) }.getOrElse { "Format: ${utility.example}" }
    }
}
