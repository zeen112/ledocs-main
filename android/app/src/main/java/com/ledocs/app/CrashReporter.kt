package com.ledocs.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

object CrashReporter {
    private const val FILE = "last-crash.txt"

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val report = buildString {
                    append(throwable.javaClass.name).append(": ").append(throwable.message).append('\n')
                    append("Thread: ").append(thread.name).append("\n\n")
                    append(sw.toString())
                }.take(30000)
                File(context.filesDir, FILE).writeText(report)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun takeReport(context: Context): String? {
        val f = File(context.filesDir, FILE)
        if (!f.exists()) return null
        val report = runCatching { f.readText() }.getOrNull()
        f.delete()
        return report
    }

    fun copy(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("LeDocs crash", text))
    }
}
