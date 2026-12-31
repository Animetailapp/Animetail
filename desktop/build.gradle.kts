import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
    alias(mihonx.plugins.spotless)
}

spotless {
    kotlin {
        // Reused Android and generated sources are formatted in their original modules.
        target(
            "src/main/kotlin/com/animetail/desktop/**/*.kt",
            "src/test/kotlin/com/animetail/desktop/**/*.kt",
        )
    }
}

sqldelight {
    databases {
        create("Database") {
            packageName.set("tachiyomi.data")
            dialect(libs.sqldelight.sqliteDialect338)
            srcDirs.from(layout.projectDirectory.dir("../data/src/main/sqldelight").asFile)
            generateAsync.set(false)
        }
        create("AnimeDatabase") {
            packageName.set("tachiyomi.mi.data")
            dialect(libs.sqldelight.sqliteDialect338)
            srcDirs.from(layout.projectDirectory.dir("../data/src/main/sqldelightanime").asFile)
            generateAsync.set(false)
        }
    }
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
    implementation(libs.junrar)
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation("org.tukaani:xz:1.10")
    implementation(libs.nanohttpd)
    implementation(libs.natural.comparator)

    implementation(libs.dex2jar.translator)
    implementation(libs.apk.parser)
    implementation(libs.sqlite.jdbc)
    implementation(libs.sqldelight.coroutines)
    implementation(libs.sqldelight.async)
    implementation(libs.org.json)
    implementation(libs.jna)
    implementation("org.mozilla:rhino:1.8.0")

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

val generatedI18nDir = layout.buildDirectory.dir("generated/i18n").get().asFile

val syncMokoI18nResources = tasks.register("syncMokoI18nResources") {
    val outputDir = layout.buildDirectory.dir("generated/i18n").get().asFile
    val baseDir = layout.projectDirectory.dir("../i18n/src/commonMain/moko-resources").asFile
    val aniyomiDir = layout.projectDirectory.dir("../i18n-aniyomi/src/commonMain/moko-resources").asFile
    val tailDir = layout.projectDirectory.dir("../i18n-tail/src/commonMain/moko-resources").asFile

    inputs.dir(baseDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(aniyomiDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(tailDir).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(outputDir)

    doLast {
        val outRoot = outputDir.resolve("i18n")
        if (outRoot.exists()) outRoot.deleteRecursively()
        outRoot.mkdirs()

        val sources = listOf(
            "moko" to baseDir,
            "aniyomi" to aniyomiDir,
            "tail" to tailDir,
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
        "aniyomi/domain/anime/SeasonAnime.kt",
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
        "mihon/domain/items/chapter/interactor/FilterChaptersForDownload.kt",
        "mihon/domain/items/episode/interactor/FilterEpisodesForDownload.kt",
        "mihon/domain/library/model/search/LibrarySearchAst.kt",
        "mihon/domain/library/model/search/LibrarySearchLexer.kt",
        "mihon/domain/library/model/search/LibrarySearchParser.kt",
        "mihon/domain/upcoming/ReleaseSchedule.kt",
        "mihon/domain/upcoming/anime/interactor/GetUpcomingAnime.kt",
        "mihon/domain/upcoming/anime/model/UpcomingAnime.kt",
        "mihon/domain/upcoming/manga/interactor/GetUpcomingManga.kt",
        "mihon/domain/upcoming/manga/model/UpcomingManga.kt",
        "mihon/domain/upcoming/model/Release.kt",
        "tachiyomi/domain/backup/model/RestoredManga.kt",
        "tachiyomi/domain/backup/repository/RestoreRepository.kt",
        "tachiyomi/domain/backup/service/BackupPreferences.kt",
        "tachiyomi/domain/backup/service/PreferenceValues.kt",
        "tachiyomi/domain/category/anime/interactor/CreateAnimeCategoryWithName.kt",
        "tachiyomi/domain/category/anime/interactor/DeleteAnimeCategory.kt",
        "tachiyomi/domain/category/anime/interactor/GetAnimeCategories.kt",
        "tachiyomi/domain/category/anime/interactor/GetVisibleAnimeCategories.kt",
        "tachiyomi/domain/category/anime/interactor/HideAnimeCategory.kt",
        "tachiyomi/domain/category/anime/interactor/RenameAnimeCategory.kt",
        "tachiyomi/domain/category/anime/interactor/ReorderAnimeCategory.kt",
        "tachiyomi/domain/category/anime/interactor/ResetAnimeCategoryFlags.kt",
        "tachiyomi/domain/category/anime/interactor/SetAnimeCategories.kt",
        "tachiyomi/domain/category/anime/interactor/SetAnimeDisplayMode.kt",
        "tachiyomi/domain/category/anime/interactor/SetSortModeForAnimeCategory.kt",
        "tachiyomi/domain/category/anime/interactor/ToggleSecretAnimeCategory.kt",
        "tachiyomi/domain/category/anime/repository/AnimeCategoryRepository.kt",
        "tachiyomi/domain/category/manga/interactor/CreateMangaCategoryWithName.kt",
        "tachiyomi/domain/category/manga/interactor/DeleteMangaCategory.kt",
        "tachiyomi/domain/category/manga/interactor/GetMangaCategories.kt",
        "tachiyomi/domain/category/manga/interactor/GetVisibleMangaCategories.kt",
        "tachiyomi/domain/category/manga/interactor/HideMangaCategory.kt",
        "tachiyomi/domain/category/manga/interactor/RenameMangaCategory.kt",
        "tachiyomi/domain/category/manga/interactor/ReorderMangaCategory.kt",
        "tachiyomi/domain/category/manga/interactor/ResetMangaCategoryFlags.kt",
        "tachiyomi/domain/category/manga/interactor/SetMangaCategories.kt",
        "tachiyomi/domain/category/manga/interactor/SetMangaDisplayMode.kt",
        "tachiyomi/domain/category/manga/interactor/SetSortModeForMangaCategory.kt",
        "tachiyomi/domain/category/manga/interactor/ToggleSecretMangaCategory.kt",
        "tachiyomi/domain/category/manga/repository/MangaCategoryRepository.kt",
        "tachiyomi/domain/category/model/Category.kt",
        "tachiyomi/domain/category/model/NewCategory.kt",
        "tachiyomi/domain/chapter/interactor/Compat.kt",
        "tachiyomi/domain/chapter/model/Compat.kt",
        "tachiyomi/domain/chapter/service/Compat.kt",
        "tachiyomi/domain/custombuttons/exception/SaveCustomButtonException.kt",
        "tachiyomi/domain/custombuttons/interactor/CreateCustomButton.kt",
        "tachiyomi/domain/custombuttons/interactor/DeleteCustomButton.kt",
        "tachiyomi/domain/custombuttons/interactor/GetCustomButtons.kt",
        "tachiyomi/domain/custombuttons/interactor/ReorderCustomButton.kt",
        "tachiyomi/domain/custombuttons/interactor/ToggleFavoriteCustomButton.kt",
        "tachiyomi/domain/custombuttons/interactor/UpdateCustomButton.kt",
        "tachiyomi/domain/custombuttons/model/CustomButton.kt",
        "tachiyomi/domain/custombuttons/model/CustomButtonUpdate.kt",
        "tachiyomi/domain/custombuttons/repository/CustomButtonRepository.kt",
        "tachiyomi/domain/download/service/DownloadPreferences.kt",
        "tachiyomi/domain/entries/EntryCover.kt",
        "tachiyomi/domain/entries/TriState.kt",
        "tachiyomi/domain/entries/TriStateFilter.kt",
        "tachiyomi/domain/entries/anime/interactor/AnimeFetchInterval.kt",
        "tachiyomi/domain/entries/anime/interactor/GetAnime.kt",
        "tachiyomi/domain/entries/anime/interactor/GetAnimeByUrlAndSourceId.kt",
        "tachiyomi/domain/entries/anime/interactor/GetAnimeFavorites.kt",
        "tachiyomi/domain/entries/anime/interactor/GetAnimeWithEpisodesAndSeasons.kt",
        "tachiyomi/domain/entries/anime/interactor/GetCustomAnimeInfo.kt",
        "tachiyomi/domain/entries/anime/interactor/GetDuplicateLibraryAnime.kt",
        "tachiyomi/domain/entries/anime/interactor/GetLibraryAnime.kt",
        "tachiyomi/domain/entries/anime/interactor/GetRelatedAnime.kt",
        "tachiyomi/domain/entries/anime/interactor/NetworkToLocalAnime.kt",
        "tachiyomi/domain/entries/anime/interactor/ResetAnimeViewerFlags.kt",
        "tachiyomi/domain/entries/anime/interactor/SetAnimeEpisodeFlags.kt",
        "tachiyomi/domain/entries/anime/interactor/SetAnimeSeasonFlags.kt",
        "tachiyomi/domain/entries/anime/interactor/SetCustomAnimeInfo.kt",
        "tachiyomi/domain/entries/anime/interactor/UpdateAnimeNotes.kt",
        "tachiyomi/domain/entries/anime/model/Anime.kt",
        "tachiyomi/domain/entries/anime/model/AnimeCover.kt",
        "tachiyomi/domain/entries/anime/model/AnimeRelationGroup.kt",
        "tachiyomi/domain/entries/anime/model/AnimeUpdate.kt",
        "tachiyomi/domain/entries/anime/model/CustomAnimeInfo.kt",
        "tachiyomi/domain/entries/anime/model/NoSeasonsException.kt",
        "tachiyomi/domain/entries/anime/repository/AnimeRelationRepository.kt",
        "tachiyomi/domain/entries/anime/repository/AnimeRepository.kt",
        "tachiyomi/domain/entries/anime/repository/CustomAnimeRepository.kt",
        "tachiyomi/domain/entries/manga/interactor/GetCustomMangaInfo.kt",
        "tachiyomi/domain/entries/manga/interactor/GetDuplicateLibraryManga.kt",
        "tachiyomi/domain/entries/manga/interactor/GetLibraryManga.kt",
        "tachiyomi/domain/entries/manga/interactor/GetManga.kt",
        "tachiyomi/domain/entries/manga/interactor/GetMangaByUrlAndSourceId.kt",
        "tachiyomi/domain/entries/manga/interactor/GetMangaFavorites.kt",
        "tachiyomi/domain/entries/manga/interactor/GetMangaWithChapters.kt",
        "tachiyomi/domain/entries/manga/interactor/MangaFetchInterval.kt",
        "tachiyomi/domain/entries/manga/interactor/NetworkToLocalManga.kt",
        "tachiyomi/domain/entries/manga/interactor/ResetMangaViewerFlags.kt",
        "tachiyomi/domain/entries/manga/interactor/SetCustomMangaInfo.kt",
        "tachiyomi/domain/entries/manga/interactor/SetMangaChapterFlags.kt",
        "tachiyomi/domain/entries/manga/interactor/UpdateMangaNotes.kt",
        "tachiyomi/domain/entries/manga/model/CustomMangaInfo.kt",
        "tachiyomi/domain/entries/manga/model/Manga.kt",
        "tachiyomi/domain/entries/manga/model/MangaCover.kt",
        "tachiyomi/domain/entries/manga/model/MangaRemoteUpdate.kt",
        "tachiyomi/domain/entries/manga/model/MangaUpdate.kt",
        "tachiyomi/domain/entries/manga/repository/CustomMangaRepository.kt",
        "tachiyomi/domain/entries/manga/repository/MangaRepository.kt",
        "tachiyomi/domain/history/anime/interactor/GetAnimeHistory.kt",
        "tachiyomi/domain/history/anime/interactor/GetNextEpisodes.kt",
        "tachiyomi/domain/history/anime/interactor/RemoveAnimeHistory.kt",
        "tachiyomi/domain/history/anime/interactor/UpsertAnimeHistory.kt",
        "tachiyomi/domain/history/anime/model/AnimeHistory.kt",
        "tachiyomi/domain/history/anime/model/AnimeHistoryUpdate.kt",
        "tachiyomi/domain/history/anime/model/AnimeHistoryWithRelations.kt",
        "tachiyomi/domain/history/anime/repository/AnimeHistoryRepository.kt",
        "tachiyomi/domain/history/interactor/Compat.kt",
        "tachiyomi/domain/history/manga/interactor/GetMangaHistory.kt",
        "tachiyomi/domain/history/manga/interactor/GetNextChapters.kt",
        "tachiyomi/domain/history/manga/interactor/GetTotalReadDuration.kt",
        "tachiyomi/domain/history/manga/interactor/RemoveMangaHistory.kt",
        "tachiyomi/domain/history/manga/interactor/UpsertMangaHistory.kt",
        "tachiyomi/domain/history/manga/model/MangaHistory.kt",
        "tachiyomi/domain/history/manga/model/MangaHistoryUpdate.kt",
        "tachiyomi/domain/history/manga/model/MangaHistoryWithRelations.kt",
        "tachiyomi/domain/history/manga/repository/MangaHistoryRepository.kt",
        "tachiyomi/domain/history/model/Compat.kt",
        "tachiyomi/domain/items/chapter/interactor/GetBookmarkedChaptersByMangaId.kt",
        "tachiyomi/domain/items/chapter/interactor/GetChapter.kt",
        "tachiyomi/domain/items/chapter/interactor/GetChapterByUrlAndMangaId.kt",
        "tachiyomi/domain/items/chapter/interactor/GetChaptersByMangaId.kt",
        "tachiyomi/domain/items/chapter/interactor/SetMangaDefaultChapterFlags.kt",
        "tachiyomi/domain/items/chapter/interactor/ShouldUpdateDbChapter.kt",
        "tachiyomi/domain/items/chapter/interactor/UpdateChapter.kt",
        "tachiyomi/domain/items/chapter/model/Chapter.kt",
        "tachiyomi/domain/items/chapter/model/ChapterRemoteUpdate.kt",
        "tachiyomi/domain/items/chapter/model/ChapterUpdate.kt",
        "tachiyomi/domain/items/chapter/model/NoChaptersException.kt",
        "tachiyomi/domain/items/chapter/repository/ChapterRepository.kt",
        "tachiyomi/domain/items/chapter/service/ChapterSorter.kt",
        "tachiyomi/domain/items/chapter/service/MissingChapters.kt",
        "tachiyomi/domain/items/episode/interactor/GetEpisode.kt",
        "tachiyomi/domain/items/episode/interactor/GetEpisodeByUrlAndAnimeId.kt",
        "tachiyomi/domain/items/episode/interactor/GetEpisodesByAnimeId.kt",
        "tachiyomi/domain/items/episode/interactor/SetAnimeDefaultEpisodeFlags.kt",
        "tachiyomi/domain/items/episode/interactor/ShouldUpdateDbEpisode.kt",
        "tachiyomi/domain/items/episode/interactor/UpdateEpisode.kt",
        "tachiyomi/domain/items/episode/model/Episode.kt",
        "tachiyomi/domain/items/episode/model/EpisodeUpdate.kt",
        "tachiyomi/domain/items/episode/model/NoEpisodesException.kt",
        "tachiyomi/domain/items/episode/repository/EpisodeRepository.kt",
        "tachiyomi/domain/items/episode/segment/interactor/GetEpisodeSegments.kt",
        "tachiyomi/domain/items/episode/segment/interactor/SetEpisodeSegments.kt",
        "tachiyomi/domain/items/episode/segment/repository/EpisodeSegmentRepository.kt",
        "tachiyomi/domain/items/episode/service/EpisodeSorter.kt",
        "tachiyomi/domain/items/episode/service/MissingEpisodes.kt",
        "tachiyomi/domain/items/season/interactor/GetAnimeSeasonsByParentId.kt",
        "tachiyomi/domain/items/season/interactor/SetAnimeDefaultSeasonFlags.kt",
        "tachiyomi/domain/items/season/interactor/ShouldUpdateDbSeason.kt",
        "tachiyomi/domain/items/season/service/SeasonRecognition.kt",
        "tachiyomi/domain/items/season/service/SeasonSorter.kt",
        "tachiyomi/domain/library/anime/LibraryAnime.kt",
        "tachiyomi/domain/library/anime/model/AnimeGroupLibraryMode.kt",
        "tachiyomi/domain/library/anime/model/AnimeLibraryGroup.kt",
        "tachiyomi/domain/library/anime/model/AnimeLibrarySortMode.kt",
        "tachiyomi/domain/library/manga/LibraryManga.kt",
        "tachiyomi/domain/library/manga/model/MangaGroupLibraryMode.kt",
        "tachiyomi/domain/library/manga/model/MangaLibraryGroup.kt",
        "tachiyomi/domain/library/manga/model/MangaLibrarySortMode.kt",
        "tachiyomi/domain/library/model/Flag.kt",
        "tachiyomi/domain/library/model/LibraryDisplayMode.kt",
        "tachiyomi/domain/library/service/ExpectedReleaseDay.kt",
        "tachiyomi/domain/library/service/LibraryPreferences.kt",
        "tachiyomi/domain/library/service/NothingDue.kt",
        "tachiyomi/domain/manga/interactor/Compat.kt",
        "tachiyomi/domain/manga/model/Compat.kt",
        "tachiyomi/domain/release/interactor/GetApplicationRelease.kt",
        "tachiyomi/domain/release/model/Release.kt",
        "tachiyomi/domain/release/service/ReleaseService.kt",
        "tachiyomi/domain/source/anime/interactor/CountFeedSavedSearchBySourceId.kt",
        "tachiyomi/domain/source/anime/interactor/CountFeedSavedSearchGlobal.kt",
        "tachiyomi/domain/source/anime/interactor/DeleteFeedSavedSearchById.kt",
        "tachiyomi/domain/source/anime/interactor/DeleteSavedSearchById.kt",
        "tachiyomi/domain/source/anime/interactor/GetAnimeSourcesWithNonLibraryAnime.kt",
        "tachiyomi/domain/source/anime/interactor/GetFeedSavedSearchBySourceId.kt",
        "tachiyomi/domain/source/anime/interactor/GetFeedSavedSearchGlobal.kt",
        "tachiyomi/domain/source/anime/interactor/GetRemoteAnime.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchById.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchBySourceId.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchBySourceIdFeed.kt",
        "tachiyomi/domain/source/anime/interactor/GetSavedSearchGlobalFeed.kt",
        "tachiyomi/domain/source/anime/interactor/InsertFeedSavedSearch.kt",
        "tachiyomi/domain/source/anime/interactor/ReorderFeed.kt",
        "tachiyomi/domain/source/anime/model/AnimeSource.kt",
        "tachiyomi/domain/source/anime/model/AnimeSourceWithIds.kt",
        "tachiyomi/domain/source/anime/model/DeletableAnime.kt",
        "tachiyomi/domain/source/anime/model/EXHSavedSearch.kt",
        "tachiyomi/domain/source/anime/model/FeedSavedSearch.kt",
        "tachiyomi/domain/source/anime/model/FeedSavedSearchUpdate.kt",
        "tachiyomi/domain/source/anime/model/Pin.kt",
        "tachiyomi/domain/source/anime/model/SavedSearch.kt",
        "tachiyomi/domain/source/anime/repository/AnimeSourceRepository.kt",
        "tachiyomi/domain/source/anime/repository/AnimeStubSourceRepository.kt",
        "tachiyomi/domain/source/anime/repository/FeedSavedSearchRepository.kt",
        "tachiyomi/domain/source/anime/repository/SavedSearchRepository.kt",
        "tachiyomi/domain/source/anime/service/AnimeSourceManager.kt",
        "tachiyomi/domain/source/manga/interactor/GetMangaSourcesWithNonLibraryManga.kt",
        "tachiyomi/domain/source/manga/interactor/GetRemoteManga.kt",
        "tachiyomi/domain/source/manga/model/MangaSourceWithCount.kt",
        "tachiyomi/domain/source/manga/model/Pin.kt",
        "tachiyomi/domain/source/manga/model/Source.kt",
        "tachiyomi/domain/source/manga/model/StubMangaSource.kt",
        "tachiyomi/domain/source/manga/repository/MangaSourceRepository.kt",
        "tachiyomi/domain/source/manga/repository/MangaStubSourceRepository.kt",
        "tachiyomi/domain/source/manga/service/MangaSourceManager.kt",
        "tachiyomi/domain/source/service/Compat.kt",
        "tachiyomi/domain/storage/service/StoragePreferences.kt",
        "tachiyomi/domain/track/anime/interactor/DeleteAnimeTrack.kt",
        "tachiyomi/domain/track/anime/interactor/GetAnimeTracks.kt",
        "tachiyomi/domain/track/anime/interactor/GetTracksPerAnime.kt",
        "tachiyomi/domain/track/anime/interactor/UpsertAnimeTrack.kt",
        "tachiyomi/domain/track/anime/model/AnimeTrack.kt",
        "tachiyomi/domain/track/anime/repository/AnimeTrackRepository.kt",
        "tachiyomi/domain/track/manga/interactor/DeleteMangaTrack.kt",
        "tachiyomi/domain/track/manga/interactor/GetMangaTracks.kt",
        "tachiyomi/domain/track/manga/interactor/GetTracksPerManga.kt",
        "tachiyomi/domain/track/manga/interactor/UpsertMangaTrack.kt",
        "tachiyomi/domain/track/manga/model/MangaTrack.kt",
        "tachiyomi/domain/track/manga/repository/MangaTrackRepository.kt",
        "tachiyomi/domain/upcoming/service/UpcomingPreferences.kt",
        "tachiyomi/domain/updates/anime/interactor/GetAnimeUpdates.kt",
        "tachiyomi/domain/updates/anime/model/AnimeUpdatesWithRelations.kt",
        "tachiyomi/domain/updates/anime/repository/AnimeUpdatesRepository.kt",
        "tachiyomi/domain/updates/manga/interactor/GetMangaUpdates.kt",
        "tachiyomi/domain/updates/manga/model/MangaUpdatesWithRelations.kt",
        "tachiyomi/domain/updates/manga/repository/MangaUpdatesRepository.kt",
        "tachiyomi/domain/updates/service/UpdatesPreferences.kt",

    )
}

val coreCommonPureJvm = objects.sourceDirectorySet(
    "coreCommonPureJvm",
    "Android core:common pure-JVM reused sources",
).apply {
    srcDir(layout.projectDirectory.dir("../core/common/src/main/java"))
    include(
        "aniyomi/core/common/torrent/DisabledTorrServerException.kt",
        "aniyomi/core/common/torrent/TorrentFileSelector.kt",
        "aniyomi/core/common/torrent/TorrentHelpers.kt",
        "aniyomi/core/common/torrent/TorrentPreferences.kt",
        "aniyomi/core/common/torrent/TorrentServerApi.kt",
        "aniyomi/core/common/torrent/bencode/BencodeParser.kt",
        "aniyomi/core/common/torrent/bencode/BencodeValue.kt",
        "aniyomi/core/common/torrent/bencode/BencodeWriter.kt",
        "aniyomi/core/common/torrent/model/Torrent.kt",
        "aniyomi/core/common/torrent/model/TorrentRequest.kt",
        "eu/kanade/tachiyomi/core/Constants.kt",
        "eu/kanade/tachiyomi/core/security/PrivacyPreferences.kt",
        "eu/kanade/tachiyomi/core/security/SecurityPreferences.kt",
        "eu/kanade/tachiyomi/network/DohProviders.kt",
        "eu/kanade/tachiyomi/network/NetworkPreferences.kt",
        "eu/kanade/tachiyomi/network/ProgressListener.kt",
        "eu/kanade/tachiyomi/network/ProgressResponseBody.kt",
        "eu/kanade/tachiyomi/util/lang/Hash.kt",
        "exh/util/StringUtil.kt",
        "tachiyomi/core/common/preference/CheckboxState.kt",
        "tachiyomi/core/common/preference/InMemoryPreferenceStore.kt",
        "tachiyomi/core/common/preference/Preference.kt",
        "tachiyomi/core/common/preference/PreferenceStore.kt",
        "tachiyomi/core/common/preference/TriState.kt",
        "tachiyomi/core/common/storage/FolderProvider.kt",
        "tachiyomi/core/common/storage/UniFileExtensions.kt",
        "tachiyomi/core/common/util/lang/BooleanExtensions.kt",
        "tachiyomi/core/common/util/lang/CoroutinesExtensions.kt",
        "tachiyomi/core/common/util/lang/RxCoroutineBridge.kt",
        "tachiyomi/core/common/util/lang/SortUtil.kt",
        "tachiyomi/core/common/util/system/LogcatExtensions.kt",

    )
}

val coreCommonKotlinPureJvm = objects.sourceDirectorySet(
    "coreCommonKotlinPureJvm",
    "Android core:common kotlin pure-JVM reused sources",
).apply {
    srcDir(layout.projectDirectory.dir("../core/common/src/main/kotlin"))
    include(
        "mihon/core/common/FeatureFlags.kt",
        "mihon/core/common/cache/TtlDiskCache.kt",
        "mihon/core/common/extensions/JsonObject.kt",
    )
}

val coreMetroPureJvm = objects.sourceDirectorySet(
    "coreMetroPureJvm",
    "Android core:metro pure-JVM reused sources",
).apply {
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
        "mihon/data/extension/model/BaseNetworkExtensionStore.kt",
        "mihon/data/extension/model/NetworkAnimeExtensionStore.kt",
        "mihon/data/extension/model/NetworkExtensionStore.kt",
        "mihon/data/extension/model/NetworkLegacyExtension.kt",
        "mihon/data/extension/model/NetworkLegacyExtensionRepo.kt",
        "tachiyomi/data/entries/anime/AnimeMapper.kt",
        "tachiyomi/data/entries/anime/CustomAnimeRepositoryImpl.kt",
        "tachiyomi/data/entries/manga/CustomMangaRepositoryImpl.kt",
        "tachiyomi/data/entries/manga/MangaMapper.kt",
        "tachiyomi/data/history/anime/AnimeHistoryMapper.kt",
        "tachiyomi/data/history/manga/MangaHistoryMapper.kt",
        "tachiyomi/data/items/chapter/ChapterMapper.kt",
        "tachiyomi/data/items/chapter/ChapterSanitizer.kt",
        "tachiyomi/data/items/episode/EpisodeSanitizer.kt",
        "tachiyomi/data/release/GithubRelease.kt",
        "tachiyomi/data/source/anime/FeedSavedSearchMapper.kt",
        "tachiyomi/data/source/anime/SavedSearchMapper.kt",
        "tachiyomi/data/track/anime/AnimeTrackMapper.kt",
        "tachiyomi/data/track/manga/MangaTrackMapper.kt",
    )
}

val sourceApiPureJvm = objects.sourceDirectorySet(
    "sourceApiPureJvm",
    "Android source-api pure-JVM reused sources",
).apply {
    srcDir(layout.projectDirectory.dir("../source-api/src/main/kotlin"))
    include(
        "eu/kanade/tachiyomi/animesource/PreferenceScreen.kt",
    )
}

val presentationCorePureJvm = objects.sourceDirectorySet(
    "presentationCorePureJvm",
    "Android presentation-core pure-Compose reused sources",
).apply {
    srcDir(layout.projectDirectory.dir("../presentation-core/src/main/java"))
    include(
        "tachiyomi/presentation/core/components/ActionButton.kt",
        "tachiyomi/presentation/core/components/Badges.kt",
        "tachiyomi/presentation/core/components/CircularProgressIndicator.kt",
        "tachiyomi/presentation/core/components/CollapsibleBox.kt",
        "tachiyomi/presentation/core/components/LabeledCheckbox.kt",
        "tachiyomi/presentation/core/components/LazyColumnWithAction.kt",
        "tachiyomi/presentation/core/components/LinkIcon.kt",
        "tachiyomi/presentation/core/components/ListGroupHeader.kt",
        "tachiyomi/presentation/core/components/Pill.kt",
        "tachiyomi/presentation/core/components/SectionCard.kt",
        "tachiyomi/presentation/core/components/TwoPanelBox.kt",
        "tachiyomi/presentation/core/components/material/AlertDialog.kt",
        "tachiyomi/presentation/core/components/material/Button.kt",
        "tachiyomi/presentation/core/components/material/Constants.kt",
        "tachiyomi/presentation/core/components/material/FloatingActionButton.kt",
        "tachiyomi/presentation/core/components/material/IconButtonTokens.kt",
        "tachiyomi/presentation/core/components/material/IconToggleButton.kt",
        "tachiyomi/presentation/core/components/material/PullRefresh.kt",
        "tachiyomi/presentation/core/components/material/Scaffold.kt",
        "tachiyomi/presentation/core/components/material/Surface.kt",
        "tachiyomi/presentation/core/components/material/Tabs.kt",
        "tachiyomi/presentation/core/icons/CustomIcons.kt",
        "tachiyomi/presentation/core/icons/Magnet.kt",
        "tachiyomi/presentation/core/screens/LoadingScreen.kt",
        "tachiyomi/presentation/core/theme/Color.kt",
        "tachiyomi/presentation/core/theme/Typography.kt",
        "tachiyomi/presentation/core/util/Elevation.kt",
        "tachiyomi/presentation/core/util/LazyListState.kt",
        "tachiyomi/presentation/core/util/PaddingValues.kt",
        "tachiyomi/presentation/core/util/Preference.kt",
    )
}

val appPureJvm = objects.sourceDirectorySet("appPureJvm", "Android app pure-JVM/Compose reused sources").apply {
    srcDir(layout.projectDirectory.dir("../app/src/main/java"))
    include(
        "aniyomi/md/anime/dto/AnimeDto.kt",
        "aniyomi/md/anime/dto/ListCallAnimeDto.kt",
        "aniyomi/md/manga/dto/ListCallMangaDto.kt",
        "aniyomi/md/manga/dto/MangaDto.kt",
        "eu/kanade/core/preference/CheckboxState.kt",
        "eu/kanade/core/preference/PreferenceMutableState.kt",
        "eu/kanade/core/util/CollectionUtils.kt",
        "eu/kanade/core/util/RxJavaExtensions.kt",
        "eu/kanade/domain/chapter/model/Compat.kt",
        "eu/kanade/domain/connections/service/ConnectionsPreferences.kt",
        "eu/kanade/domain/entries/anime/interactor/SetAnimeAutoDownload.kt",
        "eu/kanade/domain/entries/anime/interactor/SetAnimeViewerFlags.kt",
        "eu/kanade/domain/entries/anime/model/Anime.kt",
        "eu/kanade/domain/entries/manga/interactor/GetExcludedScanlators.kt",
        "eu/kanade/domain/entries/manga/interactor/SetExcludedScanlators.kt",
        "eu/kanade/domain/items/chapter/interactor/GetAvailableScanlators.kt",
        "eu/kanade/domain/items/chapter/model/Chapter.kt",
        "eu/kanade/domain/items/episode/model/Episode.kt",
        "eu/kanade/domain/source/anime/interactor/GetAnimeSourcesWithFavoriteCount.kt",
        "eu/kanade/domain/source/anime/interactor/GetEnabledAnimeSources.kt",
        "eu/kanade/domain/source/anime/interactor/GetExhSavedSearch.kt",
        "eu/kanade/domain/source/anime/interactor/GetLanguagesWithAnimeSources.kt",
        "eu/kanade/domain/source/anime/interactor/InsertSavedSearch.kt",
        "eu/kanade/domain/source/anime/interactor/ToggleAnimeIncognito.kt",
        "eu/kanade/domain/source/anime/interactor/ToggleAnimeSource.kt",
        "eu/kanade/domain/source/anime/interactor/ToggleAnimeSourcePin.kt",
        "eu/kanade/domain/source/interactor/SetMigrateSorting.kt",
        "eu/kanade/domain/source/interactor/ToggleLanguage.kt",
        "eu/kanade/domain/source/manga/interactor/GetEnabledMangaSources.kt",
        "eu/kanade/domain/source/manga/interactor/GetLanguagesWithMangaSources.kt",
        "eu/kanade/domain/source/manga/interactor/GetMangaSourcesWithFavoriteCount.kt",
        "eu/kanade/domain/source/manga/interactor/ToggleExcludeFromMangaDataSaver.kt",
        "eu/kanade/domain/source/manga/interactor/ToggleMangaIncognito.kt",
        "eu/kanade/domain/source/manga/interactor/ToggleMangaSource.kt",
        "eu/kanade/domain/source/manga/interactor/ToggleMangaSourcePin.kt",
        "eu/kanade/domain/source/service/SourcePreferences.kt",
        "eu/kanade/domain/sync/SyncPreferences.kt",
        "eu/kanade/domain/sync/models/SyncSettings.kt",
        "eu/kanade/domain/track/anime/model/AnimeTrack.kt",
        "eu/kanade/domain/track/manga/model/MangaTrack.kt",
        "eu/kanade/domain/track/model/AutoTrackState.kt",
        "eu/kanade/domain/ui/model/AppTheme.kt",
        "eu/kanade/domain/ui/model/TabletUiMode.kt",
        "eu/kanade/domain/ui/model/TimeFormat.kt",
        "eu/kanade/presentation/browse/BrowseBadges.kt",
        "eu/kanade/presentation/components/DownloadDropdownMenu.kt",
        "eu/kanade/presentation/components/DropdownMenu.kt",
        "eu/kanade/presentation/components/ItemDownloadIndicator.kt",
        "eu/kanade/presentation/components/SwipeableSnackbar.kt",
        "eu/kanade/presentation/components/libraryprogress/JobProgressBar.kt",
        "eu/kanade/presentation/components/libraryprogress/JobSection.kt",
        "eu/kanade/presentation/components/libraryprogress/StatTile.kt",
        "eu/kanade/presentation/download/library/components/DownloadDetailContent.kt",
        "eu/kanade/presentation/download/library/components/DownloadDetailTag.kt",
        "eu/kanade/presentation/download/library/components/DownloadLibraryColors.kt",
        "eu/kanade/presentation/download/library/components/DownloadsFilterControl.kt",
        "eu/kanade/presentation/download/library/title/DownloadDetailsSection.kt",
        "eu/kanade/presentation/download/library/title/DownloadMediaFormatText.kt",
        "eu/kanade/presentation/download/library/title/DownloadedTitleMoreMenu.kt",
        "eu/kanade/presentation/entries/anime/components/cast/CastSendOption.kt",
        "eu/kanade/presentation/manga/MangaScreenConstants.kt",
        "eu/kanade/presentation/more/AppMigratingScreen.kt",
        "eu/kanade/presentation/more/onboarding/OnboardingStep.kt",
        "eu/kanade/presentation/more/settings/screen/debug/LogViewerFilter.kt",
        "eu/kanade/presentation/more/settings/screen/player/editor/codeeditor/Highlight.kt",
        "eu/kanade/presentation/more/settings/screen/player/editor/codeeditor/SyntaxHighlight.kt",
        "eu/kanade/presentation/more/stats/data/StatsData.kt",
        "eu/kanade/presentation/more/storage/SelectStorageCategory.kt",
        "eu/kanade/presentation/util/ItemNumberFormatter.kt",
        "eu/kanade/tachiyomi/data/backup/BackupDetector.kt",
        "eu/kanade/tachiyomi/data/backup/create/BackupOptions.kt",
        "eu/kanade/tachiyomi/data/backup/full/models/BackupPreference.kt",
        "eu/kanade/tachiyomi/data/backup/restore/RestoreOptions.kt",
        "eu/kanade/tachiyomi/data/coil/DeDupeConcurrentRequests.kt",
        "eu/kanade/tachiyomi/data/connections/ConnectionsService.kt",
        "eu/kanade/tachiyomi/data/connections/discord/DiscordAccount.kt",
        "eu/kanade/tachiyomi/data/connections/discord/DiscordNativeActivity.kt",
        "eu/kanade/tachiyomi/data/connections/discord/DiscordTokenStore.kt",
        "eu/kanade/tachiyomi/data/database/models/anime/AnimeTrack.kt",
        "eu/kanade/tachiyomi/data/database/models/anime/AnimeTrackImpl.kt",
        "eu/kanade/tachiyomi/data/database/models/anime/Episode.kt",
        "eu/kanade/tachiyomi/data/database/models/manga/Chapter.kt",
        "eu/kanade/tachiyomi/data/database/models/manga/ChapterImpl.kt",
        "eu/kanade/tachiyomi/data/database/models/manga/MangaTrack.kt",
        "eu/kanade/tachiyomi/data/database/models/manga/MangaTrackImpl.kt",
        "eu/kanade/tachiyomi/data/download/DownloadCacheIndex.kt",
        "eu/kanade/tachiyomi/data/download/anime/AnimeDownloadPriority.kt",
        "eu/kanade/tachiyomi/data/download/anime/FFmpegExitCodes.kt",
        "eu/kanade/tachiyomi/data/download/anime/FFmpegOutputCache.kt",
        "eu/kanade/tachiyomi/data/download/anime/HlsSegmentNames.kt",
        "eu/kanade/tachiyomi/data/download/anime/HlsSegmentReadAhead.kt",
        "eu/kanade/tachiyomi/data/download/anime/ParallelRangeStream.kt",
        "eu/kanade/tachiyomi/data/download/anime/SingleUseExecutor.kt",
        "eu/kanade/tachiyomi/data/download/anime/SourceProbe.kt",
        "eu/kanade/tachiyomi/data/download/anime/model/AnimeDownloadPart.kt",
        "eu/kanade/tachiyomi/data/download/manga/DownloadWorkerSupervision.kt",
        "eu/kanade/tachiyomi/data/track/DeletableAnimeTracker.kt",
        "eu/kanade/tachiyomi/data/track/DeletableMangaTracker.kt",
        "eu/kanade/tachiyomi/data/track/EnhancedAnimeTracker.kt",
        "eu/kanade/tachiyomi/data/track/EnhancedMangaTracker.kt",
        "eu/kanade/tachiyomi/data/track/EnhancedTracker.kt",
        "eu/kanade/tachiyomi/data/track/anilist/dto/ALOAuth.kt",
        "eu/kanade/tachiyomi/data/track/anilist/dto/ALUser.kt",
        "eu/kanade/tachiyomi/data/track/bangumi/dto/BGMOAuth.kt",
        "eu/kanade/tachiyomi/data/track/bangumi/dto/BGMSearch.kt",
        "eu/kanade/tachiyomi/data/track/bangumi/dto/BGMUser.kt",
        "eu/kanade/tachiyomi/data/track/bangumi/dto/Infobox.kt",
        "eu/kanade/tachiyomi/data/track/comick/dto/ComickOAuth.kt",
        "eu/kanade/tachiyomi/data/track/comick/dto/ComickUser.kt",
        "eu/kanade/tachiyomi/data/track/hikka/dto/HKAuthTokenInfo.kt",
        "eu/kanade/tachiyomi/data/track/hikka/dto/HKClient.kt",
        "eu/kanade/tachiyomi/data/track/hikka/dto/HKOAuth.kt",
        "eu/kanade/tachiyomi/data/track/hikka/dto/HKPagination.kt",
        "eu/kanade/tachiyomi/data/track/hikka/dto/HKUser.kt",
        "eu/kanade/tachiyomi/data/track/jellyfin/dto/JFItem.kt",
        "eu/kanade/tachiyomi/data/track/kavita/KavitaModels.kt",
        "eu/kanade/tachiyomi/data/track/kitsu/dto/KitsuOAuth.kt",
        "eu/kanade/tachiyomi/data/track/kitsu/dto/KitsuUser.kt",
        "eu/kanade/tachiyomi/data/track/komga/KomgaModels.kt",
        "eu/kanade/tachiyomi/data/track/mangabaka/dto/MangaBakaItem.kt",
        "eu/kanade/tachiyomi/data/track/mangabaka/dto/MangaBakaOAuth.kt",
        "eu/kanade/tachiyomi/data/track/mangabaka/dto/MangaBakaUserProfile.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MUAuthor.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MUContext.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MUCurrentUser.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MUImage.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MULoginResponse.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MURating.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MUSeries.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MUStatus.kt",
        "eu/kanade/tachiyomi/data/track/mangaupdates/dto/MUUrl.kt",
        "eu/kanade/tachiyomi/data/track/model/AnimeTrackSearch.kt",
        "eu/kanade/tachiyomi/data/track/model/MangaTrackSearch.kt",
        "eu/kanade/tachiyomi/data/track/model/TrackAnimeMetadata.kt",
        "eu/kanade/tachiyomi/data/track/model/TrackMangaMetadata.kt",
        "eu/kanade/tachiyomi/data/track/myanimelist/dto/MALAnime.kt",
        "eu/kanade/tachiyomi/data/track/myanimelist/dto/MALList.kt",
        "eu/kanade/tachiyomi/data/track/myanimelist/dto/MALManga.kt",
        "eu/kanade/tachiyomi/data/track/myanimelist/dto/MALOAuth.kt",
        "eu/kanade/tachiyomi/data/track/myanimelist/dto/MALSearch.kt",
        "eu/kanade/tachiyomi/data/track/myanimelist/dto/MALUser.kt",
        "eu/kanade/tachiyomi/data/track/shikimori/dto/SMLibraryIdResponse.kt",
        "eu/kanade/tachiyomi/data/track/shikimori/dto/SMOAuth.kt",
        "eu/kanade/tachiyomi/data/track/shikimori/dto/SMUser.kt",
        "eu/kanade/tachiyomi/data/track/simkl/dto/SimklOAuth.kt",
        "eu/kanade/tachiyomi/data/track/simkl/dto/SimklSyncWatched.kt",
        "eu/kanade/tachiyomi/data/track/simkl/dto/SimklUser.kt",
        "eu/kanade/tachiyomi/data/track/trakt/dto/TraktLibraryItem.kt",
        "eu/kanade/tachiyomi/data/track/trakt/dto/TraktOAuth.kt",
        "eu/kanade/tachiyomi/data/track/trakt/dto/TraktSearchResult.kt",
        "eu/kanade/tachiyomi/data/track/trakt/dto/TraktSyncRequest.kt",
        "eu/kanade/tachiyomi/extension/InstallStep.kt",
        "eu/kanade/tachiyomi/ui/deeplink/DeepLinkScreenType.kt",
        "eu/kanade/tachiyomi/ui/download/library/domain/DownloadMediaFormat.kt",
        "eu/kanade/tachiyomi/ui/download/library/domain/DownloadPlayback.kt",
        "eu/kanade/tachiyomi/ui/download/library/domain/DownloadVisibility.kt",
        "eu/kanade/tachiyomi/ui/download/library/model/DownloadsState.kt",
        "eu/kanade/tachiyomi/ui/entries/anime/AnimeSeasonItem.kt",
        "eu/kanade/tachiyomi/ui/library/anime/AnimeLibraryItem.kt",
        "eu/kanade/tachiyomi/ui/library/manga/MangaLibraryItem.kt",
        "eu/kanade/tachiyomi/ui/player/cache/ByteRange.kt",
        "eu/kanade/tachiyomi/ui/player/cache/HlsPlaylist.kt",
        "eu/kanade/tachiyomi/ui/player/cache/LoopbackUrl.kt",
        "eu/kanade/tachiyomi/ui/player/cast/Av1Detection.kt",
        "eu/kanade/tachiyomi/ui/player/cast/CastControls.kt",
        "eu/kanade/tachiyomi/ui/player/cast/CastSendMode.kt",
        "eu/kanade/tachiyomi/ui/player/cast/CastTriedServers.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/SubtitleSettingsDialog.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/google/GoogleCastActions.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/google/GoogleCastHero.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/queue/CastQueueSectionHeader.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/sheet/CastDeviceCard.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/sheet/CastDeviceType.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/sheet/CastDiscoveryStatus.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/sheet/CastSheetHeader.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/sheet/ConnectedCastActions.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/sheet/TapToConnectHint.kt",
        "eu/kanade/tachiyomi/ui/player/cast/components/volume/VolumeStepButton.kt",
        "eu/kanade/tachiyomi/ui/player/cast/direct/ui/CastSeekBar.kt",
        "eu/kanade/tachiyomi/ui/player/cast/direct/ui/CastSessionMenu.kt",
        "eu/kanade/tachiyomi/ui/player/cast/direct/ui/DirectCastTopBar.kt",
        "eu/kanade/tachiyomi/ui/player/cast/direct/ui/StopVideoButton.kt",
        "eu/kanade/tachiyomi/ui/player/cast/direct/ui/UpNextBanner.kt",
        "eu/kanade/tachiyomi/ui/player/cast/dlna/DlnaCastTopBar.kt",
        "eu/kanade/tachiyomi/ui/player/cast/dlna/DlnaContentFeatures.kt",
        "eu/kanade/tachiyomi/ui/player/cast/dlna/DlnaSoapException.kt",
        "eu/kanade/tachiyomi/ui/player/controls/components/BrightnessOverlay.kt",
        "eu/kanade/tachiyomi/ui/player/loader/HosterPriority.kt",
        "eu/kanade/tachiyomi/ui/player/loader/PendingHosters.kt",
        "eu/kanade/tachiyomi/ui/player/loader/VideoOptionPriority.kt",
        "eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequest.kt",
        "eu/kanade/tachiyomi/ui/player/settings/AdvancedPlayerPreferences.kt",
        "eu/kanade/tachiyomi/ui/player/settings/HosterCacheDuration.kt",
        "eu/kanade/tachiyomi/ui/player/utils/ChapterSkipPlanner.kt",
        "eu/kanade/tachiyomi/ui/player/utils/PlaybackEarlyEndDetector.kt",
        "eu/kanade/tachiyomi/ui/player/utils/PlayerWindowLayout.kt",
        "eu/kanade/tachiyomi/ui/reader/model/DownloadStream.kt",
        "eu/kanade/tachiyomi/ui/reader/model/ReaderItem.kt",
        "eu/kanade/tachiyomi/ui/reader/setting/ReaderBottomButton.kt",
        "eu/kanade/tachiyomi/ui/reader/viewer/DualPageSettings.kt",
        "eu/kanade/tachiyomi/ui/reader/viewer/LongStripSettings.kt",
        "eu/kanade/tachiyomi/ui/reader/viewer/pager/SimplePagedSettings.kt",
        "eu/kanade/tachiyomi/util/BinarySize.kt",
        "eu/kanade/tachiyomi/util/LocalHttpServerHolder.kt",
        "eu/kanade/tachiyomi/util/PkceUtil.kt",
        "eu/kanade/tachiyomi/util/chapter/ChapterRemoveDuplicates.kt",
        "eu/kanade/tachiyomi/util/lang/CloseableExtensions.kt",
        "eu/kanade/tachiyomi/util/storage/OkioExtensions.kt",
        "eu/kanade/tachiyomi/util/system/AppLogReader.kt",
        "eu/kanade/tachiyomi/util/system/LocalizedItemName.kt",
        "mihon/core/migration/Migration.kt",
        "mihon/core/migration/MigrationCompletedListener.kt",
        "mihon/core/migration/MigrationContext.kt",
        "mihon/core/migration/MigrationJobFactory.kt",
        "mihon/core/migration/MigrationStrategy.kt",
        "mihon/core/migration/MigrationStrategyFactory.kt",
        "mihon/core/migration/Migrator.kt",
        "mihon/core/migration/migrations/AddAllLangMigration.kt",
        "mihon/core/migration/migrations/CategoryPreferencesCleanupMigration.kt",
        "mihon/core/migration/migrations/ContentWarningMigration.kt",
        "mihon/core/migration/migrations/DontRunJobsMigration.kt",
        "mihon/core/migration/migrations/ExternalRepoMigration.kt",
        "mihon/core/migration/migrations/MergeSortTypeDirectionMigration.kt",
        "mihon/core/migration/migrations/MigrateSortingModeMigration.kt",
        "mihon/core/migration/migrations/MigrateToTriStateMigration.kt",
        "mihon/core/migration/migrations/MigrationUtils.kt",
        "mihon/core/migration/migrations/MoveChapterPreferencesMigration.kt",
        "mihon/core/migration/migrations/PermaTrustExtensionsMigration.kt",
        "mihon/core/migration/migrations/PrivatePreferenceMigration.kt",
        "mihon/core/migration/migrations/RenameEnumMigration.kt",
        "mihon/core/migration/migrations/ResetRotationMigration.kt",
        "mihon/core/migration/migrations/ResetSortPreferenceRemovedMigration.kt",
        "mihon/core/migration/migrations/TrustExtensionRepositoryMigration.kt",
        "mihon/domain/anime/model/AnimeExtensions.kt",
        "mihon/domain/manga/model/MangaExtensions.kt",
        "mihon/domain/migration/models/MigrationFlag.kt",
        "mihon/domain/source/models/RemoteAnimeEpisodeUpdate.kt",
        "mihon/domain/source/models/RemoteAnimeSeasonUpdate.kt",
        "mihon/feature/common/utils/MigrationFlag.kt",
        "mihon/feature/library/QueryNodeExtensions.kt",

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
    kotlin.source(presentationCorePureJvm)
    kotlin.source(appPureJvm)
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
val libMpvArchiveFile = layout.buildDirectory.file("tmp/libmpv/mpv-dev-x86_64.7z").get().asFile
val libMpvResourcesDir = layout.buildDirectory.dir("appResources/windows-x64").get().asFile
val libMpvDllFile = libMpvResourcesDir.resolve("libmpv-2.dll")

val downloadLibMpvWindows by tasks.registering {
    val archiveFile = libMpvArchiveFile
    val resourcesDir = libMpvResourcesDir
    val dllFile = libMpvDllFile
    val archiveUrl = libMpvArchiveUrl
    val windowsHost = isWindowsHost

    onlyIf { windowsHost && !dllFile.exists() }
    inputs.property("libMpvArchiveUrl", archiveUrl)
    outputs.file(dllFile)

    doLast {
        fun find7Zip(): File? {
            val pathDirs = System.getenv("PATH").orEmpty().split(File.pathSeparator).filter { it.isNotBlank() }
            val candidates = pathDirs.flatMap { dir ->
                listOf("7z.exe", "7z", "7za.exe", "7za").map { File(dir, it) }
            } + listOfNotNull(
                System.getenv("ProgramFiles")?.let { File(it, "7-Zip/7z.exe") },
                System.getenv("ProgramFiles(x86)")?.let { File(it, "7-Zip/7z.exe") },
            )
            return candidates.firstOrNull { it.isFile }
        }

        val archive = archiveFile
        val outDir = resourcesDir
        archive.parentFile.mkdirs()
        outDir.mkdirs()

        if (!archive.exists() || archive.length() < 1_000_000L) {
            println("Descargando libmpv para Windows desde shinchiro/mpv-winbuild-cmake...")
            val conn = URI(archiveUrl).toURL().openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Animetail-Desktop-Build")
            conn.connectTimeout = 30_000
            conn.readTimeout = 120_000
            try {
                conn.inputStream.use { input ->
                    archive.outputStream().use { output -> input.copyTo(output) }
                }
            } finally {
                conn.disconnect()
            }
        }

        val sevenZip = find7Zip()
        val listCommand = if (sevenZip != null) {
            listOf(sevenZip.absolutePath, "l", "-ba", "-slt", archive.absolutePath)
        } else {
            listOf("tar", "-tf", archive.absolutePath)
        }
        val listProc = ProcessBuilder(listCommand).redirectErrorStream(true).start()
        val listing = listProc.inputStream.bufferedReader().readText()
        val listExit = listProc.waitFor()
        if (listExit != 0) {
            error("No se pudo listar $archive (7-Zip: ${sevenZip != null}):\n$listing")
        }
        val entryPath = if (sevenZip != null) {
            listing.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith("Path = ") }
                .map { it.removePrefix("Path = ").trim().replace('\\', '/') }
                .firstOrNull { it.endsWith("libmpv-2.dll", ignoreCase = true) }
        } else {
            listing.lineSequence()
                .map { it.trim().replace('\\', '/') }
                .firstOrNull { it.endsWith("libmpv-2.dll", ignoreCase = true) }
        }
        if (entryPath == null) {
            error("libmpv-2.dll no encontrada dentro de $archive. Contenido:\n${listing.take(4000)}")
        }

        println("Extrayendo libmpv-2.dll con ${if (sevenZip != null) "7-Zip" else "tar"}...")
        val extractCommand = if (sevenZip != null) {
            listOf(sevenZip.absolutePath, "e", archive.absolutePath, entryPath, "-o${outDir.absolutePath}", "-y")
        } else {
            val stripCount = entryPath.count { it == '/' }
            buildList {
                add("tar")
                add("-xf")
                add(archive.absolutePath)
                add("-C")
                add(outDir.absolutePath)
                if (stripCount > 0) add("--strip-components=$stripCount")
                add(entryPath)
            }
        }
        val extractProc = ProcessBuilder(extractCommand).inheritIO().start()
        val extractExit = extractProc.waitFor()
        val extractedDll = if (dllFile.exists()) {
            dllFile
        } else {
            outDir.walkTopDown().firstOrNull { it.isFile && it.name.equals("libmpv-2.dll", ignoreCase = true) }
        }
        if (extractExit != 0 || extractedDll == null) {
            error("No se pudo extraer libmpv-2.dll ($entryPath) de $archive")
        }
        if (extractedDll != dllFile) {
            extractedDll.copyTo(dllFile, overwrite = true)
        }
        println("libmpv-2.dll lista en: ${dllFile.absolutePath}")
    }
}

tasks.test {
    useJUnitPlatform()
    jvmArgs("-Xverify:none")
    if (isWindowsHost) {
        dependsOn(downloadLibMpvWindows)
        systemProperty("animetail.libmpv.dir", libMpvResourcesDir.absolutePath)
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
            modules(
                "java.sql",
                "java.naming",
                "java.instrument",
                "java.management",
                "java.net.http",
                "jdk.unsupported",
                "jdk.zipfs",
            )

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
        (this as? JavaExec)?.systemProperty("animetail.libmpv.dir", libMpvResourcesDir.absolutePath)
    }
}
