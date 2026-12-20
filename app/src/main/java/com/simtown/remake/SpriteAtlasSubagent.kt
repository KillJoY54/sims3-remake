package com.simtown.remake

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class AtlasGridSpec(
    val cols: Int,
    val rows: Int,
    val singleFrame: Boolean = false
)

object SpriteAtlasSubagent {
    private val rawCache = mutableMapOf<String, Bitmap?>()

    // Спеки сверены по реальным размерам PNG из app/src/main/assets/jar
    private val specs = mapOf(
        "hud_icons_action_queue.png" to AtlasGridSpec(1, 1, singleFrame = true),
        "macromap_sims.png" to AtlasGridSpec(1, 1, singleFrame = true),
        "ui_cas.png" to AtlasGridSpec(1, 1, singleFrame = true),
        "macromap_cars.png" to AtlasGridSpec(3, 1),
        "macromap_houses.png" to AtlasGridSpec(2, 2),
        "hud_icons_small.png" to AtlasGridSpec(3, 2),
        "ui_elements.png" to AtlasGridSpec(3, 2)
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
        val spec = specs[name] ?: AtlasGridSpec(1, 1, singleFrame = true)
        if (spec.singleFrame || (spec.cols == 1 && spec.rows == 1)) {
            return raw.asImageBitmap()
        }
        val cellW = (raw.width / spec.cols).coerceAtLeast(1)
        val cellH = (raw.height / spec.rows).coerceAtLeast(1)
        val left = (col.coerceIn(0, spec.cols - 1) * cellW).coerceIn(0, (raw.width - 1).coerceAtLeast(0))
        val top = (row.coerceIn(0, spec.rows - 1) * cellH).coerceIn(0, (raw.height - 1).coerceAtLeast(0))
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
