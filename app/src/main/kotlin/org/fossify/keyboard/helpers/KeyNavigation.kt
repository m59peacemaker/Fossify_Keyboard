package org.fossify.keyboard.helpers

import kotlin.math.abs

/** Vertical moves that keep one [anchorX] return the focus to its column after a wide key such as the space bar. */
fun List<MyKeyboard.Key>.neighborIndex(from: Int, dx: Int, dy: Int, anchorX: Int): Int {
    val current = getOrNull(from) ?: return from
    if (dy == 0) {
        val row = indices.filter { this[it].y == current.y }.sortedBy { this[it].x }
        return row[(row.indexOf(from) + dx).mod(row.size)]
    }

    val rows = map { it.y }.distinct().sorted()
    val targetY = rows[(rows.indexOf(current.y) + dy).mod(rows.size)]
    return indexInRow(targetY, anchorX)
}

/** Picks a key the way a vertical move does, so the point that a move aimed for leads back to the key it reached. */
fun List<MyKeyboard.Key>.closestIndex(x: Int, y: Int): Int {
    val rowY = minByOrNull { abs(it.centerY - y) }?.y ?: return -1
    return indexInRow(rowY, x)
}

val MyKeyboard.Key.centerX: Int
    get() = x + width / 2

val MyKeyboard.Key.centerY: Int
    get() = y + height / 2

private fun List<MyKeyboard.Key>.indexInRow(rowY: Int, x: Int): Int {
    return indices.filter { this[it].y == rowY }.minBy { this[it].horizontalDistanceTo(x) }
}

private fun MyKeyboard.Key.horizontalDistanceTo(pointX: Int): Int {
    return when {
        pointX < x -> x - pointX
        pointX > x + width -> pointX - (x + width)
        else -> 0
    }
}
