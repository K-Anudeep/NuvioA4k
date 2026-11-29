package com.nuvio.app.core.network

import com.nuvio.app.core.storage.DesktopKeyValueStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class StoredServerConfiguration(
    val backendUrl: String,
    val publishableKey: String,
    val emailPasswordAuth: Boolean = true,
    val tvLogin: Boolean = true,
    val watchParty: Boolean = false,
    val discoveryUrl: String? = null,
    val fallbackBackendUrl: String? = null,
)

internal actual object ServerConfigurationStorage {
    private val store = DesktopKeyValueStore.forNamespace("server_configuration")
    private const val keyCustom = "custom_server_configuration"
    private val json = Json { ignoreUnknownKeys = true }

    actual fun loadCustom(): ServerConfiguration? {
        val raw = store.getString(keyCustom) ?: return null
        return runCatching {
            val dto = json.decodeFromString<StoredServerConfiguration>(raw)
            ServerConfiguration(
                backendUrl = dto.backendUrl,
                publishableKey = dto.publishableKey,
                capabilities = ServerCapabilities(
                    emailPasswordAuth = dto.emailPasswordAuth,
                    tvLogin = dto.tvLogin,
                    watchParty = dto.watchParty,
                ),
                isCustom = true,
                discoveryUrl = dto.discoveryUrl,
                fallbackBackendUrl = dto.fallbackBackendUrl,
            )
        }.getOrNull()
    }

    actual fun saveCustom(configuration: ServerConfiguration): Boolean {
        return runCatching {
            val dto = StoredServerConfiguration(
                backendUrl = configuration.backendUrl,
                publishableKey = configuration.publishableKey,
                emailPasswordAuth = configuration.capabilities.emailPasswordAuth,
                tvLogin = configuration.capabilities.tvLogin,
                watchParty = configuration.capabilities.watchParty,
                discoveryUrl = configuration.discoveryUrl,
                fallbackBackendUrl = configuration.fallbackBackendUrl,
            )
            store.putString(keyCustom, json.encodeToString(dto))
            true
        }.getOrDefault(false)
    }

    actual fun useOfficial(): Boolean {
        store.remove(keyCustom)
        return true
    }
}
