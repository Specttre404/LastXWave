package com.specttre404.lastxwave.data.local

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure scheduler & pruning helpers for weekly local JSON library backups
 * stored under `Documents/LastXWave/Backups/lastxwave-auto-YYYYMMDD.json`.
 */
object AutoBackupScheduler {

    const val WEEKLY_BACKUP_INTERVAL_MS = 7L * 24L * 60L * 60L * 1_000L
    const val DEFAULT_RETENTION_COUNT = 5

    fun isBackupDue(
        nowMs: Long,
        lastBackupMs: Long,
        intervalMs: Long = WEEKLY_BACKUP_INTERVAL_MS,
    ): Boolean {
        if (lastBackupMs <= 0L) return true
        return (nowMs - lastBackupMs) >= intervalMs.coerceAtLeast(1L)
    }

    /**
     * Given backup filenames sorted oldest-first, returns the oldest entries
     * exceeding [maxKeep] that should be pruned safely.
     */
    fun selectBackupsToPrune(
        filesByOldestFirst: List<String>,
        maxKeep: Int = DEFAULT_RETENTION_COUNT,
    ): List<String> {
        val safeKeep = maxKeep.coerceAtLeast(1)
        val overflow = filesByOldestFirst.size - safeKeep
        return if (overflow > 0) filesByOldestFirst.take(overflow) else emptyList()
    }

    suspend fun writeLocalAutoBackup(
        context: Context,
        payloadJson: String,
        maxKeep: Int = DEFAULT_RETENTION_COUNT,
        nowMs: Long = System.currentTimeMillis(),
        passphrase: CharArray? = null,
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val primaryDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                "LastXWave/Backups",
            )
            val targetDir = if (primaryDir.exists() || primaryDir.mkdirs()) {
                primaryDir
            } else {
                File(context.noBackupFilesDir, "backups").apply { mkdirs() }
            }
            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(nowMs))
            val useEncrypted = passphrase != null && com.specttre404.lastxwave.security.EncryptedBackupVault.isValidPassphrase(passphrase)
            val outFile = if (useEncrypted) {
                File(targetDir, "lastxwave-auto-$stamp.lxw").also {
                    it.writeBytes(com.specttre404.lastxwave.security.EncryptedBackupVault.encryptPayload(payloadJson, passphrase!!))
                }
            } else {
                File(targetDir, "lastxwave-auto-$stamp.json").also {
                    it.writeText(payloadJson, Charsets.UTF_8)
                }
            }

            val allBackups = targetDir.listFiles { f ->
                f.isFile && f.name.startsWith("lastxwave-auto-") && (f.name.endsWith(".json") || f.name.endsWith(".lxw"))
            }?.sortedBy { it.name }.orEmpty()

            val toPrune = selectBackupsToPrune(allBackups.map { it.name }, maxKeep)
            toPrune.forEach { oldName ->
                val _ = runCatching { File(targetDir, oldName).delete() }
            }
            outFile
        }.getOrNull()
    }
}
