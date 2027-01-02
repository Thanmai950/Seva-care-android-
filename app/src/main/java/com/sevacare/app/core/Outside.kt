package com.sevacare.app.core

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle

/** Opens the phone's dialler with the number filled in. The person still presses call. */
fun dial(context: Context, phone: String) = open(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + if (phone.length == 10) "+91$phone" else phone)))
/** Opens a page in the phone's own browser. Payment pages and insurers' sites never open inside this app. */
fun browse(context: Context, url: String) { if (url.startsWith("https://")) open(context, Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
private fun open(context: Context, intent: Intent) { try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { /* a tablet without a phone app */ } }
/** What is copied is about a patient, so the phone is asked not to show it in its preview. */
fun copy(context: Context, text: String) = context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("SevaCare", text).apply { description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) } })
