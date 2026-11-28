package com.switch520.gamespider.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

object QrCodeHelper {

    fun generateQrBitmap(content: String, sizePx: Int = 640): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadOrGenerateQrBitmap(
        client: OkHttpClient,
        targetUrl: String?,
        qrImageUrl: String?,
        sizePx: Int = 720
    ): Bitmap? = withContext(Dispatchers.Default) {
        if (!targetUrl.isNullOrBlank()) {
            generateQrBitmap(targetUrl, sizePx)?.let { return@withContext it }
        }
        if (!qrImageUrl.isNullOrBlank()) {
            return@withContext withContext(Dispatchers.IO) {
                try {
                    val req = Request.Builder().url(qrImageUrl).build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        resp.body?.bytes()?.let { bytes ->
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
        null
    }

    /**
     * Wraps the QR code with generous white quiet-zone padding and an optional label
     * so netdisk apps scan it reliably from the system photo gallery.
     */
    fun buildShareableCardBitmap(
        qrBitmap: Bitmap,
        providerTitle: String,
        extractCode: String?
    ): Bitmap {
        val qrSize = 720
        val horizontalPad = 72
        val topPad = 72
        val bottomTextArea = if (!extractCode.isNullOrBlank()) 136 else 92
        val totalWidth = qrSize + horizontalPad * 2
        val totalHeight = topPad + qrSize + bottomTextArea

        val output = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)

        val scaledQr = if (qrBitmap.width == qrSize && qrBitmap.height == qrSize) {
            qrBitmap
        } else {
            Bitmap.createScaledBitmap(qrBitmap, qrSize, qrSize, false)
        }
        canvas.drawBitmap(scaledQr, horizontalPad.toFloat(), topPad.toFloat(), null)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18181B")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val centerX = totalWidth / 2f
        canvas.drawText(providerTitle, centerX, (topPad + qrSize + 48).toFloat(), titlePaint)

        if (!extractCode.isNullOrBlank()) {
            val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B45309")
                textSize = 30f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("提取码: $extractCode", centerX, (topPad + qrSize + 96).toFloat(), codePaint)
        }
        return output
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = fileNamePrefix
                .replace(Regex("""[^\w\u4e00-\u9fa5-]+"""), "_")
                .trim('_')
                .take(40)
                .ifBlank { "switch520_qr" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.png"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Switch520")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("无法创建相册图片文件")

            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IOException("保存二维码图片失败")
                    }
                } ?: throw IOException("无法写入相册")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        }
    }
}
