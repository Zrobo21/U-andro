package com.ultron.assistant.tools

import java.security.MessageDigest

object Master {
    private const val HASH = "0e299eea0c485fd57e5e1b0856527ce52912c91d0d0a298ce481fc5da4186809"

    private const val OFF_HASH = "e958f23e813128cf02f4d2c72e3c54b1c986144eeb3b0a2f9f5f694b8c87970c"

    fun matches(text: String): Boolean = hash(text) == HASH

    fun matchesOff(text: String): Boolean = hash(text) == OFF_HASH

    private fun hash(text: String): String = MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
