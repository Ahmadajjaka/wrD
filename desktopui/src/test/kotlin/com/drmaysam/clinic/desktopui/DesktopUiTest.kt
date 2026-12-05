
package com.drmaysam.clinic.desktopui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.drmaysam.clinic.core.ClinicStrings
import com.drmaysam.clinic.core.AppLanguage
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DesktopUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `first run manager setup screen renders branding, username, and submit button`() {
        val tempDir = Files.createTempDirectory("ui_test_").toFile()

        val store = ClinicDesktopStore(
            dbFile = File(tempDir, "ui_clinic.db"),
            attachmentsDir = File(tempDir, "att"),
            masterKeyFile = File(tempDir, "master.key"),
            initializeAsync = false
        )

        store.showSplash = false
        val s = ClinicStrings(AppLanguage.AR)

        try {
            composeRule.setContent {
                DrMaysamDesktopApp(store)
            }

            composeRule.onNodeWithText("DR. MAYSAM").assertIsDisplayed()
            composeRule.onNodeWithText(s.firstRunSetupTitle).assertIsDisplayed()
            composeRule.onNodeWithText(s.usernameLabel).assertIsDisplayed()
            composeRule.onNodeWithText(s.savePinsAndStart).assertIsDisplayed()

        } finally {
            store.close()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `splash screen renders mute control and reveals skip button after two seconds`() {
        val tempDir = Files.createTempDirectory("ui_splash_").toFile()

        val store = ClinicDesktopStore(
            dbFile = File(tempDir, "splash_clinic.db"),
            attachmentsDir = File(tempDir, "att"),
            masterKeyFile = File(tempDir, "master.key"),
            initializeAsync = false
        )

        try {
            composeRule.mainClock.autoAdvance = false

            composeRule.setContent {
                DrMaysamDesktopApp(store)
            }

            composeRule.onNodeWithText("كتم الصوت").assertIsDisplayed()

            composeRule.mainClock.advanceTimeBy(5000)
            composeRule.waitForIdle()

            composeRule.onNodeWithText("تخطي").assertExists()

        } finally {
            store.close()
            tempDir.deleteRecursively()
        }
    }
}
