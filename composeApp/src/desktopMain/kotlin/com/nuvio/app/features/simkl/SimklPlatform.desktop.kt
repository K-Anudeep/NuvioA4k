package com.nuvio.app.features.simkl

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey
import java.security.MessageDigest
import java.security.SecureRandom

internal actual object SimklPlatformClock {
    actual fun nowEpochMs(): Long = System.currentTimeMillis()
}

internal actual object SimklPkceCrypto {
    private val secureRandom = SecureRandom()

    actual fun secureRandomBytes(size: Int): ByteArray =
        ByteArray(size).also { secureRandom.nextBytes(it) }

    actual fun sha256(value: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(value)
}

internal actual object SimklAuthStorage {
    private val store = DesktopKeyValueStore.forNamespace("simkl_auth")
    private const val metadataPayloadKey = "simkl_auth_metadata"
    private const val accessTokenKey = "simkl_access_token"
    private const val codeVerifierKey = "simkl_pkce_code_verifier"

    actual fun loadMetadataPayload(): String? =
        store.getString(ProfileScopedKey.of(metadataPayloadKey))

    actual fun saveMetadataPayload(payload: String) {
        store.putString(ProfileScopedKey.of(metadataPayloadKey), payload)
    }

    actual fun loadAccessToken(): String? =
        store.getString(ProfileScopedKey.of(accessTokenKey))

    actual fun saveAccessToken(value: String?) {
        val key = ProfileScopedKey.of(accessTokenKey)
        if (value == null) {
            store.remove(key)
        } else {
            store.putString(key, value)
        }
    }

    actual fun loadCodeVerifier(): String? =
        store.getString(ProfileScopedKey.of(codeVerifierKey))

    actual fun saveCodeVerifier(value: String?) {
        val key = ProfileScopedKey.of(codeVerifierKey)
        if (value == null) {
            store.remove(key)
        } else {
            store.putString(key, value)
        }
    }

    actual fun removeProfile(profileId: Int) {
        store.remove(ProfileScopedKey.of(metadataPayloadKey, profileId))
        store.remove(ProfileScopedKey.of(accessTokenKey, profileId))
        store.remove(ProfileScopedKey.of(codeVerifierKey, profileId))
    }
}
