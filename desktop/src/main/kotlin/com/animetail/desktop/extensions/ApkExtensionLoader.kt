package com.animetail.desktop.extensions

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.LocaleManager
import com.googlecode.d2j.DexConstants
import com.googlecode.d2j.Method
import com.googlecode.d2j.dex.Dex2jar
import com.googlecode.d2j.node.DexClassNode
import com.googlecode.d2j.node.DexCodeNode
import com.googlecode.d2j.node.DexFileNode
import com.googlecode.d2j.node.DexMethodNode
import com.googlecode.d2j.node.insn.ConstStmtNode
import com.googlecode.d2j.node.insn.FieldStmtNode
import com.googlecode.d2j.node.insn.MethodStmtNode
import com.googlecode.d2j.node.insn.Stmt1RNode
import com.googlecode.d2j.node.insn.Stmt2RNode
import com.googlecode.d2j.node.insn.TypeStmtNode
import com.googlecode.d2j.reader.BaseDexFileReader
import com.googlecode.d2j.reader.MultiDexFileReader
import com.googlecode.d2j.reader.Op
import com.googlecode.d2j.visitors.DexFileVisitor
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.AnimeSourceFactory
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import net.dongliu.apk.parser.ApkFile
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URL
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

data class LoadedApkExtension(
    val pkgName: String,
    val name: String,
    val versionName: String,
    val versionCode: Long,
    val mediaType: MediaType,
    val nsfw: Boolean,
    val apkFile: File,
    val iconPath: String? = null,
    val sha256Fingerprint: String? = null,
    val animeSources: List<AnimeSource> = emptyList(),
    val mangaSources: List<Source> = emptyList(),
    val error: String? = null,
)

class ApkExtensionLoader(private val dexCacheDir: File) {

    private val dexCacheLocks = ConcurrentHashMap<String, Any>()

    init {
        dexCacheDir.mkdirs()
    }

    fun loadApk(apkFile: File, preferredType: MediaType? = null): LoadedApkExtension {
        var pkgName = apkFile.nameWithoutExtension
        var label = apkFile.nameWithoutExtension
        var versionName = "1.0"
        var versionCode = 1L
        var nsfw = false
        var detectedType = preferredType ?: MediaType.ANIME
        val sha256 = runCatching { sha256Full(apkFile) }.getOrNull()

        return try {
            val metadata = mutableMapOf<String, String>()
            var iconPath: String? = null
            ApkFile(apkFile).use { apk ->
                val meta = apk.apkMeta
                pkgName = meta.packageName ?: pkgName
                label = meta.label ?: pkgName
                versionName = meta.versionName ?: "1.0"
                versionCode = meta.versionCode ?: 1L
                val manifestXml = apk.manifestXml
                metadata.putAll(extractMetaData(manifestXml))
                iconPath = extractIconCached(apk, pkgName, versionCode)
            }

            val animeClass = metadata["tachiyomi.animeextension.class"]
            val mangaClass = metadata["tachiyomi.extension.class"]
            val isAnime = when {
                !animeClass.isNullOrBlank() -> true
                !mangaClass.isNullOrBlank() -> false
                else -> detectedType == MediaType.ANIME
            }
            detectedType = if (isAnime) MediaType.ANIME else MediaType.MANGA
            nsfw = (metadata["tachiyomi.animeextension.nsfw"] ?: metadata["tachiyomi.extension.nsfw"]) == "1"

            val rawClassName = (if (isAnime) animeClass else mangaClass)?.trim()
                ?: error(
                    LocaleManager.trOrDefault(
                        "desktop_ext_missing_class_meta",
                        "Extension class metadata not found in AndroidManifest.xml",
                    ),
                )

            val classNames = rawClassName.split(";")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { cls -> if (cls.startsWith(".")) "$pkgName$cls" else cls }

            val jarFile = convertApkToJarCached(apkFile, pkgName, versionCode)
            val classLoader = ExtensionClassLoader(arrayOf(jarFile.toURI().toURL()), this::class.java.classLoader)

            val animeSources = mutableListOf<AnimeSource>()
            val mangaSources = mutableListOf<Source>()

            classNames.forEach { className ->
                val clazz = Class.forName(className, true, classLoader)
                val instance = clazz.getDeclaredConstructor().newInstance()
                when (instance) {
                    is AnimeSourceFactory -> animeSources.addAll(instance.createSources())

                    is AnimeSource -> animeSources.add(instance)

                    is SourceFactory -> mangaSources.addAll(instance.createSources())

                    is Source -> mangaSources.add(instance)

                    else -> error(
                        LocaleManager.trOrDefault(
                            "desktop_ext_incompatible_class",
                            "Incompatible extension class: %s",
                            instance::class.java.name,
                        ),
                    )
                }
            }

            LoadedApkExtension(
                pkgName = pkgName,
                name = label,
                versionName = versionName,
                versionCode = versionCode,
                mediaType = detectedType,
                nsfw = nsfw,
                apkFile = apkFile,
                iconPath = iconPath,
                sha256Fingerprint = sha256,
                animeSources = animeSources,
                mangaSources = mangaSources,
            )
        } catch (t: Throwable) {
            LoadedApkExtension(
                pkgName = pkgName,
                name = label,
                versionName = versionName,
                versionCode = versionCode,
                mediaType = detectedType,
                nsfw = nsfw,
                apkFile = apkFile,
                sha256Fingerprint = sha256,
                error = "${t::class.simpleName}: ${
                    t.message ?: LocaleManager.trOrDefault("desktop_ext_load_error", "Failed to load extension")
                }",
            )
        }
    }

    private fun isValidCachedJar(jarFile: File): Boolean {
        if (!jarFile.exists() || jarFile.length() <= 0L) return false
        return runCatching {
            val buf = ByteArray(8192)
            ZipFile(jarFile).use { zip ->
                val entries = zip.entries()
                var classCount = 0
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!entry.isDirectory && entry.name.endsWith(".class")) {
                        classCount++
                        zip.getInputStream(entry).use { input ->
                            while (input.read(buf) != -1) {
                                // Drain stream to detect corrupt CRC/deflate blocks
                            }
                        }
                    }
                }
                classCount > 0
            }
        }.getOrDefault(false)
    }

    private fun findValidFallbackJar(baseName: String): File? = dexCacheDir.listFiles { f ->
        f.isFile && f.name.startsWith("${baseName}_r") && f.name.endsWith(".jar")
    }?.sortedByDescending { it.lastModified() }?.firstOrNull { isValidCachedJar(it) }

    private fun convertApkToJarCached(apkFile: File, pkgName: String, versionCode: Long): File {
        val hash = sha256Short(apkFile)
        val baseName = "${pkgName}_${versionCode}_v5_$hash"
        val outJar = File(dexCacheDir, "$baseName.jar")
        if (isValidCachedJar(outJar)) {
            return outJar
        }
        findValidFallbackJar(baseName)?.let { return it }

        val lock = dexCacheLocks.computeIfAbsent(outJar.name) { Any() }
        synchronized(lock) {
            if (isValidCachedJar(outJar)) {
                return outJar
            }
            findValidFallbackJar(baseName)?.let { return it }

            if (outJar.exists()) {
                runCatching { outJar.delete() }
            }

            val dexTmpJar = Files.createTempFile(dexCacheDir.toPath(), "${outJar.name}.dex.", ".tmp").toFile()
            val mergedTmpJar = Files.createTempFile(dexCacheDir.toPath(), "${outJar.name}.merged.", ".tmp").toFile()
            try {
                val bytes = apkFile.readBytes()
                val reader = R8ConstructorRepairReader(MultiDexFileReader.open(bytes))
                val withFrames = runCatching {
                    Dex2jar.from(reader)
                        .computeFrames(true)
                        .dontSanitizeNames(true)
                        .skipDebug(true)
                        .to(dexTmpJar.toPath())
                }
                if (withFrames.isFailure) {
                    dexTmpJar.delete()
                    val fallbackReader = R8ConstructorRepairReader(MultiDexFileReader.open(bytes))
                    Dex2jar.from(fallbackReader)
                        .computeFrames(false)
                        .dontSanitizeNames(true)
                        .skipDebug(true)
                        .to(dexTmpJar.toPath())
                }

                mergeApkResourcesIntoJar(dexTmpJar, apkFile, mergedTmpJar)
                dexTmpJar.delete()

                val moved = runCatching {
                    Files.move(
                        mergedTmpJar.toPath(),
                        outJar.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE,
                    )
                }.isSuccess ||
                    runCatching {
                        Files.move(
                            mergedTmpJar.toPath(),
                            outJar.toPath(),
                            StandardCopyOption.REPLACE_EXISTING,
                        )
                    }.isSuccess ||
                    mergedTmpJar.renameTo(outJar)

                if (moved && isValidCachedJar(outJar)) {
                    return outJar
                }

                if (isValidCachedJar(outJar)) {
                    return outJar
                }

                // Primary path is locked/corrupt on Windows: write to a clean recovery jar so load succeeds immediately.
                val recoveryJar = File(dexCacheDir, "${baseName}_r${System.currentTimeMillis()}.jar")
                val recovered = runCatching {
                    Files.move(
                        mergedTmpJar.toPath(),
                        recoveryJar.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE,
                    )
                }.isSuccess ||
                    runCatching {
                        Files.move(
                            mergedTmpJar.toPath(),
                            recoveryJar.toPath(),
                            StandardCopyOption.REPLACE_EXISTING,
                        )
                    }.isSuccess ||
                    mergedTmpJar.renameTo(recoveryJar)
                if (recovered) {
                    return recoveryJar
                }
                mergedTmpJar.copyTo(recoveryJar, overwrite = true)
                mergedTmpJar.delete()
                return recoveryJar
            } finally {
                dexTmpJar.delete()
                mergedTmpJar.delete()
            }
        }
    }

    private fun extractIconCached(apk: ApkFile, pkgName: String, versionCode: Long): String? = runCatching {
        val iconsDir = File(dexCacheDir, "icons").apply { mkdirs() }
        val outFile = File(iconsDir, "${pkgName}_$versionCode.png")
        if (outFile.exists() && outFile.length() > 0L) {
            return@runCatching outFile.absolutePath
        }
        val bestIcon = apk.allIcons
            .filter { it.data != null && it.data.isNotEmpty() && !it.isFile }
            .maxByOrNull { it.data.size }
            ?: apk.allIcons
                .filter { it.data != null && it.data.isNotEmpty() }
                .maxByOrNull { it.data.size }
            ?: return@runCatching null
        val bytes = bestIcon.data
        // Only save real raster images (PNG/JPEG/WebP); skip XML adaptive icon text bytes.
        val isPng = bytes.size > 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()
        val isJpg = bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()
        val isWebp = bytes.size > 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte()
        if (!isPng && !isJpg && !isWebp) return@runCatching null
        outFile.writeBytes(bytes)
        outFile.absolutePath
    }.getOrNull()

    private fun extractMetaData(manifestXml: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(manifestXml.toByteArray(Charsets.UTF_8)))
        val nodes = doc.getElementsByTagName("meta-data")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            val name = el.getAttribute("android:name").ifBlank { el.getAttributeNS(ANDROID_NS, "name") }
            val value = el.getAttribute("android:value").ifBlank { el.getAttributeNS(ANDROID_NS, "value") }
            if (name.isNotBlank() && value.isNotBlank()) {
                result[name] = value
            }
        }
        return result
    }

    private fun sha256Full(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256Short(file: File): String = sha256Full(file).take(12)

    companion object {
        private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}

private val DEX_ENTRY_REGEX = Regex("""^classes\d*\.dex$""", RegexOption.IGNORE_CASE)

internal fun shouldExcludeApkEntry(name: String): Boolean {
    val normalized = name.replace('\\', '/')
    val lower = normalized.lowercase(Locale.ROOT)
    if (lower == "androidmanifest.xml" || lower == "resources.arsc") return true
    if (DEX_ENTRY_REGEX.matches(normalized)) return true
    if (lower.startsWith("meta-inf/")) {
        if (lower == "meta-inf/manifest.mf") return true
        if (lower.endsWith(".sf") || lower.endsWith(".rsa") || lower.endsWith(".dsa") || lower.endsWith(".ec")) {
            return true
        }
    }
    return false
}

internal fun mergeApkResourcesIntoJar(dexJar: File, apkFile: File, outJar: File) {
    val writtenEntries = HashSet<String>()
    outJar.parentFile?.mkdirs()
    ZipOutputStream(outJar.outputStream().buffered()).use { zos ->
        ZipFile(dexJar).use { jarZip ->
            val entries = jarZip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || !writtenEntries.add(entry.name)) continue
                val copy = ZipEntry(entry.name)
                if (entry.time != -1L) copy.time = entry.time
                zos.putNextEntry(copy)
                jarZip.getInputStream(entry).use { input -> input.copyTo(zos) }
                zos.closeEntry()
            }
        }

        ZipFile(apkFile).use { apkZip ->
            val entries = apkZip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                val entryName = entry.name
                if (shouldExcludeApkEntry(entryName) || !writtenEntries.add(entryName)) continue
                val copy = ZipEntry(entryName)
                if (entry.time != -1L) copy.time = entry.time
                zos.putNextEntry(copy)
                apkZip.getInputStream(entry).use { input -> input.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }
}

internal class ExtensionClassLoader(
    urls: Array<URL>,
    parent: ClassLoader?,
) : URLClassLoader(urls, parent) {
    override fun getResource(name: String): URL? {
        val found = super.getResource(name)
        if (found != null) return found
        if (name.startsWith("/")) {
            return super.getResource(name.removePrefix("/"))
        }
        return null
    }
}

internal class R8ConstructorRepairReader(
    private val delegate: BaseDexFileReader,
) : BaseDexFileReader {
    override fun getDexVersion(): Int = delegate.dexVersion

    override fun getClassNames(): List<String> = delegate.classNames

    override fun accept(dfv: DexFileVisitor) {
        val node = DexFileNode()
        delegate.accept(node)
        repairR8ElidedConstructors(node)
        node.accept(dfv)
    }

    override fun accept(dfv: DexFileVisitor, config: Int) {
        val node = DexFileNode()
        delegate.accept(node, config)
        repairR8ElidedConstructors(node)
        node.accept(dfv)
    }

    override fun accept(dfv: DexFileVisitor, dexIndex: Int, config: Int) {
        val node = DexFileNode()
        delegate.accept(node, dexIndex, config)
        repairR8ElidedConstructors(node)
        node.accept(dfv)
    }
}

internal fun repairR8ElidedConstructors(fileNode: DexFileNode) {
    val classes = fileNode.clzs ?: return
    val classByName = HashMap<String, DexClassNode>(classes.size * 2)
    val existingInits = HashMap<String, MutableSet<String>>(classes.size * 2)

    for (clz in classes) {
        classByName[clz.className] = clz
        val inits = HashSet<String>()
        clz.methods?.forEach { m ->
            if (m.method.name == "<init>") {
                inits.add(m.method.desc)
            }
        }
        existingInits[clz.className] = inits
    }

    fun ensureConstructorChain(clzName: String, targetSuperInit: Method) {
        val clz = classByName[clzName] ?: return
        val inits = existingInits.getOrPut(clzName) { HashSet() }
        if (!inits.add(targetSuperInit.desc)) return

        val directSuper = clz.superClass ?: "Ljava/lang/Object;"
        val delegateTarget = if (directSuper != targetSuperInit.owner && classByName.containsKey(directSuper)) {
            ensureConstructorChain(directSuper, targetSuperInit)
            Method(directSuper, "<init>", targetSuperInit.proto)
        } else {
            targetSuperInit
        }

        val synthMethod = DexMethodNode(
            DexConstants.ACC_PUBLIC or DexConstants.ACC_CONSTRUCTOR,
            Method(clzName, "<init>", targetSuperInit.proto),
        )
        val synthCode = DexCodeNode()
        val invokeRegs = ArrayList<Int>(1 + targetSuperInit.parameterTypes.size)
        invokeRegs.add(0)
        var nextReg = 1
        for (paramType in targetSuperInit.parameterTypes) {
            invokeRegs.add(nextReg)
            nextReg += if (paramType == "J" || paramType == "D") 2 else 1
        }
        synthCode.visitRegister(nextReg)
        val invokeOp = if (invokeRegs.size <= 5) Op.INVOKE_DIRECT else Op.INVOKE_DIRECT_RANGE
        synthCode.visitMethodStmt(invokeOp, invokeRegs.toIntArray(), delegateTarget)
        synthCode.visitStmt0R(Op.RETURN_VOID)
        synthMethod.codeNode = synthCode

        if (clz.methods == null) {
            clz.methods = mutableListOf(synthMethod)
        } else {
            clz.methods.add(synthMethod)
        }
    }

    for (clz in classes.toList()) {
        val methods = clz.methods?.toList() ?: continue
        for (methodNode in methods) {
            val stmts = methodNode.codeNode?.stmts ?: continue
            val uninitRegType = HashMap<Int, String>()
            for (i in stmts.indices) {
                val stmt = stmts[i]
                when (stmt) {
                    is TypeStmtNode -> when (stmt.op) {
                        Op.NEW_INSTANCE -> uninitRegType[stmt.a] = stmt.type
                        Op.NEW_ARRAY -> uninitRegType.remove(stmt.a)
                        else -> Unit
                    }

                    is Stmt2RNode -> when (stmt.op) {
                        Op.MOVE_OBJECT, Op.MOVE_OBJECT_FROM16, Op.MOVE_OBJECT_16 -> {
                            val srcType = uninitRegType[stmt.b]
                            if (srcType != null) {
                                uninitRegType[stmt.a] = srcType
                            } else {
                                uninitRegType.remove(stmt.a)
                            }
                        }

                        else -> uninitRegType.remove(stmt.a)
                    }

                    is ConstStmtNode -> uninitRegType.remove(stmt.a)

                    is Stmt1RNode -> when (stmt.op) {
                        Op.MOVE_RESULT, Op.MOVE_RESULT_WIDE, Op.MOVE_RESULT_OBJECT, Op.MOVE_EXCEPTION -> {
                            uninitRegType.remove(stmt.a)
                        }

                        else -> Unit
                    }

                    is FieldStmtNode -> {
                        if (stmt.op.name.startsWith("IGET") || stmt.op.name.startsWith("SGET")) {
                            uninitRegType.remove(stmt.a)
                        }
                    }

                    is MethodStmtNode -> {
                        if ((stmt.op == Op.INVOKE_DIRECT || stmt.op == Op.INVOKE_DIRECT_RANGE) &&
                            stmt.method.name == "<init>" &&
                            stmt.args.isNotEmpty()
                        ) {
                            val allocatedType = uninitRegType.remove(stmt.args[0])
                            if (allocatedType != null &&
                                allocatedType != stmt.method.owner &&
                                classByName.containsKey(allocatedType)
                            ) {
                                ensureConstructorChain(allocatedType, stmt.method)
                                stmts[i] = MethodStmtNode(
                                    stmt.op,
                                    stmt.args,
                                    Method(allocatedType, "<init>", stmt.method.proto),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
