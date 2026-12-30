package com.margelo.nitro.nitroplayer.media

import android.content.Context
import android.content.Intent
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaButtonReceiver

/**
 * Takes a play button pressed while the player isn't running, and shows the app to those that look for music players
 * by this receiver. Android kills an app whose service starts this way and then plays nothing, so the press is
 * ignored unless there is something to resume.
 */
@UnstableApi
class NitroPlayerMediaButtonReceiver : MediaButtonReceiver() {
    override fun shouldStartForegroundService(
        context: Context,
        intent: Intent,
    ): Boolean = NitroPlayerMediaBrowserService.hasTrackToResume(context)
}
