import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'
import { once } from 'node:events'
import { after, afterEach, before, test } from 'node:test'
import { unstable_startWorker } from 'wrangler'
import { WebSocket } from 'ws'

const LISTING = { name: 'Friday', host: 'Ana', title: 'Frieren', episode: 'Episode 3', people: 2, places: 8, needsPassword: true, at: 1_798_000_000_000, mark: 'q83vEjRWeJCrze8SNFZ4kA==' }
let worker
let address
let devices = []

before(async () => {
  worker = await unstable_startWorker({ config: 'wrangler.jsonc', dev: { server: { port: 0 }, inspector: false } })
  address = (await worker.url).href.replace(/^http/, 'ws')
})

after(() => worker.dispose())

afterEach(() => {
  devices.forEach((device) => device.terminate())
  devices = []
})

async function openRoom(roomId = randomBytes(16).toString('hex')) {
  const host = new WebSocket(`${address}v1/host/${roomId}`, { headers: { 'x-room-secret': 's'.repeat(32) } })
  devices.push(host)
  await once(host, 'message')
  return { host, roomId }
}

const askRooms = (init) => worker.fetch('http://localhost/v1/rooms', init)
const pause = (millis) => new Promise((resolve) => setTimeout(resolve, millis))

async function find(roomId) {
  const { rooms } = await (await askRooms()).json()
  return rooms.find((room) => room.roomId === roomId)
}

/** What the host sends takes a moment to reach the list. */
async function until(roomId, isExpected) {
  for (let i = 0; i < 40; i++) {
    const room = await find(roomId)
    if (isExpected(room)) return room
    await pause(50)
  }
  assert.fail('The list never got there')
}

const isListed = (room) => room !== undefined
const isHidden = (room) => room === undefined

test('a room is only listed when its host wants, and until it hides it', async () => {
  const { host, roomId } = await openRoom()
  await pause(300)
  assert.equal(await find(roomId), undefined)
  host.send(`list ${JSON.stringify(LISTING)}`)
  assert.deepEqual(await until(roomId, isListed), { ...LISTING, roomId })
  host.send(`list ${JSON.stringify({ ...LISTING, episode: 'Episode 4' })}`)
  await until(roomId, (room) => room?.episode === 'Episode 4')
  host.send('list')
  await until(roomId, isHidden)
})

test('a room is no longer listed once its host leaves', async () => {
  const { host, roomId } = await openRoom()
  host.send(`list ${JSON.stringify(LISTING)}`)
  await until(roomId, isListed)
  host.close()
  await until(roomId, isHidden)
})

test('a host that comes back keeps its room listed', async () => {
  const { host, roomId } = await openRoom()
  host.send(`list ${JSON.stringify(LISTING)}`)
  await until(roomId, isListed)
  const { host: returned } = await openRoom(roomId)
  returned.send(`list ${JSON.stringify(LISTING)}`)
  await pause(500)
  assert.ok(await find(roomId))
  returned.close()
  await until(roomId, isHidden)
})

test('a room hidden while its host was coming back is not listed', async () => {
  const { host, roomId } = await openRoom()
  host.send(`list ${JSON.stringify(LISTING)}`)
  await until(roomId, isListed)
  const { host: returned } = await openRoom(roomId)
  returned.send('list')
  await until(roomId, isHidden)
})

test('only what a listing has is kept', async () => {
  const { host, roomId } = await openRoom()
  const sent = { ...LISTING, name: 'x'.repeat(500), people: -4, places: 1e9, roomId: 'another', link: 'https://example.com' }
  host.send(`list ${JSON.stringify(sent)}`)
  const room = await until(roomId, isListed)
  assert.deepEqual(room, { ...LISTING, name: 'x'.repeat(40), people: 1, places: 100, roomId })
})

test('what is not a listing hides the room', async () => {
  const { host, roomId } = await openRoom()
  for (const wrong of ['{', '[]', 'null', '{"name":1}']) {
    host.send(`list ${JSON.stringify(LISTING)}`)
    await until(roomId, isListed)
    host.send(`list ${wrong}`)
    await until(roomId, isHidden)
  }
})

test('web pages can not read the list', async () => {
  assert.equal((await askRooms({ headers: { origin: 'https://example.com' } })).status, 400)
  assert.equal((await askRooms({ method: 'POST' })).status, 400)
})
