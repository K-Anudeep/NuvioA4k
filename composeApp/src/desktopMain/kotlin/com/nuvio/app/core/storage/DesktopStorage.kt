package com.nuvio.app.core.storage

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap

object DesktopAppPaths {
    val rootDir: File by lazy { resolveRoot() }
    val dataDir: File by lazy { File(rootDir, "data").apply { mkdirs() } }
    val prefsDir: File by lazy { File(dataDir, "prefs").apply { mkdirs() } }
    val cacheDir: File by lazy { File(dataDir, "cache").apply { mkdirs() } }
    val downloadsDir: File by lazy { File(dataDir, "downloads").apply { mkdirs() } }
    val subtitleFontsDir: File by lazy { File(dataDir, "fonts").apply { mkdirs() } }
    val desktopAssetsDir: File by lazy { File(rootDir, "desktop-assets") }
    val shadersDir: File by lazy { File(desktopAssetsDir, "shaders/anime4k") }
    val libmpvDll: File by lazy { File(desktopAssetsDir, "libmpv/libmpv-2.dll") }

    private fun resolveRoot(): File = resolveRootFor(
        desktopRootProp = System.getProperty("nuvio.desktop.root"),
        jpackageAppPath = System.getProperty("jpackage.app-path"),
        userDir = System.getProperty("user.dir") ?: ".",
    )

    internal fun resolveRootFor(
        desktopRootProp: String?,
        jpackageAppPath: String?,
        userDir: String,
    ): File {
        desktopRootProp?.takeIf { it.isNotBlank() }?.let { prop ->
            val f = File(prop)
            if (f.exists()) return f.canonicalFile
        }
        jpackageAppPath?.takeIf { it.isNotBlank() }?.let { appPath ->
            val parent = File(appPath).canonicalFile.parentFile
            if (parent != null && parent.isDirectory) return parent
        }
        var cur: File? = File(userDir).canonicalFile
        repeat(4) {
            val c = cur ?: return@repeat
            if (File(c, "desktop-assets").exists() || File(c, "composeApp").exists()) {
                return c
            }
            cur = c.parentFile
        }
        return File(userDir).canonicalFile
    }
}

class DesktopKeyValueStore(namespace: String) {
    private val file = File(DesktopAppPaths.prefsDir, "${namespace.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.json")
    private val lock = Any()
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val data = ConcurrentHashMap<String, String>()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        synchronized(lock) {
            if (!file.exists()) return
            runCatching {
                val text = file.readText(Charsets.UTF_8)
                if (text.isNotBlank()) {
                    val map = json.decodeFromString<Map<String, String>>(text)
                    data.clear()
                    data.putAll(map)
                }
            }
        }
    }

    private fun saveToDisk() {
        synchronized(lock) {
            runCatching {
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.writeText(json.encodeToString<Map<String, String>>(data.toMap()), Charsets.UTF_8)
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    fun getString(key: String): String? = data[key]
    fun getString(key: String, default: String): String = data[key] ?: default
    fun putString(key: String, value: String) {
        data[key] = value
        saveToDisk()
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean =
        data[key]?.toBooleanStrictOrNull() ?: default

    fun putBoolean(key: String, value: Boolean) {
        data[key] = value.toString()
        saveToDisk()
    }

    fun getInt(key: String, default: Int = 0): Int =
        data[key]?.toIntOrNull() ?: default

    fun putInt(key: String, value: Int) {
        data[key] = value.toString()
        saveToDisk()
    }

    fun getLong(key: String, default: Long = 0L): Long =
        data[key]?.toLongOrNull() ?: default

    fun putLong(key: String, value: Long) {
        data[key] = value.toString()
        saveToDisk()
    }

    fun getFloat(key: String, default: Float = 0f): Float =
        data[key]?.toFloatOrNull() ?: default

    fun putFloat(key: String, value: Float) {
        data[key] = value.toString()
        saveToDisk()
    }

    fun remove(key: String) {
        if (data.remove(key) != null) saveToDisk()
    }

    fun clear() {
        data.clear()
        saveToDisk()
    }

    fun keys(): Set<String> = data.keys.toSet()

    companion object {
        private val stores = ConcurrentHashMap<String, DesktopKeyValueStore>()
        fun forNamespace(namespace: String): DesktopKeyValueStore =
            stores.computeIfAbsent(namespace) { DesktopKeyValueStore(it) }
    }
}
