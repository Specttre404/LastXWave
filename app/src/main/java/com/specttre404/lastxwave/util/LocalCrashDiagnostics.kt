package com.specttre404.lastxwave.util

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Zero-tracker local crash logging and ApplicationExitInfo diagnostics exporter.
 * Intercepts uncaught exceptions, redacts secrets via PrivacyAndAdShield,
 * and reads local OS process exit/ANR/OOM telemetry on Android 11+ with zero cloud SDKs.
 */
object LocalCrashDiagnostics {

    private const val TAG = "LocalCrashDiagnostics"
    private const val CRASH_FILE_NAME = "last_crash.txt"

    fun install(context: Context) {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val _ = runCatching {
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
        val _ = runCatching {
            file.parentFile?.mkdirs()
            file.writeText(logContent)
            Log.e(TAG, "Fatal crash captured to ${file.absolutePath}")
        }
    }

    fun getCrashLogFile(context: Context): File =
        File(context.noBackupFilesDir, CRASH_FILE_NAME)

    fun readCrashLog(context: Context): String? {
        val file = getCrashLogFile(context)
        if (file.exists() && file.length() > 0) {
            return runCatching { file.readText() }.getOrNull()
        }
        val legacy = context.getExternalFilesDir(null)?.let { File(it, CRASH_FILE_NAME) }
        return if (legacy != null && legacy.exists() && legacy.length() > 0) {
            runCatching { legacy.readText() }.getOrNull()
        } else null
    }

    fun clearCrashLog(context: Context): Boolean {
        val file = getCrashLogFile(context)
        val legacy = context.getExternalFilesDir(null)?.let { File(it, CRASH_FILE_NAME) }
        val r1 = if (file.exists()) runCatching { file.delete() }.getOrDefault(false) else true
        val r2 = if (legacy != null && legacy.exists()) runCatching { legacy.delete() }.getOrDefault(false) else true
        return r1 && r2
    }

    fun generateSummary(context: Context): String {
        val sb = StringBuilder()
        sb.appendLine("=== LASTXWAVE LOCAL PROCESS EXIT TELEMETRY ===")
        sb.appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
        sb.appendLine("Package: ${context.packageName}")
        sb.appendLine()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val exits = am?.getHistoricalProcessExitReasons(context.packageName, 0, 10)
                if (exits.isNullOrEmpty()) {
                    sb.appendLine("No historical process exit events recorded by Android OS.")
                } else {
                    exits.forEachIndexed { idx, exitInfo ->
                        sb.appendLine("--- Event #${idx + 1} ---")
                        sb.appendLine("Reason: ${exitReasonString(exitInfo.reason)} (${exitInfo.reason})")
                        sb.appendLine("Timestamp: ${exitInfo.timestamp}")
                        sb.appendLine("Importance: ${exitInfo.importance}")
                        sb.appendLine("PSS Memory: ${exitInfo.pss / 1024} KB")
                        sb.appendLine("RSS Memory: ${exitInfo.rss / 1024} KB")
                        sb.appendLine("Description: ${exitInfo.description ?: "N/A"}")
                        sb.appendLine()
                    }
                }
            } catch (e: Exception) {
                sb.appendLine("Failed to query ApplicationExitInfo: ${e.localizedMessage ?: e.message}")
            }
        } else {
            sb.appendLine("ApplicationExitInfo requires Android 11+ (API 30+).")
        }

        return sb.toString()
    }

    private fun exitReasonString(reason: Int): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return "UNKNOWN"
        return when (reason) {
            ApplicationExitInfo.REASON_ANR -> "ANR (Application Not Responding)"
            ApplicationExitInfo.REASON_CRASH -> "Java/Kotlin Unhandled Crash"
            ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native C++ Crash / SIGSEGV"
            ApplicationExitInfo.REASON_EXIT_SELF -> "Normal Exit (Process Terminated Self)"
            ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "Initialization Failure"
            ApplicationExitInfo.REASON_LOW_MEMORY -> "LMK (Low Memory Killer)"
            ApplicationExitInfo.REASON_OTHER -> "System Other / Force Stop"
            ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "Permission Revoked"
            ApplicationExitInfo.REASON_SIGNALED -> "Terminated by OS Signal"
            ApplicationExitInfo.REASON_USER_REQUESTED -> "User Swiped / Force Stopped"
            ApplicationExitInfo.REASON_USER_STOPPED -> "User Account Switched"
            else -> "Exit Reason $reason"
        }
    }
}
