package com.purered.pr1digitaladclassic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PagerIndicatorWindowTest {

    // 51 pages behind 8 dots, as the QA ad shows on a phone.
    private fun window(pageCount: Int = 51, visibleCount: Int = 8, page: Int = 0) =
        PagerIndicatorWindow(pageCount, visibleCount, page)

    private fun PagerIndicatorWindow.range() = start..end

    @Test
    fun startsOnTheFirstSet() {
        val w = window()
        assertEquals(0..7, w.range())
        assertFalse(w.hasMoreBefore)
        assertTrue(w.hasMoreAfter)
        assertFalse(w.movedLast)
    }

    @Test
    fun walkingAcrossTheSetDoesNotMoveIt() {
        val w = window()
        for (page in 1..6) {
            w.onPageChanged(page)
            assertEquals(0..7, w.range())
            assertFalse(w.movedLast)
        }
    }

    @Test
    fun theSmallLastDotBecomesTheFirstDotOfTheNextSet() {
        val w = window(page = 3)
        assertTrue(w.opensNext(7))
        w.onPageChanged(7)
        assertEquals(7..14, w.range())
        assertTrue(w.movedLast)
    }

    @Test
    fun theSmallFirstDotBecomesTheLastDotOfThePreviousSet() {
        val w = window(page = 3)
        w.onPageChanged(7)
        w.onPageChanged(10)
        assertTrue(w.opensPrevious(7))
        w.onPageChanged(7)
        assertEquals(0..7, w.range())
        assertTrue(w.movedLast)
    }

    @Test
    fun theNextPageChangeAfterASlideIsAnOrdinaryOne() {
        val w = window(page = 6)
        w.onPageChanged(7)
        assertTrue(w.movedLast)
        w.onPageChanged(8)
        assertEquals(7..14, w.range())
        assertFalse(w.movedLast)
    }

    @Test
    fun swipingForwardReachesEveryPageInOverlappingSets() {
        val w = window()
        val starts = mutableListOf(w.start)
        for (page in 1..50) {
            w.onPageChanged(page)
            assertTrue("page $page is on the strip", page in w.range())
            if (w.start != starts.last()) starts += w.start
        }
        // Each set starts on the last dot of the one before; the final set stays full.
        assertEquals(listOf(0, 7, 14, 21, 28, 35, 42, 43), starts)
        assertEquals(43..50, w.range())
        assertFalse(w.hasMoreAfter)
    }

    @Test
    fun swipingBackRetracesTheSets() {
        val w = window()
        for (page in 1..50) w.onPageChanged(page)
        for (page in 49 downTo 0) {
            w.onPageChanged(page)
            assertTrue("page $page is on the strip", page in w.range())
        }
        assertEquals(0..7, w.range())
        assertFalse(w.hasMoreBefore)
    }

    @Test
    fun steppingBackOffTheFirstDotKeepsThatDotInView() {
        val w = window(page = 6)
        w.onPageChanged(7)          // strip is now 7..14, page 7 on the first dot
        w.onPageChanged(6)          // one page back, off the strip
        assertEquals(0..7, w.range())
    }

    @Test
    fun theEndDotsOfTheFirstAndLastSetOpenNothing() {
        val first = window()
        assertFalse(first.opensPrevious(0))

        val last = window()
        for (page in 1..50) last.onPageChanged(page)
        assertFalse(last.opensNext(50))
        last.showNext()
        assertEquals(43..50, last.range())
        assertFalse(last.movedLast)
    }

    @Test
    fun thePagerLoopingRoundMovesTheStripToTheOtherEnd() {
        val w = window()
        w.onPageChanged(50)         // backwards from the first page
        assertEquals(43..50, w.range())
        w.onPageChanged(0)          // forwards from the last page
        assertEquals(0..7, w.range())
    }

    @Test
    fun theCurrentDotOnAnEndSlotSlidesTheStripAndBack() {
        val w = window(page = 6)
        w.onPageChanged(7)
        assertEquals(7..14, w.range())
        // Page 7 is current and on the first slot: activating it shows the set before...
        assertTrue(w.opensPrevious(7))
        w.showPrevious()
        assertEquals(0..7, w.range())
        assertTrue(w.movedLast)
        // ...where it is on the last slot, and activating it again shows the set after.
        assertTrue(w.opensNext(7))
        w.showNext()
        assertEquals(7..14, w.range())
    }

    @Test
    fun setsCanBeBrowsedWithoutChangingThePage() {
        val w = window(page = 3)
        w.showNext()
        w.showNext()
        assertEquals(14..21, w.range())
        w.showPrevious()
        assertEquals(7..14, w.range())
        // The strip comes back to the page as soon as the page changes.
        w.onPageChanged(4)
        assertTrue(4 in w.range())
    }

    @Test
    fun pickingAPageFromABrowsedSetKeepsThatSet() {
        val w = window(page = 3)
        w.showNext()
        w.showNext()                // 14..21
        w.onPageChanged(17)
        assertEquals(14..21, w.range())
    }

    @Test
    fun anAdThatFitsOnTheStripNeverMoves() {
        val w = window(pageCount = 6, visibleCount = 6)
        for (page in listOf(5, 0, 3, 5)) {
            w.onPageChanged(page)
            assertEquals(0..5, w.range())
            assertFalse(w.opensNext(page))
            assertFalse(w.opensPrevious(page))
        }
    }

    @Test
    fun oneMorePageThanDots() {
        val w = window(pageCount = 9, visibleCount = 8)
        for (page in 1..7) w.onPageChanged(page)
        assertEquals(1..8, w.range())
        w.onPageChanged(8)
        w.onPageChanged(0)          // loops round
        assertEquals(0..7, w.range())
    }

    @Test
    fun narrowHostsWithTwoDotsOrOne() {
        val two = window(pageCount = 5, visibleCount = 2)
        for (page in 1..4) {
            two.onPageChanged(page)
            assertTrue(page in two.range())
        }
        assertEquals(3..4, two.range())
        for (page in 3 downTo 0) {
            two.onPageChanged(page)
            assertTrue(page in two.range())
        }

        val one = window(pageCount = 5, visibleCount = 1)
        for (page in listOf(1, 2, 4, 0, 3)) {
            one.onPageChanged(page)
            assertEquals(page..page, one.range())
            assertFalse(one.opensNext(page))
            assertFalse(one.opensPrevious(page))
        }
    }

    @Test
    fun aFreshWindowStartsAroundTheRestoredPage() {
        assertTrue(20 in window(page = 20).range())
        assertEquals(43..50, window(page = 50).range())
    }
}
