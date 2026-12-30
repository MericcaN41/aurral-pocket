package com.margelo.nitro.nitroplayer.media

import android.app.Application
import android.support.v4.media.session.PlaybackStateCompat
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.test.core.app.ApplicationProvider
import com.margelo.nitro.nitroplayer.core.FakeServerStreams
import com.margelo.nitro.nitroplayer.core.TrackPlayerCore
import com.margelo.nitro.nitroplayer.core.addSkipCommands
import com.margelo.nitro.nitroplayer.core.engineCore
import com.margelo.nitro.nitroplayer.core.fakeNetworkPlayer
import com.margelo.nitro.nitroplayer.core.forgetEngineStubs
import com.margelo.nitro.nitroplayer.core.rebuildQueueAndPlayFromIndex
import com.margelo.nitro.nitroplayer.core.runMainLooperUntilOrFail
import com.margelo.nitro.nitroplayer.core.song
import com.margelo.nitro.nitroplayer.playlist.PlaylistManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.robolectric.RobolectricTestRunner

/** Honda RoadSync skips only while the session's playback state offers the skip. */
@RunWith(RobolectricTestRunner::class)
class SkipCommandsTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private lateinit var player: ExoPlayer
    private lateinit var core: TrackPlayerCore
    private lateinit var session: MediaSession

    @After
    fun tearDown() {
        session.release()
        player.release()
        forgetEngineStubs()
    }

    private fun play(
        vararg songs: String,
        start: Int = 0,
    ) {
        player = fakeNetworkPlayer(app, FakeServerStreams { 200_000L })
        core = engineCore(app, player)
        val sessionPlayer =
            object : ForwardingPlayer(player) {
                override fun getAvailableCommands(): Player.Commands =
                    super.getAvailableCommands().buildUpon().also { core.addSkipCommands(it) }.build()

                override fun isCommandAvailable(command: Int): Boolean = availableCommands.contains(command)
            }
        session = MediaSession.Builder(app, sessionPlayer).build()
        core.mediaSessionManager =
            MediaSessionManager(app, session, Mockito.mock(PlaylistManager::class.java)).apply { setTrackPlayerCore(core) }
        core.currentPlaylistId = "pl"
        core.currentTracks = songs.map { song(it) }
        core.rebuildQueueAndPlayFromIndex(start)
        runMainLooperUntilOrFail(app, { player.playbackState == Player.STATE_READY }) { "state ${player.playbackState}" }
    }

    /** What a controller outside the app reads. */
    private fun offers(action: Long): Boolean {
        val state = listOf("impl", "sessionLegacyStub", "sessionCompat", "impl", "playbackState").fold<String, Any>(session, ::read)
        return (read(state, "actions") as Long) and action != 0L
    }

    private fun read(
        from: Any,
        field: String,
    ): Any {
        var type: Class<*>? = from.javaClass
        while (type != null) {
            type.declaredFields.firstOrNull { it.name == field || it.name == "m" + field.replaceFirstChar(Char::uppercase) }?.let {
                it.isAccessible = true
                return it.get(from)!!
            }
            type = type.superclass
        }
        throw NoSuchFieldException("$field in ${from.javaClass}")
    }

    @Test
    fun `next and previous are offered in the middle of the queue`() {
        play("a", "b", "c", start = 1)
        assertTrue("next", offers(PlaybackStateCompat.ACTION_SKIP_TO_NEXT))
        assertTrue("previous", offers(PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS))
    }

    @Test
    fun `next is not offered on the last song`() {
        play("a", "b", start = 1)
        assertFalse("next", offers(PlaybackStateCompat.ACTION_SKIP_TO_NEXT))
        assertTrue("previous", offers(PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS))
    }

    @Test
    fun `a next button of our own would take the offer away`() {
        play("a", "b")
        val next =
            CommandButton
                .Builder(CommandButton.ICON_NEXT)
                .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT)
                .setDisplayName("Next")
                .setSlots(CommandButton.SLOT_FORWARD)
                .build()
        session.setMediaButtonPreferences(listOf(next))
        assertFalse(offers(PlaybackStateCompat.ACTION_SKIP_TO_NEXT))
    }
}
