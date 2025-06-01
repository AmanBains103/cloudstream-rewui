package com.example.myapplication

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
// import org.junit.Rule // Not strictly needed if not using MainCoroutineRule explicitly here

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    // If a MainCoroutineRule is needed for more complex scenarios, it would be defined here
    // For example:
    // @get:Rule
    // val mainCoroutineRule = MainCoroutineRule() // Assuming MainCoroutineRule is defined elsewhere

    @Test
    fun initialState_sectionsLoadedAndNotRefreshing() = runTest {
        val viewModel = HomeViewModel()
        assertFalse("Initial isRefreshing state should be false", viewModel.isRefreshing.first())
        assertTrue("Initial sections should be loaded and not empty", viewModel.sections.first().isNotEmpty())
    }

    @Test
    fun refreshData_updatesSectionsAndRefreshState() = runTest {
        val viewModel = HomeViewModel()

        // Capture initial state
        val initialSections = viewModel.sections.first()
        assertTrue("Initial sections should not be empty", initialSections.isNotEmpty())
        val initialFirstItemTitle = initialSections.firstOrNull()?.items?.firstOrNull()?.title

        var refreshingTrueObserved = false
        val job = launch {
            viewModel.isRefreshing.collect { isRefreshingValue ->
                if (isRefreshingValue) {
                    refreshingTrueObserved = true
                }
            }
        }

        viewModel.refreshData() // This function contains delays

        // Assertions after refreshData completes
        assertTrue("isRefreshing should have been true at some point during refresh", refreshingTrueObserved)
        assertFalse("isRefreshing should be false after refresh completes", viewModel.isRefreshing.first())

        val newSections = viewModel.sections.first()
        assertTrue("New sections should not be empty", newSections.isNotEmpty())
        val newFirstItemTitle = newSections.firstOrNull()?.items?.firstOrNull()?.title

        // Check that data actually changed (due to timestamp in sample data)
        assertNotNull("Initial first item title should not be null if sections are present", initialFirstItemTitle)
        assertNotNull("New first item title should not be null if sections are present", newFirstItemTitle)
        assertNotEquals(
            "First item's title should change after refresh",
            initialFirstItemTitle,
            newFirstItemTitle
        )

        job.cancel() // Clean up the collector
    }
}
