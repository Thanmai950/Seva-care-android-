package com.sevacare.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun initials(name: String) = name.replace(Regex("^Dr\\.? "), "").split(Regex("\\s+")).take(2).joinToString("") { it.take(1) }.uppercase()

/** A person's initials in a circle. The first one of a list wears green and lime; `lime` is for a dark ground. */
@Composable
fun Face(name: String, size: Dp = 42.dp, lit: Boolean = false, lime: Boolean = false) { val on = lit || LocalFirst.current
    Box(Modifier.size(size).background(if (lime) C.sun else if (on) C.brand else well, CircleShape).clearAndSetSemantics {}, Alignment.Center) { T(initials(name), size = (size.value * .36f).sp, w = 6, color = if (on && !lime) C.sun else C.brand) }
}
