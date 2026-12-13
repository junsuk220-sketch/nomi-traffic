package nomi.android.traffic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartAckSlotTest {

    @Test
    fun `not armed says nothing`() {
        assertFalse(StartAckSlot().take(1_000L))
    }

    @Test
    fun `armed says once before the first ladder cue`() {
        val slot = StartAckSlot()
        slot.arm(1_000L)
        assertTrue(slot.take(20_000L))
        assertFalse(slot.take(140_000L))
    }

    @Test
    fun `guidance end drops an armed slot`() {
        val slot = StartAckSlot()
        slot.arm(1_000L)
        slot.cancel()
        assertFalse(slot.take(20_000L))
    }

    @Test
    fun `re-arm inside one ride stays quiet`() {
        // 2026-12-04 왕십리: card swap re-armed, ack said again 41 s later.
        val slot = StartAckSlot()
        slot.arm(1_000L)
        assertTrue(slot.take(2_000L))
        slot.arm(30_000L)
        assertFalse(slot.take(43_000L))
    }

    @Test
    fun `next ride after the gap says it again`() {
        val slot = StartAckSlot()
        slot.arm(1_000L)
        assertTrue(slot.take(2_000L))
        val later = 2_000L + GuidanceStartAck.REPEAT_GAP_MS
        slot.arm(later)
        assertTrue(slot.take(later + 5_000L))
    }

    @Test
    fun `stale slot with no ladder cue is dropped`() {
        val slot = StartAckSlot()
        slot.arm(1_000L)
        assertFalse(slot.take(1_000L + GuidanceStartAck.PENDING_MS + 1))
    }
}
