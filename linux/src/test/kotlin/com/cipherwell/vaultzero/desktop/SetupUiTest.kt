package com.cipherwell.vaultzero.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO

class SetupUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `setup screen renders and creates a vault`() {
        val dir = Files.createTempDirectory("vaultzero-ui")
        val controller = VaultController(CoroutineScope(Dispatchers.Default), VaultStore(dir.resolve("vault.vz")))
        val shotDir = Files.createDirectories(Path.of("build/ui-audit"))
        fun shot(name: String) {
            val image = compose.onRoot().captureToImage().toAwtImage()
            ImageIO.write(image, "png", shotDir.resolve("$name.png").toFile())
        }
        compose.setContent {
            VaultZeroTheme(true) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App(controller)
                }
            }
        }
        compose.onNodeWithText("Create your vault").fetchSemanticsNode()
        shot("01-setup")
        compose.onNodeWithTag("setup_password").performTextInput("TestLinuxVault2026!")
        compose.onNodeWithTag("setup_confirm").performTextInput("TestLinuxVault2026!")
        compose.onNodeWithTag("create_vault").performClick()
        compose.waitUntil(15_000) {
            controller.recoveryPhrase != null
        }
        compose.onNodeWithText("Emergency recovery kit").fetchSemanticsNode()
        shot("02-recovery-kit")
        compose.onNodeWithText("I saved it").performClick()
        compose.waitUntil(5_000) { controller.recoveryPhrase == null }
        compose.onNodeWithText("Your vault is empty").fetchSemanticsNode()
        shot("03-empty-vault")
        compose.onNodeWithTag("add_item").performClick()
        compose.onNodeWithText("New item").fetchSemanticsNode()
        shot("04-type-chooser")
        compose.onNodeWithTag("type_LOGIN").performClick()
        compose.onNodeWithText("New Login").fetchSemanticsNode()
        shot("05-editor")

        compose.onNodeWithTag("editor_title").performTextInput("UI Audit Login")
        compose.onNodeWithTag("editor_password").performTextInput("audited-secret")
        compose.onNodeWithTag("editor_save").performClick()
        compose.waitUntil(5_000) { controller.items.size == 1 }
        compose.onAllNodesWithText("UI Audit Login").fetchSemanticsNodes().let {
            require(it.isNotEmpty()) { "saved login did not render" }
        }

        compose.onNodeWithTag("nav_generator").performClick()
        compose.onNodeWithText("GENERATED PASSWORD").fetchSemanticsNode()
        shot("06-generator")
        compose.onNodeWithTag("nav_settings").performClick()
        compose.onNodeWithText("Appearance").fetchSemanticsNode()
        shot("07-settings")
        compose.onNodeWithTag("lock_vault").performClick()
        compose.waitUntil(5_000) { controller.screen == VaultScreen.LOCKED }
        compose.onNodeWithText("Vault locked").fetchSemanticsNode()
        shot("08-locked")

        compose.onNodeWithTag("unlock_password").performTextInput("TestLinuxVault2026!")
        compose.onNodeWithTag("unlock_vault").performClick()
        compose.waitUntil(15_000) { controller.screen == VaultScreen.UNLOCKED }
        compose.onAllNodesWithText("UI Audit Login").fetchSemanticsNodes().let {
            require(it.isNotEmpty()) { "saved login did not survive lock/unlock" }
        }
    }
}
