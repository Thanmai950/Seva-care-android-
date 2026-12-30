package com.sevacare.app

import android.app.Application
import com.sevacare.app.core.*

class App : Application() {
    lateinit var session: Session; private set
    lateinit var push: Push; private set

    override fun onCreate() {
        super.onCreate()
        val vault = vault()
        session = Session(vault, { if (it == Session.SAMPLE && BuildConfig.SAMPLE) SampleTransport { assets.open("hospital.js").bufferedReader().use { f -> f.readText() } } else HttpTransport(it) }, BuildConfig.SERVER, if (BuildConfig.SAMPLE) Session.SAMPLE else "")
        push = Push(this, vault, session).also { it.channels(); it.wake() }
        session.launch { session.start() }
    }
    /** Tests run without the phone's secure hardware. */
    private fun vault(): Vault = if (android.os.Build.FINGERPRINT.contains("robolectric")) MemoryVault() else SecretVault(this)
}
