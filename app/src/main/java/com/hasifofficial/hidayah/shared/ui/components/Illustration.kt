package com.hasifofficial.hidayah.shared.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hasifofficial.hidayah.R

object Illustration {
    @DrawableRes val quranClosed = R.drawable.illustration_quran_closed
    @DrawableRes val quran = R.drawable.illustration_quran
    @DrawableRes val bookmark = R.drawable.illustration_bookmark
    @DrawableRes val mathurat = R.drawable.illustration_mathurat
    @DrawableRes val mathuratEvening = R.drawable.illustration_mathurat_evening
    @DrawableRes val calendar = R.drawable.illustration_calendar
    @DrawableRes val search = R.drawable.illustration_search
    @DrawableRes val tasbih = R.drawable.illustration_tasbih
    @DrawableRes val qibla = R.drawable.illustration_qibla
    @DrawableRes val rakaat = R.drawable.illustration_rakaat

    /**
     * Rakaat counter: where to place the phone on the mat, and the forehead coming down over it
     * in sujood. Vectors, wider than square.
     */
    @DrawableRes val rakaatPlacement = R.drawable.illustration_rakaat_placement
    @DrawableRes val rakaatSujood = R.drawable.illustration_rakaat_sujood

    /** Rakaat counter setup rows: the placement guide and focus mode. */
    @DrawableRes val rakaatPhone = R.drawable.illustration_rakaat_phone
    @DrawableRes val rakaatFocus = R.drawable.illustration_rakaat_focus
    @DrawableRes val tracker = R.drawable.illustration_tracker
    @DrawableRes val qada = R.drawable.illustration_qada

    /**
     * Qada fasting Ramadan cards: a crescent while days are still owed, a full moon with a tick
     * once they're all made up.
     */
    @DrawableRes val qadaMoon = R.drawable.illustration_qada_moon
    @DrawableRes val qadaMoonFull = R.drawable.illustration_qada_moon_full
    @DrawableRes val all = R.drawable.illustration_all

    /**
     * Haid & Nifas: a rose drop and crescent for the feature, a heart inside the nifas ring, teal
     * drops on the ghusl card, and a rose calendar for the estimate and the calendar row.
     */
    @DrawableRes val haid = R.drawable.illustration_haid
    @DrawableRes val nifas = R.drawable.illustration_nifas
    @DrawableRes val ghusl = R.drawable.illustration_ghusl
    @DrawableRes val haidCalendar = R.drawable.illustration_haid_calendar

    /**
     * Task editor headers: the tracker's clipboard with a new row or a pencil, and the tiles with
     * an empty slot for a new category.
     */
    @DrawableRes val taskAdd = R.drawable.illustration_task_add
    @DrawableRes val taskEdit = R.drawable.illustration_task_edit
    @DrawableRes val categoryAdd = R.drawable.illustration_category_add

    /**
     * Quran notes: a green spiral notepad for the Notes list, with a plus or a pencil for the note
     * editor's header.
     */
    @DrawableRes val note = R.drawable.illustration_note
    @DrawableRes val noteAdd = R.drawable.illustration_note_add
    @DrawableRes val noteEdit = R.drawable.illustration_note_edit

    /** The size of an illustration in an empty state. */
    val emptyStateSize: Dp = 96.dp
}

@Composable
fun IllustrationImage(@DrawableRes res: Int, size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}
