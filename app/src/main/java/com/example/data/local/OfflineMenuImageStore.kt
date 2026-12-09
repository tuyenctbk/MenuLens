package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import java.io.File
import java.io.FileOutputStream

private const val TAG = "OfflineMenuImageStore"
private const val OFFLINE_IMAGES_DIR = "offline_menus"

/**
 * Persists compressed menu photos into app-private internal storage so past scans
 * remain inspectable offline across app restarts without relying on temporary picker URIs.
 */
class OfflineMenuImageStore(context: Context) {

    private val imageDir: File = File(context.applicationContext.filesDir, OFFLINE_IMAGES_DIR)

    fun saveMenuBitmap(menuId: String, bitmap: Bitmap): String? {
        return try {
            if (!imageDir.exists()) {
                imageDir.mkdirs()
            }
            val safeId = menuId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            if (safeId.isBlank()) return null
            val outFile = File(imageDir, "$safeId.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            }
            outFile.toURI().toString()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist offline menu photo for $menuId", e)
            null
        }
    }

    fun deleteMenuPhoto(menuId: String) {
        try {
            val safeId = menuId.replace(Regex("[^a-zA-Z0-9_-]"), "")
            if (safeId.isBlank()) return
            val file = File(imageDir, "$safeId.jpg")
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to remove offline menu photo for $menuId", e)
        }
    }
}
