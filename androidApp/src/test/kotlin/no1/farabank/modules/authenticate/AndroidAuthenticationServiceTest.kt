package no1.farabank.modules.authenticate

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenResponse
import no1.farabank.EmptyApplication
import no1.farabank.api.model.LoggedInUser
import no1.farabank.commons.SessionState
import no1.farabank.settings.AppSettings
import no1.farabank.settings.SharedPreferencesStore
import no1.farabank.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = EmptyApplication::class, sdk = [28])
class AndroidAuthenticationServiceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val userId = "9e1a8891-9647-42f0-b66d-029be31b2c09"

    @Before
    fun setUp() {
        preferences().edit().clear().commit()
    }

    @Test
    fun `when nothing is stored, then the session is unauthenticated`() {
        // Arrange
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))

        // Act
        val state = service.state()

        // Assert
        assertTrue(state is SessionState.Unauthenticated)
    }

    @Test
    fun `when the user is missing, then the session stays unauthenticated`() {
        // Arrange
        store(authState = authorizedState(), user = null)
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))

        // Act
        val state = service.state()

        // Assert
        assertTrue(state is SessionState.Unauthenticated)
    }

    @Test
    fun `when the auth state is missing, then the session stays unauthenticated`() {
        // Arrange
        store(authState = null, user = user())
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))

        // Act
        val state = service.state()

        // Assert
        assertTrue(state is SessionState.Unauthenticated)
    }

    @Test
    fun `when the session & user are stored, then state is authenticated`() {
        // Arrange
        store(authState = authorizedState(), user = user())
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))

        // Act
        val state = service.state()

        // Assert
        val authenticated = state as SessionState.Authenticated
        assertEquals(userId, authenticated.user.globalID)
        assertEquals("Ada", authenticated.user.name)
    }

    @Test
    fun `when logout is called, then the stored session is cleared`() {
        // Arrange
        store(authState = authorizedState(), user = user())
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))

        // Act
        service.logout()
        val state = service.state()
        val published = runBlocking { service.sessionFlow().first() }

        // Assert
        assertTrue(state is SessionState.Unauthenticated)
        assertTrue(published is SessionState.Unauthenticated)
        assertNull(preferences().getString("AUTH_STATE", null))
        assertNull(preferences().getString("USER_DETAILS", null))
    }

    @Test
    fun `when a session is stored, then sessionFlow publishes it`() {
        // Arrange
        store(authState = authorizedState(), user = user())
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))

        // Act
        val published = runBlocking { service.sessionFlow().first() }

        // Assert
        val authenticated = published as SessionState.Authenticated
    }

    @Test
    fun `when loginEnd receives a non authorization response, then it is ignored`() = runBlocking {
        // Arrange
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))
        var ended = false

        // Act
        service.finishLogin(response = null, exception = IllegalStateException("cancelled")) {
            ended = true
        }
        service.finishLogin(response = "not-a-response", exception = null) {
            ended = true
        }

        // Assert
        assertFalse(ended)
    }

    @Test
    fun `when the session is missing, then runAuthenticated fails`() = runBlocking {
        // Arrange
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))
        var ran = false

        // Act
        val failure = runCatching {
            service.runAuthenticated {
                ran = true
            }
        }.exceptionOrNull()

        // Assert
        assertTrue(failure is IllegalStateException)
        assertEquals("Authentication required", failure?.message)
        assertFalse(ran)
    }

    @Test
    fun `when an access token is stored, then runAuthenticated uses it`() = runBlocking {
        // Arrange
        store(authState = authorizedState(), user = user())
        val service = AndroidAuthenticationService(context, AppSettings(SharedPreferencesStore(context)))
        var baseUrl = ""

        // Act
        service.runAuthenticated { configuration ->
            baseUrl = configuration.baseUrl
        }

        // Assert
        assertEquals(BuildConfig.API_URL, baseUrl)
    }

    private fun user(): LoggedInUser = LoggedInUser(globalID = userId, name = "Ada")

    private fun store(authState: AuthState?, user: LoggedInUser?) {
        preferences().edit()
            .putString("AUTH_STATE", authState?.jsonSerializeString())
            .putString("USER_DETAILS", user?.let { Json.encodeToString(it) })
            .commit()
    }

    private fun preferences() = context.getSharedPreferences("AUTH", Context.MODE_PRIVATE)

    private fun authorizedState(): AuthState {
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
        val response = AuthorizationResponse.Builder(request)
            .setAuthorizationCode("code")
            .setState(request.state)
            .build()
        val tokens = TokenResponse.Builder(response.createTokenExchangeRequest())
            .setTokenType("Bearer")
            .setAccessToken("access-token")
            .setRefreshToken("refresh-token")
            .setAccessTokenExpirationTime(System.currentTimeMillis() + 3_600_000)
            .build()
        return AuthState(response, tokens, null)
    }
}
