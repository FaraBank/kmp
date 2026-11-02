package no1.farabank

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import no1.farabank.commons.SessionState
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

class AppUiTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rule: TestRule = RuleChain
        .outerRule(InstallSessionRule())
        .around(composeRule)

    @Test
    fun `when the session is unauthenticated, then the login screen is shown`() {
        // Arrange
        composeRule.waitForIdle()

        // Act
        composeRule.onNodeWithText("Login or Register").assertIsDisplayed()

        // Assert
        composeRule.onAllNodesWithText("Add bank account").assertCountEquals(0)
    }

    @Test
    fun `when login succeeds then the dashboard is shown`() {
        // Arrange
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Login or Register").assertIsDisplayed()

        // Act
        composeRule.onNodeWithText("Login or Register").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Add bank account").fetchSemanticsNodes().isNotEmpty()
        }

        // Assert
        composeRule.onNodeWithTag("add-bank-account").assertIsDisplayed()
        composeRule.onNodeWithTag("open-drawer").assertIsDisplayed()
    }

    @Test
    @StartAuthenticated
    fun `when the session is authenticated then the dashboard is shown`() {
        // Arrange
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Add bank account").fetchSemanticsNodes().isNotEmpty()
        }

        // Act
        composeRule.onNodeWithTag("add-bank-account").assertIsDisplayed()

        // Assert
        composeRule.onNodeWithTag("open-drawer").assertIsDisplayed()
        composeRule.onAllNodesWithText("Submit").assertCountEquals(0)
    }

    @Test
    @StartAuthenticated
    fun `when add bank account is pressed then the form is shown`() {
        // Arrange
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Add bank account").fetchSemanticsNodes().isNotEmpty()
        }

        // Act
        composeRule.onNodeWithTag("add-bank-account").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Submit").fetchSemanticsNodes().isNotEmpty()
        }

        // Assert
        composeRule.onNodeWithText("Submit").assertIsDisplayed()
        composeRule.onNodeWithTag("navigate-back").assertIsDisplayed()
        composeRule.onNodeWithText("Bank *").assertIsDisplayed()
    }

    @Test
    @StartAuthenticated
    fun `when back is pressed on the form then the dashboard is shown`() {
        // Arrange
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Add bank account").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add-bank-account").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Submit").fetchSemanticsNodes().isNotEmpty()
        }

        // Act
        composeRule.onNodeWithTag("navigate-back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Add bank account").fetchSemanticsNodes().isNotEmpty()
        }

        // Assert
        composeRule.onNodeWithTag("add-bank-account").assertIsDisplayed()
        composeRule.onAllNodesWithText("Submit").assertCountEquals(0)
    }
}

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class StartAuthenticated

private class InstallSessionRule : TestRule {
    override fun apply(base: Statement, description: Description): Statement {
        return object : Statement() {
            override fun evaluate() {
                val authenticated = description.getAnnotation(StartAuthenticated::class.java) != null
                UiTestAuthentication.delegate = FakeAuthentication(
                    initialState = if (authenticated) authenticatedSession() else SessionState.Unauthenticated,
                )
                base.evaluate()
            }
        }
    }
}
