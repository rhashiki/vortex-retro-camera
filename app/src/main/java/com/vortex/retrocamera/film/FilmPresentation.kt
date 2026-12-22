package com.vortex.retrocamera.film

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

/** Stamp inside the final crop. A centered crop is performed before the optical effects. */
object FilmPresentation {
    fun crop(image: Bitmap, body: CameraBody): Bitmap {
        val rect = body.crop(image.width, image.height)
        if (rect.width == image.width && rect.height == image.height) return image
        return Bitmap.createBitmap(image, rect.left, rect.top, rect.width, rect.height)
    }

    fun render(
        image: Bitmap,
        dateStamp: Boolean,
        capturedAtMillis: Long = System.currentTimeMillis()
    ): Bitmap {
        if (!dateStamp) return image
        val stamped = if (image.isMutable) image else image.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(stamped)
        val base = min(stamped.width, stamped.height).toFloat()
        val typeSize = (base * 0.028f).coerceAtLeast(15f)
        val margin = (base * 0.039f).coerceAtLeast(20f)
        val date = SimpleDateFormat("yy  MM  dd", Locale.US).format(Date(capturedAtMillis))
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 60, 17, 0)
            textSize = typeSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 171, 83)
            textSize = typeSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val x = stamped.width - margin - text.measureText(date)
        val y = stamped.height - margin
        canvas.drawText(date, x + typeSize * 0.035f, y + typeSize * 0.04f, shadow)
        canvas.drawText(date, x, y, text)
        return stamped
    }
}
