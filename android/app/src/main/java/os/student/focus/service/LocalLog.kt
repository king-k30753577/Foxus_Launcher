package os.student.focus.service

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LocalLog {
    fun e(context: Context, tag: String, message: String, error: Throwable? = null) {
        runCatching {
            val dir = File(context.filesDir, "logs").apply { mkdirs() }
            val file = File(dir, "error.log")
            if (file.length() > 512_000) {
                file.writeText("")
            }
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val stack = error?.stackTraceToString()?.lineSequence()?.take(8)?.joinToString(" | ").orEmpty()
            file.appendText("$stamp $tag $message $stack\n")
        }
    }
}
