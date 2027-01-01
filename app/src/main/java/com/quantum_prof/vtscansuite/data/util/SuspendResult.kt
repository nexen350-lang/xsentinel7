package com.quantum_prof.vtscansuite.data.util

import kotlinx.coroutines.CancellationException

/**
 * Like [runCatching], but never swallows [CancellationException] so coroutine
 * cancellation propagates cleanly across suspend boundaries.
 */
suspend inline fun <T> runCatchingCancellable(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}
