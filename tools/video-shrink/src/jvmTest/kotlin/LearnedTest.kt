import com.sarthakhp.pockettools.videoshrink.domain.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LearnedTest {
    private val video = Video(1, "/a.mp4", "a.mp4", 500_000_000, 60_000, 3840, 2160, 0, 0, 60f)
    private fun done(output: Double, tookMs: Long) = Job(
        "x", video, Preset.Balanced, JobState.DONE, 0,
        outputBytes = (estimateBytes(video, Preset.Balanced) * output).toLong(), encodeMs = tookMs,
    )

    @Test fun usesTheFormulaWithoutHistory() {
        assertEquals(estimateBytes(video, Preset.Balanced), Learned().bytes(video, Preset.Balanced))
        assertNull(Learned().millis(video, Preset.Balanced))
    }

    @Test fun followsTheMedianOfPastResults() {
        val learned = Learned(listOf(done(1.1, 10_000), done(1.2, 20_000), done(3.0, 90_000)))
        val expected = estimateBytes(video, Preset.Balanced) * 1.2
        assertEquals(expected / 1000, learned.bytes(video, Preset.Balanced) / 1000.0, 1.0)
        assertEquals(20_000L, learned.millis(video, Preset.Balanced))
        assertEquals(40_000L, learned.millis(video.copy(durationMs = 120_000), Preset.Balanced))
    }

    @Test fun timeLeftFollowsProgress() {
        assertEquals(30_000L, remainingMillis(10_000, 0.25f))
        assertNull(remainingMillis(10_000, 0.01f))
    }
}

class PreviewClipsTest {
    @Test fun takesStartMiddleAndEnd() =
        assertEquals(listOf(0L..2_000L, 29_000L..31_000L, 58_000L..60_000L), previewClips(60_000))

    @Test fun showsAShortVideoWhole() = assertEquals(listOf(0L..5_000L), previewClips(5_000))
}
