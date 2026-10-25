package com.gemmatch

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class FlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun menuToLevelSelectToGame() {
        rule.onNodeWithContentDescription("Gem Match").assertIsDisplayed()
        rule.onNodeWithContentDescription("Select level").performClick()
        rule.onNodeWithContentDescription("Level 1, 0 of 3 stars", substring = true).performClick()
        rule.onNodeWithContentDescription("Pause").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause").performClick()
        rule.onNodeWithText("Paused").assertIsDisplayed()
        rule.onNodeWithText("Quit to Level Select").performClick()
        rule.onNodeWithText("Levels").assertIsDisplayed()
    }

    @Test fun level2IsLockedInitially() {
        rule.onNodeWithContentDescription("Select level").performClick()
        rule.onNodeWithContentDescription("Level 2, locked").assertIsDisplayed()
    }
}
