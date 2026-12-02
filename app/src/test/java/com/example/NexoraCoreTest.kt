package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.datastore.SessionPreferences
import com.example.core.network.SignInRequest
import com.example.core.network.SupabaseClientFactory
import com.example.domain.model.AuthSession
import com.example.ui.components.formatCount
import com.example.ui.components.formatDuration
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.AuthViewModel
import com.example.ui.theme.NexoraTheme
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NexoraCoreTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var mockServer: MockWebServer
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mockServer = MockWebServer()
        mockServer.start()
    }

    @After
    fun tearDown() {
        mockServer.shutdown()
    }

    @Test
    fun `supabase client parses auth and video feed responses`() = runTest {
        val prefs = SessionPreferences(context)
        prefs.saveSession(AuthSession("tok", "ref", "user-1", "ana@nexora.app"))

        val factory = SupabaseClientFactory(
            sessionPreferences = prefs,
            baseUrl = mockServer.url("/").toString(),
            anonKey = "test-anon-key"
        )

        mockServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "access_token": "jwt_abc",
                  "refresh_token": "ref_xyz",
                  "user": { "id": "user-1", "email": "ana@nexora.app" }
                }
                """.trimIndent()
            )
        )

        val authRes = factory.authApi.signIn(SignInRequest("ana@nexora.app", "123456"))
        assertTrue(authRes.isSuccessful)
        assertEquals("jwt_abc", authRes.body()?.accessToken)

        mockServer.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                [
                  {
                    "id": "vid-1",
                    "creator_id": "user-1",
                    "title": "Cena Piloto",
                    "caption": "Bastidores da gravação",
                    "video_url": "https://cdn.example.com/v1.mp4",
                    "category": "Cinema",
                    "hashtags": ["cinema", "nexora"],
                    "duration_seconds": 45,
                    "size_bytes": 4200000,
                    "is_original": true,
                    "likes_count": 120,
                    "comments_count": 15,
                    "favorites_count": 30,
                    "views_count": 1500
                  }
                ]
                """.trimIndent()
            )
        )

        val videoRes = factory.restApi.getVideos()
        assertTrue(videoRes.isSuccessful)
        val first = videoRes.body()?.first()
        assertEquals("Cena Piloto", first?.title)
        assertEquals(true, first?.isOriginal)
    }

    @Test
    fun `error mapper and formatting helpers behave correctly`() {
        assertEquals(
            "E-mail ou senha incorretos.",
            SupabaseClientFactory.mapSupabaseError("Invalid login credentials", "fallback")
        )
        assertEquals("1.5K", formatCount(1500))
        assertEquals("2.0M", formatCount(2_000_000))
        assertEquals("1:05", formatDuration(65))
    }

    @Test
    fun `auth screen switches between login and register tabs`() {
        val prefs = SessionPreferences(context)
        val factory = SupabaseClientFactory(prefs, mockServer.url("/").toString(), "test-key")
        val vm = AuthViewModel(com.example.data.repository.AuthRepository(factory, prefs))

        composeRule.setContent {
            NexoraTheme {
                AuthScreen(
                    viewModel = vm,
                    onAuthenticated = {},
                    onContinueAsGuest = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_tab_register").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_username_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_display_name_input").assertIsDisplayed()
    }
}
