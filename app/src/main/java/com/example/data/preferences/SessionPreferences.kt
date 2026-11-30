package com.example.data.preferences

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.VerifiedSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

private val Context.eraserDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ab_iphone_eraser_prefs"
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val DEVICE_ID = stringPreferencesKey("device_hwid_v2")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val SESSION_PLAN = stringPreferencesKey("session_plan")
        val SESSION_EXPIRES_AT = longPreferencesKey("session_expires_at")
        val SESSION_VERIFIED_AT = longPreferencesKey("session_verified_at")
        val SESSION_MASKED_OTP = stringPreferencesKey("session_masked_otp")
    }

    val sessionFlow: Flow<VerifiedSession?> = context.eraserDataStore.data.map { prefs ->
        val token = prefs[Keys.SESSION_TOKEN]
        if (token.isNullOrBlank()) {
            null
        } else {
            val session = VerifiedSession(
                token = token,
                plan = prefs[Keys.SESSION_PLAN] ?: "PRO",
                expiresAtEpochSec = prefs[Keys.SESSION_EXPIRES_AT] ?: 0L,
                verifiedAtEpochSec = prefs[Keys.SESSION_VERIFIED_AT] ?: 0L,
                maskedOtp = prefs[Keys.SESSION_MASKED_OTP] ?: "••••••"
            )
            if (session.isExpired()) null else session
        }
    }

    suspend fun getOrCreateDeviceId(): String {
        val existing = context.eraserDataStore.data.first()[Keys.DEVICE_ID]
        if (!existing.isNullOrBlank()) return existing

        val generated = buildHardwareId(context)
        context.eraserDataStore.edit { prefs ->
            prefs[Keys.DEVICE_ID] = generated
        }
        return generated
    }

    @SuppressLint("HardwareIds")
    private fun buildHardwareId(context: Context): String {
        val androidId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?.takeIf { it.isNotBlank() && it != "9774d56d682e549c" }
        } catch (_: Exception) {
            null
        }

        val rawSeed = if (androidId != null) {
            "$androidId|${Build.MANUFACTURER}|${Build.MODEL}|${Build.BOARD}|${Build.HARDWARE}"
        } else {
            UUID.randomUUID().toString()
        }

        val digest = MessageDigest.getInstance("SHA-256")
            .digest(rawSeed.toByteArray(Charsets.UTF_8))
        val hex12 = digest.take(6).joinToString("") { byte ->
            "%02X".format(Locale.US, byte)
        }
        return "AB-${hex12.substring(0, 4)}-${hex12.substring(4, 8)}-${hex12.substring(8, 12)}"
    }

    suspend fun saveSession(session: VerifiedSession) {
        context.eraserDataStore.edit { prefs ->
            prefs[Keys.SESSION_TOKEN] = session.token
            prefs[Keys.SESSION_PLAN] = session.plan
            prefs[Keys.SESSION_EXPIRES_AT] = session.expiresAtEpochSec
            prefs[Keys.SESSION_VERIFIED_AT] = session.verifiedAtEpochSec
            prefs[Keys.SESSION_MASKED_OTP] = session.maskedOtp
        }
    }

    suspend fun clearSession() {
        context.eraserDataStore.edit { prefs ->
            prefs.remove(Keys.SESSION_TOKEN)
            prefs.remove(Keys.SESSION_PLAN)
            prefs.remove(Keys.SESSION_EXPIRES_AT)
            prefs.remove(Keys.SESSION_VERIFIED_AT)
            prefs.remove(Keys.SESSION_MASKED_OTP)
        }
    }
}
