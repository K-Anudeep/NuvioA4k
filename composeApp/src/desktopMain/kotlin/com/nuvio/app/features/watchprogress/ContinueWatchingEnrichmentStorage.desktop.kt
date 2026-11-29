package com.nuvio.app.features.watchprogress

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object ContinueWatchingEnrichmentStorage {
    private val store = DesktopKeyValueStore.forNamespace("continue_watching_enrichment")
    private const val keyPrefix = "cw_enrichment_"

    actual fun loadPayload(key: String): String? =
        store.getString("$keyPrefix$key")

    actual fun savePayload(key: String, payload: String) {
        store.putString("$keyPrefix$key", payload)
    }

    actual fun removePayload(key: String) {
        store.remove("$keyPrefix$key")
    }
}
