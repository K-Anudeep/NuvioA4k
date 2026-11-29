package com.nuvio.app.features.player

actual object SubtitleCacheProvider {
    actual suspend fun cacheForExternalPlayer(subtitles: List<SubtitleInput>): List<SubtitleInput>? {
        // Desktop external players (mpv, VLC, MPC-HC) can stream remote subtitle URLs directly.
        return subtitles
    }
}
