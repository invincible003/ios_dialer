package com.invincible.liquidphone.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.WindowManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

object WallpaperBridge {

    @Volatile
    private var memoryCache: ImageBitmap? = null

    fun enableNativeWindowBlur(activity: Activity, blurRadiusPx: Int = 110) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                activity.window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                activity.window.setBackgroundBlurRadius(blurRadiusPx)
                activity.window.attributes = activity.window.attributes.apply {
                    blurBehindRadius = blurRadiusPx
                }
            }
        }
    }

    fun loadDeviceWallpaper(context: Context, forceRefresh: Boolean = false): ImageBitmap? {
        if (!forceRefresh) {
            memoryCache?.let { return it }
        }

        val cachedFile = File(context.filesDir, "cached_wallpaper.img")
        if (!forceRefresh && cachedFile.exists() && cachedFile.length() > 0L) {
            decodeScaledFile(cachedFile, 540)?.let {
                memoryCache = it
                return it
            }
        }

        // 1. Try standard WallpaperManager first
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val drawable = wm.drawable
            if (drawable != null) {
                val img = drawableToScaledBitmap(drawable, 540).asImageBitmap()
                memoryCache = img
                return img
            }
        }

        // 2. Refresh via root shell only when cache doesn't exist yet or user requested Refresh
        runCatching {
            val cmd = "cp /data/system/users/0/wallpaper ${cachedFile.absolutePath} && chmod 644 ${cachedFile.absolutePath}"
            val proc = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            proc.waitFor()
        }
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            decodeScaledFile(cachedFile, 540)?.let {
                memoryCache = it
                return it
            }
        }
        return null
    }

    private fun decodeScaledFile(file: File, maxDim: Int): ImageBitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
    }

    private fun drawableToScaledBitmap(drawable: Drawable, maxDim: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            val scale = (maxDim.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1)).coerceAtMost(1f)
            return if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bmp
            }
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxDim) ?: 720
        val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxDim) ?: 1280
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }
}
