package com.sevacare.app.feature.insurance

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
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

val PAPER = linkedMapOf("insurance_card" to "Insurance card", "id_proof" to "Photo ID", "doctor_letter" to "Doctor’s letter", "employee_card" to "Employee card", "old_report" to "Old report", "other" to "Other paper")
val PAPER_OPTIONS: List<Option> = PAPER.toList()
fun paperList(kinds: List<String>) = kinds.joinToString(", ") { lower(PAPER[it] ?: it) }

class Photos(val take: () -> Unit, val pick: () -> Unit)
/** The camera and the photo picker. Android may close the app behind the camera, so the place of the photo is kept. */
@Composable
fun photos(failed: (String) -> Unit, got: (Uri) -> Unit): Photos {
    val context = LocalContext.current; var shot by rememberSaveable { mutableStateOf("") }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) got(it) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { if (it) got(Uri.parse(shot)) }
    return Photos({
        val file = File(context.cacheDir, "photos").apply { mkdirs() }.resolve("paper.jpg"); val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file); shot = uri.toString()
        try { camera.launch(uri) } catch (_: android.content.ActivityNotFoundException) { failed("This device has no camera app. Choose a photo instead") }
    }, { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
}
/** Photos of cards, letters and reports. `fresh` asks for a new one even if there is one already. */
@Composable
fun Papers(patientId: String, kinds: List<String> = listOf("insurance_card", "id_proof"), fresh: Boolean = false) {
    val app = LocalApp.current; val context = LocalContext.current; val got = load("docs.list", obj("patientId" to patientId)); val d = doer()
    var view by remember { mutableStateOf<Row?>(null) }; var adding by remember { mutableStateOf<String?>(null) }
    // Kept while the camera is open, because Android may close the app behind it.
    var kind by rememberSaveable { mutableStateOf("") }
    fun add(uri: Uri) = app.launch { val data = shrink(context, uri); if (data == null) d.error = "This file could not be read as a photo. Choose another one" else d.run("docs.add", obj("patientId" to patientId, "kind" to kind, "mime" to "image/jpeg", "data" to data), "${PAPER[kind]} added", kind) }
    val photo = photos({ d.error = it }) { add(it) }
    Stack(8) {
        Rows(kinds) { k -> val name = PAPER[k] ?: k; val have = if (fresh) null else got.rows.find { it["kind"] == k }?.id
            Ends(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { Beside(12) { Tile(if (have != null) "check" else "file", have != null); T(name, w = 6) }
                Beside { if (have != null) Btn("View", Look.Quiet, a11y = "View $name") { app.launch { try { view = app.call("docs.get", obj("id" to have)).row() } catch (e: ApiError) { d.error = e.message } } }
                    Btn(if (have != null) "Replace" else "Add photo", Look.Quiet, "camera", d.busy == k, a11y = "${if (have != null) "Replace" else "Add photo"}: $name") { adding = k } } }
        }
        Problem(d)
    }
    adding?.let { k -> Sheet(PAPER[k] ?: "", { adding = null }) {
        Btn("Take a photo", icon = "camera", full = true) { adding = null; kind = k; photo.take() }
        Btn("Choose a photo", Look.Plain, "file", full = true) { adding = null; kind = k; photo.pick() }
    } }
    view?.let { v -> Sheet("Document", { view = null }) { val image = remember(v) { picture(v.s("data")) }; if (image != null) Image(image.asImageBitmap(), "Uploaded document", Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = ContentScale.Fit) else Notice("This paper could not be shown") } }
}
/** What the insurance desk needs from the family, with the button to add it right there. */
@Composable
fun AskCard(patientId: String, ask: String, kinds: List<String>) {
    val app = LocalApp.current; val d = doer()
    Card(C.coral, true) { Across { Tile("shield", true); T(app.t("deskNeeds"), Modifier.weight(1f), S.lead, 6, heading = true) }; T(ask)
        if (kinds.isNotEmpty()) Papers(patientId, kinds, true) else Btn(app.t("done"), icon = "check", busy = d.busy != null) { d.run("claim.answered", obj("patientId" to patientId), "The insurance desk has been told") }; Problem(d) }
}
