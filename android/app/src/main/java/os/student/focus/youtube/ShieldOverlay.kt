package os.student.focus.youtube

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import os.student.focus.data.ShieldConfig
import java.io.File

class ShieldView(context: Context) : View(context) {
    var config: ShieldConfig = ShieldConfig()
    var headline: String = "Covered"
    var detail: String = "This YouTube surface is not on your study list."

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E8E4DC")
        textAlign = Paint.Align.CENTER
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C8C2B6")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = if (config.rounded) 28f else 0f
        val rect = RectF(0f, 0f, w, h)
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        val custom = File(context.filesDir, "shield.png")
        if (config.style == "CUSTOM" && custom.exists()) {
            val bmp = BitmapFactory.decodeFile(custom.absolutePath)
            if (bmp != null) {
                canvas.drawBitmap(bmp, null, rect, null)
                canvas.restore()
                return
            }
        }
        fill.color = when (config.style) {
            "MONO" -> Color.parseColor("#111111")
            "STUDY" -> Color.parseColor("#243028")
            "SHIELD" -> Color.parseColor("#1A2330")
            "NOTE" -> Color.parseColor("#3A3126")
            "GEOMETRIC" -> Color.parseColor("#1E1C24")
            "EDUCATIONAL" -> Color.parseColor("#1C2420")
            else -> Color.parseColor("#1A1C1E")
        }
        canvas.drawRect(rect, fill)
        if (config.style == "GEOMETRIC" || config.style == "NOTE") {
            line.color = Color.parseColor("#8A8175")
            canvas.drawCircle(w * 0.2f, h * 0.3f, h * 0.18f, line)
            canvas.drawLine(w * 0.45f, h * 0.2f, w * 0.85f, h * 0.75f, line)
            canvas.drawRect(w * 0.55f, h * 0.15f, w * 0.9f, h * 0.45f, line)
        }
        ink.textSize = (h * 0.12f).coerceIn(28f, 64f)
        canvas.drawText(label(), w / 2f, h * 0.48f, ink)
        ink.textSize = (h * 0.055f).coerceIn(16f, 32f)
        canvas.drawText(detail.take(72), w / 2f, h * 0.62f, ink)
        canvas.restore()
    }

    private fun label() = when (config.style) {
        "STUDY" -> "Back to study"
        "SHIELD" -> "Focus shield"
        "MONO" -> "Hidden"
        "NOTE" -> "Not now"
        "GEOMETRIC" -> "Covered"
        "EDUCATIONAL" -> "Study list only"
        else -> headline
    }
}
