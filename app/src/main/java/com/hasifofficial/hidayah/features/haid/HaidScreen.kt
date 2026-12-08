package com.hasifofficial.hidayah.features.haid

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.features.haid.components.HaidEstimateCardView
import com.hasifofficial.hidayah.features.haid.components.HaidStatsCardView
import com.hasifofficial.hidayah.features.haid.components.HaidGhuslCard
import com.hasifofficial.hidayah.features.haid.components.HaidHistoryRow
import com.hasifofficial.hidayah.features.haid.components.HaidNoteCard
import com.hasifofficial.hidayah.features.haid.components.HaidQadaOfferCard
import com.hasifofficial.hidayah.features.haid.components.HaidSection
import com.hasifofficial.hidayah.features.haid.components.HaidSetupSheet
import com.hasifofficial.hidayah.features.haid.components.HaidStatusCard
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.AppGradientBackground
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.util.UUID

/**
 * Haid & Nifas: what is happening now, the ghusl reminder, Qada offers, the next-haid estimate
 * and her history. A regular Explore feature that can also be a Home shortcut.
 * Starting, ending and editing a period are screens of their own, pushed over this one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaidScreen(
    onStart: (BleedingKind) -> Unit,
    onEnd: () -> Unit,
    onEdit: (UUID) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel {
        HaidViewModel(
            container.haidManager,
            container.context.applicationContext,
            isQadaAvailable = { container.featureFlags.isEnabled(AppFeature.QADA) },
        )
    }
    val colors = AppColors.current
    val view = LocalView.current

    LifecycleResumeEffect(Unit) {
        viewModel.onAppear()
        onPauseOrDispose { }
    }

    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    AppGradientBackground {
        Scaffold(
            modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.haid_header_title),
                    onBack = onBack,
                    large = true,
                    scrollBehavior = topBarBehavior,
                    actions = { SettingsButton(onOpenSettings) },
                )
            },
        ) { padding ->
            ContentWidth(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                        .padding(bottom = padding.calculateBottomPadding())
                        .animateContentSize(spring(dampingRatio = 0.85f)),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HaidStatusCard(
                        status = viewModel.status,
                        canReopen = viewModel.canReopen,
                        onStart = { onStart(BleedingKind.HAID) },
                        onGaveBirth = { onStart(BleedingKind.NIFAS) },
                        onEnd = onEnd,
                        onReopen = { viewModel.reopen() },
                    )

                    viewModel.guidance?.let { HaidNoteCard(icon = "info.circle", text = it) }

                    viewModel.currentNotices.forEach { notice ->
                        HaidNoteCard(icon = "exclamationmark.circle", text = notice, tint = TrackerColors.orange)
                    }

                    if (viewModel.showsGhuslReminder) HaidGhuslCard(reason = viewModel.ghuslReason, onDone = viewModel::acknowledgeGhusl)

                    viewModel.qadaOffers.forEach { offer ->
                        HaidQadaOfferCard(
                            message = viewModel.qadaOfferMessage(offer),
                            daysText = viewModel.qadaDaysText(offer),
                            days = viewModel.qadaDays(offer),
                            onDaysChange = { viewModel.setQadaDays(it, offer) },
                            onAdd = {
                                viewModel.addToQada(offer)
                                AppHaptics.success(view)
                            },
                            onSkip = { viewModel.skipQadaOffer(offer) },
                        )
                    }

                    viewModel.estimateCard?.let { HaidEstimateCardView(it) }
                    viewModel.statsCard?.let { HaidStatsCardView(it) }

                    CalendarRow(onOpenCalendar)

                    HistorySection(viewModel, onEdit)

                    Row(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { viewModel.isSetupPresented = true }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(SymbolIcon.vector("lock"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(12.dp))
                        Text(viewModel.privacyFooter, fontSize = 12.sp, color = colors.textGray)
                    }
                }
            }
        }
    }

    if (viewModel.isSetupPresented) {
        HaidSetupSheet(
            initialMadhab = viewModel.madhab,
            canDismiss = container.haidManager.hasCompletedSetup,
            onContinue = viewModel::completeSetup,
            onDismiss = { viewModel.isSetupPresented = false },
        )
    }
}

@Composable
private fun CalendarRow(onClick: () -> Unit) {
    val colors = AppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.backgroundGray)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(Illustration.haidCalendar, 36.dp)
        Text(
            stringResource(R.string.haid_calendar_open),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(13.dp))
    }
}

@Composable
private fun HistorySection(viewModel: HaidViewModel, onEdit: (UUID) -> Unit) {
    val rows = viewModel.history
    if (rows.isEmpty()) return
    val colors = AppColors.current
    // Title above the card, like Qada Fasting's section titles.
    HaidSection(
        title = stringResource(R.string.haid_history_section),
        cornerRadius = 20,
        contentSpacing = 4.dp,
        titleTopPadding = 4.dp,
    ) {
        rows.forEachIndexed { index, row ->
            HaidHistoryRow(row) { onEdit(row.id) }
            if (index != rows.lastIndex) HorizontalDivider(color = colors.textGray.copy(alpha = 0.15f))
        }
    }
}
