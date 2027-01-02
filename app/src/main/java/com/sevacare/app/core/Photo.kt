package com.sevacare.app.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val LONGEST = 1800

/** A photo from the phone, made small enough to send on a slow line and still easy to read. Null when it is not a photo. */
suspend fun shrink(context: Context, uri: Uri, longest: Int = LONGEST, clear: Int = 75): String? = withContext(Dispatchers.IO) {
    runCatching {
        val small = if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
            val k = longest.toDouble() / max(info.size.width, info.size.height); d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            if (k < 1) d.setTargetSize((info.size.width * k).toInt().coerceAtLeast(1), (info.size.height * k).toInt().coerceAtLeast(1))
        } else old(context, uri, longest)
        ByteArrayOutputStream().use { small.compress(Bitmap.CompressFormat.JPEG, clear, it); Base64.encodeToString(it.toByteArray(), Base64.NO_WRAP) }
    }.getOrNull().also {
        // A photo taken inside the app is not kept on the phone once it has been read.
        if (uri.authority == "${context.packageName}.files") java.io.File(context.cacheDir, "photos").deleteRecursively()
    }
}
/** Android 8 has no decoder that turns a photo the right way up by itself. */
private fun old(context: Context, uri: Uri, longest: Int): Bitmap {
    val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
    var step = 1; while (max(size.outWidth, size.outHeight) / (step * 2) >= longest) step *= 2
    val b = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = step })!!
    val turn = when (ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { ExifInterface.ORIENTATION_ROTATE_90 -> 90f; ExifInterface.ORIENTATION_ROTATE_180 -> 180f; ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f }
    val k = (longest.toFloat() / max(b.width, b.height)).coerceAtMost(1f)
    return Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postScale(k, k); postRotate(turn) }, true)
}
fun picture(data: String): Bitmap? = runCatching { Base64.decode(data, Base64.DEFAULT).let { BitmapFactory.decodeByteArray(it, 0, it.size) } }.getOrNull()
