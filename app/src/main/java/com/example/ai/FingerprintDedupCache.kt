package com.example.ai

import android.graphics.Bitmap
import java.security.MessageDigest

/**
 * 45-second Fingerprint Deduplication Cache (Playbook Section 1C).
 * Prevents accidental double-taps from wasting cloud tokens on identical inputs.
 */
class FingerprintDedupCache<T>(
    private val ttlMs: Long = AiModelConfig.FINGERPRINT_DEDUP_WINDOW_MS
) {
    private data class Entry<V>(val value: V, val cachedAtMs: Long)

    private val entries = LinkedHashMap<String, Entry<T>>(16, 0.75f, true)

    @Synchronized
    fun getIfFresh(key: String, nowMs: Long = System.currentTimeMillis()): T? {
        val existing = entries[key] ?: return null
        if (nowMs - existing.cachedAtMs > ttlMs) {
            entries.remove(key)
            return null
        }
        return existing.value
    }

    @Synchronized
    fun put(key: String, value: T, nowMs: Long = System.currentTimeMillis()) {
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            if (nowMs - iterator.next().value.cachedAtMs > ttlMs) {
                iterator.remove()
            }
        }
        if (entries.size >= 24) {
            val oldestKey = entries.keys.firstOrNull()
            if (oldestKey != null) entries.remove(oldestKey)
        }
        entries[key] = Entry(value, nowMs)
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    companion object {
        fun computeBitmapFingerprint(bitmap: Bitmap): String {
            val w = bitmap.width
            val h = bitmap.height
            val pixelSig = if (w <= 0 || h <= 0 || bitmap.isRecycled ||
                (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE)
            ) {
                "meta:${bitmap.allocationByteCount}"
            } else {
                runCatching {
                    val cx = (w / 2).coerceIn(0, w - 1)
                    val cy = (h / 2).coerceIn(0, h - 1)
                    val pCenter = bitmap.getPixel(cx, cy)
                    val pTopLeft = bitmap.getPixel((w / 4).coerceIn(0, w - 1), (h / 4).coerceIn(0, h - 1))
                    val pBottomRight = bitmap.getPixel((w * 3 / 4).coerceIn(0, w - 1), (h * 3 / 4).coerceIn(0, h - 1))
                    "$pCenter:$pTopLeft:$pBottomRight"
                }.getOrElse { "fallback:${bitmap.allocationByteCount}" }
            }
            val raw = "$w:$h:$pixelSig"
            val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            return bytes.take(10).joinToString("") { "%02x".format(it) }
        }
    }
}
