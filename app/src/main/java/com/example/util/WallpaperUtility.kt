package com.example.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Build
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WallpaperUtility {

    private const val TAG = "WallpaperUtility"

    /**
     * Sets an ultra-wide bitmap as a multi-screen scrollable system wallpaper.
     * Keeps high resolution and corrects aspect ratio to avoid squishing or stretching.
     */
    suspend fun setWideWallpaper(
        context: Context,
        bitmap: Bitmap,
        panoramasCount: Int = 3 // Number of home screens the wallpaper spans across
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val wallpaperManager = WallpaperManager.getInstance(context)
            
            // 1. Perform explicit capability checks if supported by API version
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!wallpaperManager.isWallpaperSupported) {
                    return@withContext Result.failure(
                        Exception("System wallpapers are not supported on this device/emulator user profile.")
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                if (!wallpaperManager.isSetWallpaperAllowed) {
                    return@withContext Result.failure(
                        Exception("Setting wallpapers is restricted or not allowed on this device/emulator profile.")
                    )
                }
            }

            // 2. Get real display metrics to determine single screen height and width
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val displayMetrics = DisplayMetrics()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bounds = windowManager.currentWindowMetrics.bounds
                displayMetrics.widthPixels = bounds.width()
                displayMetrics.heightPixels = bounds.height()
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay.getMetrics(displayMetrics)
            }

            val screenWidth = displayMetrics.widthPixels
            val screenHeight = displayMetrics.heightPixels

            // 3. Suggest desired dimensions to the system (e.g. 3 screens wide, full screen height)
            val desiredWidth = screenWidth * panoramasCount
            val desiredHeight = screenHeight

            Log.d(TAG, "Screen Size: ${screenWidth}x${screenHeight}. Desired Wallpaper Size: ${desiredWidth}x${desiredHeight}")
            try {
                wallpaperManager.suggestDesiredDimensions(desiredWidth, desiredHeight)
            } catch (dimensionEx: Exception) {
                Log.w(TAG, "Dimension suggestion rejected by system", dimensionEx)
            }

            // 4. Scale and fit the ultra-wide bitmap to fill desiredWidth * desiredHeight
            val formattedBitmap = createScaledBitmapToFill(bitmap, desiredWidth, desiredHeight)

            // 5. Set system wallpaper with FLAG_SYSTEM to enable home screen parallax scrolling
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                try {
                    wallpaperManager.setBitmap(
                        formattedBitmap,
                        null, // Rect visible crop
                        true, // allowBackup
                        WallpaperManager.FLAG_SYSTEM
                    )
                } catch (setEx: Exception) {
                    Log.w(TAG, "Failed to apply system wallpaper with FLAG_SYSTEM, retrying without flags", setEx)
                    wallpaperManager.setBitmap(formattedBitmap)
                }
            } else {
                wallpaperManager.setBitmap(formattedBitmap)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting wide wallpaper", e)
            val cleanMsg = when {
                e is java.io.IOException -> "Device permission/storage issue or wallpaper service is inactive on this virtual device: ${e.localizedMessage}"
                e is SecurityException -> "Security restriction: Your device/emulator prevents wallpaper modification."
                else -> e.localizedMessage ?: "Unknown hardware constraint."
            }
            Result.failure(Exception(cleanMsg))
        }
    }

    /**
     * Resizes a source bitmap to fill the target width and height exactly,
     * maintaining aspect ratio and centering the image.
     */
    private fun createScaledBitmapToFill(src: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val srcWidth = src.width
        val srcHeight = src.height

        val srcRatio = srcWidth.toFloat() / srcHeight
        val targetRatio = targetWidth.toFloat() / targetHeight

        var dx = 0f
        var dy = 0f
        var scale = 1f

        if (srcRatio > targetRatio) {
            // Source is wider than target target. Fit height, crop sides.
            scale = targetHeight.toFloat() / srcHeight
            dx = (targetWidth - srcWidth * scale) * 0.5f
        } else {
            // Source is taller than target. Fit width, crop bottom/top.
            scale = targetWidth.toFloat() / srcWidth
            dy = (targetHeight - srcHeight * scale) * 0.5f
        }

        val matrix = Matrix()
        matrix.setScale(scale, scale)
        matrix.postTranslate(dx, dy)

        val targetBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(targetBitmap)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        
        canvas.drawBitmap(src, matrix, paint)
        return targetBitmap
    }
}
