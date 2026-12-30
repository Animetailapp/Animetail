package com.animetail.desktop

import android.content.JsonSharedPreferences
import android.net.Uri
import android.util.Base64
import com.animetail.desktop.core.InjektBootstrap
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.extensions.ExtensionClassLoader
import com.animetail.desktop.extensions.ExtensionRepoService
import com.animetail.desktop.extensions.ProtoAnimeExtension
import com.animetail.desktop.extensions.ProtoAnimeExtensionList
import com.animetail.desktop.extensions.ProtoAnimeStoreIndex
import com.animetail.desktop.extensions.ProtoExtensionResources
import com.animetail.desktop.extensions.ProtoMangaExtension
import com.animetail.desktop.extensions.ProtoMangaExtensionList
import com.animetail.desktop.extensions.ProtoMangaStoreIndex
import com.animetail.desktop.extensions.ProtoStoreContact
import com.animetail.desktop.extensions.ProtoStoreSource
import com.animetail.desktop.extensions.R8ConstructorRepairReader
import com.animetail.desktop.extensions.RemoteExtensionEntry
import com.animetail.desktop.extensions.mergeApkResourcesIntoJar
import com.googlecode.d2j.DexConstants
import com.googlecode.d2j.Field
import com.googlecode.d2j.Method
import com.googlecode.d2j.dex.Dex2jar
import com.googlecode.d2j.node.DexFileNode
import com.googlecode.d2j.reader.BaseDexFileReader
import com.googlecode.d2j.reader.Op
import com.googlecode.d2j.visitors.DexFileVisitor
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SAnimeEpisodeUpdate
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.interceptor.UncaughtExceptionInterceptor
import eu.kanade.tachiyomi.network.interceptor.UserAgentInterceptor
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import okhttp3.CompressionInterceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class AndroidCompatTest {

    @Test
    fun `uri parsing and building works`() {
        val uri = Uri.parse("https://example.com/search?q=one+piece&page=2#top")
        uri.scheme shouldBe "https"
        uri.host shouldBe "example.com"
        uri.pathSegments shouldBe listOf("search")
        uri.getQueryParameter("q") shouldBe "one piece"
        uri.getQueryParameter("page") shouldBe "2"
        uri.fragment shouldBe "top"

        val built = uri.buildUpon().appendQueryParameter("sort", "pop").build()
        built.getQueryParameter("sort") shouldBe "pop"
    }

    @Test
    fun `json shared preferences persists across instances`(@TempDir tempDir: File) {
        val prefFile = File(tempDir, "ext.json")
        val prefs1 = JsonSharedPreferences(prefFile)
        prefs1.edit()
            .putString("domain", "https://mirror.example")
            .putBoolean("hd", true)
            .putInt("retries", 3)
            .putStringSet("langs", setOf("es", "en"))
            .apply()

        val prefs2 = JsonSharedPreferences(prefFile)
        prefs2.getString("domain", null) shouldBe "https://mirror.example"
        prefs2.getBoolean("hd", false) shouldBe true
        prefs2.getInt("retries", 0) shouldBe 3
        prefs2.getStringSet("langs", emptySet()) shouldBe setOf("es", "en")
    }

    @Test
    fun `base64 and injekt bootstrap work`(@TempDir tempDir: File) {
        val raw = "Animetail Desktop!".toByteArray()
        val encoded = Base64.encodeToString(raw, Base64.NO_WRAP or Base64.URL_SAFE)
        String(Base64.decode(encoded, Base64.URL_SAFE)) shouldBe "Animetail Desktop!"

        InjektBootstrap.initForTest(tempDir)
        val helper = Injekt.get<NetworkHelper>()
        helper shouldNotBe null
        helper.client shouldNotBe null
    }

    @Test
    fun `mergeApkResourcesIntoJar preserves classpath resources and excludes apk metadata`(@TempDir tempDir: File) {
        val dexJar = File(tempDir, "dex.jar")
        val apkFile = File(tempDir, "ext.apk")
        val outJar = File(tempDir, "merged.jar")

        ZipOutputStream(dexJar.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("eu/kanade/Example.class"))
            zos.write(byteArrayOf(0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte()))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("duplicate.txt"))
            zos.write("from-dex".toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        ZipOutputStream(apkFile.outputStream()).use { zos ->
            val entries = mapOf(
                "chineseutils/char_mapping.txt" to "繁=简",
                "assets/data.json" to "{\"ok\":true}",
                "META-INF/services/example.Service" to "eu.kanade.ExampleService",
                "duplicate.txt" to "from-apk",
                "classes.dex" to "dex1",
                "classes2.dex" to "dex2",
                "AndroidManifest.xml" to "<manifest/>",
                "resources.arsc" to "arsc",
                "META-INF/CERT.RSA" to "sig",
                "META-INF/CERT.SF" to "sf",
                "META-INF/MANIFEST.MF" to "manifest",
            )
            entries.forEach { (name, body) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(body.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }

        mergeApkResourcesIntoJar(dexJar, apkFile, outJar)

        val names = ZipFile(outJar).use { zip ->
            zip.entries().asSequence().map { it.name }.toSet()
        }
        names shouldBe setOf(
            "eu/kanade/Example.class",
            "duplicate.txt",
            "chineseutils/char_mapping.txt",
            "assets/data.json",
            "META-INF/services/example.Service",
        )

        ExtensionClassLoader(arrayOf(outJar.toURI().toURL()), this::class.java.classLoader).use { cl ->
            val withoutSlash = BufferedReader(
                InputStreamReader(
                    BufferedInputStream(cl.getResourceAsStream("chineseutils/char_mapping.txt")),
                    Charsets.UTF_8,
                ),
            ).use { it.readLine() }
            withoutSlash shouldBe "繁=简"

            val withSlash = BufferedReader(
                InputStreamReader(
                    BufferedInputStream(cl.getResourceAsStream("/chineseutils/char_mapping.txt")),
                    Charsets.UTF_8,
                ),
            ).use { it.readLine() }
            withSlash shouldBe "繁=简"

            cl.getResourceAsStream("assets/data.json")!!.bufferedReader(Charsets.UTF_8).use {
                it.readText() shouldBe "{\"ok\":true}"
            }
            cl.getResourceAsStream("META-INF/services/example.Service")!!.bufferedReader(Charsets.UTF_8).use {
                it.readText() shouldBe "eu.kanade.ExampleService"
            }
            cl.getResourceAsStream("duplicate.txt")!!.bufferedReader(Charsets.UTF_8).use {
                it.readText() shouldBe "from-dex"
            }
        }
    }

    @Test
    fun `modern NanoSource-style HttpSource works via getMangaUpdate and protected imageRequest`(
        @TempDir tempDir: File,
    ) =
        runTest {
            InjektBootstrap.initForTest(tempDir)
            val source = object : HttpSource() {
                override val name = "ModernMock"
                override val lang = "zh"
                override val baseUrl = "https://example.com"
                override val supportsLatest = true

                override suspend fun getPopularManga(page: Int) = MangasPage(emptyList(), false)
                override suspend fun getSearchManga(page: Int, query: String, filters: FilterList) =
                    MangasPage(emptyList(), false)
                override suspend fun getLatestUpdates(page: Int) = MangasPage(emptyList(), false)
                override suspend fun getPageList(chapter: SChapter) = listOf(Page(0, "", "https://cdn.example/1.jpg"))

                override suspend fun getMangaUpdate(
                    manga: SManga,
                    chapters: List<SChapter>,
                    fetchDetails: Boolean,
                    fetchChapters: Boolean,
                ): SMangaUpdate {
                    val updated = SManga.create().apply {
                        url = manga.url
                        title = if (fetchDetails) "Updated Title" else manga.title
                        initialized = fetchDetails
                    }
                    val chs = if (fetchChapters) {
                        listOf(
                            SChapter.create().apply {
                                url = "/c/1"
                                name = "Chapter 1"
                            },
                        )
                    } else {
                        chapters
                    }
                    return SMangaUpdate(updated, chs)
                }

                override fun imageRequest(page: Page): Request =
                    GET(page.imageUrl!!, headers.newBuilder().add("Referer", "https://example.com/").build())
            }

            val base = SManga.create().apply {
                url = "/m/1"
                title = "Old"
            }
            val detailsOnly = source.getMangaUpdate(base, emptyList(), fetchDetails = true, fetchChapters = false)
            detailsOnly.manga.title shouldBe "Updated Title"
            detailsOnly.manga.initialized shouldBe true
            detailsOnly.chapters shouldBe emptyList()

            val chaptersOnly = source.getMangaUpdate(base, emptyList(), fetchDetails = false, fetchChapters = true)
            chaptersOnly.manga.title shouldBe "Old"
            chaptersOnly.chapters.size shouldBe 1
            chaptersOnly.chapters.first().name shouldBe "Chapter 1"

            val req = source.buildImageRequest(Page(0, "", "https://cdn.example/1.jpg"))
            req.header("Referer") shouldBe "https://example.com/"
        }

    @Test
    fun `traditional HttpSource still works through getMangaUpdate`(@TempDir tempDir: File) = runTest {
        InjektBootstrap.initForTest(tempDir)
        val source = object : HttpSource() {
            override val name = "LegacyMock"
            override val lang = "en"
            override val baseUrl = "https://legacy.example"
            override val supportsLatest = false

            override fun mangaDetailsParse(response: Response): SManga = SManga.create().apply {
                title = "Parsed"
            }

            override fun chapterListParse(response: Response): List<SChapter> = listOf(
                SChapter.create().apply {
                    url = "/ch/1"
                    name = "Ch 1"
                },
            )

            override fun fetchMangaDetails(manga: SManga) = rx.Observable.just(
                SManga.create().apply {
                    url = manga.url
                    title = "Legacy Details"
                    initialized = true
                },
            )

            override fun fetchChapterList(manga: SManga) = rx.Observable.just(
                listOf(
                    SChapter.create().apply {
                        url = "/ch/1"
                        name = "Legacy Ch 1"
                    },
                ),
            )
        }

        val res = source.getMangaUpdate(
            SManga.create().apply { url = "/m/2" },
            emptyList(),
            fetchDetails = true,
            fetchChapters = true,
        )
        res.manga.title shouldBe "Legacy Details"
        res.chapters.size shouldBe 1
        res.chapters.first().name shouldBe "Legacy Ch 1"
    }

    @Test
    fun `modern AnimeHttpSource works via getAnimeEpisodeUpdate`(@TempDir tempDir: File) = runTest {
        InjektBootstrap.initForTest(tempDir)
        val source = object : AnimeHttpSource() {
            override val name = "ModernAnime"
            override val lang = "es"
            override val baseUrl = "https://anime.example"
            override val supportsLatest = true

            override suspend fun getPopularAnime(page: Int) = AnimesPage(emptyList(), false)
            override suspend fun getLatestUpdates(page: Int) = AnimesPage(emptyList(), false)
            override suspend fun getSearchAnime(page: Int, query: String, filters: AnimeFilterList) =
                AnimesPage(emptyList(), false)

            override suspend fun getAnimeEpisodeUpdate(
                anime: SAnime,
                episodes: List<SEpisode>,
                fetchDetails: Boolean,
                fetchEpisodes: Boolean,
            ): SAnimeEpisodeUpdate {
                val updated = SAnime.create().apply {
                    url = anime.url
                    title = if (fetchDetails) "Modern Anime Title" else anime.title
                    initialized = fetchDetails
                }
                val eps = if (fetchEpisodes) {
                    listOf(
                        SEpisode.create().apply {
                            url = "/ep/1"
                            name = "Episode 1"
                        },
                    )
                } else {
                    episodes
                }
                return SAnimeEpisodeUpdate(updated, eps)
            }
        }

        val base = SAnime.create().apply {
            url = "/a/1"
            title = "Old Anime"
        }
        val details = source.getAnimeEpisodeUpdate(base, emptyList(), fetchDetails = true, fetchEpisodes = false)
        details.anime.title shouldBe "Modern Anime Title"
        details.episodes shouldBe emptyList()

        val eps = source.getAnimeEpisodeUpdate(base, emptyList(), fetchDetails = false, fetchEpisodes = true)
        eps.anime.title shouldBe "Old Anime"
        eps.episodes.size shouldBe 1
        eps.episodes.first().name shouldBe "Episode 1"
    }

    @Test
    fun `ExtensionRepoService decodes gzipped V2 Manga and Anime index_pb and index_v2 JSON`() {
        val service = ExtensionRepoService(OkHttpClient())
        val proto = ProtoBuf { encodeDefaults = false }

        fun gzip(data: ByteArray): ByteArray = ByteArrayOutputStream().use { bos ->
            GZIPOutputStream(bos).use { it.write(data) }
            bos.toByteArray()
        }

        // Manga V2 (Keiyoushi wire format: sources at field 8, contentWarning=3 -> nsfw=1)
        val mangaStore = ProtoMangaStoreIndex(
            name = "Keiyoushi",
            badgeLabel = "KEI",
            signingKey = "9add655a78e96c4e",
            contact = ProtoStoreContact("https://keiyoushi.github.io", "https://discord.gg/test"),
            iconUrl = "https://keiyoushi.github.io/icon.png",
            extensionList = ProtoMangaExtensionList(
                extensions = listOf(
                    ProtoMangaExtension(
                        name = "Ahri Gallery",
                        packageName = "eu.kanade.tachiyomi.extension.all.ahrigallery",
                        resources = ProtoExtensionResources(
                            apkUrl = "https://github.com/keiyoushi/extensions/releases/download/tag/ahri.apk",
                            iconUrl = "https://cdn.jsdelivr.net/gh/keiyoushi/icon.png",
                            jarUrl = "https://github.com/keiyoushi/extensions/releases/download/tag/ahri.jar",
                        ),
                        extensionLib = "1.6",
                        versionCode = 106001L,
                        versionName = "1.6.1",
                        contentWarning = 3,
                        sources = listOf(
                            ProtoStoreSource(
                                id = 6328598225352606131L,
                                name = "Ahri Gallery",
                                language = "en",
                                homeUrl = "https://ahri-gallery.com",
                            ),
                            ProtoStoreSource(
                                id = 1960348568282192357L,
                                name = "Ahri Gallery",
                                language = "ja",
                                homeUrl = "https://ahri-gallery.com",
                            ),
                        ),
                    ),
                ),
            ),
        )
        val mangaDecoded = service.decodeIndexBytesForTest(
            rawBytes = gzip(proto.encodeToByteArray(mangaStore)),
            url = "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.pb",
            baseUrl = "https://raw.githubusercontent.com/keiyoushi/extensions/repo",
            mediaType = MediaType.MANGA,
        )
        mangaDecoded.size shouldBe 1
        val mangaExt = mangaDecoded.first()
        mangaExt.name shouldBe "Ahri Gallery"
        mangaExt.pkg shouldBe "eu.kanade.tachiyomi.extension.all.ahrigallery"
        mangaExt.apk shouldBe "https://github.com/keiyoushi/extensions/releases/download/tag/ahri.apk"
        mangaExt.iconUrl shouldBe "https://cdn.jsdelivr.net/gh/keiyoushi/icon.png"
        mangaExt.code shouldBe 106001L
        mangaExt.version shouldBe "1.6.1"
        mangaExt.nsfw shouldBe 1
        mangaExt.lang shouldBe "all"
        mangaExt.sources.size shouldBe 2
        mangaExt.sources.first().id shouldBe "6328598225352606131"
        mangaExt.sources.first().baseUrl shouldBe "https://ahri-gallery.com"

        // Anime V2 (isTorrent at field 8, sources at field 9)
        val animeStore = ProtoAnimeStoreIndex(
            name = "Animetail",
            badgeLabel = "ANI",
            signingKey = "abcdef",
            extensionList = ProtoAnimeExtensionList(
                extensions = listOf(
                    ProtoAnimeExtension(
                        name = "AnimeMock",
                        packageName = "eu.kanade.tachiyomi.animeextension.es.animemock",
                        resources = ProtoExtensionResources(
                            apkUrl = "https://example.com/animemock.apk",
                            iconUrl = "https://example.com/animemock.png",
                        ),
                        extensionLib = "17",
                        versionCode = 170002L,
                        versionName = "17.2",
                        contentWarning = 1,
                        isTorrent = true,
                        sources = listOf(
                            ProtoStoreSource(
                                id = 42L,
                                name = "AnimeMock ES",
                                language = "es",
                                homeUrl = "https://animemock.example",
                            ),
                        ),
                    ),
                ),
            ),
        )
        val animeDecoded = service.decodeIndexBytesForTest(
            rawBytes = proto.encodeToByteArray(animeStore),
            url = "https://example.com/repo/index.pb",
            baseUrl = "https://example.com/repo",
            mediaType = MediaType.ANIME,
        )
        animeDecoded.size shouldBe 1
        val animeExt = animeDecoded.first()
        animeExt.pkg shouldBe "eu.kanade.tachiyomi.animeextension.es.animemock"
        animeExt.apk shouldBe "https://example.com/animemock.apk"
        animeExt.iconUrl shouldBe "https://example.com/animemock.png"
        animeExt.nsfw shouldBe 0
        animeExt.lang shouldBe "es"
        animeExt.sources.size shouldBe 1
        animeExt.sources.first().id shouldBe "42"
        animeExt.sources.first().name shouldBe "AnimeMock ES"

        // JSON index_v2 redirect field
        var redirectedTo: String? = null
        val jsonRedirect = """{"index_v2":"index.pb","meta":{"name":"Keiyoushi"}}""".toByteArray(Charsets.UTF_8)
        val redirected = service.decodeIndexBytesForTest(
            rawBytes = jsonRedirect,
            url = "https://raw.githubusercontent.com/keiyoushi/extensions/repo/repo.json",
            baseUrl = "https://raw.githubusercontent.com/keiyoushi/extensions/repo",
            mediaType = MediaType.MANGA,
            followRedirect = { target ->
                redirectedTo = target
                listOf(RemoteExtensionEntry(name = "Redirected", pkg = "pkg.redirect"))
            },
        )
        redirectedTo shouldBe "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.pb"
        redirected.size shouldBe 1
        redirected.first().pkg shouldBe "pkg.redirect"
    }

    @Test
    fun `NetworkHelper matches Android and Keiyoushi default-client interceptor checks`(@TempDir tempDir: File) {
        InjektBootstrap.initForTest(tempDir)
        val helper = Injekt.get<NetworkHelper>()
        val interceptorNames = helper.client.interceptors.map { it::class.java.simpleName }
        val networkInterceptorNames = helper.client.networkInterceptors.map { it::class.java.simpleName }

        interceptorNames.firstOrNull() shouldBe "UncaughtExceptionInterceptor"
        interceptorNames.contains("UserAgentInterceptor") shouldBe true
        interceptorNames.contains("CloudflareInterceptor") shouldBe true
        interceptorNames.contains("IgnoreGzipInterceptor") shouldBe false
        interceptorNames.contains("BrotliInterceptor") shouldBe false
        networkInterceptorNames.contains("IgnoreGzipInterceptor") shouldBe false
        networkInterceptorNames.contains("BrotliInterceptor") shouldBe false

        val wrappingClient = OkHttpClient.Builder()
            .addInterceptor(UncaughtExceptionInterceptor())
            .addInterceptor { _ -> throw IllegalStateException("boom") }
            .build()
        val ex = assertThrows<IOException> {
            wrappingClient.newCall(Request.Builder().url("https://example.com").build()).execute()
        }
        ex.cause?.message shouldBe "boom"
    }

    @Test
    fun `R8ConstructorRepairReader restores elided constructors so dex2jar avoids ArrayStoreException`(
        @TempDir tempDir: File,
    ) {
        val dexNode = DexFileNode().apply {
            dexVersion = DexConstants.DEX_035
            val clz = visit(
                DexConstants.ACC_PUBLIC or DexConstants.ACC_FINAL,
                "LR8TestAlgo;",
                "Ljava/lang/Object;",
                arrayOf("Lokhttp3/CompressionInterceptor\$DecompressionAlgorithm;"),
            )
            val field = Field("LR8TestAlgo;", "a", "LR8TestAlgo;")
            clz.visitField(DexConstants.ACC_PUBLIC or DexConstants.ACC_STATIC or DexConstants.ACC_FINAL, field, null)

            // R8-elided <init>: <clinit> allocates LR8TestAlgo; but invokes Ljava/lang/Object;.<init>()V directly
            val clinit = clz.visitMethod(
                DexConstants.ACC_STATIC or DexConstants.ACC_CONSTRUCTOR,
                Method("LR8TestAlgo;", "<clinit>", emptyArray(), "V"),
            )
            clinit.visitCode().apply {
                visitRegister(1)
                visitTypeStmt(Op.NEW_INSTANCE, 0, -1, "LR8TestAlgo;")
                visitMethodStmt(
                    Op.INVOKE_DIRECT,
                    intArrayOf(0),
                    Method("Ljava/lang/Object;", "<init>", emptyArray(), "V"),
                )
                visitFieldStmt(Op.SPUT_OBJECT, 0, -1, field)
                visitStmt0R(Op.RETURN_VOID)
                visitEnd()
            }

            val getEncoding = clz.visitMethod(
                DexConstants.ACC_PUBLIC,
                Method("LR8TestAlgo;", "getEncoding", emptyArray(), "Ljava/lang/String;"),
            )
            getEncoding.visitCode().apply {
                visitRegister(2)
                visitConstStmt(Op.CONST_STRING, 0, "deflate")
                visitStmt1R(Op.RETURN_OBJECT, 0)
                visitEnd()
            }

            val decompress = clz.visitMethod(
                DexConstants.ACC_PUBLIC,
                Method("LR8TestAlgo;", "decompress", arrayOf("Lokio/BufferedSource;"), "Lokio/Source;"),
            )
            decompress.visitCode().apply {
                visitRegister(2)
                visitStmt1R(Op.RETURN_OBJECT, 1)
                visitEnd()
            }
        }

        val fakeReader = object : BaseDexFileReader {
            override fun getDexVersion(): Int = DexConstants.DEX_035
            override fun getClassNames(): List<String> = listOf("LR8TestAlgo;")
            override fun accept(dfv: DexFileVisitor) = dexNode.accept(dfv)
            override fun accept(dfv: DexFileVisitor, config: Int) = dexNode.accept(dfv)
            override fun accept(dfv: DexFileVisitor, dexIndex: Int, config: Int) = dexNode.accept(dfv)
        }

        val outJar = File(tempDir, "r8_repaired.jar")
        Dex2jar.from(R8ConstructorRepairReader(fakeReader))
            .computeFrames(true)
            .dontSanitizeNames(true)
            .skipDebug(true)
            .to(outJar.toPath())

        ExtensionClassLoader(arrayOf(outJar.toURI().toURL()), this::class.java.classLoader).use { cl ->
            val cls = cl.loadClass("R8TestAlgo")
            val instance = cls.getField("a").get(null)
            instance shouldNotBe null
            instance.javaClass.name shouldBe "R8TestAlgo"
            (instance is CompressionInterceptor.DecompressionAlgorithm) shouldBe true

            val arr = arrayOfNulls<CompressionInterceptor.DecompressionAlgorithm>(1)
            arr[0] = instance as CompressionInterceptor.DecompressionAlgorithm
            arr[0]?.encoding shouldBe "deflate"
        }
    }

    @Test
    fun `SManga tachiyomix 1_6 collection defaults are non-null and SystemClock works`() {
        val manga = SManga.create().apply {
            url = "/manga/test"
            title = "Test"
        }
        manga.altTitles shouldBe emptyList()
        manga.externalLinks shouldBe emptyList()
        manga.extraInfo shouldBe emptyList()
        manga.trackers shouldBe emptyMap()
        manga.stats shouldBe SManga.Stats()
        manga.getGenres() shouldBe emptyList()

        val copied = manga.copy()
        copied.altTitles shouldBe emptyList()
        copied.externalLinks shouldBe emptyList()
        copied.extraInfo shouldBe emptyList()
        copied.trackers shouldBe emptyMap()
        copied.stats shouldBe SManga.Stats()

        (android.os.SystemClock.elapsedRealtime() >= 0L) shouldBe true
        (android.os.SystemClock.uptimeMillis() >= 0L) shouldBe true
    }
}
