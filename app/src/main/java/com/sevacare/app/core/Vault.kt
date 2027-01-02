package com.sevacare.app.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Small values kept on this phone. */
interface Vault {
    operator fun get(k: String): String?
    operator fun set(k: String, v: String?)
    fun keys(): Set<String>
}

/** Everything is encrypted with a key that never leaves the phone's own secure hardware. */
class SecretVault(context: Context) : Vault {
    private val store = context.getSharedPreferences("vault", Context.MODE_PRIVATE)
    private var made: SecretKey? = null
    private val key: SecretKey get() = made ?: run {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keys.getKey("vault", null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("vault", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }.also { made = it }
    private fun cipher(mode: Int, iv: ByteArray? = null) = Cipher.getInstance("AES/GCM/NoPadding").apply { if (iv == null) init(mode, key) else init(mode, key, GCMParameterSpec(128, iv)) }

    /** Unreadable means the key was lost, for example after a restore. The person then signs in again. */
    override fun get(k: String): String? = store.getString(k, null)?.let { x -> runCatching { val b = Base64.decode(x, Base64.NO_WRAP); String(cipher(Cipher.DECRYPT_MODE, b.copyOf(12)).doFinal(b, 12, b.size - 12)) }.getOrNull() }
    override fun set(k: String, v: String?) {
        if (v == null) { store.edit().remove(k).apply(); return }
        // A phone can lose the key, for example when its screen lock is taken off. What it locked is gone, so start with a new one instead of stopping the app.
        val x = runCatching { seal(v) }.getOrElse { runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("vault") }; made = null; store.edit().clear().apply(); runCatching { seal(v) }.getOrNull() } ?: return
        store.edit().putString(k, x).apply()
    }
    private fun seal(v: String): String { val c = cipher(Cipher.ENCRYPT_MODE); return Base64.encodeToString(c.iv + c.doFinal(v.toByteArray()), Base64.NO_WRAP) }
    override fun keys(): Set<String> = store.all.keys
}
class MemoryVault : Vault {
    private val all = java.util.concurrent.ConcurrentHashMap<String, String>()
    override fun get(k: String) = all[k]
    override fun set(k: String, v: String?) { if (v == null) all.remove(k) else all[k] = v }
    override fun keys(): Set<String> = all.keys.toSet()
}
