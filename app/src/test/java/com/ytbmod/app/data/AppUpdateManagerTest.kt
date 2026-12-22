package com.ytbmod.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun parseVersionJson_parsesValidPayloadAndHandlesInvalidGracefully() {
        val raw = """
            {
              "versionCode": 18,
              "versionName": "2.8.0",
              "apkUrl": "https://github.com/quocanhduongvn/AnhYTB/raw/main/releases/AnhYTB-v2.8.0.apk",
              "changelog": "Thêm cập nhật trực tiếp trong app"
            }
        """.trimIndent()

        val parsed = AppUpdateManager.parseVersionJson(raw)
        assertNotNull(parsed)
        assertEquals(18, parsed?.versionCode)
        assertEquals("2.8.0", parsed?.versionName)
        assertTrue(parsed?.apkUrl?.endsWith("AnhYTB-v2.8.0.apk") == true)

        assertNull(AppUpdateManager.parseVersionJson(""))
        assertNull(AppUpdateManager.parseVersionJson("not-json"))
    }

    @Test
    fun isNewerVersion_comparesVersionCodesAccurately() {
        assertTrue(AppUpdateManager.isNewerVersion(19, 18))
        assertFalse(AppUpdateManager.isNewerVersion(18, 18))
        assertFalse(AppUpdateManager.isNewerVersion(17, 18))
    }
}
