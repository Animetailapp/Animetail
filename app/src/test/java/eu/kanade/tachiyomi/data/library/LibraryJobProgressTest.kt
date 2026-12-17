package eu.kanade.tachiyomi.data.library

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LibraryJobProgressTest {

    @Test
    fun `fraction counts anime and manga updates together`() {
        val progress = LibraryJobProgress()
        progress.reportUpdate(LibraryUpdateKind.ANIME, LibraryUpdateProgress(3, 10, listOf("A")))
        progress.reportUpdate(LibraryUpdateKind.MANGA, LibraryUpdateProgress(7, 10, emptyList()))

        progress.state.value.updateFraction shouldBe 0.5f
    }

    @Test
    fun `finished update leaves only the sync running`() {
        val progress = LibraryJobProgress()
        progress.setSyncing(true)
        progress.reportUpdate(LibraryUpdateKind.ANIME, LibraryUpdateProgress(1, 2, emptyList()))

        progress.finishUpdate(LibraryUpdateKind.ANIME)

        progress.state.value.isUpdating shouldBe false
        progress.state.value.isIdle shouldBe false
        progress.setSyncing(false)
        progress.state.value.isIdle shouldBe true
    }

    @Test
    fun `overlapping backups show one job until the last ends`() {
        val progress = LibraryJobProgress()
        repeat(3) { progress.startBackup() }

        progress.state.value.running shouldBe listOf(LibraryJobKind.BACKUP)
        repeat(2) { progress.finishBackup() }
        progress.state.value.running shouldBe listOf(LibraryJobKind.BACKUP)
        progress.finishBackup()
        progress.state.value.isIdle shouldBe true
    }

    @Test
    fun `a sync restoring its data shows once`() {
        val progress = LibraryJobProgress()
        progress.setSyncing(true)
        progress.reportRestore(RestoreProgress(isSync = true, current = 1, total = 4))

        progress.state.value.running shouldBe listOf(LibraryJobKind.RESTORE)
    }

    @Test
    fun `empty update reports no progress`() {
        LibraryJobState(animeUpdate = LibraryUpdateProgress(0, 0, emptyList())).updateFraction shouldBe 0f
    }

    @Test
    fun `remaining time counts down from the estimate`() {
        val progress = update(completed = 10, reportedAt = 60_000).withEstimateFrom(null)

        progress.remainingMillis(now = 60_000) shouldBe 180_000L
        progress.remainingMillis(now = 90_000) shouldBe 150_000L
    }

    @Test
    fun `an entry starting keeps the estimate`() {
        val done = update(completed = 10, reportedAt = 60_000).withEstimateFrom(null)

        val started = update(completed = 10, reportedAt = 70_000).withEstimateFrom(done)

        started.estimatedEndAt shouldBe done.estimatedEndAt
    }

    @Test
    fun `a slightly later estimate is ignored and a much later one is taken`() {
        // an entry a second: 30 left, end at 40 s
        val tenDone = entriesEverySecond(10)

        update(11, reportedAt = 11_500).withEstimateFrom(tenDone).estimatedEndAt shouldBe 40_000L
        update(11, reportedAt = 40_000).withEstimateFrom(tenDone).estimatedEndAt shouldBe 153_100L
    }

    @Test
    fun `an earlier estimate is always taken`() {
        update(11, reportedAt = 10_500).withEstimateFrom(entriesEverySecond(10)).estimatedEndAt shouldBe 38_050L
    }

    @Test
    fun `a slower tail moves the estimate to the recent pace`() {
        // an entry a second while five sources run at a time
        var progress = entriesEverySecond(30)
        // then only one slow source is left: an entry every 10 s
        for (done in 31..36) {
            progress = update(done, reportedAt = 30_000L + (done - 30) * 10_000).withEstimateFrom(progress)
        }

        // the average of the whole run (2.5 s an entry) would say 10 s
        (progress.remainingMillis(now = 90_000)!! >= 25_000L) shouldBe true
    }

    @Test
    fun `an estimate that ran out with entries left is overdue`() {
        val progress = entriesEverySecond(30)

        progress.isOverdue(now = 39_000) shouldBe false
        progress.isOverdue(now = 41_000) shouldBe true
    }

    @Test
    fun `no estimate before the first entry is checked`() {
        update(completed = 0, reportedAt = 5_000).withEstimateFrom(null).remainingMillis(now = 60_000) shouldBe null
    }

    private fun entriesEverySecond(count: Int): LibraryUpdateProgress =
        (1..count).fold(update(0, reportedAt = 0).withEstimateFrom(null)) { progress, done ->
            update(done, reportedAt = done * 1_000L).withEstimateFrom(progress)
        }

    private fun update(completed: Int, reportedAt: Long) = LibraryUpdateProgress(
        completed = completed,
        total = 40,
        updatingTitles = emptyList(),
        startedAt = 0,
        reportedAt = reportedAt,
    )

    @Test
    fun `a restore is named before an update and a sync`() {
        val state = LibraryJobState(
            animeUpdate = LibraryUpdateProgress(1, 4, emptyList()),
            syncing = true,
            restore = RestoreProgress(isSync = false, current = 5, total = 10),
        )

        state.running shouldBe listOf(LibraryJobKind.RESTORE, LibraryJobKind.UPDATE, LibraryJobKind.SYNC)
        state.fractionOf(LibraryJobKind.RESTORE) shouldBe 0.5f
        state.fractionOf(LibraryJobKind.SYNC) shouldBe null
    }
}
