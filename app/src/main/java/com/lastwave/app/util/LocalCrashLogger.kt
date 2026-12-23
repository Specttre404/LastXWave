package com.lastwave.app.util

import android.content.Context
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LocalCrashLogger {
    private const val TAG = "LocalCrashLogger"
    private const val CRASH_FILE_NAME = "last_crash.txt"

    fun install(context: Context) {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                writeCrashLog(context, thread, throwable)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun writeCrashLog(context: Context, thread: Thread, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stackTrace = sw.toString()

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val rawLogContent = """
            === LASTXWAVE FATAL CRASH LOG ===
            Time: $timestamp
            Thread: ${thread.name}
            Exception: ${throwable.javaClass.name}: ${throwable.message}
            
            Stack Trace:
            $stackTrace
            =================================
        """.trimIndent()
        val logContent = PrivacyAndAdShield.redactSensitiveData(rawLogContent)

        val file = getCrashLogFile(context)
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(logContent)
            Log.e(TAG, "Fatal crash captured to ${file.absolutePath}")
        }
    }

    fun getCrashLogFile(context: Context): File {
        val extDir = context.getExternalFilesDir(null)
        return if (extDir != null) File(extDir, CRASH_FILE_NAME) else File(context.filesDir, CRASH_FILE_NAME)
    }

    fun readCrashLog(context: Context): String? {
        val file = getCrashLogFile(context)
        return if (file.exists() && file.length() > 0) {
            runCatching { file.readText() }.getOrNull()
        } else null
    }

    fun clearCrashLog(context: Context): Boolean {
        val file = getCrashLogFile(context)
        return if (file.exists()) runCatching { file.delete() }.getOrDefault(false) else true
    }
}
