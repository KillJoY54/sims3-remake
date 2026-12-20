package com.simtown.remake

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class AtlasGridSpec(
    val cols: Int,
    val rows: Int
)

object SpriteAtlasSubagent {
    private val rawCache = mutableMapOf<String, Bitmap?>()

    // Стартовые сетки для J2ME-атласов; при необходимости уточняются по выводу аудита размеров
    private val specs = mapOf(
        "macromap_houses.png" to AtlasGridSpec(4, 2),
        "hud_icons_action_queue.png" to AtlasGridSpec(6, 2),
        "hud_icons_small.png" to AtlasGridSpec(6, 1),
        "ui_elements.png" to AtlasGridSpec(4, 3)
    )

    fun loadRaw(context: Context, name: String): Bitmap? {
        if (rawCache.containsKey(name)) return rawCache[name]
        for (path in listOf("jar/$name", name)) {
            try {
                context.assets.open(path).use { stream ->
                    val opts = BitmapFactory.Options().apply { inScaled = false }
                    val bmp = BitmapFactory.decodeStream(stream, null, opts)
                    if (bmp != null) {
                        rawCache[name] = bmp
                        return bmp
                    }
                }
            } catch (_: Exception) {
            }
        }
        rawCache[name] = null
        return null
    }

    fun cropCell(context: Context, name: String, col: Int, row: Int): ImageBitmap? {
        val raw = loadRaw(context, name) ?: return null
        val spec = specs[name] ?: AtlasGridSpec(4, 2)
        val cellW = (raw.width / spec.cols).coerceAtLeast(1)
        val cellH = (raw.height / spec.rows).coerceAtLeast(1)
        val left = (col * cellW).coerceIn(0, (raw.width - 1).coerceAtLeast(0))
        val top = (row * cellH).coerceIn(0, (raw.height - 1).coerceAtLeast(0))
        val rect = Rect(
            left,
            top,
            (left + cellW).coerceAtMost(raw.width),
            (top + cellH).coerceAtMost(raw.height)
        )
        if (rect.width() <= 0 || rect.height() <= 0) return null
        return try {
            Bitmap.createBitmap(raw, rect.left, rect.top, rect.width(), rect.height()).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun dimensions(context: Context, name: String): Pair<Int, Int>? {
        val raw = loadRaw(context, name) ?: return null
        return raw.width to raw.height
    }
}
