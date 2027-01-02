import { DurableObject } from 'cloudflare:workers'
import { parseListing } from './directory.js'
import { LIMITS, newBudget, spend } from './limits.js'

/** Why a connection was closed. */
const CloseCode = { Refused: 4403, HostLeft: 4410, TimedOut: 4408, TooMuchData: 4413 }

/**
 * One room. Its host keeps a connection to be told about the guests, and opens another one for each of them. Both are
 * joined here, and what they send is encrypted between the two devices.
 *
 * Between messages the room sleeps without closing its connections, which is what makes it cheap. So all it has to
 * remember goes with each connection, and what is in memory is only of the last seconds.
 */
export class Room extends DurableObject {
  /** What the guests said before the host arrived, by pairing. */
  #waiting = new Map()

  async fetch(request) {
    const [, , role, roomId, pairing] = new URL(request.url).pathname.split('/')
    if (role === 'host') return this.#host(roomId, await hash(request.headers.get('X-Room-Secret')))
    return role === 'join' ? this.#join() : this.#accept(pairing)
  }

  /** The secret lets the same host come back, and nobody else take its place. */
  #host(roomId, secretHash) {
    const isTaken = this.ctx.getWebSockets().some((socket) => socket.deserializeAttachment().secretHash !== secretHash)
    if (isTaken) return new Response(null, { status: 403 })
    const previous = this.#hosts()
    // The listing outlives the connection it came through, and the new one has to be able to take it out.
    const isListed = previous.some((socket) => socket.deserializeAttachment().isListed)
    const response = this.#connect({ role: 'host', roomId, secretHash, isListed }, (socket) => socket.send('ready'))
    previous.forEach((socket) => socket.close(CloseCode.Refused))
    return response
  }

  #join() {
    const [host] = this.#hosts()
    if (!host) return new Response(null, { status: 404 })
    if (this.ctx.getWebSockets('guest').length >= LIMITS.maxGuests) return new Response(null, { status: 429 })
    const pairing = crypto.randomUUID().replaceAll('-', '')
    const { secretHash } = host.deserializeAttachment()
    return this.#connect({ role: 'guest', pairing, secretHash }, (guest) => {
      const timeout = setTimeout(() => guest.close(CloseCode.TimedOut), LIMITS.pairingMillis)
      this.#waiting.set(pairing, { early: [], timeout })
      host.send(`guest ${pairing}`)
    })
  }

  #accept(pairing) {
    const waiting = this.#waiting.get(pairing)
    const [guest] = this.ctx.getWebSockets(`guest ${pairing}`)
    if (!waiting || !guest) return new Response(null, { status: 404 })
    this.#stopWaiting(pairing)
    const { secretHash } = guest.deserializeAttachment()
    return this.#connect({ role: 'end', pairing, secretHash }, (end) => {
      waiting.early.forEach((message) => end.send(message))
    })
  }

  #connect(attachment, onConnected) {
    const [device, socket] = Object.values(new WebSocketPair())
    const { role, pairing } = attachment
    this.ctx.acceptWebSocket(socket, pairing ? [role, `${role} ${pairing}`] : [role])
    socket.serializeAttachment({ ...attachment, budget: newBudget(role) })
    onConnected(socket)
    return new Response(null, { status: 101, webSocket: device })
  }

  webSocketMessage(socket, message) {
    const attachment = socket.deserializeAttachment()
    // Connections survive an update of the server, so they may come from a version that didn't keep it.
    const budget = spend(attachment.budget ?? newBudget(attachment.role), attachment.role, message.length ?? message.byteLength)
    if (!budget) return this.#end(socket, CloseCode.TooMuchData)
    // With the connection, or it would be full again each time the room wakes up.
    socket.serializeAttachment({ ...attachment, budget })
    const { role, pairing } = attachment
    if (role === 'host') return this.#onHostMessage(socket, message)
    const waiting = this.#waiting.get(pairing)
    if (waiting) waiting.early.push(message)
    else this.#other(role, pairing)?.send(message)
  }

  /** `list` and what to show of the room lets anyone find it, and `list` alone hides it again. */
  async #onHostMessage(socket, message) {
    if (typeof message !== 'string' || !message.startsWith('list')) return
    const listing = parseListing(message.slice('list '.length))
    const attachment = socket.deserializeAttachment()
    socket.serializeAttachment({ ...attachment, isListed: listing !== null })
    if (listing) await this.#directory().put(attachment.roomId, listing)
    else if (attachment.isListed) await this.#directory().remove(attachment.roomId)
  }

  #directory() {
    return this.env.DIRECTORY.getByName('rooms')
  }

  async webSocketClose(socket) {
    // Until it's answered, the connection stays half open and the room can't sleep.
    socket.close()
    this.#end(socket, CloseCode.HostLeft)
    const isAbandoned = this.#hosts().length === 0 && this.ctx.getWebSockets('guest').some(isOpen)
    const { isListed, roomId } = socket.deserializeAttachment()
    if (isListed && this.#hosts().length === 0) await this.#directory().remove(roomId)
    if (isAbandoned) await this.ctx.storage.setAlarm(Date.now() + LIMITS.hostAbsenceMillis)
  }

  webSocketError(socket) {
    return this.webSocketClose(socket)
  }

  /** The host has been away for too long, unless it came back meanwhile. */
  alarm() {
    if (this.#hosts().length > 0) return
    this.ctx.getWebSockets().forEach((socket) => socket.close(CloseCode.HostLeft))
  }

  /** Closes both ends of a pair. */
  #end(socket, code) {
    const { role, pairing } = socket.deserializeAttachment()
    if (isOpen(socket)) socket.close(code)
    if (role === 'host') return
    this.#stopWaiting(pairing)
    this.#other(role, pairing)?.close(CloseCode.HostLeft)
  }

  #stopWaiting(pairing) {
    clearTimeout(this.#waiting.get(pairing)?.timeout)
    this.#waiting.delete(pairing)
  }

  #other(role, pairing) {
    return this.ctx.getWebSockets(`${role === 'guest' ? 'end' : 'guest'} ${pairing}`).find(isOpen)
  }

  #hosts() {
    return this.ctx.getWebSockets('host').filter(isOpen)
  }
}

const isOpen = (socket) => socket.readyState === WebSocket.OPEN

async function hash(text) {
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(text))
  return Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, '0')).join('')
}
