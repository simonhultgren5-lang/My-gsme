package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real app must open even when Firebase is not configured. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppStartTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appOpensWithoutFirebaseConfig() {
        composeRule.mainClock.autoAdvance = false
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.onNodeWithTag("launch_arena_button").assertIsDisplayed()
    }
}
