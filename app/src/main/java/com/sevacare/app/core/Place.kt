package com.sevacare.app.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class Place(val lat: Double, val lng: Double)
/** The same place that the sample hospital's callers have in the backend, src/core/places.ts. */
private val SAMPLE_CALLER = Place(12.955, 77.612)
private val WANTED = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/** Where this phone is. Read only when the person asks for it, or has allowed it before, and never in the background. The sample hospital uses a place in Bengaluru, so that distances make sense anywhere. */
class Whereabouts(private val app: Session, private val context: Context) {
    var place by mutableStateOf<Place?>(null); private set
    var busy by mutableStateOf(false); private set
    var failed by mutableStateOf(false); internal set
    internal var ask: () -> Unit = {}
    private var then: (Place) -> Unit = {}
    val sample get() = app.info?.yes("demo") == true
    val allowed get() = WANTED.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** A press on "Use my location". The phone asks the person first, the first time. */
    fun find(then: (Place) -> Unit = {}) { this.then = then; failed = false; if (sample || allowed) read() else ask() }
    internal fun answered() { if (allowed) read() else failed = true }
    private fun read() { if (busy) return; busy = true; app.launch { val p = try { now() } finally { busy = false }; failed = p == null; p?.let(then) } }

    /** The place, if the person has said yes before. Never asks. */
    suspend fun now(): Place? {
        val p = if (sample) SAMPLE_CALLER else if (allowed) withTimeoutOrNull(12_000) { listen() } else null
        if (p != null) place = p
        return p
    }
    /** The first answer from whichever is quicker, the satellites or the network. A reading less than 20 seconds old is good enough. */
    @SuppressLint("MissingPermission")
    private suspend fun listen(): Place? = suspendCancellableCoroutine { out ->
        val m = context.getSystemService(LocationManager::class.java); val from = runCatching { m?.getProviders(true)?.filter { it != LocationManager.PASSIVE_PROVIDER } }.getOrNull() ?: emptyList()
        val fresh = from.firstNotNullOfOrNull { p -> runCatching { m!!.getLastKnownLocation(p) }.getOrNull()?.takeIf { System.currentTimeMillis() - it.time < 20_000 } }
        if (fresh != null || m == null) { out.resume(fresh?.let { Place(it.latitude, it.longitude) }); return@suspendCancellableCoroutine }
        // Android 8 to 10 call the three methods below, which newer versions give a body of their own.
        val ear = object : LocationListener {
            override fun onLocationChanged(l: Location) { m.removeUpdates(this); if (out.isActive) out.resume(Place(l.latitude, l.longitude)) }
            @Deprecated("Older Android") override fun onStatusChanged(p: String?, s: Int, x: Bundle?) {}
            override fun onProviderEnabled(p: String) {}
            override fun onProviderDisabled(p: String) {}
        }
        // With only the rough place allowed, older versions refuse the satellites.
        val on = from.count { p -> runCatching { m.requestLocationUpdates(p, 0L, 0f, ear, Looper.getMainLooper()) }.isSuccess }
        if (on == 0) out.resume(null) else out.invokeOnCancellation { m.removeUpdates(ear) }
    }
}
@Composable
fun whereabouts(): Whereabouts {
    val app = LocalApp.current; val context = LocalContext.current; val w = remember { Whereabouts(app, context.applicationContext) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { w.answered() }
    w.ask = { launcher.launch(WANTED) }
    LaunchedEffect(w.sample) { if (w.place == null && (w.sample || w.allowed)) w.now() }
    return w
}
/** A page that shows the way, in whichever map the phone uses. Only the place is sent, never a name. */
fun wayTo(x: Row): String? { val lat = x.dec("lat"); val lng = x.dec("lng"); val to = if (lat != null && lng != null) "$lat,$lng" else x["address"]; return to?.let { "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(it)}" } }
/** Minutes until the ambulance is there, while it is driving. A trip for another day shows none. */
fun minutesTo(x: Row, now: Long): Long? { val at = x.num("etaAt") ?: return null; return if (x["status"] in listOf("sent", "going", "moving") && at - now < 5_400_000) ((at - now + 59_999) / 60_000).coerceAtLeast(0) else null }
