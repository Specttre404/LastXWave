package com.specttre404.lastxwave.security

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Protected vault surfaces gated by Android 15+ native BiometricPrompt / Device Credential.
 * Zero extra dependencies (uses platform android.hardware.biometrics APIs only).
 */
enum class VaultLockScope(val id: String, val label: String) {
    APP_LAUNCH("app_launch", "App Launch Gate"),
    PRIVATE_CRATES("private_crates", "Pinned Vault Crates"),
    API_KEYS("api_keys", "API Keys & Tokens"),
}

object VaultBiometricLock {

    const val DEFAULT_RELOCK_GRACE_MS = 60_000L
    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    private val lastUnlockedMsByScope = ConcurrentHashMap<VaultLockScope, Long>()
    private val _unlockedScopes = MutableStateFlow<Set<VaultLockScope>>(emptySet())
    val unlockedScopes: StateFlow<Set<VaultLockScope>> = _unlockedScopes.asStateFlow()

    /**
     * Pure lock decision helper used by runtime gates and unit tests.
     */
    fun shouldRequireUnlock(
        enabledScopes: Set<VaultLockScope>,
        target: VaultLockScope,
        isSessionUnlocked: Boolean,
        nowMs: Long,
        lastUnlockedMs: Long,
        relockGraceMs: Long = DEFAULT_RELOCK_GRACE_MS,
    ): Boolean {
        if (target !in enabledScopes) return false
        if (!isSessionUnlocked) return true
        if (lastUnlockedMs <= 0L) return true
        return (nowMs - lastUnlockedMs) >= relockGraceMs
    }

    fun isScopeUnlocked(
        scope: VaultLockScope,
        enabledScopes: Set<VaultLockScope>,
        nowMs: Long = System.currentTimeMillis(),
        relockGraceMs: Long = DEFAULT_RELOCK_GRACE_MS,
    ): Boolean {
        val last = lastUnlockedMsByScope[scope] ?: 0L
        return !shouldRequireUnlock(
            enabledScopes = enabledScopes,
            target = scope,
            isSessionUnlocked = scope in _unlockedScopes.value,
            nowMs = nowMs,
            lastUnlockedMs = last,
            relockGraceMs = relockGraceMs,
        )
    }

    fun markUnlocked(scope: VaultLockScope, nowMs: Long = System.currentTimeMillis()) {
        lastUnlockedMsByScope[scope] = nowMs
        _unlockedScopes.value = _unlockedScopes.value + scope
    }

    fun lockAll() {
        _unlockedScopes.value = emptySet()
        lastUnlockedMsByScope.clear()
    }

    fun lockScope(scope: VaultLockScope) {
        _unlockedScopes.value = _unlockedScopes.value - scope
        lastUnlockedMsByScope.remove(scope)
    }

    fun canUseDeviceLock(context: Context): Boolean {
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        return manager.canAuthenticate(ALLOWED_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: Activity,
        scope: VaultLockScope? = null,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!canUseDeviceLock(activity)) {
            onError("No fingerprint, face, or screen lock set on this rig — set one in OS Settings first.")
            return
        }
        runCatching {
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
                .build()

            val signal = CancellationSignal()
            prompt.authenticate(
                signal,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        if (scope != null) markUnlocked(scope)
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onError(errString?.toString()?.takeIf { it.isNotBlank() } ?: "Vault check canceled")
                    }

                    override fun onAuthenticationFailed() {
                        onError("Face/print missed — run it back")
                    }
                },
            )
        }.onFailure { err ->
            onError(err.message ?: "Biometric prompt unavailable on this rig")
        }
    }
}
