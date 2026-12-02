package gt.lectorometro.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShellTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun opensEvaluation() {
        compose.onNodeWithText("Cada lectura cuenta").assertExists()
        compose.onNodeWithText("Iniciar evaluación").performClick()
        compose.onNodeWithText("Nueva evaluación").assertExists()
    }
}
