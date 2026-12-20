package com.Oiokart.Dev.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Profile(val name: String, val email: String, val createdAt: Long)

/**
 * The on-device profile. There is no account and no server: the profile lives in this app's private storage.
 * The password is never stored; only a salted PBKDF2-HMAC-SHA256 hash of it is, and it is used to confirm
 * edits to the profile. Hashing takes a moment on purpose, so call create/update/verify off the main thread.
 */
class ProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("oiokart_profile", Context.MODE_PRIVATE)

    fun load(): Profile? {
        val name = prefs.getString(KEY_NAME, null) ?: return null
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        if (!prefs.contains(KEY_HASH) || !prefs.contains(KEY_SALT)) return null
        return Profile(name, email, prefs.getLong(KEY_CREATED, 0L))
    }

    fun create(name: String, email: String, password: String): Profile {
        val created = System.currentTimeMillis()
        val edit = prefs.edit()
        edit.putString(KEY_NAME, name)
        edit.putString(KEY_EMAIL, email)
        edit.putLong(KEY_CREATED, created)
        putPassword(edit, password)
        edit.commit()
        return Profile(name, email, created)
    }

    fun verify(password: String): Boolean {
        val salt = prefs.getString(KEY_SALT, null) ?: return false
        val stored = prefs.getString(KEY_HASH, null) ?: return false
        val iterations = prefs.getInt(KEY_ITERATIONS, ITERATIONS)
        val candidate = hash(password, Base64.decode(salt, Base64.NO_WRAP), iterations)
        return MessageDigest.isEqual(candidate, Base64.decode(stored, Base64.NO_WRAP))
    }

    /** Updates name and email, and the password too when [newPassword] is not null. */
    fun update(name: String, email: String, newPassword: String?): Profile {
        val edit = prefs.edit()
        edit.putString(KEY_NAME, name)
        edit.putString(KEY_EMAIL, email)
        if (newPassword != null) putPassword(edit, newPassword)
        edit.commit()
        return Profile(name, email, prefs.getLong(KEY_CREATED, 0L))
    }

    fun erase() {
        prefs.edit().clear().commit()
    }

    private fun putPassword(edit: android.content.SharedPreferences.Editor, password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        edit.putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
        edit.putString(KEY_HASH, Base64.encodeToString(hash(password, salt, ITERATIONS), Base64.NO_WRAP))
        edit.putInt(KEY_ITERATIONS, ITERATIONS)
    }

    private fun hash(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_EMAIL = "email"
        const val KEY_CREATED = "created"
        const val KEY_SALT = "salt"
        const val KEY_HASH = "hash"
        const val KEY_ITERATIONS = "iterations"
        const val ITERATIONS = 120_000
    }
}
