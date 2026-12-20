package com.simtown.remake

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object JarAssets {
    fun loadBitmap(context: Context, name: String): ImageBitmap? {
        val candidates = listOf("jar/$name", name)
        for (path in candidates) {
            try {
                context.assets.open(path).use { stream ->
                    val bmp: Bitmap? = BitmapFactory.decodeStream(stream)
                    if (bmp != null) return bmp.asImageBitmap()
                }
            } catch (_: Exception) {
            }
        }
        return null
    }
}
