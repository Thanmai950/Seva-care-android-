package com.sevacare.app.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.sevacare.app.App
import com.sevacare.app.MainActivity
import com.sevacare.app.R
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

val LocalPush = androidx.compose.runtime.staticCompositionLocalOf<Push> { error("No push") }

/**
 * Notifications from the hospital's own Firebase project. Its public settings come from the hospital's server,
 * so one app works for every hospital and needs no google-services.json.
 */
class Push(private val context: Context, private val vault: Vault, private val app: Session) {
    /** Null while unknown or not possible here, otherwise whether this phone is switched on. */
    var on by mutableStateOf<Boolean?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    init { app.beforeLeave += { if (on == true) off(); on = null } }

    fun channels() {
        val m = context.getSystemService(NotificationManager::class.java)
        m.createNotificationChannel(NotificationChannel("urgent", "Needs you now", NotificationManager.IMPORTANCE_HIGH))
        m.createNotificationChannel(NotificationChannel("general", "Other news", NotificationManager.IMPORTANCE_DEFAULT))
    }
    /** Firebase must be ready before a message can wake the app, so the settings are kept from last time. */
    fun wake() { vault["push.config"]?.let { runCatching { connect(Row(Json.parseToJsonElement(it) as kotlinx.serialization.json.JsonObject)) } } }
    private fun connect(c: Row) {
        FirebaseApp.getApps(context).firstOrNull()?.let { if (it.options.projectId == c["projectId"]) return; it.delete() }
        FirebaseApp.initializeApp(context, FirebaseOptions.Builder().setApiKey(c.s("apiKey")).setProjectId(c.s("projectId")).setGcmSenderId(c.s("messagingSenderId")).setApplicationId(c.s("androidAppId")).build())
    }
    val allowed get() = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private suspend fun config(): Row? = app.call("push.config").row()?.row("config")?.takeIf { it["androidAppId"] != null }
    suspend fun check() { if (runCatching { config() }.getOrNull() != null) on = allowed && vault["push"] == app.me?.id }
    suspend fun enable() {
        error = null
        if (!allowed) { error = "Notifications are blocked for this app. Allow them in the phone’s settings, then try again"; return }
        try {
            val c = config() ?: return
            connect(c); vault["push.config"] = c.json.toString()
            app.call("device.save", obj("token" to token(), "platform" to "android"))
            vault["push"] = app.me?.id; on = true
        } catch (_: Exception) { error = "Notifications could not be switched on. Try again in a minute" }
    }
    private suspend fun off() { app.call("device.off"); vault["push"] = null; vault["push.config"] = null; on = false }
    suspend fun renewed(token: String) { if (vault["push"] != null && app.token != null) runCatching { app.call("device.save", obj("token" to token, "platform" to "android")) } }
    private suspend fun token(): String = suspendCancellableCoroutine { c -> FirebaseMessaging.getInstance().token.addOnSuccessListener { c.resume(it) }.addOnFailureListener { c.resumeWithException(it) } }

    /** Shows a message that arrives while the app is open. When it is closed, Android shows it. */
    fun show(title: String, body: String?, data: Map<String, String>, urgent: Boolean) {
        if (!allowed) return
        val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP).apply { data.forEach { (k, v) -> putExtra(k, v) } }
        val id = data["id"].hashCode()
        val n = NotificationCompat.Builder(context, if (urgent) "urgent" else "general").setSmallIcon(R.drawable.ic_notice).setColor(context.getColor(R.color.brand)).setContentTitle(title).setContentText(body).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
        try { NotificationManagerCompat.from(context).notify(id, n) } catch (_: SecurityException) { /* switched off in the phone's settings */ }
    }
}

class PushService : FirebaseMessagingService() {
    private val app get() = application as App
    override fun onNewToken(token: String) { app.session.launch { app.push.renewed(token) } }
    override fun onMessageReceived(message: RemoteMessage) { val n = message.notification ?: return; app.push.show(n.title ?: return, n.body, message.data, n.channelId == "urgent"); app.session.launch { app.session.refresh() } }
}
