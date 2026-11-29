package com.nuvio.app.core.storage

import java.io.File

internal actual object PlatformLocalAccountDataCleaner {
    private val knownNamespaces = listOf(
        "auth",
        "custom_poster_url",
        "sync_identity",
        "card_depth_style",
        "poster_card_style",
        "profiles",
        "settings",
        "theme",
        "player",
        "addons",
        "plugins",
        "library",
        "watched",
        "watch_progress",
        "resume_prompt",
        "trakt",
        "simkl",
        "mdblist",
        "collections",
        "catalog_settings",
        "continue_watching",
        "debrid",
        "episode_notifications",
    )

    actual fun wipe() {
        knownNamespaces.forEach { namespace ->
            runCatching { DesktopKeyValueStore.forNamespace(namespace).clear() }
        }
        DesktopAppPaths.prefsDir.listFiles()?.forEach { file: File ->
            if (file.isFile && (file.extension == "json" || file.extension == "tmp")) {
                runCatching { file.delete() }
            }
        }
    }
}
