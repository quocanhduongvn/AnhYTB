package com.ytbmod.app.player

import android.view.KeyEvent
import com.ytbmod.app.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteKeyLogicTest {

    @Test
    fun matchLearnedAction_dispatchesAssignedKeysCorrectly() {
        val settings = UserSettings(
            remoteSeekForwardKeyCode = KeyEvent.KEYCODE_VOLUME_UP,
            remoteSeekBackwardKeyCode = KeyEvent.KEYCODE_VOLUME_DOWN,
            remotePlayPauseKeyCode = KeyEvent.KEYCODE_ENTER
        )

        assertEquals(RemoteMatchedAction.SEEK_FORWARD, RemoteKeyBus.matchLearnedAction(KeyEvent.KEYCODE_VOLUME_UP, settings))
        assertEquals(RemoteMatchedAction.SEEK_BACKWARD, RemoteKeyBus.matchLearnedAction(KeyEvent.KEYCODE_VOLUME_DOWN, settings))
        assertEquals(RemoteMatchedAction.PLAY_PAUSE, RemoteKeyBus.matchLearnedAction(KeyEvent.KEYCODE_ENTER, settings))
        assertEquals(RemoteMatchedAction.NONE, RemoteKeyBus.matchLearnedAction(KeyEvent.KEYCODE_A, settings))
    }

    @Test
    fun learnableAndScreenOffKeyDetection_worksProperly() {
        assertFalse(RemoteKeyBus.isLearnableKey(KeyEvent.KEYCODE_BACK))
        assertFalse(RemoteKeyBus.isLearnableKey(KeyEvent.KEYCODE_HOME))
        assertTrue(RemoteKeyBus.isLearnableKey(KeyEvent.KEYCODE_VOLUME_UP))
        assertTrue(RemoteKeyBus.isLearnableKey(KeyEvent.KEYCODE_DPAD_RIGHT))

        assertTrue(RemoteKeyBus.isScreenOffSupportedKey(KeyEvent.KEYCODE_VOLUME_UP))
        assertTrue(RemoteKeyBus.isScreenOffSupportedKey(KeyEvent.KEYCODE_MEDIA_NEXT))
        assertFalse(RemoteKeyBus.isScreenOffSupportedKey(KeyEvent.KEYCODE_DPAD_RIGHT))
    }
}
