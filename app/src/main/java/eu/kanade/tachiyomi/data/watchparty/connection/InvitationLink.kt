package eu.kanade.tachiyomi.data.watchparty.connection

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString

/**
 * The text of the invitations, the same in a QR code, pasted or tapped: `animetail://watch-party/v2/join/{token}`.
 *
 * The token isn't encrypted: whoever has it was invited. That's why it doesn't have the password, and the host can
 * renew its secret at any time.
 */
@OptIn(ExperimentalSerializationApi::class)
object InvitationLink {
    const val HOST = "watch-party"
    private const val START = "animetail://$HOST/v2/join/"
    private const val MAX_TOKEN_LENGTH = 2_048
    private const val MAX_SERVERS = 5
    private const val ROOM_ID_BYTES = 16
    private const val DIRECT_KEY_BYTES = 16
    private const val TICKET_BYTES = 32
    private const val IPV4_BYTES = 4
    private const val APP_SERVER = "a"
    private const val PUBLIC_SERVERS = "p"
    private const val SYNCPLAY = "s"
    private val LINK = Regex(Regex.escape(START) + "([A-Za-z0-9_-]{1,$MAX_TOKEN_LENGTH})")
    private val PORTS = 1..65_535

    fun of(invitation: RoomInvitation): String {
        val token = InvitationToken(
            roomId = invitation.roomId.decodeHex().toByteArray(),
            name = invitation.name,
            needsPassword = invitation.needsPassword,
            ticket = invitation.ticket?.decodeHex()?.toByteArray(),
            lanHost = invitation.lan?.host?.toIpv4Bytes(),
            lanPort = invitation.lan?.port ?: 0,
            directKey = invitation.online?.key?.decodeHex()?.toByteArray(),
            servers = invitation.online?.servers.orEmpty().map(::textOf),
        )
        return START + ProtoBuf.encodeToByteArray(token).toByteString().base64Url().trimEnd('=')
    }

    /** Finds what [of] wrote, also in the middle of a longer text. Null when there is no valid invitation. */
    fun find(text: String): RoomInvitation? {
        val bytes = LINK.find(text)?.groupValues?.get(1)?.decodeBase64()?.toByteArray() ?: return null
        val token = try {
            ProtoBuf.decodeFromByteArray<InvitationToken>(bytes)
        } catch (_: SerializationException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        } catch (_: IndexOutOfBoundsException) {
            // What the decoder throws when the text was cut.
            return null
        }
        return token.toInvitation()
    }

    private fun InvitationToken.toInvitation(): RoomInvitation? {
        if (roomId.size != ROOM_ID_BYTES || directKey?.let { it.size != DIRECT_KEY_BYTES } == true) return null
        if (ticket?.let { it.size != TICKET_BYTES } == true) return null
        val lan = lanHost?.let { host ->
            if (host.size != IPV4_BYTES || lanPort !in PORTS) return null
            LanAddress(host.joinToString(".") { it.toUByte().toString() }, lanPort)
        }
        val online = OnlineAccess(serversOf(servers), directKey?.toHex())
            .takeIf { it.key != null || it.servers.isNotEmpty() }
        if (lan == null && online == null) return null
        return RoomInvitation(
            roomId = roomId.toHex(),
            name = RoomInvitation.cleanedName(name),
            lan = lan,
            needsPassword = needsPassword,
            ticket = ticket?.toHex(),
            online = online,
        )
    }

    /** The servers written by [textOf], without those this version can't use. */
    fun serversOf(texts: List<String>): List<PartyServer> = texts.take(MAX_SERVERS).mapNotNull(::serverOf)

    fun textOf(server: PartyServer): String = when (server) {
        is Relay.Animetail -> APP_SERVER
        is PartyServer.Public -> PUBLIC_SERVERS
        is PartyServer.Syncplay -> SYNCPLAY
        is Relay.Own -> server.address
    }

    private fun serverOf(text: String): PartyServer? = when (text) {
        APP_SERVER -> Relay.Animetail
        PUBLIC_SERVERS -> PartyServer.Public
        SYNCPLAY -> PartyServer.Syncplay
        else -> relayAddress(text)?.let(Relay::Own)
    }

    /** Null when it isn't one, as only those are shared. */
    private fun String.toIpv4Bytes(): ByteArray? =
        split('.').map { it.toUByteOrNull()?.toByte() ?: return null }.takeIf { it.size == IPV4_BYTES }?.toByteArray()

    private fun ByteArray.toHex() = toByteString().hex()
}

/** What the link has, in the fewest bytes, as a QR code with less in it is easier to scan. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
private class InvitationToken(
    @ProtoNumber(1) val roomId: ByteArray,
    @ProtoNumber(2) val name: String,
    @ProtoNumber(3) val needsPassword: Boolean = false,
    @ProtoNumber(4) val ticket: ByteArray? = null,
    @ProtoNumber(5) val lanHost: ByteArray? = null,
    @ProtoNumber(6) val lanPort: Int = 0,
    @ProtoNumber(7) val directKey: ByteArray? = null,
    @ProtoNumber(8) val servers: List<String> = emptyList(),
)
