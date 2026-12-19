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
import com.invincible.liquidphone.util.RootHelper
import java.io.File

object WallpaperBridge {

    @Volatile
    private var memoryCache: ImageBitmap? = null

    fun getMemoryCached(): ImageBitmap? = memoryCache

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

    /**
     * Loads and scales device wallpaper. Always call from a background thread (Dispatchers.IO).
     * Never spawns `su` unless [allowRootFallback] is true (root mode enabled).
     */
    fun loadDeviceWallpaper(
        context: Context,
        forceRefresh: Boolean = false,
        allowRootFallback: Boolean = AppPrefs.isRootMode(context)
    ): ImageBitmap? {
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

        // 2. Refresh via root shell ONLY when root mode is enabled
        if (allowRootFallback) {
            RootHelper.copyWallpaperToCacheWithRoot(cachedFile)
            if (cachedFile.exists() && cachedFile.length() > 0L) {
                decodeScaledFile(cachedFile, 540)?.let {
                    memoryCache = it
                    return it
                }
            }
        }
        return memoryCache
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
