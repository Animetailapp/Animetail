import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.net.HttpURLConnection
import java.net.URI

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(mihonx.plugins.spotless)
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        freeCompilerArgs.addAll(
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
            "-opt-in=kotlinx.serialization.ExperimentalSerializationApi",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
        )
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.ui)
    implementation(compose.animation)
    implementation(compose.material3)
    implementation(libs.compose.desktop.material.icons)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.serialization.jsonOkio)
    implementation(libs.kotlinx.serialization.protobuf)
    implementation(libs.kotlin.reflect)
    implementation(libs.kotlinx.datetime)

    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.okhttp.brotli)
    implementation(libs.okhttp.zstd)
    implementation(libs.okhttp.dnsOverHttps)
    implementation(libs.okio)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.jsoup)
    implementation(libs.rxJava)
    implementation(libs.injekt)
    implementation(libs.re2j)
    implementation(libs.zip4j)
    implementation(libs.nanohttpd)
    implementation(libs.natural.comparator)

    implementation(libs.dex2jar.translator)
    implementation(libs.apk.parser)
    implementation(libs.sqlite.jdbc)
    implementation(libs.org.json)
    implementation(libs.jna)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

val generatedI18nDir = layout.buildDirectory.dir("generated/i18n")
val mokoI18nBaseDir = layout.projectDirectory.dir("../i18n/src/commonMain/moko-resources")
val mokoI18nAniyomiDir = layout.projectDirectory.dir("../i18n-aniyomi/src/commonMain/moko-resources")
val mokoI18nTailDir = layout.projectDirectory.dir("../i18n-tail/src/commonMain/moko-resources")

val syncMokoI18nResources = tasks.register("syncMokoI18nResources") {
    inputs.dir(mokoI18nBaseDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(mokoI18nAniyomiDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(mokoI18nTailDir).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(generatedI18nDir)

    doLast {
        val outRoot = generatedI18nDir.get().asFile.resolve("i18n")
        if (outRoot.exists()) outRoot.deleteRecursively()
        outRoot.mkdirs()

        val sources = listOf(
            "moko" to mokoI18nBaseDir.asFile,
            "aniyomi" to mokoI18nAniyomiDir.asFile,
            "tail" to mokoI18nTailDir.asFile,
        )
        val discoveredLocales = sortedSetOf<String>()

        for ((bucket, srcRoot) in sources) {
            if (!srcRoot.isDirectory) continue
            srcRoot.listFiles()?.filter { it.isDirectory }?.forEach { localeDir ->
                val localeName = localeDir.name
                val xmlFiles = localeDir.listFiles()?.filter {
                    it.isFile && (it.name == "strings.xml" || it.name == "plurals.xml")
                }.orEmpty()
                if (xmlFiles.isNotEmpty()) {
                    if (localeName != "base") {
                        discoveredLocales.add(localeName)
                    }
                    val destDir = outRoot.resolve(bucket).resolve(localeName)
                    destDir.mkdirs()
                    xmlFiles.forEach { xml ->
                        xml.copyTo(destDir.resolve(xml.name), overwrite = true)
                    }
                }
            }
        }

        outRoot.resolve("locales.txt").writeText(
            discoveredLocales.joinToString("\n", postfix = "\n"),
            Charsets.UTF_8,
        )
    }
}

sourceSets {
    named("main") {
        resources.srcDir(generatedI18nDir)
    }
}

tasks.named("processResources") {
    dependsOn(syncMokoI18nResources)
}

val isWindowsHost = System.getProperty("os.name").lowercase().contains("win")
val libMpvArchiveUrl =
    "https://github.com/shinchiro/mpv-winbuild-cmake/releases/download/20261210/mpv-dev-x86_64-20261210-git-afd386480c.7z"
val libMpvArchiveFile = layout.buildDirectory.file("tmp/libmpv/mpv-dev-x86_64.7z")
val libMpvResourcesDir = layout.buildDirectory.dir("appResources/windows-x64")
val libMpvDllFile = layout.buildDirectory.file("appResources/windows-x64/libmpv-2.dll")

val downloadLibMpvWindows by tasks.registering {
    onlyIf { isWindowsHost && !libMpvDllFile.get().asFile.exists() }
    outputs.file(libMpvDllFile)

    doLast {
        val archive = libMpvArchiveFile.get().asFile
        val outDir = libMpvResourcesDir.get().asFile
        archive.parentFile.mkdirs()
        outDir.mkdirs()

        if (!archive.exists() || archive.length() < 1_000_000L) {
            logger.lifecycle("Descargando libmpv para Windows desde shinchiro/mpv-winbuild-cmake...")
            val conn = URI(libMpvArchiveUrl).toURL().openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Animetail-Desktop-Build")
            conn.connectTimeout = 30_000
            conn.readTimeout = 120_000
            conn.inputStream.use { input ->
                archive.outputStream().use { output -> input.copyTo(output) }
            }
        }

        logger.lifecycle("Extrayendo libmpv-2.dll con tar.exe...")
        val proc = ProcessBuilder("tar", "-xf", archive.absolutePath, "-C", outDir.absolutePath, "libmpv-2.dll")
            .inheritIO()
            .start()
        val exit = proc.waitFor()
        if (exit != 0 || !libMpvDllFile.get().asFile.exists()) {
            // Inspect archive listing to locate libmpv-2.dll inside a subfolder if needed
            val listProc = ProcessBuilder("tar", "-tf", archive.absolutePath)
                .redirectErrorStream(true)
                .start()
            val entryPath = listProc.inputStream.bufferedReader().readLines()
                .firstOrNull { it.endsWith("libmpv-2.dll", ignoreCase = true) }
            listProc.waitFor()
            if (entryPath != null) {
                val stripCount = entryPath.count { it == '/' }
                val extractProc = ProcessBuilder(
                    "tar",
                    "-xf",
                    archive.absolutePath,
                    "-C",
                    outDir.absolutePath,
                    "--strip-components=$stripCount",
                    entryPath,
                ).inheritIO().start()
                if (extractProc.waitFor() != 0 || !libMpvDllFile.get().asFile.exists()) {
                    error("No se pudo extraer libmpv-2.dll ($entryPath) de $archive")
                }
            } else {
                error("libmpv-2.dll no encontrada dentro de $archive")
            }
        }
        logger.lifecycle("libmpv-2.dll lista en: ${libMpvDllFile.get().asFile.absolutePath}")
    }
}

tasks.test {
    useJUnitPlatform()
    jvmArgs("-Xverify:none")
    if (isWindowsHost) {
        dependsOn(downloadLibMpvWindows)
        systemProperty("animetail.libmpv.dir", libMpvResourcesDir.get().asFile.absolutePath)
    }
}

compose.desktop {
    application {
        mainClass = "com.animetail.desktop.MainKt"
        jvmArgs("-Xverify:none")

        nativeDistributions {
            appResourcesRootDir.set(layout.buildDirectory.dir("appResources"))
            targetFormats(
                TargetFormat.Msi,
                TargetFormat.Exe,
                TargetFormat.Dmg,
                TargetFormat.Deb,
                TargetFormat.AppImage,
            )
            packageName = "Animetail"
            packageVersion = "0.21.2"
            description = "Animetail Desktop — Anime & Manga player and reader"
            vendor = "Animetail"
            modules("java.sql", "java.naming", "java.instrument", "java.management", "jdk.unsupported", "jdk.zipfs")

            windows {
                menuGroup = "Animetail"
                upgradeUuid = "8f4b2a9d-3e1c-4d6f-9b7a-2e5c1f8a4d30"
                iconFile.set(project.file("icons/animetail.ico"))
            }
            macOS {
                bundleID = "com.dark.animetailv2.desktop"
            }
            linux {
                packageName = "animetail-desktop"
                iconFile.set(project.file("icons/animetail.png"))
            }
        }
    }
}

if (isWindowsHost) {
    tasks.matching { it.name == "prepareAppResources" || it.name == "run" }.configureEach {
        dependsOn(downloadLibMpvWindows)
    }
    tasks.matching { it.name == "run" }.configureEach {
        (this as? JavaExec)?.systemProperty("animetail.libmpv.dir", libMpvResourcesDir.get().asFile.absolutePath)
    }
}
