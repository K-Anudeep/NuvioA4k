package com.nuvio.app.features.tracking

import com.nuvio.app.features.mdblist.MdbListConfig
import com.nuvio.app.features.simkl.SimklAuthRepository
import com.nuvio.app.features.simkl.SimklConfig
import com.nuvio.app.features.trakt.TraktAuthRepository
import com.nuvio.app.features.trakt.TraktConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class TrackingClientCredentials(
    val traktClientId: String = "",
    val traktClientSecret: String = "",
    val simklClientId: String = "",
    val mdblistClientId: String = "",
)

internal expect object TrackingCredentialsStorage {
    fun load(): TrackingClientCredentials
    fun save(credentials: TrackingClientCredentials)
}

internal object TrackingCredentialsRepository {
    private val lock = Any()
    private var loaded = false

    private val _credentials = MutableStateFlow(TrackingClientCredentials())
    val credentials: StateFlow<TrackingClientCredentials> = _credentials.asStateFlow()

    fun ensureLoaded(): TrackingClientCredentials {
        synchronized(lock) {
            if (!loaded) {
                _credentials.value = TrackingCredentialsStorage.load()
                loaded = true
            }
            return _credentials.value
        }
    }

    fun traktClientId(): String =
        ensureLoaded().traktClientId.trim().ifBlank { TraktConfig.CLIENT_ID }

    fun traktClientSecret(): String =
        ensureLoaded().traktClientSecret.trim().ifBlank { TraktConfig.CLIENT_SECRET }

    fun simklClientId(): String =
        ensureLoaded().simklClientId.trim().ifBlank { SimklConfig.CLIENT_ID }

    fun mdblistClientId(): String =
        ensureLoaded().mdblistClientId.trim().ifBlank { MdbListConfig.CLIENT_ID }

    fun saveTrakt(clientId: String, clientSecret: String) {
        update {
            it.copy(
                traktClientId = clientId.trim(),
                traktClientSecret = clientSecret.trim(),
            )
        }
        TraktAuthRepository.refreshCredentialsState()
    }

    fun saveSimkl(clientId: String) {
        update {
            it.copy(simklClientId = clientId.trim())
        }
        SimklAuthRepository.refreshCredentialsState()
    }

    fun saveMdbList(clientId: String) {
        update {
            it.copy(mdblistClientId = clientId.trim())
        }
    }

    private fun update(transform: (TrackingClientCredentials) -> TrackingClientCredentials) {
        synchronized(lock) {
            if (!loaded) {
                _credentials.value = TrackingCredentialsStorage.load()
                loaded = true
            }
            val updated = transform(_credentials.value)
            _credentials.value = updated
            TrackingCredentialsStorage.save(updated)
        }
    }
}
