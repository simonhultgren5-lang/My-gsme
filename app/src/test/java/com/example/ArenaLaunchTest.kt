package com.example

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.CodexScreen
import com.example.ui.theme.EmberforgeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArenaLaunchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tappingPlayArenaOpensArenaAndSkillsRespond() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            EmberforgeTheme {
                var inArena by remember { mutableStateOf(false) }
                if (inArena) {
                    ArenaScreen(
                        playerLevel = 55,
                        magicFindPercent = 25f,
                        onExit = { inArena = false },
                        onLogRunToVault = { inArena = false }
                    )
                } else {
                    CodexScreen(
                        contentPadding = PaddingValues(0.dp),
                        onPlayArena = { inArena = true }
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("launch_arena_button").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_arena_button").performClick()

        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("arena_skill_cleave").assertIsDisplayed()
        composeRule.onNodeWithTag("arena_skill_cleave").performClick()
        composeRule.mainClock.advanceTimeBy(50L)
        composeRule.onNodeWithTag("arena_exit_button").assertIsDisplayed()
    }
}
