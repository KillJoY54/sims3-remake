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

    // Безопасный портрет: берём icon.png если есть, иначе null (чтобы не тянуть битый кроп спрайт-листа)
    fun loadCleanPortrait(context: Context): ImageBitmap? {
        return loadBitmap(context, "icon.png")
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
