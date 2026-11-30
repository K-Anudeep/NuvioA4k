package com.nuvio.app

import androidx.compose.ui.geometry.Offset
import com.nuvio.app.core.build.AppVersionConfig
import com.nuvio.app.core.storage.DesktopAppPaths
import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.ui.DesktopDisplaySettings
import com.nuvio.app.core.ui.upgradeBackdropUrlForDesktop
import com.nuvio.app.core.ui.upgradeTmdbArtworkUrl
import com.nuvio.app.core.window.DesktopAppFullscreen
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.home.HomeHeroMeta
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.home.withHeroMeta
import com.nuvio.app.features.mdblist.MdbListConfiguration
import com.nuvio.app.features.player.DesktopActiveMpvAudio
import com.nuvio.app.features.player.DesktopAnime4kPreset
import com.nuvio.app.features.player.DesktopAnime4kState
import com.nuvio.app.features.player.DesktopAudioPassthrough
import com.nuvio.app.features.player.DesktopAudioPassthroughSettings
import com.nuvio.app.features.player.LibMpv
import com.nuvio.app.features.player.MpvOpenGlFbo
import com.nuvio.app.features.player.MpvRenderParam
import com.nuvio.app.features.player.ScreenAwakeRefCounter
import com.nuvio.app.features.player.SubtitleStyleState
import com.nuvio.app.features.player.isRealPointerMovement
import com.nuvio.app.features.tracking.TrackingCredentialsRepository
import com.nuvio.app.features.updater.AppUpdaterRepository
import com.nuvio.app.features.updater.UpdateChannel
import com.nuvio.app.features.updater.VersionUtils
import com.sun.jna.ptr.IntByReference
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPcFeaturesTest {
    @Test
    fun anime4kAll12ActivePresetsResolveRealGlslFiles() {
        val shadersDir = DesktopAppPaths.shadersDir
        assertTrue(shadersDir.isDirectory, "Expected shaders dir at ${shadersDir.absolutePath}")

        val activePresets = DesktopAnime4kPreset.entries.filter { it != DesktopAnime4kPreset.Off }
        assertEquals(12, activePresets.size)

        for (preset in activePresets) {
            val joined = DesktopAnime4kState.buildShaderList(preset, shadersDir)
            assertTrue(joined.isNotBlank(), "Shader list should not be blank for $preset")
            val paths = joined.split(";")
            assertEquals(
                preset.shaderFiles.size,
                paths.size,
                "Expected all ${preset.shaderFiles.size} shader files to exist for $preset",
            )
            for (p in paths) {
                assertTrue(File(p).isFile, "Missing shader file: $p")
            }
        }
    }

    @Test
    fun audioPassthroughSpdifCodecsCombinations() {
        val all = DesktopAudioPassthroughSettings(passthroughAll = true)
        assertEquals("ac3,eac3,dts,dts-hd,truehd", all.spdifCodecs())

        val partial = DesktopAudioPassthroughSettings(
            passthroughAll = false,
            ac3 = true,
            eac3 = true,
            dts = false,
            dtsHd = true,
            truehd = true,
        )
        assertEquals("ac3,eac3,dts-hd,truehd", partial.spdifCodecs())

        val none = DesktopAudioPassthroughSettings(passthroughAll = false)
        assertEquals("", none.spdifCodecs())
    }

    @Test
    fun liveLibmpvLoadsAndEnumeratesWasapiDevices() {
        if (DesktopAppPaths.isWindows) {
            assertTrue(DesktopAppPaths.libmpvDll.isFile, "Expected libmpv-2.dll at ${DesktopAppPaths.libmpvDll.absolutePath}")
        } else {
            assertTrue(LibMpv.isAvailable, "Expected system libmpv to be loadable on Linux/macOS")
        }
        val devices = DesktopAudioPassthrough.enumerateWasapiDevices()
        assertTrue(devices.isNotEmpty(), "Expected at least one audio device (e.g. auto) from libmpv")
    }

    @Test
    fun desktopKeyValueStorePersistsAndReloads() {
        val store = DesktopKeyValueStore.forNamespace("desktop_test_roundtrip")
        store.clear()
        store.putString("hello", "nuvio")
        store.putBoolean("exclusive", true)
        store.putInt("delay", 150)

        val reloaded = DesktopKeyValueStore("desktop_test_roundtrip")
        assertEquals("nuvio", reloaded.getString("hello"))
        assertEquals(true, reloaded.getBoolean("exclusive"))
        assertEquals(150, reloaded.getInt("delay"))
        store.clear()
    }

    @Test
    fun desktopDisplaySettingsPersistsAndClamps() {
        val original = DesktopDisplaySettings.uiScale.value
        try {
            DesktopDisplaySettings.setUiScale(1.30f)
            assertEquals(1.30f, DesktopDisplaySettings.reloadFromStore(), 0.001f)

            DesktopDisplaySettings.setUiScale(3.0f)
            assertEquals(1.50f, DesktopDisplaySettings.uiScale.value, 0.001f)

            DesktopDisplaySettings.setUiScale(0.2f)
            assertEquals(0.90f, DesktopDisplaySettings.uiScale.value, 0.001f)
        } finally {
            DesktopDisplaySettings.setUiScale(original)
        }
    }

    @Test
    fun borderlessFullscreenStripsWindowedStyleFlags() {
        val wsVisible = 0x10000000L
        val wsCaption = 0x00C00000L
        val wsThickFrame = 0x00040000L
        val wsMinimizeBox = 0x00020000L
        val wsMaximizeBox = 0x00010000L
        val wsSysMenu = 0x00080000L

        val windowed = wsVisible or wsCaption or wsThickFrame or wsMinimizeBox or wsMaximizeBox or wsSysMenu
        val borderless = DesktopAppFullscreen.stripWindowedStyleFlags(windowed)
        assertEquals(wsVisible, borderless)
    }

    @Test
    fun tmdbArtworkUrlUpgradesOnlyLowResGlobalAndMetahubUrls() {
        assertEquals(
            "https://image.tmdb.org/t/p/w500/abc.jpg",
            upgradeTmdbArtworkUrl("https://image.tmdb.org/t/p/w500/abc.jpg"),
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w500/xyz.jpg",
            upgradeTmdbArtworkUrl("https://image.tmdb.org/t/p/w300/xyz.jpg"),
        )
        assertEquals(
            "https://images.metahub.space/background/large/tt1234/img",
            upgradeTmdbArtworkUrl("https://images.metahub.space/background/medium/tt1234/img"),
        )
        assertEquals(
            "https://images.metahub.space/logo/large/tt1234/img",
            upgradeTmdbArtworkUrl("https://images.metahub.space/logo/medium/tt1234/img"),
        )
        assertEquals(
            "https://example.com/poster.png",
            upgradeTmdbArtworkUrl("https://example.com/poster.png"),
        )
    }

    @Test
    fun desktopBackdropUrlUpgradesToOriginalAndLarge() {
        assertEquals(
            "https://image.tmdb.org/t/p/original/hero.jpg",
            upgradeBackdropUrlForDesktop("https://image.tmdb.org/t/p/w780/hero.jpg"),
        )
        assertEquals(
            "https://image.tmdb.org/t/p/original/hero2.jpg",
            upgradeBackdropUrlForDesktop("https://image.tmdb.org/t/p/w1280/hero2.jpg"),
        )
        assertEquals(
            "https://images.metahub.space/background/large/tt1234/img",
            upgradeBackdropUrlForDesktop("https://images.metahub.space/background/small/tt1234/img"),
        )
    }

    @Test
    fun withHeroMetaUpdatesBannerAndLogoFromDetails() {
        val base = MetaPreview(
            id = "tt12345",
            type = "movie",
            name = "Test",
            poster = "https://example.com/poster.jpg",
            banner = null,
            logo = null,
        )
        val enriched = base.withHeroMeta(
            HomeHeroMeta(
                details = MetaDetails(
                    id = "tt12345",
                    type = "movie",
                    name = "Test",
                    background = "https://image.tmdb.org/t/p/w1280/bg.jpg",
                    logo = "https://image.tmdb.org/t/p/w500/logo.png",
                ),
            ),
        )
        assertEquals("https://image.tmdb.org/t/p/w1280/bg.jpg", enriched.banner)
        assertEquals("https://image.tmdb.org/t/p/w500/logo.png", enriched.logo)
    }

    @Test
    fun desktopActiveMpvAudioStartsUnmutedAtFullVolume() {
        val level = DesktopActiveMpvAudio.audioLevel.value
        assertEquals(1f, level.fraction, 0.001f)
        assertFalse(level.isMuted)
    }

    @Test
    fun desktopAppPathsResolvesParentOfJpackageAppPath() {
        val fakeRoot = File(System.getProperty("java.io.tmpdir"), "nuvio_portable_test_root").apply { mkdirs() }
        try {
            val fakeExe = File(fakeRoot, "Nuvio.exe")
            val resolved = DesktopAppPaths.resolveRootFor(
                desktopRootProp = null,
                jpackageAppPath = fakeExe.absolutePath,
                userDir = System.getProperty("user.home"),
            )
            assertEquals(fakeRoot.canonicalFile, resolved)
        } finally {
            fakeRoot.deleteRecursively()
        }
    }

    @Test
    fun appVersionConfigExposesBothDesktopAndOriginalMobileVersions() {
        assertEquals("1.0.8", AppVersionConfig.DESKTOP_VERSION_NAME)
        assertTrue(AppVersionConfig.VERSION_NAME.isNotBlank())
        assertTrue(AppVersionConfig.VERSION_CODE > 0)
        assertTrue(VersionUtils.isRemoteNewer("v1.0.9", AppVersionConfig.DESKTOP_VERSION_NAME))
        assertFalse(VersionUtils.isRemoteNewer("v1.0.8", AppVersionConfig.DESKTOP_VERSION_NAME))
    }

    @Test
    fun windowsUpdaterSelectsPortableWindowsZipOverApk() {
        val response = """{
            "tag_name": "v1.0.2",
            "name": "NuvioA4k - Windows v1.0.2",
            "assets": [
                {"name": "app-arm64-v8a.apk", "browser_download_url": "https://example.com/app.apk"},
                {"name": "NuvioA4k-Windows-Portable-x64.zip", "browser_download_url": "https://example.com/NuvioA4k-Windows-Portable-x64.zip"}
            ]
        }"""
        val selected = AppUpdaterRepository.selectUpdate(
            responseBody = response,
            channel = UpdateChannel.STABLE,
            supportedAbis = listOf("windows-x64", "x64"),
        )
        assertEquals("v1.0.2", selected?.tag)
        assertEquals("NuvioA4k-Windows-Portable-x64.zip", selected?.assetName)
    }

    @Test
    fun realPointerMovementIgnoresStationarySyntheticEvents() {
        assertFalse(isRealPointerMovement(null, Offset(500f, 300f)))
        assertFalse(isRealPointerMovement(Offset(500f, 300f), Offset(500f, 300f)))
        assertFalse(isRealPointerMovement(Offset(500f, 300f), Offset(501f, 301f)))
        assertTrue(isRealPointerMovement(Offset(500f, 300f), Offset(503f, 300f)))
    }

    @Test
    fun defaultSubtitleBottomOffsetIsZero() {
        assertEquals(0, SubtitleStyleState.DEFAULT.bottomOffset)
    }

    @Test
    fun screenAwakeRefCounterBalancesAcquireAndRelease() {
        val transitions = mutableListOf<Boolean>()
        val counter = ScreenAwakeRefCounter { transitions += it }

        counter.release()
        assertTrue(transitions.isEmpty())

        counter.acquire()
        counter.acquire()
        assertEquals(listOf(true), transitions)

        counter.release()
        assertEquals(listOf(true), transitions)

        counter.release()
        assertEquals(listOf(true, false), transitions)

        counter.release()
        assertEquals(listOf(true, false), transitions)
    }

    @Test
    fun mpvRenderParamArrayRetainsNativeMemoryAcrossGc() {
        val fboStruct = MpvOpenGlFbo().apply {
            fbo = 1
            w = 1920
            h = 1080
            internal_format = 0x8058
            write()
        }
        val flipY = IntByReference(0)
        val params = LibMpv.buildParamArray(
            listOf(
                LibMpv.MPV_RENDER_PARAM_OPENGL_FBO to fboStruct.pointer,
                LibMpv.MPV_RENDER_PARAM_FLIP_Y to flipY.pointer,
            ),
        )

        repeat(3) {
            System.gc()
            Thread.sleep(20)
        }

        val stride = MpvRenderParam().size().toLong()
        assertEquals(LibMpv.MPV_RENDER_PARAM_OPENGL_FBO, params.pointer.getInt(0L))
        assertEquals(LibMpv.MPV_RENDER_PARAM_FLIP_Y, params.pointer.getInt(stride))
        assertEquals(LibMpv.MPV_RENDER_PARAM_INVALID, params.pointer.getInt(stride * 2L))
        assertEquals(0, flipY.value)
    }

    @Test
    fun trackingCredentialsRepositoryPersistsAndUpdatesDynamicConfig() {
        val previous = TrackingCredentialsRepository.ensureLoaded()
        try {
            TrackingCredentialsRepository.saveTrakt("trakt-id-123", "trakt-secret-456")
            TrackingCredentialsRepository.saveSimkl("simkl-id-789")
            TrackingCredentialsRepository.saveMdbList("mdblist-id-012")

            assertEquals("trakt-id-123", TrackingCredentialsRepository.traktClientId())
            assertEquals("trakt-secret-456", TrackingCredentialsRepository.traktClientSecret())
            assertEquals("simkl-id-789", TrackingCredentialsRepository.simklClientId())
            assertEquals("mdblist-id-012", TrackingCredentialsRepository.mdblistClientId())

            val dynamicConfig = MdbListConfiguration(
                clientId = "",
                appVersion = "1.0.5",
                clientIdProvider = { TrackingCredentialsRepository.mdblistClientId() },
            )
            assertEquals("mdblist-id-012", dynamicConfig.clientId)
        } finally {
            TrackingCredentialsRepository.saveTrakt(previous.traktClientId, previous.traktClientSecret)
            TrackingCredentialsRepository.saveSimkl(previous.simklClientId)
            TrackingCredentialsRepository.saveMdbList(previous.mdblistClientId)
        }
    }

    @Test
    fun linuxUpdaterSelectsAppImageOverZipAndApk() {
        val response = """{
            "tag_name": "v1.0.7",
            "name": "NuvioA4k v1.0.7",
            "assets": [
                {"name": "app-arm64-v8a.apk", "browser_download_url": "https://example.com/app.apk"},
                {"name": "NuvioA4k-Windows-Portable-x64.zip", "browser_download_url": "https://example.com/win.zip"},
                {"name": "NuvioA4k-Linux-x64.AppImage", "browser_download_url": "https://example.com/NuvioA4k-Linux-x64.AppImage"}
            ]
        }"""
        val selected = AppUpdaterRepository.selectUpdate(
            responseBody = response,
            channel = UpdateChannel.STABLE,
            supportedAbis = listOf("linux-x64", "appimage", "x64"),
        )
        assertEquals("v1.0.7", selected?.tag)
        assertEquals("NuvioA4k-Linux-x64.AppImage", selected?.assetName)
    }

    @Test
    fun desktopAudioOutputDriverMatchesHostOs() {
        val expected = if (System.getProperty("os.name").orEmpty().contains("win", ignoreCase = true)) {
            "wasapi"
        } else {
            "pipewire,pulse,alsa"
        }
        assertEquals(expected, DesktopAudioPassthrough.defaultAudioOutputDriver())
    }
}
