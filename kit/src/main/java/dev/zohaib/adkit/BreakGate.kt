package dev.zohaib.adkit

enum class Outcome { DISMISSED, FAILED, INACTIVE, COOLDOWN, NOT_READY, EXPIRED }

internal class BreakGate(private val cooldownMs: Long, private val maxAgeMs: Long = MAX_AGE) {
    init { require(cooldownMs >= 0 && maxAgeMs > 0) }

    private var lastShown: Long? = null
    private var lastKey: String? = null
    private var pending: ((Outcome) -> Unit)? = null
    private var generation = 0L
    val busy get() = pending != null

    fun begin(key: String, now: Long, active: Boolean, loadedAt: Long?,
              callback: (Outcome) -> Unit): Long? {
        require(key.isNotBlank())
        if (busy || lastKey == key) return null
        lastKey = key
        val shown = lastShown
        val skip = when {
            !active -> Outcome.INACTIVE
            shown != null && now - shown < cooldownMs -> Outcome.COOLDOWN
            loadedAt == null -> Outcome.NOT_READY
            now - loadedAt >= maxAgeMs -> Outcome.EXPIRED
            else -> null
        }
        if (skip != null) {
            callback(skip)
            return null
        }
        pending = callback
        return ++generation
    }

    fun finish(token: Long, result: Outcome, now: Long) {
        if (token != generation) return
        val callback = pending ?: return
        pending = null
        if (result == Outcome.DISMISSED) lastShown = now
        callback(result)
    }

    fun clear() { pending = null }

    companion object { const val MAX_AGE = 55 * 60_000L }
}
