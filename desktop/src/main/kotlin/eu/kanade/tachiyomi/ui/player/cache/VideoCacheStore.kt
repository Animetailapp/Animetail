package eu.kanade.tachiyomi.ui.player.cache

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

@Serializable
data class CachedResourceInfo(val length: Long, val contentType: String?, val url: String? = null)

@Serializable
data class CachedPlaylist(val url: String, val contentType: String?, val body: String)

/**
 * 1:1 desktop port of Android's block-based `VideoCacheStore`.
 */
class VideoCacheStore(
    private val dir: File,
    private val maxBytes: () -> Long,
    val blockSize: Int = DEFAULT_BLOCK_SIZE,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var usedBytes = -1L

    @Volatile
    var evictionGroup: (owner: String?) -> Int = { 0 }

    fun resource(url: String): Resource = Resource(File(dir, sha256Hex(url)))

    fun sizeBytes(): Long = synchronized(this) { dir.diskUsage() }

    fun clear() {
        synchronized(this) {
            dir.listFiles()?.forEach { it.deleteRecursively() }
            usedBytes = 0L
        }
    }

    fun clearOwned(isOwnedBy: (String) -> Boolean) {
        synchronized(this) {
            dir.listFiles()
                ?.filter { resourceDir -> File(resourceDir, OWNER_FILE).readOwner()?.let(isOwnedBy) == true }
                ?.forEach { it.deleteRecursively() }
            usedBytes = -1L
        }
    }

    fun ownedSizeBytes(isOwnedBy: (String) -> Boolean): Long = synchronized(this) {
        dir.listFiles()
            ?.filter { resourceDir -> File(resourceDir, OWNER_FILE).readOwner()?.let(isOwnedBy) == true }
            ?.sumOf { it.diskUsage() }
            ?: 0L
    }

    private fun File.readOwner(): String? = if (exists()) runCatching { readText() }.getOrNull() else null

    private fun onBlockWritten(block: File, replacedBytes: Long) {
        synchronized(this) {
            if (usedBytes < 0L) usedBytes = dir.diskUsage() else usedBytes += block.length() - replacedBytes
            val limit = maxBytes()
            if (usedBytes <= limit) return

            val target = limit / 10L * 9L
            val writingDir = block.parentFile
            val group = evictionGroup
            val evictionOrder = dir.listFiles()
                ?.filter { it != writingDir }
                ?.sortedWith(compareBy({ group(File(it, OWNER_FILE).readOwner()) }, { it.lastModified() }))
                .orEmpty()
            for (resourceDir in evictionOrder) {
                if (usedBytes <= target) break
                usedBytes -= resourceDir.diskUsage()
                resourceDir.deleteRecursively()
            }

            if (usedBytes > limit) {
                usedBytes -= block.length()
                block.delete()
            }
        }
    }

    inner class Resource internal constructor(private val resourceDir: File) {
        private val infoFile = File(resourceDir, INFO_FILE)
        private val playlistFile = File(resourceDir, PLAYLIST_FILE)
        private val ownerFile = File(resourceDir, OWNER_FILE)

        fun readInfo(): CachedResourceInfo? {
            if (!infoFile.exists()) return null
            return runCatching {
                json.decodeFromString<CachedResourceInfo>(infoFile.readText())
            }.getOrElse {
                delete()
                null
            }
        }

        fun writeInfo(info: CachedResourceInfo) {
            val current = readInfo()
            if (current == info) return
            if (current != null && current.length != info.length) delete()
            runCatching {
                writeAtomically(infoFile, json.encodeToString(CachedResourceInfo.serializer(), info).toByteArray())
            }
        }

        fun readPlaylist(): CachedPlaylist? {
            if (!playlistFile.exists()) return null
            return runCatching {
                json.decodeFromString<CachedPlaylist>(playlistFile.readText())
            }.getOrElse {
                playlistFile.delete()
                null
            }
        }

        fun writePlaylist(playlist: CachedPlaylist) {
            runCatching {
                writeAtomically(playlistFile, json.encodeToString(CachedPlaylist.serializer(), playlist).toByteArray())
            }
        }

        fun setOwner(owner: String) {
            if (ownerFile.readOwner() == owner) return
            runCatching { writeAtomically(ownerFile, owner.toByteArray()) }
        }

        fun touch() {
            resourceDir.setLastModified(clock())
        }

        val blockSize: Int get() = this@VideoCacheStore.blockSize

        fun blockLength(index: Long, length: Long): Int =
            minOf(blockSize.toLong(), length - index * blockSize).toInt()

        fun hasBlock(index: Long, length: Long): Boolean =
            File(resourceDir, index.toString()).length() == blockLength(index, length).toLong()

        fun isComplete(): Boolean = hasStart(Long.MAX_VALUE)

        fun hasStart(bytes: Long): Boolean {
            val length = readInfo()?.length ?: return false
            val end = minOf(length, bytes)
            val blocks = (end + blockSize - 1) / blockSize
            return (0 until blocks).all { hasBlock(it, length) }
        }

        fun readBlock(index: Long, length: Long): ByteArray? {
            val file = File(resourceDir, index.toString())
            val expectedSize = blockLength(index, length)
            return runCatching { file.readBytes().takeIf { it.size == expectedSize } }.getOrNull()
        }

        fun writeBlock(index: Long, data: ByteArray, size: Int) {
            runCatching {
                val block = File(resourceDir, index.toString())
                val partialBlock = partialBlockFile(index)
                val replacedBytes = block.length() + partialBlock.length()
                writeAtomically(block, data, size)
                partialBlock.delete()
                onBlockWritten(block, replacedBytes)
            }
        }

        fun hasPartialBlock(index: Long): Boolean = partialBlockFile(index).length() > 0L

        fun readPartialBlock(index: Long, length: Long): ByteArray? = runCatching {
            partialBlockFile(index).readBytes().takeIf { it.isNotEmpty() && it.size < blockLength(index, length) }
        }.getOrNull()

        fun writePartialBlock(index: Long, data: ByteArray, size: Int) {
            if (size <= (readPartialBlock(index, Long.MAX_VALUE)?.size ?: 0)) return
            runCatching {
                val partialBlock = partialBlockFile(index)
                val replacedBytes = partialBlock.length()
                writeAtomically(partialBlock, data, size)
                onBlockWritten(partialBlock, replacedBytes)
            }
        }

        private fun partialBlockFile(index: Long) = File(resourceDir, "$index$PARTIAL_SUFFIX")

        fun delete() {
            synchronized(this@VideoCacheStore) {
                resourceDir.deleteRecursively()
                usedBytes = -1L
            }
        }

        private fun writeAtomically(file: File, data: ByteArray, size: Int = data.size) {
            resourceDir.mkdirs()
            val tmpFile = File(resourceDir, "${file.name}.${UUID.randomUUID()}.tmp")
            try {
                tmpFile.outputStream().use { it.write(data, 0, size) }
                if (!tmpFile.renameTo(file)) throw IOException("Couldn't rename ${tmpFile.name}")
            } finally {
                tmpFile.delete()
            }
        }
    }

    private fun File.diskUsage(): Long =
        if (!exists()) 0L else walkBottomUp().filter { it.isFile }.sumOf { it.length() }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val DEFAULT_BLOCK_SIZE = 1024 * 1024
        private const val INFO_FILE = "info.json"
        private const val OWNER_FILE = "owner"
        private const val PARTIAL_SUFFIX = ".part"
        private const val PLAYLIST_FILE = "playlist.json"
    }
}
