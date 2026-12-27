package com.hasifofficial.hidayah.shared.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Maps the app's icon names (SF Symbol-style, and saved in user data for custom category
 * icons) to Material icons. Do not rename them: saved categories refer to them.
 */
object SymbolIcon {
    /** Icons offered when creating a custom tracker category. */
    val categoryChoices = listOf(
        "folder", "bookmark", "star", "heart", "flag", "calendar", "alarm", "moon.stars",
        "sunrise", "sun.max", "book", "checklist", "drop", "figure.walk", "hands.and.sparkles", "hands.and.sparkles.fill", "sparkles",
    )

    fun vector(name: String): ImageVector = when (name) {
        // Tabs & navigation
        "sidebar.leading" -> Icons.Filled.Menu
        "house" -> Icons.Outlined.Home
        "house.fill" -> Icons.Filled.Home
        "book" -> Icons.AutoMirrored.Outlined.MenuBook
        "book.fill", "book.pages", "text.book.closed", "character.book.closed" -> Icons.AutoMirrored.Filled.MenuBook
        "book.closed", "book.closed.fill" -> Icons.Filled.Book
        "checklist.unchecked", "checklist" -> Icons.Outlined.Checklist
        "checklist.checked" -> Icons.Filled.Checklist
        "magnifyingglass" -> Icons.Filled.Search
        "chevron.left", "chevron.backward" -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
        "chevron.right" -> Icons.AutoMirrored.Filled.KeyboardArrowRight
        "chevron.down" -> Icons.Filled.KeyboardArrowDown
        "chevron.up.chevron.down" -> Icons.Filled.UnfoldMore
        "arrow.right" -> Icons.AutoMirrored.Filled.ArrowForward
        "arrow.up" -> Icons.Filled.ArrowUpward
        "arrow.up.arrow.down" -> Icons.Filled.SwapVert
        "arrow.up.right" -> Icons.AutoMirrored.Filled.OpenInNew
        "arrow.clockwise", "clock.arrow.circlepath" -> Icons.Filled.Refresh
        "arrow.counterclockwise" -> Icons.Filled.Undo
        "xmark" -> Icons.Filled.Close
        // Qibla in AR
        "arkit" -> Icons.Filled.ViewInAr
        "camera" -> Icons.Filled.PhotoCamera
        "arrow.turn.up.right" -> Icons.Filled.TurnRight
        "arrow.turn.up.left" -> Icons.Filled.TurnLeft
        "location.north.line" -> Icons.Filled.Navigation
        "xmark.circle.fill" -> Icons.Filled.Cancel
        "ellipsis" -> Icons.Filled.MoreHoriz
        "square.and.arrow.up" -> Icons.Filled.Share
        "slider.horizontal.3" -> Icons.Filled.Tune
        "square.grid.2x2" -> Icons.Outlined.GridView
        "square.grid.2x2.fill" -> Icons.Filled.GridView
        "rectangle.split.3x1" -> Icons.Filled.ViewColumn
        // Categories
        "sunrise", "sunrise.fill" -> Icons.Filled.WbTwilight
        "sunset" -> Icons.Outlined.WbTwilight
        "moon" -> Icons.Outlined.DarkMode
        "circle.lefthalf.filled" -> Icons.Filled.Contrast
        "character.bubble" -> Icons.Filled.Translate
        "moon.stars", "moon.stars.fill" -> Icons.Filled.NightsStay
        "sun.max" -> Icons.Filled.WbSunny
        "sun.min" -> Icons.Outlined.WbSunny
        "sun.haze" -> Icons.Filled.WbCloudy
        "sun.dust" -> Icons.Filled.Brightness5
        "sun.horizon", "sun.horizon.fill" -> Icons.Filled.WbTwilight
        "bed.double" -> Icons.Filled.Bed
        "folder" -> Icons.Filled.Folder
        "bookmark" -> Icons.Outlined.BookmarkBorder
        "bookmark.fill" -> Icons.Filled.Bookmark
        "star" -> Icons.Outlined.StarBorder
        "star.fill" -> Icons.Filled.Star
        "star.circle.fill" -> Icons.Filled.Stars
        "heart" -> Icons.Outlined.FavoriteBorder
        "flag" -> Icons.Outlined.Flag
        "calendar.badge.plus" -> Icons.Filled.EditCalendar
        "exclamationmark.circle.fill" -> Icons.Filled.Error
        "exclamationmark.circle" -> Icons.Outlined.ErrorOutline
        "calendar" -> Icons.Filled.CalendarMonth
        "calendar.badge.clock" -> Icons.Outlined.EventRepeat
        "alarm" -> Icons.Filled.Alarm
        "drop" -> Icons.Outlined.WaterDrop
        "drop.fill" -> Icons.Filled.WaterDrop
        "figure.walk" -> Icons.AutoMirrored.Filled.DirectionsWalk
        "hands.and.sparkles", "hands.and.sparkles.fill", "sparkles" -> Icons.Filled.AutoAwesome
        // Tracker & status
        "flame", "flame.fill" -> Icons.Filled.LocalFireDepartment
        "trophy", "trophy.fill" -> Icons.Filled.EmojiEvents
        "lock.fill" -> Icons.Filled.Lock
        "lock" -> Icons.Outlined.Lock
        "seal.fill" -> Icons.Filled.Verified
        "bolt.fill" -> Icons.Filled.Bolt
        "checkmark" -> Icons.Filled.Check
        "checkmark.circle" -> Icons.Outlined.CheckCircle
        "checkmark.circle.fill" -> Icons.Filled.CheckCircle
        "circle" -> Icons.Outlined.Circle
        "circle.fill" -> Icons.Filled.Circle
        "circle.dashed" -> Icons.Outlined.Circle
        "circle.grid.3x3.fill" -> Icons.Filled.Apps
        "plus" -> Icons.Filled.Add
        "plus.circle" -> Icons.Outlined.AddCircleOutline
        "plus.circle.fill" -> Icons.Filled.AddCircle
        "pencil.circle.fill" -> Icons.Filled.Edit
        "infinity" -> Icons.Filled.AllInclusive
        "number" -> Icons.Filled.Tag
        "info.circle" -> Icons.Outlined.Info
        "paintpalette" -> Icons.Outlined.Palette
        "exclamationmark.triangle" -> Icons.Filled.Warning
        "hand.tap" -> Icons.Filled.TouchApp
        // Qibla
        "location.north.circle.fill" -> Icons.Filled.Explore
        "location.circle" -> Icons.Filled.MyLocation
        "location.slash" -> Icons.Filled.LocationOff
        // Prayer Times
        "clock" -> Icons.Outlined.Schedule
        "clock.fill" -> Icons.Filled.Schedule
        "location" -> Icons.Outlined.LocationOn
        "location.fill" -> Icons.Filled.NearMe
        "mappin.circle" -> Icons.Outlined.Place
        "map" -> Icons.Outlined.Map
        "function" -> Icons.Filled.Functions
        "globe.europe.africa" -> Icons.Filled.Public
        "plus.forwardslash.minus" -> Icons.Outlined.Exposure
        "iphone.radiowaves.left.and.right" -> Icons.Outlined.Vibration
        "iphone.slash" -> Icons.Outlined.MobileOff
        "wave.3.up" -> Icons.Filled.Sensors
        "hourglass" -> Icons.Filled.HourglassBottom
        "clock.badge.exclamationmark" -> Icons.Filled.MoreTime
        "speaker.slash" -> Icons.AutoMirrored.Filled.VolumeOff
        "speaker.wave.2" -> Icons.AutoMirrored.Filled.VolumeUp
        // Rakaat
        "figure.mind.and.body" -> Icons.Filled.SelfImprovement
        "iphone" -> Icons.Filled.Smartphone
        "moon.fill" -> Icons.Filled.DarkMode
        "minus" -> Icons.Filled.Remove
        "checkmark.seal.fill" -> Icons.Filled.Verified
        // Reader & media
        "play.fill" -> Icons.Filled.PlayArrow
        "pause.fill" -> Icons.Filled.Pause
        "music.note" -> Icons.Filled.MusicNote
        "speaker.wave.2.bubble" -> Icons.AutoMirrored.Filled.VolumeUp
        "textformat.size", "textformat.size.larger", "textformat.size.smaller" -> Icons.Filled.FormatSize
        "text.bubble", "message.fill" -> Icons.AutoMirrored.Filled.Message
        "safari.fill" -> Icons.Filled.Public
        "safari" -> Icons.Outlined.Explore
        "camera.fill" -> Icons.Filled.CameraAlt
        "gear", "gearshape" -> Icons.Filled.Settings
        // Settings & forms
        "globe" -> Icons.Filled.Language
        "bell" -> Icons.Outlined.Notifications
        "bell.fill" -> Icons.Filled.Notifications
        "bell.slash" -> Icons.Outlined.NotificationsOff
        "trash", "trash.fill" -> Icons.Outlined.Delete
        "minus.circle.fill" -> Icons.Filled.RemoveCircle
        "line.3.horizontal" -> Icons.Filled.DragHandle
        "envelope", "envelope.fill" -> Icons.Outlined.Email
        "square.and.pencil", "pencil" -> Icons.Outlined.Edit
        // Quran notes
        "note.text" -> Icons.AutoMirrored.Outlined.StickyNote2
        "note.text.fill" -> Icons.AutoMirrored.Filled.StickyNote2
        "note.text.badge.plus" -> Icons.AutoMirrored.Outlined.NoteAdd
        else -> Icons.Filled.Circle
    }
}
