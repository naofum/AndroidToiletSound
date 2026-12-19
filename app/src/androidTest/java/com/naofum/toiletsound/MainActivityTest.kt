package com.naofum.toiletsound

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        composeRule.activity.getString(id, *args)

    @Test
    fun initialState_showsIdleScreen() {
        composeRule.onNodeWithText(string(R.string.screen_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.main_instruction)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_play)).assertIsEnabled().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_stop)).assertIsNotEnabled().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.status_playing)).assertDoesNotExist()
    }

    @Test
    fun playAndStop_updateButtonsAndStatus() {
        composeRule.onNodeWithText(string(R.string.action_play)).performClick()

        composeRule.onNodeWithText(string(R.string.status_playing)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.action_play)).assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.action_stop)).assertIsEnabled()

        composeRule.onNodeWithText(string(R.string.action_stop)).performClick()

        composeRule.onNodeWithText(string(R.string.status_playing)).assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.action_play)).assertIsEnabled()
        composeRule.onNodeWithText(string(R.string.action_stop)).assertIsNotEnabled()
    }

    @Test
    fun aboutAction_opensAndClosesAboutScreen() {
        composeRule.onNodeWithContentDescription(string(R.string.about_action)).performClick()

        composeRule.onNodeWithText(string(R.string.about_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.about_version, BuildConfig.VERSION_NAME)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.about_email)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.about_view_on_play_store)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(string(R.string.navigate_back)).performClick()

        composeRule.onNodeWithText(string(R.string.screen_title)).assertIsDisplayed()
    }
}
