package no1.farabank

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class AuthCallbackUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<AuthCallbackActivity>()

    @Test
    fun `when the callback activity opens then the loading message is shown`() {
        // Arrange
        composeRule.waitForIdle()

        // Act
        val loading = composeRule.onNodeWithText("Loading...")

        // Assert
        loading.assertIsDisplayed()
    }
}
