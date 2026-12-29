package com.sevacare.app.feature.manage

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sevacare.app.core.*
import com.sevacare.app.ui.*

/** Who opened or changed what. */
@Composable
fun Activity() {
    var q by typing(); var signins by remember { mutableStateOf(false) }; fun plain(a: String) = upper(a.replace('_', ' '))
    Page("Activity", narrow = true) { Muted("Who opened or changed what. Entries cannot be edited or deleted in the app."); Search(q, { q = it }, "Find in activity", "A person, an action or a hospital number"); Toggle("Show sign-ins too", signins) { signins = it }
        ShowList(load("audit.list", obj("signins" to signins))) { all -> Rows(all.filter { matches(q, plain(it.s("action")), it["by"], it["uhid"], it["detail"]) }) { r -> Item { Grow { T(plain(r.s("action")), w = 5); Small(join(r["by"] ?: "System", r["uhid"]?.let { "patient $it" }, r["detail"])) }; Small(dayTime(r.n("at"))) } } }
    }
}
