package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesHomeAndStartsBotMatchWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_bots_button").assertExists()
        composeRule.onNodeWithTag("play_bots_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hit_button").assertExists()
        composeRule.onNodeWithTag("pickup_button").assertExists()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port")
class MainActivityPortraitLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesCleanlyInPortrait() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_bots_button").assertExists()
        composeRule.onNodeWithTag("play_bots_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hit_button").assertExists()
    }
}
