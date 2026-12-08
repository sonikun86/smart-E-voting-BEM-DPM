package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import java.util.UUID

data class DeviceBindingInfo(
    val deviceHash: String,
    val deviceModel: String
)

object DeviceIdentifier {
    private const val PREFS_NAME = "evoting_device_binding_prefs"
    private const val KEY_FALLBACK_ID = "fallback_device_uuid"
    private const val HASH_SALT = "unisda_evoting_device_v1:"

    @SuppressLint("HardwareIds")
    fun getDeviceBindingInfo(context: Context): DeviceBindingInfo {
        val appContext = context.applicationContext
        val androidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        val rawIdentifier = if (androidId.length >= 8 && androidId != "9774d56d682e549c") {
            androidId
        } else {
            getOrCreateFallbackUuid(appContext)
        }

        val digest = MessageDigest.getInstance("SHA-256")
            .digest((HASH_SALT + rawIdentifier).toByteArray(Charsets.UTF_8))
        val hashHex = digest.joinToString("") { "%02x".format(it) }

        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combinedModel = listOf(manufacturer, model)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
            .ifBlank { "Perangkat Android" }
            .take(80)

        return DeviceBindingInfo(
            deviceHash = hashHex,
            deviceModel = combinedModel
        )
    }

    private fun getOrCreateFallbackUuid(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_FALLBACK_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_FALLBACK_ID, created).apply()
        return created
    }

    fun maskEmail(email: String): String {
        val clean = email.trim().lowercase()
        val atIdx = clean.indexOf('@')
        if (atIdx <= 1) return clean.take(150)
        val local = clean.substring(0, atIdx)
        val domain = clean.substring(atIdx)
        val visible = local.take(3)
        return "${visible}***$domain".take(150)
    }
}
