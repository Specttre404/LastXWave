package com.lastwave.app.util

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build

/**
 * Zero-tracker local ApplicationExitInfo diagnostics exporter.
 * Reads local OS process exit/ANR/OOM telemetry on Android 11+ with zero Sentry/cloud SDKs.
 */
object LocalCrashDiagnostics {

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
