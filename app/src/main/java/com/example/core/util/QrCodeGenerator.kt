package com.example.core.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONObject

/**
 * Generates real, scannable square QR codes offline using ZXing Core.
 * Receipt QR payloads intentionally exclude sensitive PII (no NID/passwords).
 */
object QrCodeGenerator {

    fun buildReceiptQrPayload(
        shopCode: String,
        shopName: String,
        receiptNumber: String,
        dateIso: String,
        type: String,
        totalPaisa: Long,
        paidPaisa: Long,
        duePaisa: Long,
        status: String
    ): String {
        return JSONObject().apply {
            put("app", "SmartHisabBD")
            put("shop", shopName.take(40))
            put("code", shopCode)
            put("rec", receiptNumber)
            put("type", type)
            put("date", dateIso)
            put("total", MoneyUtil.formatBdt(totalPaisa, false, "BDT ", showDecimals = true))
            put("paid", MoneyUtil.formatBdt(paidPaisa, false, "BDT ", showDecimals = true))
            put("due", MoneyUtil.formatBdt(duePaisa, false, "BDT ", showDecimals = true))
            put("status", status)
        }.toString()
    }

    fun generateSquareBitmap(
        content: String,
        sizePx: Int = 360,
        darkColor: Int = Color.rgb(16, 36, 28),
        lightColor: Int = Color.WHITE
    ): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val rowOffset = y * w
                for (x in 0 until w) {
                    pixels[rowOffset + x] = if (matrix.get(x, y)) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        }.getOrNull()
    }
}
