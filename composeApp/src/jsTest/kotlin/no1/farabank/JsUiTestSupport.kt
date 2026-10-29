package no1.farabank

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestResult
import kotlin.js.Promise

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@Suppress("UNCHECKED_CAST")
internal actual fun runAppUiTest(block: suspend ComposeUiTest.() -> Unit): TestResult =
    skikoReady().then {
        runComposeUiTest(block = block)
    } as TestResult

private fun skikoReady(): Promise<Any?> = js("globalThis.__awaitSkiko")
