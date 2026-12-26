package com.islamic.tasbih

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TasbihAccessibilityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun welcomeScreenNavigatesToTasbihAndSettingsShowsAccessibilitySection() {
        // Fresh launch displays Welcome screen with informative logo, greeting, Start & Settings buttons
        composeRule.onNodeWithContentDescription(
            composeRule.activity.getString(R.string.welcome_logo_description)
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.welcome_greeting),
            substring = true
        ).assertIsDisplayed()

        // Navigate to Settings from Welcome and verify Accessibility section & TalkBack instructions dialog
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.welcome_settings)
        ).performClick()

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.settings_talkback_instructions)
        ).performScrollTo().assertIsDisplayed().performClick()

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.talkback_instructions_body)
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.close)
        ).performClick()

        composeRule.onNodeWithContentDescription(
            composeRule.activity.getString(R.string.cd_navigate_back)
        ).performClick()

        // Tap Start on Welcome screen
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.welcome_start)
        ).performClick()

        // Dismiss Android 13+ notification rationale dialog if shown
        val rationaleNodes = composeRule.onAllNodesWithText(
            composeRule.activity.getString(R.string.perm_notif_rationale_title)
        ).fetchSemanticsNodes()
        if (rationaleNodes.isNotEmpty()) {
            composeRule.onNodeWithText(composeRule.activity.getString(R.string.cancel)).performClick()
        }

        // Verify TasbihCounter has LiveRegionMode.Polite and Reset custom action
        val counterMatcher = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions) and
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

        composeRule.onNode(counterMatcher).assertIsDisplayed()
        composeRule.onNode(counterMatcher).performClick()

        val node = composeRule.onNode(counterMatcher).fetchSemanticsNode()
        val resetAction = node.config[SemanticsActions.CustomActions].first()
        var actionTriggered = false
        composeRule.runOnUiThread {
            actionTriggered = resetAction.action()
        }
        assertTrue(actionTriggered)

        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.tasbih_reset_dialog_title)
        ).assertIsDisplayed()
    }
}
