package com.example.alphaplayer.Security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePreferencesManager(context: Context) {

    // SECURITY: MasterKey creates a hardware-backed cryptographic key in Android KeyStore
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    // SECURITY: EncryptedSharedPreferences automatically encrypts keys and values
    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "alpha_secure_prefs", // Secure local database name
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    // ENCRYPT & SAVE: Data is automatically encrypted before storing
    fun saveSecureToken(key: String, token: String) {
        sharedPreferences.edit().putString(key, token).apply()
    }

    // READ & DECRYPT: Data is automatically decrypted when fetched
    fun getSecureToken(key: String): String? {
        return sharedPreferences.getString(key, null)
    }

    // CLEAR DATA: Safely wipe session data during logout
    fun clearSecureData() {
        sharedPreferences.edit().clear().apply()
    }
}