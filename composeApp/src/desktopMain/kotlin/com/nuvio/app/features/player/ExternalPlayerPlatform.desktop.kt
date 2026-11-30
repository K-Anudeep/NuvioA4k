package com.nuvio.app.features.player

import java.io.File

internal actual object ExternalPlayerPlatform {
    private data class KnownDesktopPlayer(
        val id: String,
        val name: String,
        val candidates: List<String>,
    )

    private val knownPlayers = if (com.nuvio.app.core.storage.DesktopAppPaths.isWindows) {
        listOf(
            KnownDesktopPlayer(
                id = "mpv",
                name = "mpv",
                candidates = listOf(
                    "mpv.exe",
                    "C:\\Program Files\\mpv\\mpv.exe",
                    "C:\\Program Files (x86)\\mpv\\mpv.exe",
                    "${System.getenv("LOCALAPPDATA") ?: ""}\\Programs\\mpv\\mpv.exe",
                ),
            ),
            KnownDesktopPlayer(
                id = "vlc",
                name = "VLC media player",
                candidates = listOf(
                    "vlc.exe",
                    "C:\\Program Files\\VideoLAN\\VLC\\vlc.exe",
                    "C:\\Program Files (x86)\\VideoLAN\\VLC\\vlc.exe",
                ),
            ),
            KnownDesktopPlayer(
                id = "mpc-hc",
                name = "MPC-HC",
                candidates = listOf(
                    "mpc-hc64.exe",
                    "C:\\Program Files\\MPC-HC\\mpc-hc64.exe",
                    "C:\\Program Files (x86)\\MPC-HC\\mpc-hc.exe",
                    "C:\\Program Files\\K-Lite Codec Pack\\MPC-HC64\\mpc-hc64.exe",
                ),
            ),
            KnownDesktopPlayer(
                id = "mpc-be",
                name = "MPC-BE",
                candidates = listOf(
                    "mpc-be64.exe",
                    "C:\\Program Files\\MPC-BE x64\\mpc-be64.exe",
                    "C:\\Program Files (x86)\\MPC-BE\\mpc-be.exe",
                ),
            ),
            KnownDesktopPlayer(
                id = "potplayer",
                name = "PotPlayer",
                candidates = listOf(
                    "PotPlayerMini64.exe",
                    "C:\\Program Files\\DAUM\\PotPlayer\\PotPlayerMini64.exe",
                    "C:\\Program Files (x86)\\DAUM\\PotPlayer\\PotPlayerMini.exe",
                ),
            ),
        )
    } else {
        listOf(
            KnownDesktopPlayer(id = "mpv", name = "mpv", candidates = listOf("mpv", "/usr/bin/mpv")),
            KnownDesktopPlayer(id = "vlc", name = "VLC media player", candidates = listOf("vlc", "/usr/bin/vlc")),
            KnownDesktopPlayer(id = "celluloid", name = "Celluloid", candidates = listOf("celluloid", "/usr/bin/celluloid")),
            KnownDesktopPlayer(id = "haruna", name = "Haruna", candidates = listOf("haruna", "/usr/bin/haruna")),
        )
    }

    private fun resolveExecutable(player: KnownDesktopPlayer): String? {
        for (candidate in player.candidates) {
            if (candidate.isBlank()) continue
            val file = File(candidate)
            if (file.isAbsolute) {
                if (file.isFile) return file.absolutePath
            } else {
                val pathDirs = (System.getenv("PATH") ?: "").split(File.pathSeparatorChar)
                for (dir in pathDirs) {
                    if (dir.isBlank()) continue
                    val resolved = File(dir, candidate)
                    if (resolved.isFile) return resolved.absolutePath
                }
            }
        }
        return null
    }

    actual fun defaultPlayerId(): String? = availablePlayers().firstOrNull()?.id

    actual fun availablePlayers(): List<ExternalPlayerApp> =
        knownPlayers.mapNotNull { player ->
            resolveExecutable(player)?.let { ExternalPlayerApp(id = player.id, name = player.name) }
        }

    actual fun open(
        request: ExternalPlayerPlaybackRequest,
        playerId: String?,
    ): ExternalPlayerOpenResult {
        val targetId = playerId?.takeIf { it.isNotBlank() } ?: defaultPlayerId()
            ?: return ExternalPlayerOpenResult.NoPlayerAvailable
        val player = knownPlayers.firstOrNull { it.id == targetId }
            ?: return ExternalPlayerOpenResult.NotConfigured
        val executable = resolveExecutable(player)
            ?: return ExternalPlayerOpenResult.NoPlayerAvailable

        return runCatching {
            val args = buildCommandArgs(player.id, executable, request)
            ProcessBuilder(args).start()
            ExternalPlayerOpenResult.Opened
        }.getOrElse {
            ExternalPlayerOpenResult.Failed
        }
    }

    actual fun buildIntent(
        request: ExternalPlayerPlaybackRequest,
        playerId: String?,
    ): ExternalPlayerIntentResult {
        val targetId = playerId?.takeIf { it.isNotBlank() } ?: defaultPlayerId()
            ?: return ExternalPlayerIntentResult.NotConfigured
        val launcher: () -> Boolean = {
            open(request, targetId) == ExternalPlayerOpenResult.Opened
        }
        return ExternalPlayerIntentResult.Success(launcher)
    }

    private fun buildCommandArgs(
        playerId: String,
        executable: String,
        request: ExternalPlayerPlaybackRequest,
    ): List<String> = buildList {
        add(executable)
        when (playerId) {
            "mpv" -> {
                val title = request.buildPlayerTitle(includeEpisodeTitle = true)
                if (title.isNotBlank()) add("--force-media-title=$title")
                if (request.resumePositionMs > 0L) {
                    add("--start=${request.resumePositionMs / 1000.0}")
                }
                request.sourceHeaders.forEach { (k, v) ->
                    if (k.equals("User-Agent", ignoreCase = true)) {
                        add("--user-agent=$v")
                    } else if (k.equals("Referer", ignoreCase = true)) {
                        add("--referrer=$v")
                    } else {
                        add("--http-header-fields-append=$k: $v")
                    }
                }
                request.subtitles?.forEach { sub ->
                    if (sub.url.isNotBlank()) add("--sub-file=${sub.url}")
                }
            }
            "vlc" -> {
                if (request.resumePositionMs > 0L) {
                    add("--start-time=${request.resumePositionMs / 1000L}")
                }
                val title = request.buildPlayerTitle(includeEpisodeTitle = true)
                if (title.isNotBlank()) {
                    add("--meta-title=$title")
                }
            }
            "mpc-hc", "mpc-be" -> {
                if (request.resumePositionMs > 0L) {
                    add("/start")
                    add(request.resumePositionMs.toString())
                }
            }
        }
        add(request.sourceUrl)
    }
}
