package eu.kanade.tachiyomi.data.watchparty

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoices
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.friends.FriendKey
import eu.kanade.tachiyomi.data.watchparty.room.BlockedPerson
import eu.kanade.tachiyomi.data.watchparty.room.RoomOptions
import kotlinx.serialization.json.Json
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum
import tachiyomi.core.common.preference.getObjectFromString
import java.util.UUID

@Inject
@SingleIn(AppScope::class)
class WatchPartyPreferences(
    private val preferenceStore: PreferenceStore,
) {
    /** What the others see this user as. Blank until it's chosen, see [WatchPartyManager.userName]. */
    fun userName() = preferenceStore.getString("watch_party_user_name", "")

    /** Whether the player opens the episode the host changes to. */
    fun followEpisodes() = preferenceStore.getBoolean("watch_party_follow_episodes", true)

    /** Whether the video of a participant stays where the host is. Without it, each one goes at their own pace. */
    fun keepUpWithHost() = preferenceStore.getBoolean("watch_party_keep_up_with_host", true)

    /** Whether something is suggested when the video doesn't keep up. */
    fun suggestWhenSlow() = preferenceStore.getBoolean("watch_party_suggest_when_slow", true)

    /** Whether the room also goes along with what is cast to a TV. */
    fun syncCast() = preferenceStore.getBoolean("watch_party_sync_cast", true)

    /** The servers for when people of other networks can't connect directly, see [ServerChoices]. */
    fun servers() = preferenceStore.getString(Preference.privateKey("watch_party_servers"), "")

    /** Whether the rooms anyone can enter are looked for in those servers. */
    fun showOpenRooms() = preferenceStore.getBoolean("watch_party_show_open_rooms", true)

    /** Whether the host is told, inside the room, that not everyone can enter. */
    fun showReachNotice() = preferenceStore.getBoolean("watch_party_show_reach_notice", true)

    /** The id of the last room where that notice was hidden. */
    fun reachNoticeHiddenIn() =
        preferenceStore.getString(Preference.appStateKey("watch_party_reach_notice_hidden_in"), "")

    /** Whether each room takes a single line, to see more of them at once. */
    fun compactRooms() = preferenceStore.getBoolean("watch_party_compact_rooms", false)

    /** By their covers, instead of one below the other. */
    fun roomsAsCards() = preferenceStore.getBoolean("watch_party_rooms_as_cards", false)

    /** Those who can't enter the rooms of this user. */
    fun blockedPeople() = preferenceStore.getObjectFromString(
        key = Preference.privateKey("watch_party_blocked_people"),
        defaultValue = emptyList(),
        serializer = { Json.encodeToString<List<BlockedPerson>>(it) },
        deserializer = { Json.decodeFromString<List<BlockedPerson>>(it) },
    )

    /** Whose rooms are shown first. */
    fun friends() = preferenceStore.getObjectFromString(
        key = Preference.privateKey("watch_party_friends"),
        defaultValue = emptyList(),
        serializer = { Json.encodeToString<List<Friend>>(it) },
        deserializer = { Json.decodeFromString<List<Friend>>(it) },
    )

    /** The one of this user, see [FriendKey]. */
    fun friendKey(): String {
        val preference = preferenceStore.getString(Preference.privateKey("watch_party_friend_key"), "")
        return preference.get().ifEmpty { FriendKey.new().also(preference::set) }
    }

    /**
     * Tells this device apart from others, only to the hosts of the rooms it enters. Made up, it says nothing else. It
     * stays out of the backups, or two devices with the same one would take each other out of the rooms.
     */
    fun deviceId(): String {
        val preference = preferenceStore.getString(Preference.appStateKey("watch_party_device_id"), "")
        return preference.get().ifEmpty { UUID.randomUUID().toString().also(preference::set) }
    }

    /** What the last room was opened with, for the next one. */
    fun roomOptions() = preferenceStore.getObjectFromString(
        key = "watch_party_room_options",
        defaultValue = RoomOptions(),
        serializer = { Json.encodeToString(it) },
        deserializer = { lenientJson.decodeFromString<RoomOptions>(it) },
    )

    /** Whether the room is told the title of what this user watches when it's something else. Never of what is private. */
    fun tellOtherContent() = preferenceStore.getBoolean("watch_party_tell_other_content", true)

    /** Whether participants can ask the host to watch from its device. */
    fun shareVideo() = preferenceStore.getBoolean("watch_party_share_video", true)

    /** What of the room shows up over the video. */
    fun newsOverVideo() = preferenceStore.getEnum("watch_party_news_over_video", NewsOverVideo.All)

    /** For how long each of them stays there. */
    fun newsSeconds() = preferenceStore.getInt("watch_party_news_seconds", 4)

    /** Whether the reactions of everyone float over the room and the video. */
    fun showReactions() = preferenceStore.getBoolean("watch_party_show_reactions", true)

    /** How long a reaction takes to disappear. */
    fun reactionSeconds() = preferenceStore.getInt("watch_party_reaction_seconds", 3)

    /** Whether the user already read that this is still in its first phase. */
    fun knowsAlpha() = preferenceStore.getBoolean(Preference.appStateKey("watch_party_knows_alpha"), false)

    /** Whether the Enter key sends what is written in the chat. Otherwise it starts another line. */
    fun enterSends() = preferenceStore.getBoolean("watch_party_enter_sends", true)

    private companion object {
        /** An option from another version of the app isn't a reason to lose the others. */
        val lenientJson = Json { ignoreUnknownKeys = true }
    }
}

enum class NewsOverVideo { All, OnlyMessages, None }
