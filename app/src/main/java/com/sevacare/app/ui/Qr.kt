package com.sevacare.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor

/** A QR code on white, for a scanner at a desk. */
@Composable
fun Qr(text: String, size: Dp) { val grid = remember(text) { qr(text) }
    Canvas(Modifier.size(size).background(Color.White, RoundedCornerShape(12.dp)).padding(size * .07f).clearAndSetSemantics { contentDescription = "QR code, $text" }) { val n = grid.size; val u = this.size.width / n
        grid.forEachIndexed { y, row -> row.forEachIndexed { x, on -> if (on) { val a = floor(x * u); val b = floor(y * u); drawRect(C.ink, Offset(a, b), Size(floor((x + 1) * u) - a, floor((y + 1) * u) - b)) } } } }
}

private const val SIDE = 25; private const val DATA = 28; private const val CHECK = 16
/** Up to 26 plain characters, version 2, level M. The same as `src/core/qr.ts` of the server, which has the notes. */
fun qr(text: String): List<BooleanArray> {
    val bits = ArrayList<Int>(); fun put(v: Int, n: Int) { for (i in n - 1 downTo 0) bits += (v shr i) and 1 }
    val bytes = text.take(26).map { it.code and 255 }; put(4, 4); put(bytes.size, 8); bytes.forEach { put(it, 8) }; put(0, minOf(4, DATA * 8 - bits.size)); while (bits.size % 8 != 0) bits += 0
    val words = bits.chunked(8).map { it.fold(0) { a, b -> a * 2 + b } }.toMutableList(); var pad = 0xec; while (words.size < DATA) { words += pad; pad = pad xor 0xec xor 0x11 }
    val all = words + checks(words); val grid = List(SIDE) { arrayOfNulls<Boolean>(SIDE) }
    fun square(r: Int, c: Int, n: Int, dark: (Int, Int) -> Boolean) { for (i in 0 until n) for (j in 0 until n) if (r + i in 0 until SIDE && c + j in 0 until SIDE) grid[r + i][c + j] = dark(i, j) }
    fun ring(i: Int, j: Int, mid: Int) = maxOf(abs(i - mid), abs(j - mid))
    for ((r, c) in listOf(-1 to -1, -1 to SIDE - 8, SIDE - 8 to -1)) square(r, c, 9) { i, j -> ring(i, j, 4) in listOf(0, 1, 3) }
    square(16, 16, 5) { i, j -> ring(i, j, 2) != 1 }
    for (i in 8 until SIDE - 8) { grid[6][i] = i % 2 == 0; grid[i][6] = i % 2 == 0 }
    "101010000010010".forEachIndexed { i, x -> val on = x == '1'
        when { i < 6 -> grid[8][i] = on; i == 6 -> grid[8][7] = on; i == 7 -> grid[8][8] = on; i == 8 -> grid[7][8] = on; else -> grid[14 - i][8] = on }
        if (i < 7) grid[SIDE - 1 - i][8] = on else grid[8][SIDE - 15 + i] = on }
    grid[SIDE - 8][8] = true
    var n = 0; var up = true; var c = SIDE - 1
    while (c > 0) { if (c == 6) c--
        for (k in 0 until SIDE) for (x in listOf(c, c - 1)) { val r = if (up) SIDE - 1 - k else k; if (grid[r][x] == null) { val bit = n < all.size * 8 && (all[n shr 3] shr (7 - (n and 7))) and 1 == 1; n++; grid[r][x] = bit != ((r + x) % 2 == 0) } }
        up = !up; c -= 2 }
    return grid.map { row -> BooleanArray(SIDE) { row[it] == true } }
}
private fun checks(data: List<Int>): List<Int> {
    fun times(x: Int, y: Int): Int { var a = x; var b = y; var r = 0; while (b > 0) { if (b and 1 == 1) r = r xor a; a = (a shl 1) xor (if (a and 128 != 0) 0x11d else 0); b = b shr 1 }; return r }
    var gen = intArrayOf(1); var root = 1
    repeat(CHECK) { val next = IntArray(gen.size + 1); gen.forEachIndexed { k, g -> next[k] = next[k] xor g; next[k + 1] = next[k + 1] xor times(g, root) }; gen = next; root = times(root, 2) }
    val rest = data.toIntArray() + IntArray(CHECK)
    for (i in data.indices) { val f = rest[i]; if (f != 0) gen.forEachIndexed { k, g -> rest[i + k] = rest[i + k] xor times(g, f) } }
    return rest.drop(data.size)
}
