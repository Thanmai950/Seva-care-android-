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
import com.sevacare.app.feature.clinical.words
import com.sevacare.app.feature.setup.PasteList

/** The price list, or the medicines doctors choose from. */
@Composable
fun Prices(medicines: Boolean, back: () -> Unit) {
    val got = load("tariff.list"); var q by typing(); var item by remember { mutableStateOf<Row?>(null) }; var paste by remember { mutableStateOf(false) }
    Page(if (medicines) "Medicines" else "Services and prices", back, kick = "Setup", sub = if (got.data != null) "${got.rows.count { (it["category"] == "medicine") == medicines }} on the list" else null, aside = { Btn(if (medicines) "Add medicines" else "Add prices", icon = "plus") { paste = true } }) { Search(q, { q = it }); ShowList(got) { all -> val list = all.filter { (it["category"] == "medicine") == medicines && matches(q, it["label"]) }; if (list.isEmpty()) Empty("Nothing here yet", "price")
        Rows(list) { x -> val on = x.yes("active"); Item({ item = x }) { Grow { T(x.s("label"), w = 5, color = if (on) C.ink else C.ink2); if (!on) Small("Not offered now") else if (!x.yes("payable")) Small("Insurers do not cover this") }; T(rupees(x.n("price")), w = 6) } }
    } }
    item?.let { x -> Sheet(x.s("label"), { item = null }) { PriceForm(x, medicines) { item = null } } }
    if (paste) Sheet(if (medicines) "Add medicines" else "Add services and prices", { paste = false }) { PasteList(medicines) { paste = false } }
}
@Composable
private fun PriceForm(x: Row, medicines: Boolean, done: () -> Unit) {
    val d = doer(); var price by typing(typed(x.n("price"))); var pay by remember { mutableStateOf(x.yes("payable")) }; var on by remember { mutableStateOf(x.yes("active")) }; var tags by typing(x.texts("tags").joinToString(", "))
    Field("Price", price, { price = it }, "Applies to new charges only", Keys.Decimal, prefix = "₹"); Toggle("Insurers usually cover this", pay) { pay = it }; if (medicines) Field("Allergy words", tags, { tags = it }, "A patient allergic to any of these gets a warning. Separate with commas"); if (x.id != "consult") Toggle("Offered now", on, "Switch off to hide it from doctors and billing") { on = it }
    Send(d, "Save", toPaise(price) != null) { d.run("tariff.price", some("id" to x.id, "price" to toPaise(price), "payable" to pay, "active" to on, "tags" to if (medicines) words(tags) else null), "Price saved") { done() } }
}
