package com.simtown.remake

import android.content.Context

object J2meTextAuditSubagent {
    private var cache: List<String>? = null

    private val curatedPhrases = listOf(
        "Закрыть смену в офисе",
        "Перекусить дома на кухне",
        "Продать товар в лавке",
        "Прогуляться у фонтана",
        "Обновить стиль в бутике",
        "Заглянуть в клуб вечером",
        "Отдохнуть на пляже",
        "Помочь в больнице"
    )

    fun loadCleanPhrases(context: Context): List<String> {
        cache?.let { return it }
        val candidates = listOf("jar/t_ru", "t_ru", "jar/t_ru.txt", "t_ru.txt")
        val extracted = mutableListOf<String>()

        for (path in candidates) {
            try {
                val bytes = context.assets.open(path).use { it.readBytes() }
                val text = try {
                    String(bytes, charset("windows-1251"))
                } catch (_: Exception) {
                    bytes.decodeToString()
                }
                extracted += text
                    .split(Regex("[\\r\\n\\u0000-\\u001F]+"))
                    .map { it.trim() }
                    .filter { line ->
                        if (line.length !in 12..36) return@filter false
                        if (line.any { it in setOf(',', ';', '{', '}', '@', '#', '$', '%', '^', '*', '=', '<', '>', '~', '`', '\\', '|') }) return@filter false
                        val cyr = line.count { it in 'А'..'я' || it == 'ё' || it == 'Ё' }
                        val spaces = line.count { it == ' ' }
                        cyr >= 10 && spaces >= 1
                    }
            } catch (_: Exception) {
            }
        }

        val result = (extracted.distinct().take(12) + curatedPhrases).distinct()
        cache = result
        return result
    }
}
