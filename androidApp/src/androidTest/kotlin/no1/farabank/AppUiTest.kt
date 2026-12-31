package no1.farabank

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import no1.farabank.api.ApiRejectedException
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

    @Test
    fun `when the server refuses a signed-in user, then the problem is shown until a retry succeeds`() {
        // Arrange
        UiTestAuthentication.delegate.loginOutcome = LoginOutcome.Refused
        waitForText("Login or Register")

        // Act
        composeRule.onNodeWithText("Login or Register").performClick()
        waitForText("Retry")

        // Assert
        composeRule.onNodeWithTag("login-problem").assertIsDisplayed()
        composeRule.onNodeWithTag("login-problem").assertTextEquals("You are signed in, but the server refused your access. Please try again later.")
        composeRule.onAllNodesWithText("Add bank account").assertCountEquals(0)

        // Act
        UiTestAuthentication.delegate.loginOutcome = LoginOutcome.Success
        composeRule.onNodeWithText("Retry").performClick()
        waitForText("Add bank account")

        // Assert
        composeRule.onNodeWithTag("add-bank-account").assertIsDisplayed()
        composeRule.onAllNodesWithTag("login-problem").assertCountEquals(0)
    }

    @Test
    fun `when login fails without an answer, then a connection problem is shown`() {
        // Arrange
        UiTestAuthentication.delegate.loginOutcome = LoginOutcome.Unavailable
        waitForText("Login or Register")

        // Act
        composeRule.onNodeWithText("Login or Register").performClick()
        waitForText("Retry")

        // Assert
        composeRule.onNodeWithTag("login-problem").assertTextEquals("Could not complete the login because of a connection or server problem. Please try again.")
    }

    @Test
    fun `when the user dismisses the login, then no problem is shown`() {
        // Arrange
        UiTestAuthentication.delegate.loginOutcome = LoginOutcome.Dismissed
        waitForText("Login or Register")

        // Act
        composeRule.onNodeWithText("Login or Register").performClick()
        composeRule.waitForIdle()

        // Assert
        composeRule.onNodeWithText("Login or Register").assertIsEnabled()
        composeRule.onAllNodesWithTag("login-problem").assertCountEquals(0)
    }

    @Test
    @StartAuthenticated
    fun `when banks and currencies are refused, then the form says so`() {
        // Arrange
        UiTestLoading.failure = ApiRejectedException("refused")
        waitForText("Add bank account")

        // Act
        composeRule.onNodeWithTag("add-bank-account").performClick()
        waitForText("You are signed in, but the server refused to load banks and currencies. Please try again later.")

        // Assert
        composeRule.onNodeWithTag("load-error").assertIsDisplayed()
        composeRule.onNodeWithTag("navigate-back").assertIsDisplayed()
        composeRule.onAllNodesWithText("Login or Register").assertCountEquals(0)
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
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
                UiTestLoading.failure = null
                base.evaluate()
            }
        }
    }
}
