package eu.kanade.tachiyomi.data.watchparty.room

import kotlinx.serialization.Serializable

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
    val invitesOnline: Boolean = true,
    val isDiscoverable: Boolean = true,
    val isListed: Boolean = true,
    val settings: RoomSettings = RoomSettings(),
)
