package com.hasifofficial.hidayah.widget.quicksurah

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.widget.shared.WidgetStyle

/**
 * The Quick Surahs widget: up to three surahs, each opening in the reader. Which surahs is
 * chosen per widget in [QuickSurahConfigureActivity]; until then it shows the defaults.
 */
class QuickSurahWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override val previewSizeMode: PreviewSizeMode = SizeMode.Responsive(setOf(DpSize(320.dp, 160.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { QuickSurahWidgetContent(QuickSurahSelection.read(currentState<Preferences>())) }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { QuickSurahWidgetContent(QuickSurahCatalog.defaultNumbers, interactive = false) }
    }

    companion object {
        const val DEEP_LINK = "hidayahapp://inAppDeeplink/quran"
    }
}

class QuickSurahWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickSurahWidget()
}

/** Each widget's chosen surahs, kept in that widget's own Glance state (removed with it). */
object QuickSurahSelection {
    private val key = stringPreferencesKey("surahs")

    fun read(preferences: Preferences): List<Int> =
        preferences[key]?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.filter { QuickSurahCatalog.surah(it) != null }
            ?.take(QuickSurahCatalog.LIMIT)
            ?.takeIf { it.isNotEmpty() }
            ?: QuickSurahCatalog.defaultNumbers

    suspend fun save(context: Context, id: GlanceId, numbers: List<Int>) {
        updateAppWidgetState(context, id) { it[key] = numbers.take(QuickSurahCatalog.LIMIT).joinToString(",") }
    }
}

/**
 * The widget's content, also used for the live preview in the Widget Guide. The cards stay
 * square at any widget size, and the header and cards are centred as one block.
 * @param interactive false for previews, where tapping should do nothing.
 */
@Composable
fun QuickSurahWidgetContent(numbers: List<Int>, interactive: Boolean = true) {
    val context = LocalContext.current
    val size = LocalSize.current
    val surahs = numbers.mapNotNull(QuickSurahCatalog::surah)

    // Sized for three cards even when fewer are chosen, so cards look the same in every widget.
    val slots = QuickSurahCatalog.LIMIT
    val widthForCards = size.width.value - 2 * Padding
    val heightForCards = size.height.value - 2 * Padding - HeaderHeight - HeaderGap
    val side = minOf((widthForCards - (slots - 1) * CardGap) / slots, heightForCards).coerceAtLeast(48f)
    val blockWidth = slots * side + (slots - 1) * CardGap

    var modifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(ImageProvider(R.drawable.widget_background))
    if (interactive) modifier = modifier.clickable(WidgetStyle.openDeepLink(context, QuickSurahWidget.DEEP_LINK))
    Box(modifier.padding(Padding.dp), contentAlignment = Alignment.Center) {
        Column(GlanceModifier.width(blockWidth.dp)) {
            Row(GlanceModifier.fillMaxWidth().height(HeaderHeight.dp), verticalAlignment = Alignment.CenterVertically) {
                Logo(width = 54)
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    context.getString(R.string.widget_quick_access_title),
                    style = TextStyle(color = WidgetStyle.title, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Image(
                    ImageProvider(R.drawable.illustration_quran_closed),
                    contentDescription = null,
                    modifier = GlanceModifier.size(24.dp),
                )
            }
            Spacer(GlanceModifier.height(HeaderGap.dp))
            Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                surahs.forEachIndexed { index, surah ->
                    if (index > 0) Spacer(GlanceModifier.width(CardGap.dp))
                    SurahCard(surah, side, interactive)
                }
            }
        }
    }
}

private const val Padding = 12f
private const val HeaderHeight = 28f
private const val HeaderGap = 8f
private const val CardGap = 8f

@Composable
private fun SurahCard(surah: QuickSurah, side: Float, interactive: Boolean) {
    val context = LocalContext.current
    var cardModifier = GlanceModifier.size(side.dp).background(ImageProvider(R.drawable.widget_card_background))
    if (interactive) cardModifier = cardModifier.clickable(WidgetStyle.openDeepLink(context, "${QuickSurahWidget.DEEP_LINK}/${surah.number}"))
    // The calligraphy grows with the card, leaving room for the badge above and the name below.
    val nameHeight = (side * 0.34f).toInt().coerceIn(22, 48)
    Column(cardModifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                GlanceModifier.size(20.dp).background(ImageProvider(R.drawable.widget_number_badge)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    surah.number.toString(),
                    style = TextStyle(color = WidgetStyle.lightGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            Image(
                ImageProvider(R.drawable.widget_open_arrow),
                contentDescription = null,
                colorFilter = ColorFilter.tint(WidgetStyle.textGray),
                modifier = GlanceModifier.size(10.dp),
            )
        }
        Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
            val name = WidgetStyle.surahName(context, surah.number, heightDp = nameHeight)
            if (name != null) {
                Image(
                    ImageProvider(name),
                    contentDescription = surah.arabicName,
                    colorFilter = ColorFilter.tint(WidgetStyle.lightGreen),
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxWidth().height(nameHeight.dp),
                )
            } else {
                Text(surah.arabicName, style = TextStyle(color = WidgetStyle.lightGreen, fontSize = 18.sp), maxLines = 1)
            }
        }
        Text(
            surah.englishName,
            style = TextStyle(color = WidgetStyle.textGray, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
            maxLines = 1,
            modifier = GlanceModifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Logo(width: Int) {
    Image(
        ImageProvider(R.drawable.hidayah_logo),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = GlanceModifier.width(width.dp).height((width / 2).dp),
    )
}
