import { DurableObject } from 'cloudflare:workers'
import { LIMITS } from './limits.js'

/** The rooms whose hosts want anyone to find them. Each one is told by its own room, so it's always a real one. */
export class Directory extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env)
    ctx.storage.sql.exec(
      'CREATE TABLE IF NOT EXISTS rooms (id TEXT PRIMARY KEY, listing TEXT NOT NULL, updated_at INTEGER NOT NULL)',
    )
  }

  put(roomId, listing) {
    const { sql } = this.ctx.storage
    const now = Date.now()
    sql.exec('DELETE FROM rooms WHERE updated_at < ?', now - LIMITS.listingMillis)
    sql.exec(
      'INSERT INTO rooms VALUES (?, ?, ?) ON CONFLICT (id) DO UPDATE SET listing = excluded.listing, updated_at = excluded.updated_at',
      roomId,
      JSON.stringify(listing),
      now,
    )
  }

  remove(roomId) {
    this.ctx.storage.sql.exec('DELETE FROM rooms WHERE id = ?', roomId)
  }

  list() {
    return this.ctx.storage.sql
      .exec(
        'SELECT id, listing FROM rooms WHERE updated_at >= ? ORDER BY updated_at DESC LIMIT ?',
        Date.now() - LIMITS.listingMillis,
        LIMITS.maxListings,
      )
      .toArray()
      .map(({ id, listing }) => ({ ...JSON.parse(listing), roomId: id }))
  }
}

const TEXTS = { name: 40, host: 40, title: 120, episode: 80, key: 200, signature: 200, mark: 60 }
const MAX_PEOPLE = 100

/** @returns only what a listing has, as anyone could send anything else, or null when it isn't one. */
export function parseListing(text) {
  let sent
  try {
    sent = JSON.parse(text)
  } catch {
    return null
  }
  if (typeof sent?.name !== 'string' || typeof sent.host !== 'string') return null
  const listing = { needsPassword: sent.needsPassword === true }
  for (const [field, length] of Object.entries(TEXTS)) {
    if (typeof sent[field] === 'string') listing[field] = sent[field].slice(0, length)
  }
  if (Number.isSafeInteger(sent.at)) listing.at = sent.at
  for (const field of ['people', 'places']) {
    const count = Number.isInteger(sent[field]) ? sent[field] : 1
    listing[field] = Math.min(MAX_PEOPLE, Math.max(1, count))
  }
  return listing
}
