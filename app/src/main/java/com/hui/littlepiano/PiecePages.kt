package com.hui.littlepiano

/** Bound the number of views created for the works shelf. */
internal class PiecePages<T>(private val items: List<T>, requestedPage: Int, private val size: Int = 12) {
    init { require(size > 0) }
    val count = maxOf(1, (items.size.toLong() + size - 1).div(size).toInt())
    val page = requestedPage.coerceIn(0, count - 1)
    val visible: List<T> get() = items.subList(page * size, minOf(items.size, (page + 1) * size))
}
