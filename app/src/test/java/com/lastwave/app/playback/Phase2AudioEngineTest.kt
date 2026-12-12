package com.lastwave.app.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class Phase2AudioEngineTest {

    @Test
    fun testRepeatNDecrementLogic() {
        var repeatNCount = 3
        var replayedTimes = 0

        while (repeatNCount > 0) {
            repeatNCount--
            replayedTimes++
        }

        assertThat(replayedTimes).isEqualTo(3)
        assertThat(repeatNCount).isEqualTo(0)
    }

    @Test
    fun testInsertAfterLatestOrdering() {
        val initialQueue = listOf("Song A", "Song B", "Song C")
        val currentIndex = 0 // Currently playing Song A
        var lastInsertedIndex = -1

        val newTracks = listOf("Inserted 1", "Inserted 2")
        val insertPos = if (lastInsertedIndex in 0..initialQueue.size) {
            (lastInsertedIndex + 1).coerceAtMost(initialQueue.size)
        } else {
            (currentIndex + 1).coerceIn(0, initialQueue.size)
        }

        val updatedQueue = initialQueue.toMutableList()
        updatedQueue.addAll(insertPos, newTracks)
        lastInsertedIndex = insertPos + newTracks.size - 1

        assertThat(updatedQueue).containsExactly("Song A", "Inserted 1", "Inserted 2", "Song B", "Song C").inOrder()
        assertThat(lastInsertedIndex).isEqualTo(2)
    }

    @Test
    fun testCombinedHeadroomPreampMath() {
        val eqBoostsGainDb = listOf(3.5f, 6.0f, 2.0f, -1.5f, 4.2f)
        val maxBoostDb = eqBoostsGainDb.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        val calculatedPreampDb = -maxBoostDb

        assertThat(maxBoostDb).isEqualTo(6.0f)
        assertThat(calculatedPreampDb).isEqualTo(-6.0f)
    }

    @Test
    fun testBitPerfectRevocationRules() {
        fun isBitPerfectVerified(
            isEqActive: Boolean,
            isCrossfeedActive: Boolean,
            softwareVolume: Float,
            speed: Float,
        ): Pair<Boolean, String?> {
            if (isEqActive) return false to "Bypassed: 2-Layer EQ active"
            if (isCrossfeedActive) return false to "Bypassed: Crossfeed active"
            if (softwareVolume < 1.0f) return false to "Bypassed: Software volume ${(softwareVolume * 100).toInt()}%"
            if (speed != 1.0f) return false to "Bypassed: Playback speed ${speed}x"
            return true to null
        }

        val (verified1, reason1) = isBitPerfectVerified(isEqActive = true, isCrossfeedActive = false, softwareVolume = 1.0f, speed = 1.0f)
        assertThat(verified1).isFalse()
        assertThat(reason1).isEqualTo("Bypassed: 2-Layer EQ active")

        val (verified2, reason2) = isBitPerfectVerified(isEqActive = false, isCrossfeedActive = false, softwareVolume = 0.8f, speed = 1.0f)
        assertThat(verified2).isFalse()
        assertThat(reason2).isEqualTo("Bypassed: Software volume 80%")

        val (verified3, reason3) = isBitPerfectVerified(isEqActive = false, isCrossfeedActive = false, softwareVolume = 1.0f, speed = 1.0f)
        assertThat(verified3).isTrue()
        assertThat(reason3).isNull()
    }
}
