package com.ytbmod.app.player

import android.view.KeyEvent
import com.ytbmod.app.data.HeadsetMode
import com.ytbmod.app.data.UserSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HeadsetButtonHandlerTest {

    private class FakeDelegate(var playing: Boolean = true) : HeadsetActionDelegate {
        val actions = mutableListOf<String>()
        override fun isPlaying(): Boolean = playing
        override fun onPlay() {
            playing = true
            actions.add("PLAY")
        }
        override fun onTogglePlayPause() {
            playing = !playing
            actions.add("TOGGLE")
        }
        override fun onSeekForward(seconds: Int) {
            actions.add("SEEK_FWD:$seconds")
        }
        override fun onSeekBackward(seconds: Int) {
            actions.add("SEEK_BWD:$seconds")
        }
        override fun onBeep(forward: Boolean) {
            actions.add(if (forward) "BEEP_FWD" else "BEEP_BWD")
        }
    }

    @Test
    fun singleTapSeek_whenPlaying_seeksForwardWithoutPausing() = runTest {
        var now = 1000L
        val delegate = FakeDelegate(playing = true)
        var settings = UserSettings(seekStepSeconds = 20, headsetMode = HeadsetMode.SINGLE_TAP_SEEK, beepOnSeek = true)
        val handler = HeadsetButtonHandler(
            scope = this,
            settingsProvider = { settings },
            delegate = delegate,
            clockMs = { now },
            logger = { _, _ -> }
        )

        val handled = handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN)
        assertTrue(handled)
        assertEquals(listOf("SEEK_FWD:20", "BEEP_FWD"), delegate.actions)
        assertTrue(delegate.playing)

        // Dynamic seek step change (+15s -> 35s)
        settings = settings.copy(seekStepSeconds = 35)
        now += 300L
        handler.handleKeyEvent(KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.ACTION_DOWN)
        assertEquals(listOf("SEEK_FWD:20", "BEEP_FWD", "SEEK_FWD:35", "BEEP_FWD"), delegate.actions)
    }

    @Test
    fun singleTapSeek_whenPaused_resumesPlayback() = runTest {
        val delegate = FakeDelegate(playing = false)
        val settings = UserSettings(seekStepSeconds = 20, headsetMode = HeadsetMode.SINGLE_TAP_SEEK)
        val handler = HeadsetButtonHandler(
            scope = this,
            settingsProvider = { settings },
            delegate = delegate,
            clockMs = { 2000L },
            logger = { _, _ -> }
        )

        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN)
        assertEquals(listOf("PLAY"), delegate.actions)
        assertTrue(delegate.playing)
    }

    @Test
    fun multiTap_singleDoubleTriple_dispatchesCorrectActions() = runTest {
        var now = 1000L
        val delegate = FakeDelegate(playing = true)
        val settings = UserSettings(
            seekStepSeconds = 20,
            headsetMode = HeadsetMode.MULTI_TAP,
            multiTapWindowMs = 450L,
            beepOnSeek = true
        )
        val handler = HeadsetButtonHandler(
            scope = this,
            settingsProvider = { settings },
            delegate = delegate,
            clockMs = { now },
            logger = { _, _ -> }
        )

        // 1 tap -> Toggle Play/Pause after window expires
        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN)
        advanceTimeBy(500L)
        runCurrent()
        assertEquals(listOf("TOGGLE"), delegate.actions)

        // 2 taps -> Seek Forward +20s
        now += 1000L
        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN)
        now += 150L
        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN)
        advanceTimeBy(500L)
        runCurrent()
        assertEquals(listOf("TOGGLE", "SEEK_FWD:20", "BEEP_FWD"), delegate.actions)

        // 3 taps -> Seek Backward -20s immediately
        now += 1000L
        handler.handleKeyEvent(KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.ACTION_DOWN)
        now += 120L
        handler.handleKeyEvent(KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.ACTION_DOWN)
        now += 120L
        handler.handleKeyEvent(KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.ACTION_DOWN)
        assertEquals(
            listOf("TOGGLE", "SEEK_FWD:20", "BEEP_FWD", "SEEK_BWD:20", "BEEP_BWD"),
            delegate.actions
        )
    }

    @Test
    fun nextAndPreviousKeys_alwaysSeekByConfiguredStep() = runTest {
        var now = 1000L
        val delegate = FakeDelegate(playing = true)
        val settings = UserSettings(seekStepSeconds = 15, headsetMode = HeadsetMode.NORMAL, beepOnSeek = false)
        val handler = HeadsetButtonHandler(
            scope = this,
            settingsProvider = { settings },
            delegate = delegate,
            clockMs = { now },
            logger = { _, _ -> }
        )

        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN)
        now += 200L
        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN)

        assertEquals(listOf("SEEK_FWD:15", "SEEK_BWD:15"), delegate.actions)
    }

    @Test
    fun duplicateEventWithinDebounceWindow_isIgnored() = runTest {
        val delegate = FakeDelegate(playing = true)
        val settings = UserSettings(seekStepSeconds = 20, headsetMode = HeadsetMode.SINGLE_TAP_SEEK, beepOnSeek = false)
        var now = 5000L
        val handler = HeadsetButtonHandler(
            scope = this,
            settingsProvider = { settings },
            delegate = delegate,
            clockMs = { now },
            logger = { _, _ -> }
        )

        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN)
        now += 20L // < 60ms debounce
        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.ACTION_DOWN)
        // ACTION_UP should also not trigger another seek
        now += 200L
        handler.handleKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_UP)

        assertEquals(listOf("SEEK_FWD:20"), delegate.actions)
    }
}
