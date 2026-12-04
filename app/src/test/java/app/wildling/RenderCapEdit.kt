package app.wildling

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.wildling.domain.Lang
import app.wildling.ui.more.Draft
import app.wildling.ui.more.Wizard
import app.wildling.ui.theme.WildTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The «when» step of a bad habit, quit and within a limit (#16), into app/build/art/screens (run with `-Prender`). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ru-w393dp-h1000dp-xxhdpi")
class RenderCapEdit {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun render() {
        Lang.ru = true
        val out = File(System.getProperty("render.out") ?: "build/art", "screens").apply { mkdirs() }
        val f = Draft(null, true, "", 20000L, emptySet()).apply { title = "Кофе"; name = "Уголёк"; capped = true; capDay = 0; capWeek = 1; unit = "банка" }
        rule.setContent { WildTheme(false) { Wizard(f, 20000L, editing = true, fallbackName = "Уголёк", pickName = { "Уголёк" }, onCancel = {}, onDone = {}) } }
        rule.onNodeWithText("Дальше").performClick()
        for ((name, cap) in listOf("w-edit-capped" to true, "w-edit-quit" to false)) {
            rule.runOnUiThread { f.capped = cap }
            rule.waitForIdle()
            val v = rule.activity.window.decorView
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { v.draw(android.graphics.Canvas(b)) }
            File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
