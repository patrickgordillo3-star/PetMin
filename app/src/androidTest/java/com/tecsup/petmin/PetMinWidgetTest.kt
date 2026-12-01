package com.tecsup.petmin

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import kotlinx.coroutines.runBlocking
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import com.tecsup.petmin.data.FeedingScheduleEntity
import com.tecsup.petmin.data.ScheduledMeal
import com.tecsup.petmin.widget.PetMinHomeWidgetProvider
import com.tecsup.petmin.widget.PetMinWidgetContent
import com.tecsup.petmin.widget.WidgetMealState
import com.tecsup.petmin.widget.widgetFeedingIntent
import java.io.File
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalGlanceApi::class)
class PetMinWidgetTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val baseContext = instrumentation.targetContext

    @Test fun expandedWidgetShowsStoredPortionAndRealScheduleFields(): Unit = runBlocking {
        val meal = ScheduledMeal(FeedingScheduleEntity(timeMinutes = 600, amountGrams = null,
            name = "Comida de prueba", portionLevel = 63), 1_800_000_000_000L)
        val context = contextWithFont(1f)
        val views = SnapshotWidget(WidgetMealState.Ready(meal)).compose(context, size = DpSize(320.dp, 240.dp))
        instrumentation.runOnMainSync {
            val view = render(context, views, 320, 240)
            assertEquals("Comida de prueba", textViews(view).first { it.text.toString() == "Comida de prueba" }.text.toString())
            assertEquals("Porción media · ajuste 63", textViews(view).first { it.text.toString().contains("ajuste 63") }.text.toString())
            assertFalse(allViews(view).any { it.contentDescription?.contains("dispensado") == true })
            assertReadable(view)
            capture(context, view, "widget-amplio")
        }
    }

    @Test fun compactWidgetFitsSmallHostWithLargeSystemTextAndKeepsFullAccessibleDescription(): Unit = runBlocking {
        val context = contextWithFont(1.5f)
        val views = SnapshotWidget(WidgetMealState.Ready(null)).compose(context, size = DpSize(180.dp, 120.dp))
        instrumentation.runOnMainSync {
            val view = render(context, views, 180, 120)
            assertFalse(textViews(view).any { it.text.toString() == "PetMin" })
            assertTrue(allViews(view).any { it.contentDescription?.contains("Pide ayuda a un adulto") == true })
            assertReadable(view)
            capture(context, view, "widget-compacto-letra-grande")
        }
    }

    @Test fun loadFailureDoesNotInventAMealOrPortion(): Unit = runBlocking {
        val context = contextWithFont(1f)
        val views = SnapshotWidget(WidgetMealState.Error).compose(context, size = DpSize(320.dp, 240.dp))
        instrumentation.runOnMainSync {
            val view = render(context, views, 320, 240)
            assertTrue(textViews(view).any { it.text.toString() == context.getString(R.string.widget_error) })
            assertFalse(textViews(view).any { it.text.toString().contains("ajuste") })
        }
    }

    @Test fun widgetOpensFeedingWithoutAnyServoOrMissionCommand() {
        val intent = widgetFeedingIntent(baseContext)
        assertEquals(MainActivity::class.java.name, intent.component!!.className)
        assertTrue(intent.getBooleanExtra(PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING, false))
        assertEquals(setOf(PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING), intent.extras!!.keySet())
    }

    private class SnapshotWidget(private val state: WidgetMealState) : GlanceAppWidget() {
        override val sizeMode = SizeMode.Exact
        override suspend fun provideGlance(context: Context, id: GlanceId) {
            provideContent { PetMinWidgetContent(state) }
        }
    }

    private fun contextWithFont(scale: Float): Context = baseContext.createConfigurationContext(
        Configuration(baseContext.resources.configuration).apply { fontScale = scale })

    private fun render(context: Context, views: android.widget.RemoteViews, width: Int, height: Int): View {
        val view = views.apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        val w = (width * density).toInt()
        val h = (height * density).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        return view
    }

    private fun allViews(view: View): List<View> = listOf(view) +
        if (view is ViewGroup) (0 until view.childCount).flatMap { allViews(view.getChildAt(it)) } else emptyList()

    private fun textViews(view: View) = allViews(view).filterIsInstance<TextView>()

    private fun assertReadable(view: View) {
        textViews(view).filter { it.visibility == View.VISIBLE && it.text.isNotEmpty() }.forEach { text ->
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
