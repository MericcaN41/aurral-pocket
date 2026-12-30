package com.margelo.nitro.nitroplayer.media

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.margelo.nitro.nitroplayer.core.song
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** When a play button may start the player: Android kills the app if it starts and then plays nothing. */
@RunWith(RobolectricTestRunner::class)
class ResumeTrackTest {
    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun nothingPlayedYetLeavesNothingToResume() {
        NitroPlayerMediaBrowserService.setResumptionSupported(app, true)

        assertFalse(NitroPlayerMediaBrowserService.hasTrackToResume(app))
    }

    @Test
    fun theLastSongCanBeResumed() {
        NitroPlayerMediaBrowserService.setResumptionSupported(app, true)
        NitroPlayerMediaBrowserService.rememberRecentTrack(app, "pl:1", song("1"))

        assertTrue(NitroPlayerMediaBrowserService.hasTrackToResume(app))
    }

    @Test
    fun anAppThatDoesntResumeNeverStarts() {
        NitroPlayerMediaBrowserService.setResumptionSupported(app, false)
        NitroPlayerMediaBrowserService.rememberRecentTrack(app, "pl:1", song("1"))

        assertFalse(NitroPlayerMediaBrowserService.hasTrackToResume(app))
    }
}
