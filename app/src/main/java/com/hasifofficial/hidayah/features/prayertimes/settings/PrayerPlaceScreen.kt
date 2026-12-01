package com.hasifofficial.hidayah.features.prayertimes.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.PrayerPlace
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import com.hasifofficial.hidayah.features.prayertimes.PrayerSystemSettings
import com.hasifofficial.hidayah.features.prayertimes.rememberLocationRequest
import com.hasifofficial.hidayah.shared.ui.components.SettingsRowIcon
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** Chooses where prayer times are for: the device's location or a city. */
@Composable
fun PrayerPlaceScreen(onBack: () -> Unit) {
    val viewModel = rememberPrayerSettingsViewModel()
    var text by rememberSaveable { mutableStateOf("") }

    PrayerSettingsScaffold(stringResource(R.string.prayer_setting_place_title), onBack) {
        Column(Modifier.fillMaxSize()) {
            SearchField(
                text,
                onChange = {
                    text = it
                    viewModel.search(it)
                },
            )
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                if (text.isEmpty()) {
                    CurrentLocation(viewModel, onBack)
                } else {
                    SearchResults(viewModel, onBack)
                }
            }
        }
    }
}

@Composable
private fun SearchField(text: String, onChange: (String) -> Unit) {
    val colors = AppColors.current
    TextField(
        value = text,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.prayer_place_search_prompt), color = colors.textGray) },
        leadingIcon = { Icon(SymbolIcon.vector("magnifyingglass"), contentDescription = null, tint = colors.textGray) },
        trailingIcon = if (text.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onChange("") }) {
                    Icon(
                        SymbolIcon.vector("xmark.circle.fill"),
                        contentDescription = stringResource(R.string.prayer_place_search_clear),
                        tint = colors.textGray,
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.backgroundGray,
            unfocusedContainerColor = colors.backgroundGray,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = colors.lightGreen,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun CurrentLocation(viewModel: PrayerSettingsViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val useLocation = rememberLocationRequest(
        onGranted = { viewModel.useCurrentLocation(onDone) },
        onDenied = viewModel.manager::locationDenied,
    )
    PlaceRow(
        icon = "location.fill",
        iconTint = AppColors.current.lightGreen,
        title = stringResource(R.string.prayer_setup_use_location),
        detail = if (viewModel.manager.hasPlace) viewModel.placeValue else null,
        isBold = true,
        enabled = !viewModel.isLocating,
        onClick = useLocation,
    ) {
        if (viewModel.isLocating) {
            Spinner()
        } else if (viewModel.isAutomaticPlace) {
            Icon(SymbolIcon.vector("checkmark"), contentDescription = null, tint = AppColors.current.lightGreen, modifier = Modifier.size(20.dp))
        }
    }
    viewModel.locationProblemRes?.let { problem ->
        PrayerSettingsNote(stringResource(problem))
        if (viewModel.manager.problem == PrayerTimesManager.Problem.LOCATION_DENIED) {
            TextButton(onClick = { PrayerSystemSettings.openApp(context) }, modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    stringResource(R.string.prayer_open_system_settings),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.current.lightGreen,
                )
            }
        }
    }
    PrayerSettingsNote(stringResource(R.string.prayer_setup_privacy))
}

@Composable
private fun SearchResults(viewModel: PrayerSettingsViewModel, onDone: () -> Unit) {
    when (val state = viewModel.searchState) {
        PrayerSettingsViewModel.SearchState.Idle -> Unit
        PrayerSettingsViewModel.SearchState.Searching ->
            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) { Spinner() }
        PrayerSettingsViewModel.SearchState.Failed -> PrayerSettingsNote(stringResource(R.string.prayer_place_search_failed))
        is PrayerSettingsViewModel.SearchState.Results -> {
            if (state.places.isEmpty()) PrayerSettingsNote(stringResource(R.string.prayer_place_search_empty))
            var chosen by rememberSaveable { mutableStateOf<String?>(null) }
            state.places.forEach { place: PrayerPlace ->
                val key = "${place.name}|${place.region}"
                PlaceRow(
                    icon = "mappin.circle",
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    title = place.name,
                    detail = place.region,
                    enabled = !viewModel.isSelectingPlace,
                    onClick = {
                        chosen = key
                        viewModel.selectPlace(place, onDone)
                    },
                ) {
                    if (viewModel.isSelectingPlace && chosen == key) Spinner()
                }
            }
        }
    }
}

@Composable
private fun PlaceRow(
    icon: String,
    iconTint: Color,
    title: String,
    detail: String?,
    onClick: () -> Unit,
    isBold: Boolean = false,
    enabled: Boolean = true,
    trailing: @Composable () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon, iconTint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = if (isBold) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (detail != null) Text(detail, fontSize = 12.sp, lineHeight = 16.sp, color = AppColors.current.textGray)
        }
        trailing()
    }
}

@Composable
private fun Spinner() {
    CircularProgressIndicator(color = AppColors.current.lightGreen, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
}
