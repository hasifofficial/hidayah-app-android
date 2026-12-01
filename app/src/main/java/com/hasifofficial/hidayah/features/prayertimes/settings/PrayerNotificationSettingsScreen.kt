package com.hasifofficial.hidayah.features.prayertimes.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.AzanSound
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.features.prayertimes.PrayerSystemSettings
import com.hasifofficial.hidayah.features.prayertimes.rememberCanScheduleExact
import com.hasifofficial.hidayah.features.prayertimes.rememberOnResume
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.components.SettingsRowIcon
import com.hasifofficial.hidayah.shared.ui.components.SettingsSectionHeader
import com.hasifofficial.hidayah.shared.ui.components.SettingsToggleRow
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Which prayers notify, the early reminder, the wording and the azan that plays. */
@Composable
fun PrayerNotificationSettingsScreen(onBack: () -> Unit) {
    val viewModel = rememberPrayerSettingsViewModel()
    val context = LocalContext.current
    val isAllowed by rememberOnResume { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val canScheduleExact by rememberCanScheduleExact()
    var selection by rememberSaveable { mutableStateOf<PrayerSelection?>(null) }

    DisposableEffect(viewModel) { onDispose { viewModel.stopPreview() } }

    PrayerSettingsScaffold(stringResource(R.string.prayer_setting_notification_title), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            if (!isAllowed) {
                AccessRow(
                    stringResource(R.string.prayer_notifications_denied),
                    stringResource(R.string.prayer_open_system_settings),
                ) { PrayerSystemSettings.openNotifications(context) }
            }
            val isOn = viewModel.settings.notificationsEnabled
            if (isOn && !canScheduleExact) {
                AccessRow(
                    stringResource(R.string.prayer_exact_alarm_message),
                    stringResource(R.string.prayer_exact_alarm_action),
                ) { PrayerSystemSettings.openExactAlarms(context) }
            }

            SettingsToggleRow(
                icon = "bell",
                title = stringResource(R.string.prayer_setting_notification_toggle),
                checked = isOn,
                onCheckedChange = viewModel::updateNotificationsEnabled,
            )
            if (!isOn) return@Column

            SettingsSectionHeader(stringResource(R.string.prayer_setting_prayers_section))
            Prayer.obligatory.forEach { PrayerRow(viewModel, it) }

            if (viewModel.visibleSunnah.isNotEmpty()) {
                SettingsSectionHeader(stringResource(R.string.prayer_setting_sunnah_section))
                viewModel.visibleSunnah.forEach { PrayerRow(viewModel, it) }
            }

            SettingsSectionHeader(stringResource(R.string.prayer_setting_reminder_section))
            SettingsActionRow(
                icon = "alarm",
                title = stringResource(R.string.prayer_setting_reminder_title),
                value = viewModel.reminderValue,
                onClick = { selection = PrayerSelection.REMINDER },
            )

            SettingsSectionHeader(stringResource(R.string.prayer_setting_message_section))
            SettingsActionRow(
                icon = "text.bubble",
                title = stringResource(R.string.prayer_setting_tone_title),
                value = viewModel.toneValue,
                onClick = { selection = PrayerSelection.TONE },
            )
            MessagePreview(viewModel)

            SettingsSectionHeader(stringResource(R.string.prayer_setting_azan_section))
            AzanSound.entries.forEach { sound ->
                AzanRow(sound, isSelected = viewModel.settings.azanSound == sound, onClick = { viewModel.selectAzan(sound) })
            }
            PrayerSettingsNote(stringResource(R.string.prayer_setting_azan_note))
        }
    }

    selection?.let { PrayerSelectionSheet(viewModel, it, onDismiss = { selection = null }) }
}

/** Something in the system settings that keeps the azan from showing on time. */
@Composable
private fun AccessRow(text: String, action: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Color(0xFFFF9500).copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp),
    ) {
        Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
        TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp)) {
            Text(action, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.current.lightGreen)
        }
    }
}

@Composable
private fun PrayerRow(viewModel: PrayerSettingsViewModel, prayer: Prayer) {
    PrayerToggleRow(prayer, checked = viewModel.settings.notifies(prayer), onCheckedChange = { viewModel.setNotifies(prayer, it) })
}

/** The next notification in the chosen tone, drawn like one. */
@Composable
private fun MessagePreview(viewModel: PrayerSettingsViewModel) {
    val colors = AppColors.current
    val (title, body) = viewModel.messagePreview()
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.14f), shape)
            .semantics(mergeDescendants = true) { }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painterResource(R.drawable.hidayah_logo),
            contentDescription = null,
            modifier = Modifier.size(38.dp).background(Color.White, RoundedCornerShape(9.dp)).padding(4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Text(body, fontSize = 13.sp, lineHeight = 18.sp, color = colors.title.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun AzanRow(sound: AzanSound, isSelected: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    val tint = if (sound.isAvailable) MaterialTheme.colorScheme.onSurface else colors.textGray
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = isSelected, enabled = sound.isAvailable, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = when (sound) {
            AzanSound.SYSTEM -> "iphone.radiowaves.left.and.right"
            AzanSound.SILENT -> "speaker.slash"
            else -> "speaker.wave.2"
        }
        SettingsRowIcon(icon, tint)
        Text(stringResource(sound.titleRes), fontSize = 14.sp, color = tint, modifier = Modifier.weight(1f))
        if (sound.isAvailable) {
            Icon(
                SymbolIcon.vector(if (isSelected) "circle.fill" else "circle"),
                contentDescription = null,
                tint = if (isSelected) colors.lightGreen else colors.textGray,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text(stringResource(R.string.prayer_azan_coming_soon), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textGray)
        }
    }
}
