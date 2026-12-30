import com.sarthakhp.pockettools.videoshrink.domain.Video
import com.sarthakhp.pockettools.videoshrink.ui.CustomUi
import com.sarthakhp.pockettools.videoshrink.ui.Dates
import com.sarthakhp.pockettools.videoshrink.ui.presetState
import kotlin.test.Test
import kotlin.test.assertEquals

class PresetStateTest {
    private fun custom(width: Int, height: Int) = presetState(
        Video(1, "/a/b.mp4", "b.mp4", 500_000_000, 60_000, width, height, 0, 0),
        "custom",
        CustomUi(1080, 8, listOf(2160, 1440, 1080, 720), listOf(8)),
        null,
        Dates { "" },
    ).custom!!

    @Test fun offersOnlySizesUpToTheVideosOwn() {
        assertEquals(listOf(2160, 1440, 1080, 720), custom(3840, 2160).sides)
        assertEquals(listOf(720), custom(1280, 720).sides)
        assertEquals(listOf(848, 720), custom(848, 1504).sides)
        assertEquals(listOf(480), custom(480, 854).sides)
    }

    @Test fun selectsASizeTheVideoHas() = assertEquals(720, custom(720, 1280).shortSide)
}
