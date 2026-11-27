package com.hasifofficial.hidayah.features.rakaat

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch

private data class GuideStep(@DrawableRes val illustration: Int, @StringRes val titleRes: Int, @StringRes val bodyRes: Int)

private val steps = listOf(
    GuideStep(Illustration.rakaatPlacement, R.string.rakaat_how_picture_place, R.string.rakaat_guide_place_detail),
    GuideStep(Illustration.rakaatSujood, R.string.rakaat_how_picture_sujood, R.string.rakaat_guide_sujood_detail),
)

/** How to place the phone, one illustrated page per step, laid out like What's New so the two feel the same. */
@Composable
fun RakaatGuideDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        GuideContent(onDismiss)
    }
}

@Composable
private fun GuideContent(onDismiss: () -> Unit) {
    val colors = AppColors.current
    val pagerState = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == steps.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.appBackground)
            .safeDrawingPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.rakaat_guide_title),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(
                onClick = onDismiss,
                enabled = !isLastPage,
                modifier = Modifier.alpha(if (isLastPage) 0f else 1f),
            ) {
                Text(stringResource(R.string.rakaat_guide_skip), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            StepPage(steps[page])
        }

        PageDots(count = steps.size, current = pagerState.currentPage, modifier = Modifier.padding(bottom = 20.dp))

        Box(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp), contentAlignment = Alignment.Center) {
            AppPrimaryButton(
                title = stringResource(if (isLastPage) R.string.rakaat_done else R.string.rakaat_guide_next),
                icon = if (isLastPage) "checkmark" else "arrow.right",
                isEnabled = true,
                onClick = {
                    if (isLastPage) onDismiss() else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier.widthIn(max = 420.dp),
            )
        }
    }
}

@Composable
private fun StepPage(step: GuideStep) {
    val colors = AppColors.current
    // Centred when it fits; scrolls at large text sizes or in landscape.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pageHeight = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = pageHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            val painter = painterResource(step.illustration)
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .heightIn(max = pageHeight * 0.5f)
                    .padding(horizontal = 8.dp)
                    // The vectors are drawn small, so size them by the width rather than their own size.
                    .aspectRatio(painter.intrinsicSize.width / painter.intrinsicSize.height),
            )
            Column(
                Modifier.widthIn(max = 420.dp).semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(step.titleRes), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.title, textAlign = TextAlign.Center)
                Text(stringResource(step.bodyRes), fontSize = 16.sp, lineHeight = 22.sp, color = colors.textGray, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val description = stringResource(R.string.rakaat_guide_page_format, current + 1, count)
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(if (selected) 22.dp else 7.dp, label = "dotWidth")
            val color by animateColorAsState(if (selected) colors.lightGreen else colors.textGray.copy(alpha = 0.25f), label = "dotColor")
            Box(Modifier.size(width = width, height = 7.dp).clip(CircleShape).background(color))
        }
    }
}
