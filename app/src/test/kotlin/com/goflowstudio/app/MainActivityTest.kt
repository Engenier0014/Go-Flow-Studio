package com.goflowstudio.app

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real activity, application and dependency wiring start and show Home. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class MainActivityTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchesToHome() {
        compose.await(describe = { "Home" }) { compose.onAllNodesWithTag("create_new_video").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("create_new_video").assertIsDisplayed()
        compose.onNodeWithTag("bottom_navigation").assertIsDisplayed()
    }
}
