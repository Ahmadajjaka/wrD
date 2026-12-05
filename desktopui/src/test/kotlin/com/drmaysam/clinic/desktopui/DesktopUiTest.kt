package com.drmaysam.clinic.desktopui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DesktopUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `first run pin setup screen renders branding and setup inputs`() {
        val tempDir = Files.createTempDirectory("ui_test_").toFile()
        val store = ClinicDesktopStore(
            dbFile = File(tempDir, "ui_clinic.db"),
            attachmentsDir = File(tempDir, "att"),
            masterKeyFile = File(tempDir, "master.key")
        )
        store.showSplash = false

        try {
            composeRule.setContent {
                DrMaysamDesktopApp(store)
            }
            composeRule.onNodeWithText("DR. MAYSAM").assertIsDisplayed()
            composeRule.onNodeWithText("تهيئة رموز الدخول لأول مرة").assertIsDisplayed()
            composeRule.onNodeWithText("حفظ الرموز والبدء").assertIsDisplayed()
        } finally {
            store.close()
            tempDir.deleteRecursively()
        }
    }
}
