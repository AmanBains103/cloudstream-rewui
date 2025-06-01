package com.lagradost.cloudstream3.ui.home

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Mock ViewModel
    private lateinit var mockViewModel: HomeViewModel

    // StateFlows to control from the test
    private lateinit var playInExternalAppStateFlow: MutableStateFlow<HomeViewModel.PlayInExternalAppState>
    private lateinit var copyLinkStatusFlow: MutableStateFlow<Boolean>
    private lateinit var shareContentStateFlow: MutableStateFlow<HomeViewModel.ShareContentState>
    private lateinit var homeStateFlow: MutableStateFlow<HomeState>


    @Before
    fun setUp() {
        // Initialize StateFlows with default states
        playInExternalAppStateFlow = MutableStateFlow(HomeViewModel.PlayInExternalAppState.Idle)
        copyLinkStatusFlow = MutableStateFlow(false)
        shareContentStateFlow = MutableStateFlow(HomeViewModel.ShareContentState.Idle)
        homeStateFlow = MutableStateFlow(HomeState(isLoading = false, homeLists = emptyList())) // Default empty state

        // Create a relaxed mock for HomeViewModel
        mockViewModel = mockk(relaxed = true) {
            // Stub the StateFlow properties to return our test-controlled StateFlows
            every { playInExternalAppState } returns playInExternalAppStateFlow
            every { copyLinkStatus } returns copyLinkStatusFlow
            every { shareContentState } returns shareContentStateFlow
            every { uiState } returns homeStateFlow // For the main content loading state

            // Mock reset functions
            every { resetPlayInExternalAppState() } just runs
            every { resetCopyLinkStatus() } just runs
            every { resetShareContentState() } just runs
        }
    }

    private fun setHomeScreenContent() {
        composeTestRule.setContent {
            CloudstreamTheme { // Assuming a theme, adjust if necessary
                HomeScreen(viewModel = mockViewModel)
            }
        }
    }

    @Test
    fun buttons_areDisplayed() {
        setHomeScreenContent()

        // Verify "Play in External App" button is displayed
        composeTestRule.onNodeWithText("Play in External App").assertIsDisplayed()
        // Verify "Copy Link" button is displayed
        composeTestRule.onNodeWithText("Copy Link").assertIsDisplayed()
        // Verify "Share Content" button is displayed
        composeTestRule.onNodeWithText("Share Content").assertIsDisplayed()
    }

    @Test
    fun playInExternalAppButton_callsViewModelAction() {
        setHomeScreenContent()
        val buttonText = "Play in External App" // Use actual text or resource string
        // String playButtonText = composeTestRule.activity.getString(R.string.play_in_external_app_button_text); // If using string resources

        composeTestRule.onNodeWithText(buttonText).performClick()

        // Verify that the ViewModel's method was called
        verify { mockViewModel.playInExternalApp(any()) } // any() for the URI string
    }

    @Test
    fun copyLinkButton_callsViewModelAction() {
        setHomeScreenContent()
        val buttonText = "Copy Link"

        composeTestRule.onNodeWithText(buttonText).performClick()
        verify { mockViewModel.copyLinkToClipboard(any()) } // any() for the link string
    }

    @Test
    fun shareContentButton_callsViewModelAction() {
        setHomeScreenContent()
        val buttonText = "Share Content"

        composeTestRule.onNodeWithText(buttonText).performClick()
        verify { mockViewModel.shareContentLink(any()) } // any() for the link string
    }

    // Testing Toast feedback:
    // Direct Toast verification is hard with createComposeRule.
    // We're testing that the ViewModel state changes, and assume ComposeUtils.ShowToastOnStateChange works.
    // For more robust Toast testing, Espresso is typically needed, or UI elements that display errors.

    @Test
    fun playInExternalApp_errorState_triggersReset() {
        setHomeScreenContent()
        // Simulate ViewModel emitting an error state
        playInExternalAppStateFlow.value = HomeViewModel.PlayInExternalAppState.Error("Test error")

        // The LaunchedEffect in HomeScreen should observe this and call reset.
        // Wait for UI to react. composeTestRule.mainClock.advanceTimeByFrame() might be needed if timing is an issue.
        composeTestRule.waitForIdle() // Allow Compose to recompose and effects to run

        verify(timeout = 1000) { mockViewModel.resetPlayInExternalAppState() }
    }

    @Test
    fun copyLink_successState_triggersReset() {
        setHomeScreenContent()
        copyLinkStatusFlow.value = true // Simulate link copied

        composeTestRule.waitForIdle()
        verify(timeout = 1000) { mockViewModel.resetCopyLinkStatus() }
    }

    @Test
    fun shareContent_errorState_triggersReset() {
        setHomeScreenContent()
        shareContentStateFlow.value = HomeViewModel.ShareContentState.Error("Share error")

        composeTestRule.waitForIdle()
        verify(timeout = 1000) { mockViewModel.resetShareContentState() }
    }
}
