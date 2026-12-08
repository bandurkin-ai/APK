package app.shlagbaum.auto.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    @Test fun fewerGatesMeanBiggerTiles() {
        assertEquals(Grid(1, 1), tileGrid(1))
        assertEquals(Grid(2, 1), tileGrid(2))
        assertEquals(Grid(3, 1), tileGrid(3))
        assertEquals(Grid(2, 2), tileGrid(4))
        assertEquals(Grid(3, 2), tileGrid(5))
        assertEquals(Grid(3, 2), tileGrid(6))
        assertEquals(Grid(3, 2), tileGrid(13))
    }

    @Test fun gridAlwaysFitsItsPage() {
        for (n in 1..30) {
            val grid = tileGrid(n)
            pages((1..n).toList()).forEach { page -> assertTrue("n=$n", page.size <= grid.capacity) }
        }
    }

    @Test fun pagesKeepOrderAndLoseNothing() {
        assertEquals(emptyList<List<Int>>(), pages(emptyList<Int>()))
        assertEquals(listOf((1..6).toList(), listOf(7, 8)), pages((1..8).toList()))
    }
}
