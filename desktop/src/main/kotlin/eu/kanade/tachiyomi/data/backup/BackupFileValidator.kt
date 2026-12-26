package eu.kanade.tachiyomi.data.backup

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import java.io.File

class BackupFileValidator(
    private val backupDecoder: BackupDecoder = BackupDecoder(),
    private val mangaSourceExists: (Long) -> Boolean = { true },
    private val animeSourceExists: (Long) -> Boolean = { true },
    private val trackerInfo: (Long) -> Pair<String, Boolean>? = { null },
) {
    data class Results(
        val missingSources: List<String>,
        val missingTrackers: List<String>,
    )

    @Serializable
    private class TrackedEntry(
        @ProtoNumber(18) val tracking: List<TrackedService> = emptyList(),
    )

    @Serializable
    private class TrackedService(
        @ProtoNumber(1) val syncId: Int = 0,
    )

    suspend fun validate(file: File): Results {
        val trackerIds = mutableSetOf<Int>()
        val backup = try {
            backupDecoder.decodeMetadata(file, TrackedEntry.serializer()) { entry ->
                entry.tracking.mapTo(trackerIds) { it.syncId }
            }.backup
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("Failed to validate backup file", e)
        }

        val missingMangaSources = backup.backupSources
            .filter { !mangaSourceExists(it.sourceId) }
            .map { if (it.name.isBlank()) it.sourceId.toString() else it.name }

        val missingAnimeSources = backup.backupAnimeSources
            .filter { !animeSourceExists(it.sourceId) }
            .map { if (it.name.isBlank()) it.sourceId.toString() else it.name }

        val missingSources = (missingMangaSources + missingAnimeSources)
            .distinct()
            .sorted()

        val missingTrackers = trackerIds
            .mapNotNull { trackerInfo(it.toLong()) }
            .filter { (_, isLoggedIn) -> !isLoggedIn }
            .map { (name, _) -> name }
            .distinct()
            .sorted()

        return Results(
            missingSources = missingSources,
            missingTrackers = missingTrackers,
        )
    }
}
