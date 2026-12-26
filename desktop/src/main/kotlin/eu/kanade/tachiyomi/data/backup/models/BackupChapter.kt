package eu.kanade.tachiyomi.data.backup.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import mihon.core.common.extensions.JsonObjectEmptyBytes
import mihon.core.common.extensions.toByteArray
import mihon.core.common.extensions.toJsonObject
import tachiyomi.domain.items.chapter.model.Chapter

@Serializable
data class BackupChapter(
    @ProtoNumber(1) var url: String,
    @ProtoNumber(2) var name: String,
    @ProtoNumber(3) var scanlator: String? = null,
    @ProtoNumber(4) var read: Boolean = false,
    @ProtoNumber(5) var bookmark: Boolean = false,
    @ProtoNumber(6) var lastPageRead: Long = 0,
    @ProtoNumber(7) var dateFetch: Long = 0,
    @ProtoNumber(8) var dateUpload: Long = 0,
    @ProtoNumber(9) var chapterNumber: Float = 0F,
    @ProtoNumber(10) var sourceOrder: Long = 0,
    @ProtoNumber(11) var lastModifiedAt: Long = 0,
    @ProtoNumber(12) var version: Long = 0,
    @ProtoNumber(13) var memo: ByteArray = JsonObjectEmptyBytes,
    @ProtoNumber(100) var dateUploadOverride: Long = 0,
) {
    fun toChapterImpl(): Chapter {
        return Chapter.create().copy(
            url = url,
            name = name,
            chapterNumber = chapterNumber.toDouble(),
            scanlator = scanlator,
            read = read,
            bookmark = bookmark,
            lastPageRead = lastPageRead,
            dateFetch = dateFetch,
            dateUpload = dateUpload,
            sourceOrder = sourceOrder,
            dateUploadOverride = dateUploadOverride,
            memo = memo.toJsonObject(),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BackupChapter
        return url == other.url &&
            name == other.name &&
            scanlator == other.scanlator &&
            read == other.read &&
            bookmark == other.bookmark &&
            lastPageRead == other.lastPageRead &&
            dateFetch == other.dateFetch &&
            dateUpload == other.dateUpload &&
            chapterNumber == other.chapterNumber &&
            sourceOrder == other.sourceOrder &&
            lastModifiedAt == other.lastModifiedAt &&
            version == other.version &&
            memo.contentEquals(other.memo) &&
            dateUploadOverride == other.dateUploadOverride
    }

    override fun hashCode(): Int {
        var result = url.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + memo.contentHashCode()
        return result
    }
}

fun Chapter.toBackupChapter() = BackupChapter(
    url = url,
    name = name,
    chapterNumber = chapterNumber.toFloat(),
    scanlator = scanlator,
    read = read,
    bookmark = bookmark,
    lastPageRead = lastPageRead,
    dateFetch = dateFetch,
    dateUpload = dateUpload,
    sourceOrder = sourceOrder,
    dateUploadOverride = dateUploadOverride,
    memo = memo.toByteArray(),
)
