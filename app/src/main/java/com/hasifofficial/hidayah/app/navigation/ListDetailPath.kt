package com.hasifofficial.hidayah.app.navigation

/**
 * A back stack split for showing a list and what's open from it side by side: the surah list and
 * a surah, for example. Joined back together ([path]) it is the same stack a phone builds screen
 * by screen, so folding keeps everything open.
 */
data class ListDetailPath(
    /** Screens under the list: the tab's root, and Explore. */
    val before: List<AppRoute>,
    /** The first list, then any opened from it, such as bookmarks. Never empty. */
    val lists: List<AppRoute>,
    /** What is open from the list; empty until something is chosen. */
    val detail: List<AppRoute>,
) {
    val path: List<AppRoute> get() = before + lists + detail

    companion object {
        /** Null when [stack] isn't on a list. */
        fun of(stack: List<AppRoute>): ListDetailPath? {
            val before = stack.takeWhile { it == AppRoute.Explore || AppTab.entries.any { tab -> tab.root == it } }
            val rest = stack.drop(before.size)
            val lists = rest.takeWhile { it.isReadingList }
            if (lists.isEmpty()) return null
            return ListDetailPath(before, lists, rest.drop(lists.size))
        }
    }
}

/** Lists that open something to read. */
val AppRoute.isReadingList: Boolean
    get() = when (this) {
        AppRoute.QuranList, AppRoute.BookmarkList, AppRoute.QuranNoteList, AppRoute.HisnulMuslim, AppRoute.HisnBookmarks -> true
        else -> false
    }
