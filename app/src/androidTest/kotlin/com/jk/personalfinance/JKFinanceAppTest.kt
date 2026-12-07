package com.jk.personalfinance.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.jk.personalfinance.MainActivity
import org.junit.Rule
import org.junit.Test

class JKFinanceAppTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboardDisplaysInitialSummary() {
        composeTestRule.onNodeWithText("JK Finance • 2027").assertIsDisplayed()
        composeTestRule.onNodeWithText("INCOME (YTD)").assertIsDisplayed()
    }
}
