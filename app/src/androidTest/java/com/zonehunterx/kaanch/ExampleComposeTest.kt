package com.zonehunterx.kaanch

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `compose test runs`() {
        composeTestRule.setContent { androidx.compose.material3.Text(text = "Hello") }
    }
}
