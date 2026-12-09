package app.shlagbaum.auto.ui

/** Сетка плиток на одной странице. */
data class Grid(val cols: Int, val rows: Int) {
    val capacity get() = cols * rows
}

const val PAGE_SIZE = 6

/** Чем меньше шлагбаумов, тем крупнее плитки: один — на весь экран. */
fun tileGrid(count: Int): Grid = when {
    count <= 1 -> Grid(1, 1)
    count == 2 -> Grid(2, 1)
    count == 3 -> Grid(3, 1)
    count == 4 -> Grid(2, 2)
    else -> Grid(3, 2)
}

/** Разбивает список на страницы; сетка одинакова для всех страниц. */
fun <T> pages(items: List<T>): List<List<T>> = if (items.isEmpty()) emptyList() else items.chunked(PAGE_SIZE)
