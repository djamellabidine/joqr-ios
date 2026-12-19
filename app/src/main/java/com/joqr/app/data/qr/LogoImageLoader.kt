// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.joqr.app.R
import com.joqr.app.domain.model.LogoStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

fun persistLogoUri(context: Context, sourceUri: Uri): Uri {
    return runCatching {
        val dir = File(context.filesDir, "logos").apply { mkdirs() }
        val target = File(dir, "logo_${System.currentTimeMillis()}.img")
        val copied = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
            target.length() > 0L
        } ?: false
        if (copied) Uri.fromFile(target) else sourceUri
    }.getOrDefault(sourceUri)
}

data class LogoPreset(val id: String, val label: String, val drawableRes: Int, val tint: Int)

object LogoPresets {
    val all = listOf(
        LogoPreset("link", "Link", R.drawable.ic_preset_link, 0xFF2563EB.toInt()),
        LogoPreset("share", "Social", R.drawable.ic_preset_share, 0xFF7C3AED.toInt()),
        LogoPreset("wifi", "Wi-Fi", R.drawable.ic_preset_wifi, 0xFF0891B2.toInt()),
        LogoPreset("mail", "Mail", R.drawable.ic_preset_mail, 0xFFDC2626.toInt()),
        LogoPreset("phone", "Phone", R.drawable.ic_preset_phone, 0xFF059669.toInt()),
        LogoPreset("pin", "Location", R.drawable.ic_preset_pin, 0xFFD97706.toInt()),
        LogoPreset("calendar", "Event", R.drawable.ic_preset_calendar, 0xFF4F46E5.toInt()),
        LogoPreset("person", "Contact", R.drawable.ic_preset_person, 0xFF0EA5E9.toInt()),
        LogoPreset("star", "Favorite", R.drawable.ic_preset_star, 0xFFDB2777.toInt()),
        LogoPreset("qr", "Brand", R.drawable.ic_preset_qr, 0xFF0F172A.toInt())
    )

    fun find(id: String?) = all.find { it.id == id }
}

@Singleton
class LogoImageLoader @Inject constructor(@ApplicationContext private val context: Context) {
    private val imageLoader = ImageLoader.Builder(context).crossfade(false).build()

    suspend fun load(logo: LogoStyle): Bitmap? {
        if (!logo.enabled) return null
        val preset = LogoPresets.find(logo.presetId)
        if (preset != null) return renderPreset(preset)
        val uri = logo.uri ?: return null
        val parsedUri = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val fromCoil = runCatching {
            val result = imageLoader.execute(
                ImageRequest.Builder(context)
                    .data(parsedUri)
                    .size(512, 512)
                    .allowHardware(false)
                    .build()
            )
            if (result is SuccessResult) {
                val drawable = result.drawable
                if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    val bmp = drawable.bitmap
                    if (bmp.config == Bitmap.Config.ARGB_8888) bmp
                    else bmp.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 512
                    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 512
                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    drawable.setBounds(0, 0, bitmap.width, bitmap.height)
                    drawable.draw(canvas)
                    bitmap
                }
            } else null
        }.getOrNull()
        if (fromCoil != null) return fromCoil

        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(parsedUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 1024) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inSampleSize = sample
            }
            context.contentResolver.openInputStream(parsedUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, opts)
            }
        }.getOrNull()
    }

    private fun renderPreset(preset: LogoPreset): Bitmap {
        val size = 320
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = preset.tint }
        canvas.drawRoundRect(RectF(4f, 4f, size - 4f, size - 4f), 72f, 72f, bgPaint)
        val drawable = ContextCompat.getDrawable(context, preset.drawableRes)?.mutate()
        drawable?.setTint(Color.WHITE)
        drawable?.setBounds(64, 64, size - 64, size - 64)
        drawable?.draw(canvas)
        return bitmap
    }
}
