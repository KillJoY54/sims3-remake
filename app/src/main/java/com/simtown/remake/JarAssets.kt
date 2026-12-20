package com.simtown.remake

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object JarAssets {
    private val cache = mutableMapOf<String, Bitmap?>()

    private fun loadRaw(context: Context, name: String): Bitmap? {
        if (cache.containsKey(name)) return cache[name]
        val candidates = listOf("jar/$name", name)
        for (path in candidates) {
            try {
                context.assets.open(path).use { stream ->
                    val opts = BitmapFactory.Options().apply { inScaled = false }
                    val bmp = BitmapFactory.decodeStream(stream, null, opts)
                    if (bmp != null) {
                        cache[name] = bmp
                        return bmp
                    }
                }
            } catch (_: Exception) {
            }
        }
        cache[name] = null
        return null
    }

    fun loadBitmap(context: Context, name: String): ImageBitmap? {
        return loadRaw(context, name)?.asImageBitmap()
    }

    fun cropGrid(context: Context, name: String, cols: Int, rows: Int, col: Int, row: Int): ImageBitmap? {
        val raw = loadRaw(context, name) ?: return null
        val cellW = (raw.width / cols).coerceAtLeast(1)
        val cellH = (raw.height / rows).coerceAtLeast(1)
        val x = (col * cellW).coerceIn(0, (raw.width - cellW).coerceAtLeast(0))
        val y = (row * cellH).coerceIn(0, (raw.height - cellH).coerceAtLeast(0))
        return try {
            Bitmap.createBitmap(raw, x, y, cellW, cellH).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    // Отдельный кроп для портрета (берёт верхнюю часть листа, где голова/лицо)
    fun cropPortrait(context: Context, name: String): ImageBitmap? {
        val raw = loadRaw(context, name) ?: return null
        val w = (raw.width / 4).coerceAtLeast(1).coerceAtMost(raw.width)
        val h = (raw.height / 2).coerceAtLeast(1).coerceAtMost(raw.height)
        return try {
            Bitmap.createBitmap(raw, 0, 0, w, h).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
