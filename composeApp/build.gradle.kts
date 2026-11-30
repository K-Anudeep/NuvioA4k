import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import java.util.Properties

abstract class GenerateRuntimeConfigsTask : DefaultTask() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Optional
    @get:InputFile
    abstract val localPropertiesFile: RegularFileProperty

    @get:InputFile
    abstract val versionPropertiesFile: RegularFileProperty

    @get:Optional
    @get:Input
    abstract val appVersionName: Property<String>

    @get:Optional
    @get:Input
    abstract val appVersionCode: Property<Int>

    @get:Optional
    @get:Input
    abstract val desktopVersionName: Property<String>

    @get:Input
    abstract val supabaseUrl: Property<String>

    @get:Input
    abstract val supabaseAnonKey: Property<String>

    @get:Input
    abstract val supabaseFallbackUrl: Property<String>

    @get:Input
    abstract val sentryDsn: Property<String>

    @get:Input
    abstract val sentryEnvironment: Property<String>

    @get:Input
    abstract val tmdbApiKey: Property<String>

    @TaskAction
    fun generate() {
        val props = Properties()
        localPropertiesFile.asFile.orNull?.takeIf { it.exists() }?.inputStream()?.use { props.load(it) }

        val versionProps = Properties()
        versionPropertiesFile.get().asFile.inputStream().use { versionProps.load(it) }
        val resolvedAppVersionName = appVersionName.orNull
            ?: versionProps.getProperty("app.versionName", "1.1.0-beta.4").trim()
        val resolvedAppVersionCode = appVersionCode.orNull
            ?: versionProps.getProperty("app.versionCode", "162").trim().toInt()
        val resolvedDesktopVersionName = desktopVersionName.orNull
            ?: versionProps.getProperty("desktop.versionName", "1.0.0").trim()

        val outDir = outputDir.get().asFile
        outDir.resolve("com/nuvio/app/core/network").apply {
            mkdirs()
            resolve("SupabaseConfig.kt").writeText(
                """
                |package com.nuvio.app.core.network
                |
                |object SupabaseConfig {
                |    const val URL = "${supabaseUrl.get()}"
                |    const val ANON_KEY = "${supabaseAnonKey.get()}"
                |    const val FALLBACK_URL = "${supabaseFallbackUrl.get()}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/core/diagnostics").apply {
            mkdirs()
            resolve("SentryConfig.kt").writeText(
                """
                |package com.nuvio.app.core.diagnostics
                |
                |object SentryConfig {
                |    const val DSN = "${sentryDsn.get()}"
                |    const val ENVIRONMENT = "${sentryEnvironment.get()}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/tmdb").apply {
            mkdirs()
            resolve("TmdbConfig.kt").writeText(
                """
                |package com.nuvio.app.features.tmdb
                |
                |object TmdbConfig {
                |    const val API_KEY = "${tmdbApiKey.get()}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/trakt").apply {
            mkdirs()
            resolve("TraktConfig.kt").writeText(
                """
                |package com.nuvio.app.features.trakt
                |
                |object TraktConfig {
                |    const val CLIENT_ID = "${props.getProperty("TRAKT_CLIENT_ID", "")}"
                |    const val CLIENT_SECRET = "${props.getProperty("TRAKT_CLIENT_SECRET", "")}"
                |    const val REDIRECT_URI = "${props.getProperty("TRAKT_REDIRECT_URI", "nuvio://auth/trakt")}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/simkl").apply {
            mkdirs()
            resolve("SimklConfig.kt").writeText(
                """
                |package com.nuvio.app.features.simkl
                |
                |object SimklConfig {
                |    const val CLIENT_ID = "${props.getProperty("SIMKL_CLIENT_ID", "")}"
                |    const val REDIRECT_URI = "${props.getProperty("SIMKL_REDIRECT_URI", "nuvio://auth/simkl")}"
                |    const val APP_NAME = "${props.getProperty("SIMKL_APP_NAME", "nuvio")}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/mdblist").apply {
            mkdirs()
            resolve("MdbListConfig.kt").writeText(
                """
                |package com.nuvio.app.features.mdblist
                |
                |object MdbListConfig {
                |    const val CLIENT_ID = "${props.getProperty("MDBLIST_CLIENT_ID", "")}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/player/skip").apply {
            mkdirs()
            resolve("IntroDbConfig.kt").writeText(
                """
                |package com.nuvio.app.features.player.skip
                |
                |object IntroDbConfig {
                |    const val URL = "${props.getProperty("INTRODB_API_URL", "")}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/details").apply {
            mkdirs()
            resolve("ImdbEpisodeRatingsConfig.kt").writeText(
                """
                |package com.nuvio.app.features.details
                |
                |object ImdbEpisodeRatingsConfig {
                |    const val IMDB_RATINGS_API_BASE_URL = "${props.getProperty("IMDB_RATINGS_API_BASE_URL", "")}"
                |    const val IMDB_TAPFRAME_API_BASE_URL = "${props.getProperty("IMDB_TAPFRAME_API_BASE_URL", "")}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/debrid").apply {
            mkdirs()
            resolve("PremiumizeConfig.kt").writeText(
                """
                |package com.nuvio.app.features.debrid
                |
                |object PremiumizeConfig {
                |    const val CLIENT_ID = "${props.getProperty("PREMIUMIZE_CLIENT_ID", "")}"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/core/build").apply {
            mkdirs()
            resolve("AppVersionConfig.kt").writeText(
                """
                |package com.nuvio.app.core.build
                |
                |object AppVersionConfig {
                |    const val VERSION_NAME = "$resolvedAppVersionName"
                |    const val VERSION_CODE = $resolvedAppVersionCode
                |    const val DESKTOP_VERSION_NAME = "$resolvedDesktopVersionName"
                |}
                """.trimMargin()
            )
        }

        outDir.resolve("com/nuvio/app/features/settings").apply {
            mkdirs()
            resolve("CommunityConfig.kt").writeText(
                """
                |package com.nuvio.app.features.settings
                |
                |object CommunityConfig {
                |    const val CONTRIBUTIONS_URL = "${props.getProperty("CONTRIBUTIONS_URL", "")}"
                |    const val SUPPORTERS_WALL_URL = "${props.getProperty("SUPPORTERS_WALL_URL", "https://nuvio.tv/api/supporters/wall")}"
                |    const val DONATIONS_BASE_URL = "${props.getProperty("DONATIONS_BASE_URL", "")}"
                |    const val DONATIONS_DONATE_URL = "${props.getProperty("DONATIONS_DONATE_URL", "")}"
                |}
                """.trimMargin()
            )
        }
    }
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
}

val generatedRuntimeConfigDir = layout.buildDirectory.dir("generated/runtime-config/kotlin")
val runtimeLocalProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

fun runtimeConfigValue(key: String, fallback: String = ""): String =
    runtimeLocalProperties.getProperty(key)?.trim()?.takeIf { it.isNotBlank() }
        ?: providers.environmentVariable(key).orNull?.trim()?.takeIf { it.isNotBlank() }
        ?: fallback

val generateRuntimeConfigs = tasks.register<GenerateRuntimeConfigsTask>("generateRuntimeConfigs") {
    outputDir.set(generatedRuntimeConfigDir)
    val localProps = rootProject.layout.projectDirectory.file("local.properties")
    if (localProps.asFile.exists()) {
        localPropertiesFile.set(localProps)
    }
    versionPropertiesFile.set(rootProject.layout.projectDirectory.file("version.properties"))
    appVersionName.set(providers.gradleProperty("nuvio.app.versionName"))
    appVersionCode.set(providers.gradleProperty("nuvio.app.versionCode").map { it.toInt() })
    desktopVersionName.set(providers.gradleProperty("nuvio.desktop.versionName"))
    supabaseUrl.set(runtimeConfigValue("NUVIO_SUPABASE_URL"))
    supabaseAnonKey.set(runtimeConfigValue("NUVIO_SUPABASE_ANON_KEY"))
    supabaseFallbackUrl.set(runtimeConfigValue("NUVIO_SUPABASE_FALLBACK_URL"))
    sentryDsn.set(runtimeConfigValue("SENTRY_DSN"))
    tmdbApiKey.set(runtimeConfigValue("TMDB_API_KEY"))
    sentryEnvironment.set("production")
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    dependsOn(generateRuntimeConfigs)
}

kotlin {
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    sourceSets {
        val commonMain by getting {
            kotlin.srcDir(generatedRuntimeConfigDir)
            dependencies {
                implementation("io.coil-kt.coil3:coil-compose:${libs.versions.coil.get()}") {
                    exclude(group = "org.jetbrains.skiko", module = "skiko")
                }
                implementation("io.coil-kt.coil3:coil-network-ktor3:${libs.versions.coil.get()}") {
                    exclude(group = "org.jetbrains.skiko", module = "skiko")
                }
                implementation("io.coil-kt.coil3:coil-network-cache-control:${libs.versions.coil.get()}") {
                    exclude(group = "org.jetbrains.skiko", module = "skiko")
                }
                implementation("io.coil-kt.coil3:coil-svg:${libs.versions.coil.get()}") {
                    exclude(group = "org.jetbrains.skiko", module = "skiko")
                }
                implementation("dev.chrisbanes.haze:haze:1.7.3")
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.material3)
                implementation(libs.compose.materialRipple)
                implementation(compose.materialIconsExtended)
                implementation(libs.compose.ui)
                implementation(libs.compose.components.resources)
                implementation(libs.androidx.lifecycle.viewmodelCompose)
                implementation(libs.androidx.lifecycle.runtimeCompose)
                implementation(libs.androidx.savedstate)
                implementation(libs.androidx.savedstate.compose)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.atomicfu)
                implementation(libs.kmpalette.core)
                implementation(libs.androidx.navigation3.ui)
                implementation(libs.kermit)
                implementation(libs.supabase.postgrest)
                implementation(libs.supabase.auth)
                implementation(libs.supabase.functions)
                implementation(libs.supabase.storage)
                implementation(libs.supabase.realtime)
                implementation(libs.reorderable)
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.kotlinx.coroutines.get()}")
                implementation("io.ktor:ktor-client-mock:${libs.versions.ktor.get()}")
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.ktor.client.okhttp)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:${libs.versions.kotlinx.coroutines.get()}")
                implementation("net.java.dev.jna:jna:5.15.0")
                implementation("net.java.dev.jna:jna-platform:5.15.0")
                val hostOs = System.getProperty("os.name").lowercase()
                val lwjglNatives = when {
                    hostOs.contains("linux") -> "natives-linux"
                    hostOs.contains("mac") || hostOs.contains("darwin") -> "natives-macos"
                    else -> "natives-windows"
                }
                implementation("org.lwjgl:lwjgl:3.3.6")
                implementation("org.lwjgl:lwjgl-opengl:3.3.6")
                implementation("org.lwjgl:lwjgl-glfw:3.3.6")
                runtimeOnly("org.lwjgl:lwjgl:3.3.6:$lwjglNatives")
                runtimeOnly("org.lwjgl:lwjgl-opengl:3.3.6:$lwjglNatives")
                runtimeOnly("org.lwjgl:lwjgl-glfw:3.3.6:$lwjglNatives")
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.junit)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.nuvio.app.MainKt"
        jvmArgs(
            "-Dnuvio.desktop.root=${rootProject.projectDir.absolutePath}",
            "-Xms64m",
            "-Xmx512m",
            "-XX:+UseG1GC",
            "-XX:MaxGCPauseMillis=10",
            "-XX:G1PeriodicGCInterval=15000",
            "-XX:+G1PeriodicGCInvokesConcurrent",
            "-XX:MinHeapFreeRatio=15",
            "-XX:MaxHeapFreeRatio=35",
            "-XX:+UseStringDeduplication",
            "-Dskiko.vsync.enabled=true",
            "--add-opens=java.desktop/java.awt=ALL-UNNAMED",
            if (System.getProperty("os.name").lowercase().contains("linux")) {
                "--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED"
            } else {
                "--add-opens=java.desktop/sun.awt.windows=ALL-UNNAMED"
            },
        )
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "NuvioA4k"
            packageVersion = providers.gradleProperty("nuvio.desktop.versionName").orNull ?: "1.0.0"
        }
    }
}

tasks.register("syncDesktopRuntime") {
    dependsOn("desktopJar")
    val outDir = rootProject.layout.projectDirectory.dir("runtime-dist/lib")
    val appJarProvider = tasks.named<org.gradle.jvm.tasks.Jar>("desktopJar").flatMap { it.archiveFile }
    val runtimeFiles = project.files(configurations.getByName("desktopRuntimeClasspath"))
    inputs.file(appJarProvider)
    inputs.files(runtimeFiles)
    outputs.dir(outDir)
    doLast {
        val dir = outDir.asFile
        dir.deleteRecursively()
        dir.mkdirs()
        val appJar = appJarProvider.get().asFile
        appJar.copyTo(dir.resolve(appJar.name), overwrite = true)
        var dupIndex = 1
        for (file in runtimeFiles.files) {
            if (!file.isFile) continue
            val target = dir.resolve(file.name)
            if (!target.exists()) {
                file.copyTo(target)
            } else {
                file.copyTo(dir.resolve("${dupIndex++}-${file.name}"))
            }
        }
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(project.layout.projectDirectory.file("compose_stability_config.conf"))
}
