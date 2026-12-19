package pro.drsdgdbye.trackinn

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedTaskTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun sharePrefillsDraftAndSecondShareKeepsExistingText() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(context.packageName)
            .putExtra(Intent.EXTRA_TEXT, "https://example.com/trackinn-test")
        assertEquals(MainActivity::class.java.name, intent.resolveActivity(context.packageManager)?.className)
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            compose.onNodeWithText("https://example.com/trackinn-test").assertIsDisplayed()
            scenario.onActivity { activity ->
                // ActivityScenario добавляет флаги запуска, которые нельзя переносить на повторную отправку.
                activity.startActivity(Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(context.packageName)
                    .putExtra(Intent.EXTRA_TEXT, "Second shared text"))
            }
            val keepEditing = compose.onNodeWithTag("task.share.keep")
            compose.waitUntil(timeoutMillis = 5_000) { keepEditing.isDisplayed() }
            keepEditing.performClick()
            compose.onNodeWithText("https://example.com/trackinn-test").assertIsDisplayed()
        }
    }
}
