package app.wildling

import android.graphics.Bitmap
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import app.wildling.data.DemoSeed
import app.wildling.domain.Lang
import app.wildling.notify.LodgeWidget
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The home-screen widget (#15) drawn at two sizes into app/build/art/screens (run with `-Prender`). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ru-w393dp-h800dp-xxhdpi")
class RenderWidget {
    @Test fun render() {
        Lang.ru = true
        val ctx = ApplicationProvider.getApplicationContext<WildlingApp>()
        val c = ctx.container
        runBlocking { DemoSeed.seedIfEmpty(c) }
        val out = File(System.getProperty("render.out") ?: "build/art", "screens").apply { mkdirs() }
        val dp = ctx.resources.displayMetrics.density
        for ((name, size) in listOf("w-widget-4x2" to (330 to 180), "w-widget-4x3" to (330 to 270))) {
            val fit = LodgeWidget.rowsFor(size.second)
            val v = runBlocking { LodgeWidget.views(ctx, fit) }
            val parent = FrameLayout(ctx)
            val view = v.apply(ctx, parent)
            val w = (size.first * dp).toInt(); val h = (size.second * dp).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, w, h)
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            b.eraseColor(0xFF5C6B7A.toInt())
            view.draw(android.graphics.Canvas(b))
            File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
