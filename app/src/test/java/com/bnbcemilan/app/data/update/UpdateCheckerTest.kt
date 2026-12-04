package com.bnbcemilan.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckerTest {
    private val json = """
        [{"tag_name":"v1.0.0","draft":false,"html_url":"https://github.com/o/r/releases/tag/v1.0.0",
          "body":"APK release bertanda tangan v1.0.0 dari commit abc (run #52).",
          "assets":[{"name":"BnB Cemilan.apk","browser_download_url":"https://github.com/o/r/releases/download/v1.0.0/BnB.Cemilan.apk"}]}]
    """.trimIndent()

    @Test fun nomorBuildDariCatatan() {
        assertEquals(52, UpdateChecker.codeFromNotes("... (run #52)."))
        assertEquals(60, UpdateChecker.codeFromNotes("versionCode: 60 (run #52)"))
        assertNull(UpdateChecker.codeFromNotes("tanpa nomor"))
    }

    @Test fun adaUpdateBilaBuildLebihBesar() {
        val u = UpdateChecker.parseNewest(json, current = 51)
        assertEquals(52, u?.versionCode)
        assertEquals("1.0.0", u?.versionName)
        assertEquals("https://github.com/o/r/releases/download/v1.0.0/BnB.Cemilan.apk", u?.downloadUrl)
    }

    @Test fun tidakAdaUpdateBilaSamaAtauLebihBaru() {
        assertNull(UpdateChecker.parseNewest(json, current = 52))
        assertNull(UpdateChecker.parseNewest(json, current = 99))
        assertNull(UpdateChecker.parseNewest("[]", current = 1))
    }
}
