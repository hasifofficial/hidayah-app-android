package com.hasifofficial.hidayah.features.whatsnew

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * Pages through a release's new features. Marks the release seen when it
 * appears. Draws its own opaque background, so it can be shown in a full-screen Dialog.
 */
@Composable
fun WhatsNewScreen(
    onDismiss: () -> Unit,
    release: WhatsNewRelease,
    modifier: Modifier = Modifier,
) {
    val storage = LocalAppContainer.current.deviceStorage
    val colors = AppColors.current
    val pagerState = rememberPagerState { release.features.size }
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == release.features.lastIndex

    LaunchedEffect(release.version) { release.markSeen(storage) }

    // Fetch every page's hosted illustration up front, so later pages are ready when swiped to.
    val context = LocalContext.current
    val isDark = colors.isDark
    LaunchedEffect(release, isDark) {
        release.features.mapNotNull { it.imageUrl(isDark) }.distinct().forEach { url ->
            launch { WhatsNewImageLoader.load(context, url) }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.appBackground)
            .safeDrawingPadding(),
    ) {
        // Header: title and Skip (hidden on the last page).
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.whats_new_title),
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
                Text(stringResource(R.string.whats_new_skip), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            FeaturePage(release.features[page])
        }

        PageDots(count = release.features.size, current = pagerState.currentPage, modifier = Modifier.padding(bottom = 20.dp))

        Box(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp), contentAlignment = Alignment.Center) {
            AppPrimaryButton(
                title = stringResource(if (isLastPage) R.string.whats_new_done else R.string.whats_new_next),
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
private fun FeaturePage(feature: WhatsNewFeature) {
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
            FeatureIllustration(
                feature,
                Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .heightIn(max = pageHeight * 0.5f)
                    .padding(horizontal = 8.dp),
            )
            Column(
                Modifier.widthIn(max = 420.dp).semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    feature.title.resolve(),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    textAlign = TextAlign.Center,
                )
                Text(
                    feature.body.resolve(),
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    color = colors.textGray,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * A page's illustration: the hosted image from the config once it has loaded. Until then, or if it
 * fails, the page's own bundled illustration (only the fallback release has one) or else the
 * placeholder, which has the same shape so nothing moves when the real art arrives.
 */
@Composable
private fun FeatureIllustration(feature: WhatsNewFeature, modifier: Modifier) {
    val context = LocalContext.current
    val url = feature.imageUrl(AppColors.current.isDark)
    val hosted by produceState(initialValue = url?.let(WhatsNewImageLoader::cached), url) {
        value = url?.let { WhatsNewImageLoader.load(context, it) }
    }
    Crossfade(targetState = hosted, animationSpec = tween(250), label = "whatsNewIllustration") { bitmap ->
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier)
        } else {
            Image(
                painter = painterResource(feature.illustration ?: WhatsNewImages.placeholder),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier,
            )
        }
    }
}

/** The text to show: a string resource, or text from the config (which may name a string resource). */
@Composable
private fun WhatsNewText.resolve(): String = when (this) {
    is WhatsNewText.Resource -> stringResource(id)
    is WhatsNewText.Config -> value
}

@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val description = stringResource(R.string.whats_new_page_format, current + 1, count)
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(if (selected) 22.dp else 7.dp, label = "dotWidth")
            val color by animateColorAsState(
                if (selected) colors.lightGreen else colors.textGray.copy(alpha = 0.25f),
                label = "dotColor",
            )
            Box(Modifier.size(width = width, height = 7.dp).clip(CircleShape).background(color))
        }
    }
}
