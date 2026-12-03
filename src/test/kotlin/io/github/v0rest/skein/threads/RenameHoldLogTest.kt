package io.github.v0rest.skein.threads

import io.github.v0rest.skein.threads.RenameGate.Hold
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What idea.log gets of the renames waiting for Claude Code: one line per session when what holds it back changes, once
 * that has lasted a while, so the second of "input" between an Enter and the turn it starts writes nothing.
 */
class RenameHoldLogTest {
    private val log = RenameHoldLog(settleMillis = 5_000)

    @Test
    fun aHoldIsToldOnceItLasted() {
        assertEquals(emptyMap<String, Hold>(), log.look(mapOf("s1" to Hold.BUSY), now = 0))
        assertEquals(emptyMap<String, Hold>(), log.look(mapOf("s1" to Hold.BUSY), now = 4_999))
        assertEquals(mapOf("s1" to Hold.BUSY), log.look(mapOf("s1" to Hold.BUSY), now = 5_000))
        assertEquals("told once", emptyMap<String, Hold>(), log.look(mapOf("s1" to Hold.BUSY), now = 60_000))
    }

    @Test
    fun aShortChangeTellsNothing() {
        log.look(mapOf("s1" to Hold.BUSY), now = 0)
        log.look(mapOf("s1" to Hold.BUSY), now = 5_000)
        assertEquals(emptyMap<String, Hold>(), log.look(mapOf("s1" to Hold.INPUT), now = 6_000))
        assertEquals(emptyMap<String, Hold>(), log.look(mapOf("s1" to Hold.BUSY), now = 7_000))
        assertEquals("back to what was told", emptyMap<String, Hold>(), log.look(mapOf("s1" to Hold.BUSY), now = 20_000))
    }

    @Test
    fun aLastingChangeIsToldAgain() {
        log.look(mapOf("s1" to Hold.BUSY), now = 0)
        log.look(mapOf("s1" to Hold.BUSY), now = 5_000)
        log.look(mapOf("s1" to Hold.INPUT), now = 6_000)
        assertEquals(mapOf("s1" to Hold.INPUT), log.look(mapOf("s1" to Hold.INPUT), now = 11_000))
    }

    /** A rename that went, or stopped waiting, is forgotten: one waiting again later is told again. */
    @Test
    fun aSessionThatStoppedWaitingIsForgotten() {
        log.look(mapOf("s1" to Hold.BUSY, "s2" to Hold.VIM_MODE), now = 0)
        assertEquals(mapOf("s1" to Hold.BUSY, "s2" to Hold.VIM_MODE), log.look(mapOf("s1" to Hold.BUSY, "s2" to Hold.VIM_MODE), now = 5_000))
        assertEquals(emptyMap<String, Hold>(), log.look(mapOf("s2" to Hold.VIM_MODE), now = 6_000))
        log.look(mapOf("s1" to Hold.BUSY, "s2" to Hold.VIM_MODE), now = 7_000)
        assertEquals(mapOf("s1" to Hold.BUSY), log.look(mapOf("s1" to Hold.BUSY, "s2" to Hold.VIM_MODE), now = 12_000))
    }
}
