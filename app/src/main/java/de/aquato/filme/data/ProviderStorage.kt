package de.aquato.filme.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

object ProviderStorage {
    private const val PREFS_NAME = "filmquellen"
    private const val KEY_PROVIDERS = "providers"

    fun load(context: Context): List<ProviderConfig> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PROVIDERS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(ProviderConfig(
                        id = item.getString("id"),
                        displayName = item.getString("displayName"),
                        baseUrl = item.getString("baseUrl"),
                        enabled = item.optBoolean("enabled", true)
                    ))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, providers: List<ProviderConfig>) {
        val array = JSONArray()
        providers.forEach { provider ->
            array.put(JSONObject()
                .put("id", provider.id)
                .put("displayName", provider.displayName)
                .put("baseUrl", provider.baseUrl)
                .put("enabled", provider.enabled))
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROVIDERS, array.toString()).apply()
    }

    fun normalizeHttpsUrl(input: String): String? {
        val value = input.trim().let { if (it.endsWith("/")) it.dropLast(1) else it }
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.host.isNullOrBlank() || uri.userInfo != null) return null
        return uri.toASCIIString()
    }
}
