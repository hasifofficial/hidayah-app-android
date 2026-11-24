package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel

/** The activity's ViewModel store, provided by `RootScreen` outside the per-screen nav entries. */
val LocalActivityViewModelStoreOwner = staticCompositionLocalOf<ViewModelStoreOwner?> { null }

/**
 * A ViewModel shared by every screen in the activity, for state that must survive leaving
 * and reopening a screen or switching tabs (the iOS app holds these in `RootView`).
 * Per-screen ViewModels use plain `viewModel { ... }`, which nav entries scope to the entry.
 */
@Composable
inline fun <reified VM : ViewModel> sharedViewModel(
    key: String? = null,
    noinline initializer: CreationExtras.() -> VM,
): VM = viewModel(
    viewModelStoreOwner = checkNotNull(LocalActivityViewModelStoreOwner.current),
    key = key,
    initializer = initializer,
)
