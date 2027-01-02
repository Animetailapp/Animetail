package eu.kanade.tachiyomi.ui.watchparty.poll

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.NewPoll
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.PollOption
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.ui.watchparty.components.text

/** What the host is writing. An option without text is one still to be filled in. */
@Stable
internal class PollDraft {
    var question by mutableStateOf("")
    var allowsSeveral by mutableStateOf(false)
    var allowsChanges by mutableStateOf(true)
    var endsWhenAllVote by mutableStateOf(true)
    var minutes by mutableStateOf<Int?>(DEFAULT_MINUTES)
    val options = mutableStateListOf(PollOption(""), PollOption(""))

    private val answers get() = options.filter { it.text.isNotBlank() }.distinctBy { it.text.trim() }
    val canStart get() = question.isNotBlank() && answers.size >= 2
    val canAdd get() = options.size < HostedRoom.MAX_POLL_OPTIONS

    fun write(index: Int, text: String) {
        options[index] = PollOption(text.take(HostedRoom.MAX_POLL_OPTION_LENGTH))
    }

    fun add() {
        if (canAdd) options += PollOption("")
    }

    fun remove(index: Int) {
        options.removeAt(index)
        if (options.size < 2) add()
    }

    /**
     * Takes the first option without text, or another one. It goes with the title of its source, as the user may have
     * given it another one that is only theirs.
     */
    fun addAnime(anime: PlannedAnime) {
        val option = PollOption(anime.fullTitle().take(HostedRoom.MAX_POLL_OPTION_LENGTH), anime)
        val empty = options.indexOfFirst { it.text.isBlank() }
        if (empty >= 0) {
            options[empty] = option
        } else if (canAdd) {
            options += option
        }
    }

    fun use(question: String, answers: List<String>, allowsSeveral: Boolean) {
        this.question = question
        this.allowsSeveral = allowsSeveral
        options.clear()
        options += answers.map { PollOption(it) }
        while (options.size < 2) add()
    }

    fun toPoll() = NewPoll(
        question = question,
        options = answers,
        durationMillis = minutes?.let { it * 60_000L },
        allowsSeveral = allowsSeveral,
        allowsChanges = allowsChanges,
        endsWhenAllVote = endsWhenAllVote,
    )

    companion object {
        const val DEFAULT_MINUTES = 2

        /** Null is for as long as the host wants. */
        val DURATIONS = listOf(1, DEFAULT_MINUTES, 5, 10, null)
    }
}
