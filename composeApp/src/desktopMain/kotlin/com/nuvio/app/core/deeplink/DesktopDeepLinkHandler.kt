package com.nuvio.app.core.deeplink

import com.nuvio.app.core.storage.DesktopAppPaths
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

internal object DesktopDeepLinkHandler {
    private val portFile: File
        get() = File(DesktopAppPaths.dataDir, "ipc-port")

    @Volatile
    private var serverSocket: ServerSocket? = null

    fun extractInitialDeepLink(args: Array<String>): String? =
        args.firstOrNull { arg ->
            val trimmed = arg.trim()
            trimmed.startsWith("nuvio://", ignoreCase = true) ||
                trimmed.startsWith("stremio://", ignoreCase = true)
        }?.trim()

    fun tryForwardToRunningInstance(args: Array<String>): Boolean {
        val url = extractInitialDeepLink(args) ?: return false
        val port = runCatching { portFile.takeIf { it.isFile }?.readText()?.trim()?.toIntOrNull() }
            .getOrNull() ?: return false
        if (port !in 1..65535) return false

        return runCatching {
            Socket(InetAddress.getByName("127.0.0.1"), port).use { socket ->
                socket.soTimeout = 1500
                socket.getOutputStream().bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(url)
                    writer.newLine()
                    writer.flush()
                }
            }
            true
        }.getOrDefault(false)
    }

    fun startListener(onUrl: (String) -> Unit) {
        if (serverSocket != null) return
        runCatching {
            val socket = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            portFile.parentFile?.mkdirs()
            portFile.writeText(socket.localPort.toString())

            Runtime.getRuntime().addShutdownHook(
                Thread {
                    runCatching { socket.close() }
                    runCatching { portFile.delete() }
                },
            )

            Thread({
                while (!socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    runCatching {
                        client.use { conn ->
                            conn.soTimeout = 2000
                            val line = conn.getInputStream().bufferedReader(Charsets.UTF_8).readLine()?.trim()
                            if (!line.isNullOrBlank()) {
                                onUrl(line)
                            }
                        }
                    }
                }
            }, "nuvio-deeplink-ipc").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun registerWindowsProtocolIfPackaged() {
        val osName = System.getProperty("os.name").orEmpty()
        if (osName.contains("win", ignoreCase = true)) {
            val exePath = ProcessHandle.current().info().command().orElse("")
                .takeIf { it.endsWith("NuvioA4k.exe", ignoreCase = true) && File(it).isFile }
                ?: return

            runCatching {
                val commandValue = "\"$exePath\" \"%1\""
                runRegAdd("HKCU\\Software\\Classes\\nuvio", "", "URL:Nuvio Protocol")
                runRegAdd("HKCU\\Software\\Classes\\nuvio", "URL Protocol", "")
                runRegAdd("HKCU\\Software\\Classes\\nuvio\\DefaultIcon", "", "\"$exePath\",0")
                runRegAdd("HKCU\\Software\\Classes\\nuvio\\shell\\open\\command", "", commandValue)
            }
            return
        }

        if (osName.contains("nux", ignoreCase = true) || osName.contains("nix", ignoreCase = true)) {
            val appImagePath = System.getenv("APPIMAGE")?.takeIf { it.isNotBlank() && File(it).isFile } ?: return
            runCatching {
                val appsDir = File(System.getProperty("user.home", "."), ".local/share/applications").apply { mkdirs() }
                val desktopFile = File(appsDir, "nuvioa4k-url-handler.desktop")
                desktopFile.writeText(
                    """
                    |[Desktop Entry]
                    |Type=Application
                    |Name=NuvioA4k
                    |Exec="$appImagePath" %u
                    |StartupNotify=true
                    |NoDisplay=true
                    |MimeType=x-scheme-handler/nuvio;x-scheme-handler/stremio;
                    """.trimMargin() + "\n",
                    Charsets.UTF_8,
                )
                ProcessBuilder("xdg-mime", "default", desktopFile.name, "x-scheme-handler/nuvio")
                    .redirectErrorStream(true)
                    .start()
                    .waitFor()
                ProcessBuilder("xdg-mime", "default", desktopFile.name, "x-scheme-handler/stremio")
                    .redirectErrorStream(true)
                    .start()
                    .waitFor()
            }
        }
    }

    private fun runRegAdd(key: String, valueName: String, data: String) {
        val args = if (valueName.isEmpty()) {
            listOf("reg.exe", "add", key, "/ve", "/t", "REG_SZ", "/d", data, "/f")
        } else {
            listOf("reg.exe", "add", key, "/v", valueName, "/t", "REG_SZ", "/d", data, "/f")
        }
        ProcessBuilder(args)
            .redirectErrorStream(true)
            .start()
            .waitFor()
    }
}
