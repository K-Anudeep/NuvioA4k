package com.nuvio.app.features.membership

import com.nuvio.app.core.storage.DesktopAppPaths
import com.nuvio.app.core.storage.DesktopKeyValueStore
import java.io.File

internal actual object MemberAssetStorage {
    private val store = DesktopKeyValueStore.forNamespace("member_assets")
    private val assetsDir: File by lazy {
        File(DesktopAppPaths.cacheDir, "member_assets").apply { mkdirs() }
    }

    private const val accessPayloadKey = "member_access_payload"
    private const val backgroundCatalogKey = "member_background_catalog_payload"

    actual fun loadAccessPayload(): String? = store.getString(accessPayloadKey)

    actual fun saveAccessPayload(payload: String) {
        store.putString(accessPayloadKey, payload)
    }

    actual fun loadProfileBackgroundCatalogPayload(): String? = store.getString(backgroundCatalogKey)

    actual fun saveProfileBackgroundCatalogPayload(payload: String) {
        store.putString(backgroundCatalogKey, payload)
    }

    actual fun loadProfileBackground(cacheKey: String): ByteArray? {
        val file = File(assetsDir, "bg_${sanitizeKey(cacheKey)}")
        return if (file.exists()) runCatching { file.readBytes() }.getOrNull() else null
    }

    actual fun saveProfileBackground(cacheKey: String, bytes: ByteArray) {
        runCatching {
            assetsDir.mkdirs()
            File(assetsDir, "bg_${sanitizeKey(cacheKey)}").writeBytes(bytes)
        }
    }

    actual fun loadProfileAvatar(cacheKey: String): String? {
        val file = File(assetsDir, "avatar_${sanitizeKey(cacheKey)}")
        return if (file.exists()) file.toURI().toString() else null
    }

    actual fun saveProfileAvatar(cacheKey: String, bytes: ByteArray): String? =
        runCatching {
            assetsDir.mkdirs()
            val file = File(assetsDir, "avatar_${sanitizeKey(cacheKey)}")
            file.writeBytes(bytes)
            file.toURI().toString()
        }.getOrNull()

    actual fun clearAccess() {
        store.remove(accessPayloadKey)
    }

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
