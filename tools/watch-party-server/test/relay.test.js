import assert from 'node:assert/strict'
import { randomBytes } from 'node:crypto'
import { once } from 'node:events'
import { after, afterEach, before, test } from 'node:test'
import { unstable_startWorker } from 'wrangler'
import { WebSocket } from 'ws'

const SECRET = 's'.repeat(32)
let worker
let address
let room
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

function connect(path, headers = {}) {
  const device = new WebSocket(`${address}v1/${path}`, { headers })
  device.received = []
  device.on('message', (data) => device.received.push(data.toString()))
  device.on('error', () => {})
  device.status = new Promise((resolve) => device.on('unexpected-response', (_, response) => resolve(response.statusCode)))
  device.closed = new Promise((resolve) => device.on('close', resolve))
  devices.push(device)
  return device
}

async function next(device) {
  if (device.received.length === 0) await once(device, 'message')
  return device.received.shift()
}

async function host(secret = SECRET) {
  const device = connect(`host/${room}`, { 'x-room-secret': secret })
  assert.equal(await next(device), 'ready')
  return device
}

async function newRoom() {
  room = randomBytes(16).toString('hex')
  return host()
}

async function pair(hosting) {
  const guest = connect(`join/${room}`)
  guest.on('open', () => guest.send('hello'))
  const pairing = (await next(hosting)).split(' ')[1]
  const end = connect(`accept/${room}/${pairing}`)
  assert.equal(await next(end), 'hello')
  return { guest, end, pairing }
}

const pause = (millis) => new Promise((resolve) => setTimeout(resolve, millis))

test('joins a guest with its host, also what was said before', async () => {
  const { guest, end } = await pair(await newRoom())
  end.send('welcome')
  assert.equal(await next(guest), 'welcome')
  end.close()
  assert.equal(await guest.closed, 4410)
})

test('guests are kept apart', async () => {
  const hosting = await newRoom()
  const ana = await pair(hosting)
  const luis = await pair(hosting)
  ana.end.send('for ana')
  luis.end.send('for luis')
  assert.equal(await next(luis.guest), 'for luis')
  assert.equal(await next(ana.guest), 'for ana')
})

test('a pairing works once', async () => {
  const { pairing } = await pair(await newRoom())
  assert.equal(await connect(`accept/${room}/${pairing}`).status, 404)
})

test('nobody else can take the place of the host', async () => {
  const hosting = await newRoom()
  assert.equal(await connect(`host/${room}`, { 'x-room-secret': 'x'.repeat(32) }).status, 403)
  const { guest, end } = await pair(hosting)
  hosting.close()
  await hosting.closed
  assert.equal(await connect(`host/${room}`, { 'x-room-secret': 'x'.repeat(32) }).status, 403)
  await host()
  end.send('still here')
  assert.equal(await next(guest), 'still here')
})

test('a room goes on after sleeping', async () => {
  const { guest, end } = await pair(await newRoom())
  // Rooms sleep after about 10 seconds of silence.
  await pause(14_000)
  guest.send('are you there?')
  assert.equal(await next(end), 'are you there?')
  end.send('yes')
  assert.equal(await next(guest), 'yes')
})

test('a guest the host does not answer is let go', async () => {
  await newRoom()
  assert.equal(await connect(`join/${room}`).closed, 4408)
})

test('whoever sends too much is cut', async () => {
  const { guest, end } = await pair(await newRoom())
  for (let i = 0; i < 700; i++) guest.send('flood')
  assert.equal(await guest.closed, 4413)
  assert.equal(await end.closed, 4410)
})

test('sleeping does not let a guest send more', async () => {
  const { guest } = await pair(await newRoom())
  for (let i = 0; i < 580; i++) guest.send('flood')
  await pause(14_000)
  assert.equal(guest.readyState, WebSocket.OPEN)
  for (let i = 0; i < 100; i++) guest.send('flood')
  assert.equal(await guest.closed, 4413)
})

test('what is not valid never reaches a room', async () => {
  room = randomBytes(16).toString('hex')
  assert.equal(await connect(`join/${room}`).status, 404)
  assert.equal(await connect('join/short').status, 400)
  assert.equal(await connect(`host/${room}`).status, 400)
  assert.equal(await connect(`join/${room}`, { origin: 'https://example.com' }).status, 400)
})
