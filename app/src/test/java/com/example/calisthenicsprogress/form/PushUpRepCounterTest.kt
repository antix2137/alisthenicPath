package com.example.calisthenicsprogress.form

import org.junit.Assert.assertEquals
import org.junit.Test

class PushUpRepCounterTest {
    private fun point(x: Float, y: Float, confidence: Float = 1f) =
        PosePoint(x, y, confidence)

    private fun frame(timestamp: Long, elbow: PosePoint) = PoseFrame(
        points = mapOf(
            Joint.LEFT_SHOULDER to point(0.2f, 0.3f),
            Joint.LEFT_ELBOW to elbow,
            Joint.LEFT_WRIST to point(0.6f, 0.3f)
        ),
        timestampMs = timestamp
    )

    @Test
    fun countsOnlyCompleteBottomToTopTransitions() {
        val counter = PushUpRepCounter()
        counter.update(frame(0, point(0.4f, 0.3f))) // extended
        assertEquals(0, counter.repetitions)
        counter.update(frame(500, point(0.4f, 0.5f))) // bent
        assertEquals(0, counter.repetitions)
        counter.update(frame(1000, point(0.4f, 0.3f))) // extended again
        assertEquals(1, counter.repetitions)
    }

    @Test
    fun ignoresLowConfidenceFrames() {
        val counter = PushUpRepCounter()
        counter.update(frame(0, point(0.4f, 0.5f)))
        counter.update(frame(500, point(0.4f, 0.3f, 0.2f)))
        assertEquals(0, counter.repetitions)
    }

    @Test
    fun doesNotCountRepeatedTopFramesWithoutAnotherBottomPhase() {
        val counter = PushUpRepCounter()
        counter.update(frame(0, point(0.4f, 0.5f)))
        counter.update(frame(500, point(0.4f, 0.3f)))
        counter.update(frame(1000, point(0.4f, 0.3f)))
        assertEquals(1, counter.repetitions)
    }
}
