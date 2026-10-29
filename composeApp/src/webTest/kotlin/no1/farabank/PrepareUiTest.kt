package no1.farabank

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestResult

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
internal expect fun runAppUiTest(block: suspend ComposeUiTest.() -> Unit): TestResult
