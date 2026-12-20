package com.simtown.remake

import android.content.Context

object J2meLocalizationAgent {
    private var cachedStrings: List<String>? = null

    fun loadStrings(context: Context): List<String> {
        cachedStrings?.let { return it }
        for (path in listOf("jar/t_ru", "t_ru", "jar/t_ru.txt", "t_ru.txt")) {
            try {
                val bytes = context.assets.open(path).use { it.readBytes() }
                val out = mutableListOf<String>()
                val sb = StringBuilder()
                for (b in bytes) {
                    val code = b.toInt() and 0xFF
                    if (code in 32..126 || code >= 192) {
                        sb.append(code.toChar())
                    } else {
                        if (sb.length in 8..64) {
                            val s = sb.toString().trim()
                            if (s.any { it.isLetter() }) out.add(s)
                        }
                        sb.clear()
                    }
                    if (out.size >= 120) break
                }
                if (out.isNotEmpty()) {
                    cachedStrings = out.distinct()
                    return cachedStrings!!
                }
            } catch (_: Exception) {
            }
        }
        val fallback = listOf(
            "Закрыть смену в офисе",
            "Перекусить на кухне",
            "Продать товар в лавке",
            "Прогуляться в парке"
        )
        cachedStrings = fallback
        return fallback
    }
}
