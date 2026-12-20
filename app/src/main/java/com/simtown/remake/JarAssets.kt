package com.simtown.remake

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream

object JarAssets {
    private val cache = mutableMapOf<String, Bitmap?>()
    private var clickPlayer: MediaPlayer? = null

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

    fun cropPortrait(context: Context, name: String): ImageBitmap? {
        val raw = loadRaw(context, name) ?: return null
        val w = (raw.width / 4).coerceAtLeast(1).coerceAtMost(raw.width)
        val h = (raw.height / 2).coerceAtLeast(1).coerceAtMost(raw.height)
        return try {
            val cropped = Bitmap.createBitmap(raw, 0, 0, w, h)
            trimTransparent(cropped).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun trimTransparent(bmp: Bitmap): Bitmap {
        val w = bmp.width
        val h = bmp.height
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            for (x in 0 until w) {
                val a = (bmp.getPixel(x, y) ushr 24) and 0xFF
                if (a > 24) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX <= minX || maxY <= minY) return bmp
        return Bitmap.createBitmap(bmp, minX, minY, maxX - minX + 1, maxY - minY + 1)
    }

    fun playSelectSound(context: Context) {
        val candidates = listOf("jar/ui_select.amr", "ui_select.amr")
        for (assetPath in candidates) {
            try {
                val outFile = File(context.cacheDir, "ui_select.amr")
                if (!outFile.exists()) {
                    context.assets.open(assetPath).use { input ->
                        FileOutputStream(outFile).use { output -> input.copyTo(output) }
                    }
                }
                clickPlayer?.release()
                clickPlayer = MediaPlayer().apply {
                    setDataSource(outFile.absolutePath)
                    prepare()
                    start()
                }
                return
            } catch (_: Exception) {
            }
        }
    }
}
