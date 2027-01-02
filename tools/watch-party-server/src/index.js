export { Directory } from './directory.js'
export { Room } from './room.js'

const PATH = /^\/v1\/(host|join|accept)\/([0-9a-f]{32})(?:\/([0-9a-f]{32}))?$/

/**
 * The keys are optional, separated by commas, so an old one can go on working until everybody updates. Whoever takes
 * the app apart can find its key: it keeps others away, but the limits are what protects the server.
 */
function hasKey(request, env) {
  const keys = env.APP_KEYS?.split(',').map((key) => key.trim()).filter(Boolean) ?? []
  return keys.length === 0 || keys.includes(request.headers.get('X-App-Key'))
}

/** Browsers always say where they come from, and the app isn't one. */
const isApp = (request) => !request.headers.has('Origin')

async function isWithinLimit(request, env) {
  const { success } = await env.CONNECTIONS.limit({ key: request.headers.get('CF-Connecting-IP') ?? 'local' })
  return success
}

async function listRooms(request, env) {
  if (request.method !== 'GET' || !isApp(request)) return new Response(null, { status: 400 })
  if (!(await isWithinLimit(request, env))) return new Response(null, { status: 429 })
  return Response.json({ rooms: await env.DIRECTORY.getByName('rooms').list() })
}

export default {
  /** Whatever isn't valid ends here, so it never wakes a room. */
  async fetch(request, env) {
    if (!hasKey(request, env)) return new Response(null, { status: 401 })
    const { pathname } = new URL(request.url)
    if (pathname === '/health') return new Response('ok')
    if (pathname === '/v1/rooms') return listRooms(request, env)
    const [, role, roomId, pairing] = PATH.exec(pathname) ?? []
    const secret = request.headers.get('X-Room-Secret')
    const isValid = role === 'accept' ? pairing : role && !pairing && (role === 'join' || secret?.length >= 32)
    if (!isValid || !isApp(request) || request.headers.get('Upgrade') !== 'websocket') return new Response(null, { status: 400 })
    if (!(await isWithinLimit(request, env))) return new Response(null, { status: 429 })
    return env.ROOMS.getByName(roomId).fetch(request)
  },
}
