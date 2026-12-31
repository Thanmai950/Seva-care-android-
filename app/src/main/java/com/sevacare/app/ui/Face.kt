package com.sevacare.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun initials(name: String) = name.replace(Regex("^Dr\\.? "), "").split(Regex("\\s+")).take(2).joinToString("") { it.take(1) }.uppercase()

/** A person's initials: in a mint circle, emerald when `lit`, a pale square on an emerald card. */
@Composable
fun Face(name: String, size: Dp = 42.dp, lit: Boolean = false, lime: Boolean = false) { val on = lit || LocalFirst.current; val wall = LocalWall.current && !lime
    Box(Modifier.size(size).background(if (lime) C.sun else if (wall) Color.White.copy(alpha = .14f) else if (on) C.brand else C.mint, if (wall) androidx.compose.foundation.shape.RoundedCornerShape(size * .3f) else CircleShape).clearAndSetSemantics {}, Alignment.Center) { T(initials(name), size = (size.value * .36f).sp, w = 6, color = if (wall || (on && !lime)) Color.White else C.brand) }
}
