package com.zip2git.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePrefs(context: Context) {
    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "zip2git_secure_store",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences("zip2git_fallback_store", Context.MODE_PRIVATE)
    }

    var token: String
        get() = prefs.getString("pat_token", "") ?: ""
        set(value) = prefs.edit().putString("pat_token", value.trim()).apply()

    var lastRepoUrl: String
        get() = prefs.getString("last_repo_url", "") ?: ""
        set(value) = prefs.edit().putString("last_repo_url", value.trim()).apply()

    var defaultBranch: String
        get() = prefs.getString("default_branch", "main") ?: "main"
        set(value) = prefs.edit().putString("default_branch", value.trim().ifEmpty { "main" }).apply()

    var autoReadme: Boolean
        get() = prefs.getBoolean("auto_readme", true)
        set(value) = prefs.edit().putBoolean("auto_readme", value).apply()

    var stripRootFolder: Boolean
        get() = prefs.getBoolean("strip_root", true)
        set(value) = prefs.edit().putBoolean("strip_root", value).apply()

    var overwriteReadme: Boolean
        get() = prefs.getBoolean("overwrite_readme", true)
        set(value) = prefs.edit().putBoolean("overwrite_readme", value).apply()

    fun clearToken() {
        prefs.edit().remove("pat_token").apply()
    }
}
