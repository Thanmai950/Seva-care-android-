package com.sevacare.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.CompositionLocalProvider
import com.sevacare.app.core.*
import com.sevacare.app.feature.shell.Root
import com.sevacare.app.feature.shell.openNotice

class MainActivity : ComponentActivity() {
    private val app get() = application as App

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val brand = getColor(R.color.brand)
        // The page itself paints the ground behind the clock, in Root.
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.light(-1, brand))
        // No other app may draw over this one and catch what is pressed.
        if (Build.VERSION.SDK_INT >= 31) window.setHideOverlayWindows(true)
        if (savedInstanceState == null) follow(intent)
        setContent { CompositionLocalProvider(LocalApp provides app.session, LocalPush provides app.push) { Root() } }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); follow(intent) }
    /** A press on a notification opens the screen it is about. */
    private fun follow(intent: Intent) { val path = intent.getStringExtra("path") ?: return; val patient = intent.getStringExtra("patientId")?.ifEmpty { null }; app.session.whenReady { openNotice(app.session, path.trimStart('/'), patient) } }
    override fun onStart() { super.onStart(); app.session.here(); if (app.session.ready) { app.session.follow(); app.session.refresh() } }
    override fun onStop() { super.onStop(); app.session.away(); app.session.pause() }
}
