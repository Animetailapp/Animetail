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
    implementation("org.mozilla:rhino:1.8.0")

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

val domainPureJvm = objects.sourceDirectorySet("domainPureJvm", "Android domain pure-JVM reused sources").apply {
    srcDir(layout.projectDirectory.dir("../domain/src/main/java"))
    include(
        "aniyomi/domain/anime/SeasonDisplayMode.kt",
        "mihon/domain/common/PartialUpdate.kt",
        "mihon/domain/database/repository/DatabaseRepository.kt",
        "mihon/domain/extension/anime/interactor/AddAnimeExtensionStore.kt",
        "mihon/domain/extension/anime/interactor/GetAnimeExtensionStoreCountAsFlow.kt",
        "mihon/domain/extension/anime/interactor/GetAnimeExtensionStores.kt",
        "mihon/domain/extension/anime/interactor/RemoveAnimeExtensionStore.kt",
        "mihon/domain/extension/anime/interactor/UpdateAnimeExtensionStores.kt",
        "mihon/domain/extension/anime/repository/AnimeExtensionStoreRepository.kt",
        "mihon/domain/extension/manga/interactor/AddMangaExtensionStore.kt",
        "mihon/domain/extension/manga/interactor/GetMangaExtensionStoreCountAsFlow.kt",
        "mihon/domain/extension/manga/interactor/GetMangaExtensionStores.kt",
        "mihon/domain/extension/manga/interactor/RemoveMangaExtensionStore.kt",
        "mihon/domain/extension/manga/interactor/UpdateMangaExtensionStores.kt",
        "mihon/domain/extension/manga/repository/MangaExtensionStoreRepository.kt",
        "mihon/domain/extension/model/ContentWarning.kt",
        "mihon/domain/extension/model/ExtensionStore.kt",
        "mihon/domain/library/model/search/LibrarySearchAst.kt",
        "mihon/domain/library/model/search/LibrarySearchLexer.kt",
        "mihon/domain/library/model/search/LibrarySearchParser.kt",
        "mihon/domain/upcoming/ReleaseSchedule.kt",
        "mihon/domain/upcoming/model/Release.kt",
        "tachiyomi/domain/backup/service/PreferenceValues.kt",
        "tachiyomi/domain/category/anime/interactor/GetAnimeCategories.kt",
        "tachiyomi/domain/category/anime/interactor/GetVisibleAnimeCategories.kt",
        "tachiyomi/domain/category/anime/repository/AnimeCategoryRepository.kt",
        "tachiyomi/domain/category/manga/interactor/GetMangaCategories.kt",
        "tachiyomi/domain/category/manga/interactor/GetVisibleMangaCategories.kt",
        "tachiyomi/domain/category/manga/repository/MangaCategoryRepository.kt",
        "tachiyomi/domain/category/model/Category.kt",
        "tachiyomi/domain/category/model/NewCategory.kt",
        "tachiyomi/domain/custombuttons/exception/SaveCustomButtonException.kt",
        "tachiyomi/domain/custombuttons/interactor/GetCustomButtons.kt",
        "tachiyomi/domain/custombuttons/model/CustomButton.kt",
        "tachiyomi/domain/custombuttons/model/CustomButtonUpdate.kt",
        "tachiyomi/domain/custombuttons/repository/CustomButtonRepository.kt",
        "tachiyomi/domain/entries/EntryCover.kt",
        "tachiyomi/domain/entries/TriState.kt",
        "tachiyomi/domain/entries/TriStateFilter.kt",
        "tachiyomi/domain/entries/anime/interactor/GetCustomAnimeInfo.kt",
        "tachiyomi/domain/entries/anime/interactor/SetCustomAnimeInfo.kt",
        "tachiyomi/domain/entries/anime/model/CustomAnimeInfo.kt",
        "tachiyomi/domain/entries/anime/model/NoSeasonsException.kt",
        "tachiyomi/domain/entries/anime/repository/CustomAnimeRepository.kt",
        "tachiyomi/domain/entries/manga/interactor/GetCustomMangaInfo.kt",
        "tachiyomi/domain/entries/manga/interactor/SetCustomMangaInfo.kt",
        "tachiyomi/domain/entries/manga/model/CustomMangaInfo.kt",
        "tachiyomi/domain/entries/manga/repository/CustomMangaRepository.kt",
        "tachiyomi/domain/history/anime/model/AnimeHistory.kt",
        "tachiyomi/domain/history/anime/model/AnimeHistoryUpdate.kt",
        "tachiyomi/domain/history/manga/model/MangaHistory.kt",
        "tachiyomi/domain/history/manga/model/MangaHistoryUpdate.kt",
        "tachiyomi/domain/history/model/Compat.kt",
        "tachiyomi/domain/items/chapter/model/ChapterRemoteUpdate.kt",
        "tachiyomi/domain/items/chapter/model/NoChaptersException.kt",
        "tachiyomi/domain/items/episode/model/NoEpisodesException.kt",
        "tachiyomi/domain/items/episode/segment/interactor/SetEpisodeSegments.kt",
        "tachiyomi/domain/items/episode/segment/repository/EpisodeSegmentRepository.kt",
        "tachiyomi/domain/items/season/service/SeasonRecognition.kt",
        "tachiyomi/domain/library/anime/model/AnimeGroupLibraryMode.kt",
        "tachiyomi/domain/library/manga/model/MangaGroupLibraryMode.kt",
        "tachiyomi/domain/library/model/Flag.kt",
        "tachiyomi/domain/library/model/LibraryDisplayMode.kt",
        "tachiyomi/domain/library/service/ExpectedReleaseDay.kt",
        "tachiyomi/domain/library/service/NothingDue.kt",
        "tachiyomi/domain/release/interactor/GetApplicationRelease.kt",
        "tachiyomi/domain/release/model/Release.kt",
        "tachiyomi/domain/release/service/ReleaseService.kt",
        "tachiyomi/domain/source/anime/interactor/CountFeedSavedSearchBySourceId.kt",
        "tachiyomi/domain/source/anime/interactor/CountFeedSavedSearchGlobal.kt",
        "tachiyomi/domain/source/anime/interactor/DeleteFeedSavedSearchById.kt",
        "tachiyomi/domain/source/anime/interactor/DeleteSavedSearchById.kt",
        "tachiyomi/domain/source/anime/interactor/GetFeedSavedSearchBySourceId.kt",
        "tachiyomi/domain/source/anime/interactor/GetFeedSavedSearchGlobal.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchById.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchBySourceId.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchBySourceIdFeed.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchGlobalFeed.kt",
        "tachiyomi/domain/source/anime/model/AnimeSource.kt",
        "tachiyomi/domain/source/anime/model/AnimeSourceWithIds.kt",
        "tachiyomi/domain/source/anime/model/DeletableAnime.kt",
        "tachiyomi/domain/source/anime/model/FeedSavedSearch.kt",
        "tachiyomi/domain/source/anime/model/FeedSavedSearchUpdate.kt",
        "tachiyomi/domain/source/anime/model/Pin.kt",
        "tachiyomi/domain/source/anime/model/SavedSearch.kt",
        "tachiyomi/domain/source/anime/repository/FeedSavedSearchRepository.kt",
        "tachiyomi/domain/source/anime/repository/SavedSearchRepository.kt",
        "tachiyomi/domain/source/manga/model/MangaSourceWithCount.kt",
        "tachiyomi/domain/source/manga/model/Pin.kt",
        "tachiyomi/domain/source/manga/model/Source.kt",
        "tachiyomi/domain/source/manga/model/StubMangaSource.kt",
        "tachiyomi/domain/source/manga/repository/MangaStubSourceRepository.kt",
        "tachiyomi/domain/source/manga/service/MangaSourceManager.kt",
        "tachiyomi/domain/track/anime/interactor/GetTracksPerAnime.kt",
        "tachiyomi/domain/track/anime/model/AnimeTrack.kt",
        "tachiyomi/domain/track/anime/repository/AnimeTrackRepository.kt",
        "tachiyomi/domain/track/manga/interactor/GetTracksPerManga.kt",
        "tachiyomi/domain/track/manga/model/MangaTrack.kt",
        "tachiyomi/domain/track/manga/repository/MangaTrackRepository.kt",
    )
}

val coreCommonPureJvm = objects.sourceDirectorySet("coreCommonPureJvm", "Android core:common pure-JVM reused sources").apply {
    srcDir(layout.projectDirectory.dir("../core/common/src/main/java"))
    include(
        "aniyomi/core/common/torrent/DisabledTorrServerException.kt",
        "aniyomi/core/common/torrent/TorrentFileSelector.kt",
        "aniyomi/core/common/torrent/TorrentHelpers.kt",
        "aniyomi/core/common/torrent/bencode/BencodeParser.kt",
        "aniyomi/core/common/torrent/bencode/BencodeValue.kt",
        "aniyomi/core/common/torrent/bencode/BencodeWriter.kt",
        "aniyomi/core/common/torrent/model/Torrent.kt",
        "aniyomi/core/common/torrent/model/TorrentRequest.kt",
        "eu/kanade/tachiyomi/core/Constants.kt",
        "eu/kanade/tachiyomi/network/ProgressResponseBody.kt",
        "eu/kanade/tachiyomi/util/lang/Hash.kt",
        "exh/util/StringUtil.kt",
        "tachiyomi/core/common/preference/CheckboxState.kt",
        "tachiyomi/core/common/preference/Preference.kt",
        "tachiyomi/core/common/preference/TriState.kt",
        "tachiyomi/core/common/storage/FolderProvider.kt",
        "tachiyomi/core/common/util/lang/BooleanExtensions.kt",
        "tachiyomi/core/common/util/lang/SortUtil.kt",
    )
}

val coreCommonKotlinPureJvm = objects.sourceDirectorySet("coreCommonKotlinPureJvm", "Android core:common kotlin pure-JVM reused sources").apply {
    srcDir(layout.projectDirectory.dir("../core/common/src/main/kotlin"))
    include(
        "mihon/core/common/cache/TtlDiskCache.kt",
        "mihon/core/common/FeatureFlags.kt",
    )
}

val coreMetroPureJvm = objects.sourceDirectorySet("coreMetroPureJvm", "Android core:metro pure-JVM reused sources").apply {
    srcDir(layout.projectDirectory.dir("../core/metro/src/main/kotlin"))
    include(
        "mihon/core/metro/AppCoroutineScope.kt",
        "mihon/core/metro/GraphProvider.kt",
        "mihon/core/metro/IsDebugBuild.kt",
    )
}

val coreJavaPureJvm = objects.sourceDirectorySet("coreJavaPureJvm", "Android core pure-JVM reused sources").apply {
    srcDir(layout.projectDirectory.dir("../core/src/main/java"))
    include(
        "aniyomi/util/ListUtil.kt",
        "aniyomi/util/StringUtil.kt",
    )
}

val dataPureJvm = objects.sourceDirectorySet("dataPureJvm", "Android data pure-JVM reused sources").apply {
    srcDir(layout.projectDirectory.dir("../data/src/main/java"))
    include(
        "tachiyomi/data/items/chapter/ChapterSanitizer.kt",
        "tachiyomi/data/items/episode/EpisodeSanitizer.kt",
        "tachiyomi/data/release/GithubRelease.kt",
    )
}

val sourceApiPureJvm = objects.sourceDirectorySet("sourceApiPureJvm", "Android source-api pure-JVM reused sources").apply {
    srcDir(layout.projectDirectory.dir("../source-api/src/main/kotlin"))
    include(
        "eu/kanade/tachiyomi/animesource/PreferenceScreen.kt",
    )
}

kotlin.sourceSets.named("main") {
    kotlin.source(domainPureJvm)
    kotlin.source(coreCommonPureJvm)
    kotlin.source(coreCommonKotlinPureJvm)
    kotlin.source(coreMetroPureJvm)
    kotlin.source(coreJavaPureJvm)
    kotlin.source(dataPureJvm)
    kotlin.source(sourceApiPureJvm)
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
