package io.github.v0rest.skein.threads

import io.github.v0rest.skein.threads.RenameGate.Hold

/**
 * Which holds of the renames waiting for Claude Code ([RenameGate.Hold]) go to idea.log, by session: one line when what
 * holds a rename back changes, once the new hold has lasted [settleMillis], so the second of [Hold.INPUT] between an
 * Enter and the turn it starts, or a turn of a few seconds, writes nothing. A session that stops waiting is forgotten, so
 * a rename waiting again later is told again. Not thread-safe: one caller, on one thread.
 */
class RenameHoldLog(private val settleMillis: Long = SETTLE_MILLIS) {
    /** Each session's hold on the last look and since when it has held. */
    private val seen = HashMap<String, Pair<Hold, Long>>()

    /** The hold last told for each session. */
    private val told = HashMap<String, Hold>()

    /** Takes the [holds] of this look, by session, at [now]; returns the ones to tell now. */
    fun look(holds: Map<String, Hold>, now: Long): Map<String, Hold> {
        seen.keys.retainAll(holds.keys)
        told.keys.retainAll(holds.keys)
        val tell = LinkedHashMap<String, Hold>()
        for ((session, hold) in holds) {
            val since = seen[session]?.takeIf { it.first == hold }?.second ?: now
            seen[session] = hold to since
            if (told[session] != hold && now - since >= settleMillis) {
                told[session] = hold
                tell[session] = hold
            }
        }
        return tell
    }

    companion object {
        /** Longer than a turn's start after an Enter and the guard's pause after the last key ([io.github.v0rest.skein.terminal.DraftGuard]). */
        const val SETTLE_MILLIS = 10_000L
    }
}
