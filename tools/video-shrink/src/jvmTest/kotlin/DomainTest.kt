import com.sarthakhp.pockettools.videoshrink.domain.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

private fun video(
    id: Long = 1,
    name: String = "VID.mp4",
    size: Long = 500_000_000,
    fps: Float = 60f,
    path: String = "/sdcard/DCIM/Camera/$name",
) = Video(id, path, name, size, 60_000, 2160, 3840, 1_700_000_000_000, 1_700_000_000, fps)

class ReconcileTest {
    private fun seen(original: Original, staged: Boolean = true, free: Boolean = true, ours: Boolean = false) =
        Observation(original, staged, free, ours)

    @Test fun waitsWhileOriginalIsThere() =
        assertEquals(Step.Wait, nextStep(JobState.READY, seen(Original.UNCHANGED, free = false)))

    @Test fun placesOnceTrashed() = assertEquals(Step.Place, nextStep(JobState.READY, seen(Original.TRASHED)))

    @Test fun neverOverwrites() =
        assertEquals(Step.Ask(Question.NAME_TAKEN), nextStep(JobState.READY, seen(Original.TRASHED, free = false)))

    @Test fun asksWhenGoneWithoutTrace() =
        assertEquals(Step.Ask(Question.ORIGINAL_MISSING), nextStep(JobState.READY, seen(Original.MISSING)))

    @Test fun asksWhenMoved() =
        assertEquals(Step.Ask(Question.ORIGINAL_MOVED), nextStep(JobState.READY, seen(Original.MOVED)))

    @Test fun encodesAgainWhenOriginalChanged() =
        assertEquals(Step.Requeue, nextStep(JobState.READY, seen(Original.CHANGED, free = false)))

    // A crash at each point of placing.
    @Test fun crashBeforeMovePlacesAgain() =
        assertEquals(Step.Place, nextStep(JobState.PLACING, seen(Original.MISSING)))

    @Test fun crashAfterMoveFinishes() = assertEquals(
        Step.Finish,
        nextStep(JobState.PLACING, seen(Original.TRASHED, staged = false, free = false, ours = true)),
    )

    @Test fun lostStagedFileIsReported() {
        val step = nextStep(JobState.READY, seen(Original.TRASHED, staged = false))
        assertNotNull(step as? Step.Fail)
    }
}

class DiscardTest {
    @Test fun keepsTheCopyOnceTheOriginalIsGone() {
        assertEquals(false, mayDiscard(JobState.READY, Original.TRASHED))
        assertEquals(false, mayDiscard(JobState.NEEDS_ANSWER, Original.MISSING))
        assertEquals(false, mayDiscard(JobState.PLACING, Original.UNCHANGED))
        assertEquals(true, mayDiscard(JobState.READY, Original.UNCHANGED))
        assertEquals(true, mayDiscard(JobState.ENCODING, Original.MISSING))
    }
}

class MatchingTest {
    @Test fun readsEmbeddedId() = assertEquals(
        42L,
        mediaIdIn("content://com.google.android.apps.photos.contentprovider/0/2/content://media/external/video/media/42/ORIGINAL"),
    )

    @Test fun wrongSizeIdFallsBackToName() {
        val videos = listOf(video(id = 1, size = 1), video(id = 2, size = 500_000_000))
        assertEquals(listOf(2L), match(SharedHint(1, "VID.mp4", 500_000_000), videos).map { it.mediaId })
    }

    @Test fun cloudOnlyMatchesNothing() =
        assertEquals(emptyList(), match(SharedHint(name = "VID.mp4", sizeBytes = 7), listOf(video())))

    @Test fun duplicatesAreAllReturned() {
        val videos = listOf(video(id = 1), video(id = 2, path = "/sdcard/Random/VID.mp4"))
        assertEquals(2, match(SharedHint(name = "VID.mp4", sizeBytes = 500_000_000), videos).size)
    }
}

class RulesTest {
    @Test fun neverUpscales() =
        assertEquals(720, Preset.Balanced.outputShortSide(video().copy(width = 720, height = 1280)))

    @Test fun thirtyFpsGetsLowerBitrate() = assertEquals(5_600_000, Preset.Balanced.bitrateFor(video(fps = 30f)))

    @Test fun refusesSlowMotion() {
        assertNotNull(refusal(video(fps = 120f)))
    }

    @Test fun suggestionsSkipSmallSavingsAndDoneFiles() {
        val big = video(id = 1, name = "a.mp4", size = 900_000_000)
        val lean = video(id = 2, name = "b.mp4", size = 82_000_000)
        val done = video(id = 3, name = "c.mp4")
        assertEquals(listOf(big), suggestions(listOf(lean, done, big), setOf(done.path)))
    }

    @Test fun formatsSizes() {
        assertEquals("1.1 GB", formatSize(1_100_000_000))
        assertEquals("24 MB", formatSize(24_768_743))
    }
}
