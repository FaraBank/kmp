package no1.farabank

import android.net.Uri
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import no1.farabank.modules.authenticate.AndroidAuthenticationContract
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = EmptyApplication::class, sdk = [28])
class AuthCallbackActivityTest {
    private val authentication = RecordingAuthentication()

    @Before
    fun setUp() {
        startKoin {
            modules(module { single<AndroidAuthenticationContract> { authentication } })
        }
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `when the intent contains an authorization response, then loginEnd is called`() {
        // Arrange
        val response = authorizationResponse()

        // Act
        Robolectric.buildActivity(AuthCallbackActivity::class.java, response.toIntent().setClassName("no1.farabank", "no1.farabank.AuthCallbackActivity")).setup()

        // Assert
        assertEquals(1, authentication.calls)
        assertTrue(authentication.response is AuthorizationResponse)
        assertEquals(response.authorizationCode, (authentication.response as AuthorizationResponse).authorizationCode)
        assertNull(authentication.exception)
        assertTrue(authentication.hasCallback)
    }

    @Test
    fun `when the authorization is cancelled, then loginEnd is not called`() {
        // Arrange
        val intent = AuthorizationException.GeneralErrors.USER_CANCELED_AUTH_FLOW.toIntent()

        // Act
        val activity = Robolectric.buildActivity(AuthCallbackActivity::class.java, intent).setup().get()

        // Assert
        assertEquals(0, authentication.calls)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun `when a new intent contains an authorization response, then loginEnd is called`() {
        // Arrange
        val controller = Robolectric.buildActivity(AuthCallbackActivity::class.java).setup()
        val response = authorizationResponse()

        // Act
        controller.newIntent(response.toIntent())

        // Assert
        assertEquals(1, authentication.calls)
        assertEquals(response.authorizationCode, (authentication.response as AuthorizationResponse).authorizationCode)
    }

    private fun authorizationResponse(): AuthorizationResponse {
        val configuration = AuthorizationServiceConfiguration(
            Uri.parse("https://auth.test/protocol/openid-connect/auth"),
            Uri.parse("https://auth.test/protocol/openid-connect/token"),
        )
        val request = AuthorizationRequest.Builder(
            configuration,
            "client",
            ResponseTypeValues.CODE,
            Uri.parse("farabank://oauth/callback"),
        ).build()
        return AuthorizationResponse.Builder(request)
            .setAuthorizationCode("code")
            .setState(request.state)
            .build()
    }
}

private class RecordingAuthentication : AndroidAuthenticationContract {
    var calls: Int = 0
    var response: Any? = null
    var exception: Throwable? = null
    var hasCallback: Boolean = false

    override suspend fun finishLogin(response: Any?, exception: Throwable?, onEnd: (() -> Unit)?) {
        calls += 1
        this.response = response
        this.exception = exception
        this.hasCallback = onEnd != null
    }
}
