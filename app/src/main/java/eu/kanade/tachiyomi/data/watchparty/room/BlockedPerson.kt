package eu.kanade.tachiyomi.data.watchparty.room

import kotlinx.serialization.Serializable

/** Someone who can't enter the rooms of this user, who only knows them by the [name] they had. */
@Serializable
data class BlockedPerson(val deviceId: String, val name: String)
