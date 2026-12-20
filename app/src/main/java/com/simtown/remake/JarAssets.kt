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
    private var bgmPlayer: MediaPlayer? = null

    private fun loadRaw(context: Context, name: String): Bitmap? {
        if (cache.containsKey(name)) return cache[name]
        for (path in listOf("jar/$name", name)) {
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

    fun loadBitmap(context: Context, name: String): ImageBitmap? = loadRaw(context, name)?.asImageBitmap()

    fun cropAtlas(context: Context, name: String, cols: Int, rows: Int, col: Int, row: Int): ImageBitmap? {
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

    fun loadCleanPortrait(context: Context): ImageBitmap? = loadBitmap(context, "icon.png")

    fun loadHudQueueAtlas(context: Context): ImageBitmap? = loadBitmap(context, "hud_icons_action_queue.png")

    fun loadUiElements(context: Context): ImageBitmap? = loadBitmap(context, "ui_elements.png")

    fun playSelectSound(context: Context) {
        for (assetPath in listOf("jar/ui_select.amr", "ui_select.amr")) {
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

    fun setMenuMusicEnabled(context: Context, enabled: Boolean) {
        if (!enabled) {
            try { bgmPlayer?.pause() } catch (_: Exception) {}
            return
        }
        if (bgmPlayer != null) {
            try { bgmPlayer?.start(); return } catch (_: Exception) {}
        }
        for (assetPath in listOf("jar/menu.mid", "menu.mid")) {
            try {
                val outFile = File(context.cacheDir, "menu.mid")
                if (!outFile.exists()) {
                    context.assets.open(assetPath).use { input ->
                        FileOutputStream(outFile).use { output -> input.copyTo(output) }
                    }
                }
                bgmPlayer = MediaPlayer().apply {
                    setDataSource(outFile.absolutePath)
                    isLooping = true
                    setVolume(0.35f, 0.35f)
                    prepare()
                    start()
                }
                return
            } catch (_: Exception) {
            }
        }
    }
}
