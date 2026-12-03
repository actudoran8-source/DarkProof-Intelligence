package io.bigmoeonedge.app.chat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** DarkProof: the person's [ImageDetail], kept on the phone; [changes] ticks on every change. */
object ImageDetailPrefs {
    private const val FILE = "darkproof_images"
    private const val KEY = "detail"
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes

    fun get(ctx: Context): ImageDetail =
        ImageDetail.of(ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null))

    fun set(ctx: Context, d: ImageDetail) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, d.key).apply()
        _changes.value++
    }
}

/**
 * DarkProof: a photo made the size [ImageDetail.longSide] asks for before it goes into a message,
 * upright (the camera's EXIF rotation applied: the engine's decoder ignores it), as JPEG. An image
 * already that small, or one that cannot be decoded here, goes as it is.
 */
object ImageShrink {
    private const val QUALITY = 90

    fun shrink(mime: String?, bytes: ByteArray, longSide: Int): Pair<String?, ByteArray> {
        if (longSide <= 0) return mime to bytes
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            val rotation = rotationOf(bytes)
            val target = ImageSizing.scaledSize(w, h, longSide)
            if (target == null && rotation == 0) return mime to bytes
            val opts = BitmapFactory.Options().apply { inSampleSize = ImageSizing.sampleSize(w, h, longSide) }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return mime to bytes
            val (tw, th) = ImageSizing.scaledSize(decoded.width, decoded.height, longSide) ?: (decoded.width to decoded.height)
            val m = Matrix().apply {
                postScale(tw.toFloat() / decoded.width, th.toFloat() / decoded.height)
                if (rotation != 0) postRotate(rotation.toFloat())
            }
            val out = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
            val buf = ByteArrayOutputStream()
            out.compress(Bitmap.CompressFormat.JPEG, QUALITY, buf)
            if (out !== decoded) out.recycle()
            decoded.recycle()
            "image/jpeg" to buf.toByteArray()
        }.getOrElse { mime to bytes }
    }

    private fun rotationOf(bytes: ByteArray): Int = runCatching {
        when (ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }.getOrDefault(0)
}
