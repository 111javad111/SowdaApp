package com.example.arioonefactor.business

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

/** Keep a bounded copy inside the encrypted database backup, not a fragile gallery URI. */
fun loadPurchaseAttachment(context: Context, uri: Uri): String {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Not an image" }
    val opts = BitmapFactory.Options().apply {
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        inSampleSize = sample
    }
    val bitmap = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, opts) }
        ?: error("Cannot read image")
    return try {
        val bytes = ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 72, output)
            output.toByteArray()
        }
        require(bytes.size <= 900_000) { "Image too large" }
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } finally { bitmap.recycle() }
}

fun purchaseAttachmentBytes(value: String): ByteArray? = runCatching {
    if (value.isBlank()) null else Base64.decode(value, Base64.NO_WRAP)
}.getOrNull()
