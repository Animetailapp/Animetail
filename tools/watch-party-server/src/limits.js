/** A room only exchanges short messages, so none of this is reached by normal use. */
export const LIMITS = {
  maxGuests: 40,
  maxMessageBytes: 70 * 1024,
  bytesPerSecond: 64 * 1024,
  burstBytes: 512 * 1024,
  /**
   * Cloudflare counts messages, whatever their size. The app only sends one when somebody does something, so this is
   * for whoever would use the server for something else all day. The host passes on to each guest what all the others
   * do: in a room of 8 where everybody reacts without a pause, it takes more than ten minutes to get here.
   */
  messages: {
    guest: { perSecond: 1, burst: 600 },
    end: { perSecond: 3, burst: 5_000 },
    host: { perSecond: 1, burst: 600 },
  },
  maxListings: 200,
  /** The host repeats its listing before this, so what is older was left by a room that didn't close well. */
  listingMillis: 15 * 60_000,
  /** How long a room waits for its host to come back. */
  hostAbsenceMillis: 90_000,
  /** How long a guest waits for the host to answer. */
  pairingMillis: 10_000,
}

/** What a connection can still send. It's a plain object, so that it can be kept with the connection. */
export const newBudget = (role) => ({
  bytes: LIMITS.burstBytes,
  messages: LIMITS.messages[role].burst,
  updatedAt: Date.now(),
})

/** @returns what is left after a message of `size` bytes, or null when it's too much. */
export function spend(budget, role, size) {
  const { perSecond, burst } = LIMITS.messages[role]
  const now = Date.now()
  const seconds = (now - budget.updatedAt) / 1000
  const bytes = Math.min(LIMITS.burstBytes, budget.bytes + seconds * LIMITS.bytesPerSecond) - size
  const messages = Math.min(burst, budget.messages + seconds * perSecond) - 1
  return size > LIMITS.maxMessageBytes || bytes < 0 || messages < 0 ? null : { bytes, messages, updatedAt: now }
}
