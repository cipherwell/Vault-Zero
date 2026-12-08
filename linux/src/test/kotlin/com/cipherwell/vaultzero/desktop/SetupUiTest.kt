package com.cipherwell.vaultzero.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import java.nio.file.Files

class SetupUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `setup screen renders and creates a vault`() {
        val dir = Files.createTempDirectory("vaultzero-ui")
        val controller = VaultController(CoroutineScope(Dispatchers.Default), VaultStore(dir.resolve("vault.vz")))
        compose.setContent {
            VaultZeroTheme(true) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App(controller)
                }
            }
        }
        compose.onNodeWithText("Create your vault").fetchSemanticsNode()
        compose.onNodeWithTag("setup_password").performTextInput("TestLinuxVault2026!")
        compose.onNodeWithTag("setup_confirm").performTextInput("TestLinuxVault2026!")
        compose.onNodeWithTag("create_vault").performClick()
        compose.waitUntil(15_000) {
            controller.recoveryPhrase != null
        }
        compose.onNodeWithText("Emergency recovery kit").fetchSemanticsNode()
        compose.onNodeWithText("I saved it").performClick()
        compose.waitUntil(5_000) { controller.recoveryPhrase == null }
        compose.onNodeWithText("Your vault is empty").fetchSemanticsNode()
        compose.onNodeWithTag("add_item").performClick()
        compose.onNodeWithText("New item").fetchSemanticsNode()
        compose.onNodeWithTag("type_LOGIN").performClick()
        compose.onNodeWithText("New Login").fetchSemanticsNode()

        compose.onNodeWithTag("editor_title").performTextInput("UI Audit Login")
        compose.onNodeWithTag("editor_password").performTextInput("audited-secret")
        compose.onNodeWithTag("editor_save").performClick()
        compose.waitUntil(5_000) { controller.items.size == 1 }
        compose.onAllNodesWithText("UI Audit Login").fetchSemanticsNodes().let {
            require(it.isNotEmpty()) { "saved login did not render" }
        }

        compose.onNodeWithTag("nav_generator").performClick()
        compose.onNodeWithText("GENERATED PASSWORD").fetchSemanticsNode()
        compose.onNodeWithTag("nav_settings").performClick()
        compose.onNodeWithText("Appearance").fetchSemanticsNode()
        compose.onNodeWithTag("lock_vault").performClick()
        compose.waitUntil(5_000) { controller.screen == VaultScreen.LOCKED }
        compose.onNodeWithText("Vault locked").fetchSemanticsNode()

        compose.onNodeWithTag("unlock_password").performTextInput("TestLinuxVault2026!")
        compose.onNodeWithTag("unlock_vault").performClick()
        compose.waitUntil(15_000) { controller.screen == VaultScreen.UNLOCKED }
        compose.onAllNodesWithText("UI Audit Login").fetchSemanticsNodes().let {
            require(it.isNotEmpty()) { "saved login did not survive lock/unlock" }
        }
    }
}
