package uz.ttpu.hiltlab

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

/**
 * Q29: a Compose test against the real MainActivity, with TestDatabaseModule.
 * Both tests first check "No notes yet": whichever runs SECOND proves that the note added by the
 * first one is gone (a fresh in-memory database per test).
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class NotesScreenTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<MainActivity>()

    private fun addNoteThroughUi(title: String) {
        composeRule.waitUntilExactlyOneExists(hasText("No notes yet"), timeoutMillis = 5_000)
        composeRule.onNodeWithText("New note title").performTextInput(title)
        composeRule.onNodeWithText("Add").performClick()
        // The input field is cleared on Add, so the only node with this text is the list item.
        composeRule.waitUntilExactlyOneExists(hasText(title), timeoutMillis = 5_000)
    }

    @Test fun run1_addNote_isShown() = addNoteThroughUi("Buy milk")

    @Test fun run2_startsEmpty_thenAdds() = addNoteThroughUi("Read Lecture 22")
}
