package com.ultron.assistant.tools

/** target: an https page, a slash command, or a number for the dialer. */
data class HubItem(val category: String, val label: String, val target: String)

object Hub {
    private fun group(category: String, vararg items: Pair<String, String>) =
        items.map { HubItem(category, it.first, it.second) }

    val items: List<HubItem> =
        group(
            "⚡ Live",
            "🌦 Dhaka weather" to "/weather Dhaka",
            "💵 1 USD koto taka" to "/taka 1 USD",
            "🕌 Namaz time (Dhaka)" to "/namaz Dhaka",
            "📖 English word-er mane" to "/define freedom",
            "📚 Wikipedia summary" to "/wiki Bangladesh"
        ) + group(
            "🚨 Help",
            "999 Police, fire, ambulance" to "999",
            "333 Sorkari tothyo" to "333",
            "109 Nari o shishu nirjaton" to "109",
            "1098 Child helpline" to "1098",
            "16263 Shastho Batayon" to "16263",
            "16430 Free legal aid" to "16430",
            "106 Durniti daman (ACC)" to "106",
            "105 NID helpline" to "105",
            "1090 Durjog sotorkota" to "1090",
            "16123 Krishi tothyo" to "16123",
            "131 Railway" to "131"
        ) + group(
            "💳 Taka & SIM",
            "bKash menu" to "*247#",
            "Nagad menu" to "*167#",
            "Rocket menu" to "*322#",
            "bKash helpline" to "16247",
            "Rocket helpline" to "16216",
            "Teletalk balance" to "*152#",
            "GP balance" to "*566#",
            "Robi balance" to "*222#",
            "Banglalink balance" to "*124#",
            "Airtel balance" to "*778#"
        ) + group(
            "🏛 Sorkari",
            "e-Passport" to "https://www.epassport.gov.bd",
            "NID service" to "https://services.nidw.gov.bd",
            "Jonmo nibondhon" to "https://bdris.gov.bd",
            "Train ticket" to "https://eticket.railway.gov.bd",
            "Board result" to "https://www.educationboardresults.gov.bd",
            "e-Return (tax)" to "https://etaxnbr.gov.bd",
            "Bhumi seba" to "https://land.gov.bd",
            "BRTA service" to "https://bsp.brta.gov.bd",
            "Police clearance" to "https://pcc.police.gov.bd",
            "MyGov" to "https://www.mygov.bd",
            "National portal" to "https://bangladesh.gov.bd",
            "BMET (bidesh chakri)" to "https://bmet.gov.bd"
        ) + group(
            "🎓 Study & income",
            "Khan Academy" to "https://www.khanacademy.org",
            "freeCodeCamp" to "https://www.freecodecamp.org",
            "Coursera" to "https://www.coursera.org",
            "Duolingo" to "https://www.duolingo.com",
            "Bdjobs" to "https://www.bdjobs.com",
            "Teletalk job apply" to "https://alljobs.teletalk.com.bd",
            "Upwork" to "https://www.upwork.com",
            "Fiverr" to "https://www.fiverr.com",
            "DAAD scholarship (Germany)" to "https://www.daad.de/en/",
            "Chevening (UK)" to "https://www.chevening.org",
            "Fulbright (USA)" to "https://foreign.fulbrightonline.org",
            "Erasmus+ (Europe)" to "https://erasmus-plus.ec.europa.eu",
            "Study in Japan" to "https://www.studyinjapan.go.jp/en/"
        )
}
