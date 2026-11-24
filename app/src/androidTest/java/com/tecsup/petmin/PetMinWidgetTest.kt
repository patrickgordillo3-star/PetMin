package com.tecsup.petmin

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.ScheduledMeal
import com.tecsup.petmin.widget.PetMinHomeWidgetProvider
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class PetMinWidgetTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val baseContext = instrumentation.targetContext

    @Test fun expandedWidgetShowsStoredPortionAndRealScheduleFields() {
        val meal = ScheduledMeal(FeedingScheduleEntity(timeMinutes = 600, amountGrams = null,
            name = "Comida de prueba", portionLevel = 63), 1_800_000_000_000L)
        instrumentation.runOnMainSync {
            val context = contextWithFont(1f)
            val view = render(context, meal, false, 320, 240)
            assertEquals("Comida de prueba", view.findViewById<TextView>(R.id.widget_meal_name).text.toString())
            assertEquals("Porción media · ajuste 63", view.findViewById<TextView>(R.id.widget_meal_portion).text.toString())
            assertFalse(view.contentDescription.toString().contains("dispensado"))
            assertReadable(view)
            capture(context, view, "widget-amplio")
        }
    }

    @Test fun compactWidgetFitsSmallHostWithLargeSystemTextAndKeepsFullAccessibleDescription() {
        instrumentation.runOnMainSync {
            val context = contextWithFont(1.5f)
            val view = render(context, null, true, 180, 120)
            assertEquals(View.GONE, view.findViewById<View>(R.id.widget_header).visibility)
            assertTrue(view.contentDescription.toString().contains("Pide ayuda a un adulto"))
            assertReadable(view)
            capture(context, view, "widget-compacto-letra-grande")
        }
    }

    @Test fun loadFailureDoesNotInventAMealOrPortion() {
        instrumentation.runOnMainSync {
            val context = contextWithFont(1f)
            val views = PetMinHomeWidgetProvider.createViews(context, 0, null, false, loadFailed = true)
            val view = views.apply(context, FrameLayout(context))
            assertEquals(context.getString(R.string.widget_error), view.findViewById<TextView>(R.id.widget_meal_name).text.toString())
            assertEquals("", view.findViewById<TextView>(R.id.widget_meal_portion).text.toString())
        }
    }

    private fun contextWithFont(scale: Float): Context = baseContext.createConfigurationContext(
        Configuration(baseContext.resources.configuration).apply { fontScale = scale })

    private fun render(context: Context, meal: ScheduledMeal?, compact: Boolean, width: Int, height: Int): View {
        val view = PetMinHomeWidgetProvider.createViews(context, 0, meal, compact).apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        val w = (width * density).toInt()
        val h = (height * density).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        return view
    }

    private fun assertReadable(view: View) {
        for (id in listOf(R.id.widget_meal_name, R.id.widget_meal_time, R.id.widget_open_app)) {
            val text = view.findViewById<TextView>(id)
            assertTrue("El texto del widget debe caber verticalmente: ${text.text}",
                text.layout.height <= text.height - text.compoundPaddingTop - text.compoundPaddingBottom)
        }
    }

    private fun capture(context: Context, view: View, name: String) {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val directory = File(context.getExternalFilesDir(null), "widget-review").apply { mkdirs() }
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
