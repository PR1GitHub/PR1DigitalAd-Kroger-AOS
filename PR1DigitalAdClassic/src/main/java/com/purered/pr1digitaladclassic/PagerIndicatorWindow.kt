package com.purered.pr1digitaladclassic

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Which pages the indicator strip shows.
 *
 * The strip holds [visibleCount] dots out of [pageCount] pages. A dot on an end that still
 * has pages beyond it is drawn small, and that dot is the way to the next set: landing on
 * it slides the strip one set along, with that dot carried over as the overlap - the small
 * last dot becomes the first dot of the next set, and the small first dot becomes the last
 * dot of the previous one.
 *
 * The strip never wraps. On the first and the last set the end dot is an ordinary dot, so
 * stepping through the dots always runs out; only the pager itself loops.
 */
@Stable
internal class PagerIndicatorWindow(
    private val pageCount: Int,
    private val visibleCount: Int,
    initialPage: Int,
) {
    private val maxStart = (pageCount - visibleCount).coerceAtLeast(0)

    // One set along, keeping one dot in common with the set it came from.
    private val step = (visibleCount - 1).coerceAtLeast(1)

    // Snapshot state like the rest, so a composition that is thrown away takes the page
    // it was told about with it.
    private var page by mutableIntStateOf(initialPage)

    /** Index of the page under the first dot. */
    var start by mutableIntStateOf((initialPage / visibleCount * visibleCount).coerceIn(0, maxStart))
        private set

    /**
     * True while the latest change is one that moved the strip. That is the moment the
     * range of pages on show is worth announcing; an ordinary page change is not.
     */
    var movedLast by mutableStateOf(false)
        private set

    /** Index of the page under the last dot. */
    val end: Int get() = start + visibleCount - 1
    val hasMoreBefore: Boolean get() = start > 0
    val hasMoreAfter: Boolean get() = end < pageCount - 1

    /** The small last dot: there are pages after it, and landing on it brings them in. */
    fun opensNext(index: Int): Boolean = visibleCount > 1 && index == end && hasMoreAfter

    /** The small first dot: there are pages before it, and landing on it brings them in. */
    fun opensPrevious(index: Int): Boolean = visibleCount > 1 && index == start && hasMoreBefore

    /**
     * Follows the pager. Covers every way the page can change - a dot, a swipe, an
     * accessibility scroll action, the pager looping round.
     */
    fun onPageChanged(newPage: Int) {
        if (newPage == page) return
        val previous = page
        page = newPage
        moveTo(
            when {
                // Off the strip altogether (a swipe past the end dot, or the pager looping
                // round): slide just far enough to keep one dot of the old set in view.
                newPage > end -> maxOf(newPage - 1, newPage - (visibleCount - 1))
                newPage < start -> minOf(newPage, newPage - (visibleCount - 2))
                // Arrived on the small end dot, travelling towards that end.
                opensNext(newPage) && newPage > previous -> newPage
                opensPrevious(newPage) && newPage < previous -> newPage - (visibleCount - 1)
                else -> start
            }
        )
    }

    /** Slides one set forward without changing the page. */
    fun showNext() = moveTo(start + step)

    /** Slides one set back without changing the page. */
    fun showPrevious() = moveTo(start - step)

    private fun moveTo(newStart: Int) {
        val clamped = newStart.coerceIn(0, maxStart)
        movedLast = clamped != start
        start = clamped
    }
}
