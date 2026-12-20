package com.simtown.remake

import android.content.Context

object J2meTextAuditSubagent {
    private var cache: List<String>? = null

    fun loadCleanPhrases(context: Context): List<String> {
        cache?.let { return it }
        val candidates = listOf("jar/t_ru", "t_ru", "jar/t_ru.txt", "t_ru.txt")
        for (path in candidates) {
            try {
                val bytes = context.assets.open(path).use { it.readBytes() }
                val cleaned = parseCp1251OrUtf8(bytes)
                if (cleaned.isNotEmpty()) {
                    cache = cleaned
                    return cleaned
                }
            } catch (_: Exception) {
            }
        }
        val fallback = listOf(
            "Закрыть смену в офисе",
            "Перекусить на кухне",
            "Продать товар в лавке",
            "Прогуляться у фонтана"
        )
        cache = fallback
        return fallback
    }

    private fun parseCp1251OrUtf8(bytes: ByteArray): List<String> {
        val rawText = try {
            String(bytes, charset("windows-1251"))
        } catch (_: Exception) {
            bytes.decodeToString()
        }
        return rawText
            .split(Regex("[\\r\\n\\u0000-\\u001F]+"))
            .map { it.trim() }
            .filter { line ->
                if (line.length !in 6..42) return@filter false
                val cyr = line.count { it in 'А'..'я' || it == 'ё' || it == 'Ё' }
                val lat = line.count { it in 'A'..'z' }
                val bad = line.count { !it.isLetterOrDigit() && it !in listOf(' ', '-', '.', ',', '!', '?', ':') }
                (cyr >= 4 || lat >= 6) && bad <= 2
            }
            .distinct()
            .take(80)
    }

    fun auditSummary(context: Context): List<String> {
        val checks = mutableListOf<String>()
        val atlasNames = listOf(
            "ui_cas.png",
            "ui_elements.png",
            "hud_icons_action_queue.png",
            "hud_icons_small.png",
            "macromap_houses.png",
            "home_objects.png"
        )
        for (name in atlasNames) {
            val dims = SpriteAtlasSubagent.dimensions(context, name)
            checks += if (dims != null) "$name: ${dims.first}x${dims.second}" else "$name: MISSING"
        }
        checks += "t_ru clean phrases: ${loadCleanPhrases(context).size}"
        return checks
    }
}
