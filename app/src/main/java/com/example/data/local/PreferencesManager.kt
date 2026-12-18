package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.model.OpenRouterCatalog
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.studyDataStore: DataStore<Preferences> by preferencesDataStore(name = "studysprint_prefs")

data class AppSettingsSnapshot(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val textModelId: String = OpenRouterCatalog.DEFAULT_TEXT_MODEL,
    val visionModelId: String = OpenRouterCatalog.DEFAULT_VISION_MODEL,
    val notificationsEnabled: Boolean = true,
    val hasCustomOpenRouterKey: Boolean = false,
    val hasCustomYouTubeKey: Boolean = false,
    val openRouterKeySource: String = "Not configured",
    val youtubeKeySource: String = "Not configured",
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_MODEL = stringPreferencesKey("text_model_id")
        val VISION_MODEL = stringPreferencesKey("vision_model_id")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val ENC_OPENROUTER_KEY = stringPreferencesKey("enc_openrouter_key")
        val ENC_YOUTUBE_KEY = stringPreferencesKey("enc_youtube_key")
    }

    val settingsFlow: Flow<AppSettingsSnapshot> = context.studyDataStore.data.map { prefs ->
        val customOr = prefs[Keys.ENC_OPENROUTER_KEY].orEmpty().isNotBlank()
        val customYt = prefs[Keys.ENC_YOUTUBE_KEY].orEmpty().isNotBlank()
        val buildOr = isValidKey(BuildConfig.OPENROUTER_API_KEY, "MY_OPENROUTER_API_KEY")
        val buildYt = isValidKey(BuildConfig.YOUTUBE_API_KEY, "MY_YOUTUBE_API_KEY")

        AppSettingsSnapshot(
            themeMode = ThemeMode.fromString(prefs[Keys.THEME_MODE]),
            textModelId = prefs[Keys.TEXT_MODEL]?.takeIf { it.isNotBlank() } ?: OpenRouterCatalog.DEFAULT_TEXT_MODEL,
            visionModelId = prefs[Keys.VISION_MODEL]?.takeIf { it.isNotBlank() } ?: OpenRouterCatalog.DEFAULT_VISION_MODEL,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            hasCustomOpenRouterKey = customOr,
            hasCustomYouTubeKey = customYt,
            openRouterKeySource = when {
                customOr -> "Device encrypted override"
                buildOr -> "AI Studio Secrets"
                else -> "Not configured"
            },
            youtubeKeySource = when {
                customYt -> "Device encrypted override"
                buildYt -> "AI Studio Secrets"
                else -> "Not configured"
            },
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.studyDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTextModel(modelId: String) {
        context.studyDataStore.edit { it[Keys.TEXT_MODEL] = modelId }
    }

    suspend fun setVisionModel(modelId: String) {
        context.studyDataStore.edit { it[Keys.VISION_MODEL] = modelId }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.studyDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun saveCustomOpenRouterKey(rawKey: String) {
        val trimmed = rawKey.trim()
        context.studyDataStore.edit { prefs ->
            if (trimmed.isEmpty()) prefs.remove(Keys.ENC_OPENROUTER_KEY)
            else prefs[Keys.ENC_OPENROUTER_KEY] = encryptSecret(trimmed)
        }
    }

    suspend fun saveCustomYouTubeKey(rawKey: String) {
        val trimmed = rawKey.trim()
        context.studyDataStore.edit { prefs ->
            if (trimmed.isEmpty()) prefs.remove(Keys.ENC_YOUTUBE_KEY)
            else prefs[Keys.ENC_YOUTUBE_KEY] = encryptSecret(trimmed)
        }
    }

    suspend fun resolveOpenRouterApiKey(): String {
        val enc = context.studyDataStore.data.first()[Keys.ENC_OPENROUTER_KEY].orEmpty()
        val custom = if (enc.isNotBlank()) decryptSecret(enc) else ""
        if (custom.isNotBlank()) return custom
        val fromBuild = BuildConfig.OPENROUTER_API_KEY.trim()
        return if (isValidKey(fromBuild, "MY_OPENROUTER_API_KEY")) fromBuild else ""
    }

    suspend fun resolveYouTubeApiKey(): String {
        val enc = context.studyDataStore.data.first()[Keys.ENC_YOUTUBE_KEY].orEmpty()
        val custom = if (enc.isNotBlank()) decryptSecret(enc) else ""
        if (custom.isNotBlank()) return custom
        val fromBuild = BuildConfig.YOUTUBE_API_KEY.trim()
        return if (isValidKey(fromBuild, "MY_YOUTUBE_API_KEY")) fromBuild else ""
    }

    private fun isValidKey(value: String, placeholder: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isNotEmpty() && trimmed != placeholder && trimmed != "null"
    }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGen.generateKey()
    }

    private fun encryptSecret(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
    }

    private fun decryptSecret(stored: String): String = try {
        val parts = stored.split(":")
        if (parts.size != 2) "" else {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }
    } catch (_: Exception) {
        ""
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "studysprint_api_key_wrap"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
