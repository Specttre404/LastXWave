package com.specttre404.lastxwave.util

import kotlin.coroutines.cancellation.CancellationException

/**
 * Executes the given [block] and returns a [Result], but automatically re-throws
 * any [CancellationException] so coroutine cancellation is never silently swallowed.
 *
 * @param block The lambda block to execute safely.
 */
inline fun <R> runCatchingCancellable(block: () -> R): Result<R> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
}
