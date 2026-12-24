package eu.kanade.tachiyomi.ui.player.cache

import java.io.InputStream

/**
 * Body of a resource whose host doesn't tell its size. It is stored while it's read and only becomes usable from the
 * cache at its end, when the size is known; a body that isn't read to the end, or exceeds [maxBytes], isn't kept.
 */
class UnsizedCacheStream(
    private val resource: VideoCacheStore.Resource,
    private val upstream: InputStream,
    private val contentType: String?,
    private val url: String,
    private val maxBytes: Long,
    private val onEndReached: () -> Unit = {},
) : InputStream() {

    private val block = ByteArray(resource.blockSize)
    private var blockFilled = 0
    private var blockIndex = 0L
    private var storing = true

    override fun read(): Int {
        val single = ByteArray(1)
        return if (read(single, 0, 1) == -1) -1 else single[0].toInt() and 0xFF
    }

    override fun read(buffer: ByteArray, offset: Int, count: Int): Int {
        val read = upstream.read(buffer, offset, count)
        if (!storing) return read
        if (read == -1) finish() else store(buffer, offset, read)
        return read
    }

    override fun close() {
        if (storing) discard()
        upstream.close()
    }

    private fun store(buffer: ByteArray, offset: Int, count: Int) {
        var stored = 0
        while (stored < count) {
            val copied = minOf(count - stored, block.size - blockFilled)
            System.arraycopy(buffer, offset + stored, block, blockFilled, copied)
            blockFilled += copied
            stored += copied
            if (blockFilled == block.size) flushBlock()
        }
        if (blockIndex * block.size > maxBytes) discard()
    }

    private fun flushBlock() {
        resource.writeBlock(blockIndex, block, blockFilled)
        blockIndex++
        blockFilled = 0
    }

    private fun finish() {
        storing = false
        val length = blockIndex * block.size + blockFilled
        if (length == 0L) return
        if (blockFilled > 0) flushBlock()
        resource.writeInfo(CachedResourceInfo(length, contentType, url))
        onEndReached()
    }

    private fun discard() {
        storing = false
        resource.delete()
    }
}
