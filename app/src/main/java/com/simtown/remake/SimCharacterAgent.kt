package com.simtown.remake

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.ArrayDeque
import kotlin.math.abs

enum class SimGender(val prefix: String, val label: String) {
    MALE("sims_m_1_1", "Мужчина"),
    FEMALE("sims_f_1_1", "Женщина")
}

data class SimAppearance(
    val name: String = "Алекс",
    val gender: SimGender = SimGender.MALE,
    val hairIndex: Int = 1,
    val skinTint: Long = 0xFFF3C69F
)

object SimCharacterAgent {
    private fun openJarBitmap(context: Context, name: String): Bitmap? {
        for (path in listOf("jar/$name", name)) {
            try {
                context.assets.open(path).use { stream ->
                    val opts = BitmapFactory.Options().apply { inScaled = false }
                    return BitmapFactory.decodeStream(stream, null, opts)
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun extractSpriteIslands(
        context: Context,
        assetName: String,
        maxCount: Int = 8,
        minSize: Int = 12
    ): List<ImageBitmap> {
        val bmp = openJarBitmap(context, assetName) ?: return emptyList()
        val w = bmp.width
        val h = bmp.height
        val visited = BooleanArray(w * h)
        val result = mutableListOf<ImageBitmap>()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val startIdx = y * w + x
                if (visited[startIdx]) continue
                val alpha = (bmp.getPixel(x, y) ushr 24) and 0xFF
                if (alpha <= 24) {
                    visited[startIdx] = true
                    continue
                }

                val queue = ArrayDeque<Int>()
                queue.add(startIdx)
                visited[startIdx] = true

                var minX = x; var maxX = x
                var minY = y; var maxY = y

                while (queue.isNotEmpty()) {
                    val cur = queue.removeFirst()
                    val cx = cur % w
                    val cy = cur / w
                    if (cx < minX) minX = cx
                    if (cx > maxX) maxX = cx
                    if (cy < minY) minY = cy
                    if (cy > maxY) maxY = cy

                    val neighbors = intArrayOf(cur - 1, cur + 1, cur - w, cur + w)
                    for (n in neighbors) {
                        if (n < 0 || n >= w * h || visited[n]) continue
                        val nx = n % w
                        val ny = n / w
                        if (abs(nx - cx) + abs(ny - cy) != 1) continue
                        val nAlpha = (bmp.getPixel(nx, ny) ushr 24) and 0xFF
                        if (nAlpha > 24) {
                            visited[n] = true
                            queue.add(n)
                        }
                    }
                }

                val bw = maxX - minX + 1
                val bh = maxY - minY + 1
                if (bw >= minSize && bh >= minSize) {
                    result.add(Bitmap.createBitmap(bmp, minX, minY, bw, bh).asImageBitmap())
                    if (result.size >= maxCount) return result
                }
            }
        }
        return result
    }

    fun loadCasPortrait(context: Context, appearance: SimAppearance): ImageBitmap? {
        val islands = extractSpriteIslands(context, "${appearance.gender.prefix}_cas.png", maxCount = 4, minSize = 14)
        return islands.firstOrNull() ?: openJarBitmap(context, "icon.png")?.asImageBitmap()
    }

    fun loadHairOverlay(context: Context, appearance: SimAppearance): ImageBitmap? {
        val g = if (appearance.gender == SimGender.MALE) "m" else "f"
        val idx = appearance.hairIndex.coerceIn(1, 4).toString().padStart(2, '0')
        return extractSpriteIslands(context, "sims_${g}_hair${idx}.png", maxCount = 1, minSize = 8).firstOrNull()
    }
}
