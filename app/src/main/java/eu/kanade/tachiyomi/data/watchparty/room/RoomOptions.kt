package eu.kanade.tachiyomi.data.watchparty.room

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.jsonObject

/**
 * How a room is opened: to anyone, unless the user chooses otherwise. What was chosen last is what the next one starts
 * with.
 *
 * @param invitesOnline whether people of other networks can enter.
 * @param isDiscoverable whether the devices of the same network see it.
 * @param isListed whether anyone can find it in its servers.
 */
@Serializable
data class RoomOptions(
    @EncodeDefault
    val invitesOnline: Boolean = true,
    val isDiscoverable: Boolean = true,
    @EncodeDefault
    val isListed: Boolean = true,
    val settings: RoomSettings = RoomSettings(),
)

/**
 * Reads the options of the last room. They used to be saved without the values that matched the defaults, when a room
 * started closed to other networks and unlisted. Whoever had changed one of the two keeps both as they were; without
 * any of them nobody chose who could enter, so the room opens like a new one.
 */
internal object SavedRoomOptionsSerializer : JsonTransformingSerializer<RoomOptions>(RoomOptions.serializer()) {
    private val closed = mapOf(
        "invitesOnline" to JsonPrimitive(false),
        "isListed" to JsonPrimitive(false),
    )

    override fun transformDeserialize(element: JsonElement): JsonElement {
        val saved = element.jsonObject
        return if (closed.keys.any(saved::containsKey)) JsonObject(closed + saved) else saved
    }
}
