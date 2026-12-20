package com.Oiokart.Dev.data

import android.util.Patterns

/** Form rules. Each returns an error message to show under the field, or null when the value is fine. */
object Validate {
    fun name(value: String): String? {
        val v = value.trim()
        return when {
            v.isEmpty() -> "Enter your name"
            v.length > 40 -> "Keep your name under 40 characters"
            else -> null
        }
    }

    fun email(value: String): String? =
        if (Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches()) null else "Enter a valid email, like you@example.com"

    fun password(value: String): String? =
        if (value.length >= 8) null else "Use at least 8 characters"

    /** 0 to 4: length, longer length, letters and digits together, and a symbol or mixed case. */
    fun strength(value: String): Int {
        if (value.isEmpty()) return 0
        var score = 0
        if (value.length >= 8) score++
        if (value.length >= 12) score++
        if (value.any { it.isLetter() } && value.any { it.isDigit() }) score++
        if (value.any { !it.isLetterOrDigit() } || (value.any { it.isUpperCase() } && value.any { it.isLowerCase() })) score++
        return if (value.length < 8) minOf(score, 1) else score
    }

    fun strengthLabel(score: Int): String = when (score) {
        0, 1 -> "Weak"
        2 -> "Okay"
        3 -> "Strong"
        else -> "Very strong"
    }
}
