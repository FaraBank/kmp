package no1.farabank

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestResult

internal fun configureUiTestResources() = Unit

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
internal fun runAppUiTest(block: suspend ComposeUiTest.() -> Unit): TestResult =
    runComposeUiTest(block = block)
