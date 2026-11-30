package com.nuvio.app.features.tracking

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object TrackingCredentialsStorage {
    private val store = DesktopKeyValueStore.forNamespace("tracking_credentials")

    private const val TRAKT_CLIENT_ID = "trakt_client_id"
    private const val TRAKT_CLIENT_SECRET = "trakt_client_secret"
    private const val SIMKL_CLIENT_ID = "simkl_client_id"
    private const val MDBLIST_CLIENT_ID = "mdblist_client_id"

    actual fun load(): TrackingClientCredentials =
        TrackingClientCredentials(
            traktClientId = store.getString(TRAKT_CLIENT_ID).orEmpty(),
            traktClientSecret = store.getString(TRAKT_CLIENT_SECRET).orEmpty(),
            simklClientId = store.getString(SIMKL_CLIENT_ID).orEmpty(),
            mdblistClientId = store.getString(MDBLIST_CLIENT_ID).orEmpty(),
        )

    actual fun save(credentials: TrackingClientCredentials) {
        store.putString(TRAKT_CLIENT_ID, credentials.traktClientId)
        store.putString(TRAKT_CLIENT_SECRET, credentials.traktClientSecret)
        store.putString(SIMKL_CLIENT_ID, credentials.simklClientId)
        store.putString(MDBLIST_CLIENT_ID, credentials.mdblistClientId)
    }
}
