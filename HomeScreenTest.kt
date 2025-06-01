package com.example.myapplication

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeScreen_displaysBaseElements() {
        // ViewModel is created directly for simplicity in this test environment
        val viewModel = HomeViewModel()

        // Ensure ViewModel has loaded its initial data if it's synchronous in init,
        // or wait/collect first if it were asynchronous for initial load.
        // Our HomeViewModel loads synchronously in init.

        composeTestRule.setContent {
            HomeScreen(viewModel = viewModel)
        }

        // Check TopAppBar title
        composeTestRule.onNodeWithText("Home").assertIsDisplayed()

        // Check for the first section title (assuming ViewModel provides data)
        val sections = viewModel.sections.value
        if (sections.isNotEmpty()) {
            val firstSection = sections.first()
            composeTestRule.onNodeWithText(firstSection.title, substring = true).assertIsDisplayed()

            // Check for the first item in the first section
            if (firstSection.items.isNotEmpty()) {
                val firstItem = firstSection.items.first()
                // We need to find the node that uniquely contains this text.
                // If the title is very generic, this could be fragile.
                // Using substring = true for flexibility.
                composeTestRule.onNodeWithText(firstItem.title, substring = true).assertIsDisplayed()

                // We could also try to find the OptimizedImage placeholder if it had a testTag or unique content.
                // For example, if OptimizedImage had a testTag:
                // composeTestRule.onNodeWithTag("OptimizedImage_${firstItem.id}").assertIsDisplayed()
                // Or by the placeholder text inside OptimizedImage:
                // composeTestRule.onNodeWithText("Img: ${"dummy_url_${firstItem.id}".takeLast(10)}").assertIsDisplayed()

            } else {
                // Handle case where section might have no items, or log this.
                // Depending on requirements, this could be an assertion failure.
                System.out.println("Warning: First section has no items to test.")
            }
        } else {
            // Handle case where ViewModel has no sections, or log this.
            // Depending on requirements, this could be an assertion failure.
            System.out.println("Warning: ViewModel has no sections to test.")
            // We might assert that some "empty state" UI is shown instead.
        }
    }
}
