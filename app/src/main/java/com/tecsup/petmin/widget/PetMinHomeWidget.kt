package com.tecsup.petmin.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.tecsup.petmin.MainActivity
import com.tecsup.petmin.R
import com.tecsup.petmin.data.PetMinDatabase
import com.tecsup.petmin.data.VisualPortion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import com.tecsup.petmin.data.auth.AccountStorage
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.catch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PetMinHomeWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(180.dp, 120.dp),
        DpSize(280.dp, 240.dp), DpSize(280.dp, 360.dp), DpSize(350.dp, 480.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val states = AccountStorage.observeUid(context).flatMapLatest { uid ->
            flow<WidgetMealState> {
                if (uid == null) emit(WidgetMealState.SignedOut)
                else emitAll(WidgetMealRepository(PetMinDatabase.getInstance(context).feedingScheduleDao()).observe()
                    .map { if (AccountStorage.activeUid(context) == uid) it else WidgetMealState.SignedOut })
            }
        }.catch { emit(WidgetMealState.Error) }
        val initial = states.first()
        provideContent {
            val state by states.collectAsState(initial)
            PetMinWidgetContent(state)
        }
    }
}

internal fun widgetFeedingIntent(context: Context) = Intent(context, MainActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    putExtra(PetMinHomeWidgetProvider.EXTRA_OPEN_FEEDING, true)
}

@Composable
internal fun PetMinWidgetContent(state: WidgetMealState) {
    val context = LocalContext.current
    val size = LocalSize.current
    val scale = context.resources.configuration.fontScale
    val compact = size.width < 280.dp || size.height < 240.dp * scale
    val largeText = scale > 1.5f
    val meal = (state as? WidgetMealState.Ready)?.meal
    val title: String
    val detail: String
    val portion: String
    when {
        state is WidgetMealState.SignedOut -> {
            title = "Inicia sesión en PetMin"
            detail = "Toca para entrar a tu cuenta"
            portion = ""
        }
        state is WidgetMealState.Error -> {
            title = context.getString(R.string.widget_error)
            detail = context.getString(R.string.widget_error_detail)
            portion = ""
        }
        meal == null -> {
            title = context.getString(R.string.widget_empty)
            detail = context.getString(R.string.widget_empty_detail)
            portion = context.getString(R.string.widget_empty_portion)
        }
        else -> {
            title = meal.schedule.name
            detail = SimpleDateFormat("HH:mm · EEE d MMM", Locale.forLanguageTag("es-PE"))
                .format(Date(meal.scheduledAtEpochMillis))
            portion = VisualPortion.description(meal.schedule.amountGrams, meal.schedule.portionLevel)
        }
    }
    val open = actionStartActivity(widgetFeedingIntent(context))
    val ink = ColorProvider(Color(0xFF142B50))
    val muted = ColorProvider(Color(0xFF506783))
    Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_petmin_background))
        .clickable(open).semantics { contentDescription = listOf(title, detail, portion).filter { it.isNotBlank() }.joinToString(". ") }
        .padding(if (compact) 10.dp else 16.dp)) {
        if (!compact || scale <= 1.2f) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(R.drawable.petmin_logo), context.getString(R.string.petmin_logo_description), GlanceModifier.size(20.dp))
                Spacer(GlanceModifier.width(6.dp))
                Text("PetMin", GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(Color(0xFF2166CE)), fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                if (!compact) Text(context.getString(R.string.widget_section), style = TextStyle(color = muted, fontSize = 12.sp), maxLines = 1)
            }
        }
        Row(GlanceModifier.fillMaxWidth().defaultWeight().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                if (!compact || !largeText) Text(title, style = TextStyle(color = ink, fontSize = if (compact) 16.sp else 20.sp,
                    fontWeight = FontWeight.Bold), maxLines = if (compact) 1 else 2)
                Text(detail, style = TextStyle(color = muted, fontSize = if (compact) 13.sp else 14.sp), maxLines = if (compact) 1 else 2)
                if (!compact && portion.isNotBlank()) {
                    Spacer(GlanceModifier.height(5.dp))
                    Text(portion, style = TextStyle(color = ink, fontSize = 13.sp), maxLines = 2)
                }
            }
            if (scale <= 1.3f || !compact) {
                Spacer(GlanceModifier.width(8.dp))
                Image(ImageProvider(R.drawable.pet_dog_happy), null, GlanceModifier.size(if (compact) 40.dp else 64.dp))
            }
        }
        if (!compact || scale <= 2f) Box(GlanceModifier.fillMaxWidth().height(if (compact && !largeText) 32.dp else 44.dp)
            .background(ImageProvider(R.drawable.widget_petmin_button)).clickable(open), contentAlignment = Alignment.Center) {
            Text(context.getString(R.string.widget_open_meals), style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1)
        }
    }
}
