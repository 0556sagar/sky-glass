package com.skyglass.app.utils

import android.graphics.Bitmap
import android.graphics.Color
import java.security.MessageDigest

object QrMatrixGenerator {
    fun generate(data: String, sizePx: Int = 512): Bitmap {
        val modules = 25
        val hash = MessageDigest.getInstance("SHA-256").digest(data.toByteArray())
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val cell = sizePx / modules

        fun drawFinder(mx: Int, my: Int) {
            for (r in 0..6) for (c in 0..6) {
                val border = r == 0 || r == 6 || c == 0 || c == 6
                val center = r in 2..4 && c in 2..4
                val color = if (border || center) Color.BLACK else Color.WHITE
                for (py in 0 until cell) for (px in 0 until cell) {
                    bitmap.setPixel(((mx + c) * cell + px).coerceAtMost(sizePx - 1), ((my + r) * cell + py).coerceAtMost(sizePx - 1), color)
                }
            }
        }

        bitmap.eraseColor(Color.WHITE)
        drawFinder(0, 0)
        drawFinder(modules - 7, 0)
        drawFinder(0, modules - 7)

        for (r in 0 until modules) {
            for (c in 0 until modules) {
                val inFinder = (r < 8 && c < 8) || (r < 8 && c >= modules - 8) || (r >= modules - 8 && c < 8)
                if (inFinder) continue
                val bitIndex = (r * modules + c)
                val isDark = ((hash[bitIndex % hash.size].toInt() shr (bitIndex % 8)) and 1) == 1
                if (isDark) {
                    for (py in 0 until cell) for (px in 0 until cell) {
                        bitmap.setPixel((c * cell + px).coerceAtMost(sizePx - 1), (r * cell + py).coerceAtMost(sizePx - 1), Color.BLACK)
                    }
                }
            }
        }
        return bitmap
    }
}
