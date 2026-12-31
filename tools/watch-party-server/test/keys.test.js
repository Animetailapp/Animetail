import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { unstable_startWorker } from 'wrangler'

let worker
const health = (headers = {}) => worker.fetch('http://localhost/health', { headers })

before(async () => {
  const bindings = { APP_KEYS: { type: 'plain_text', value: 'new-key, old-key' } }
  worker = await unstable_startWorker({
    config: 'wrangler.jsonc',
    bindings,
    dev: { server: { port: 0 }, inspector: false },
  })
})

after(() => worker.dispose())

test('with keys, only whoever has one of them gets in', async () => {
  assert.equal((await health()).status, 401)
  assert.equal((await health({ 'x-app-key': 'another' })).status, 401)
  assert.equal((await health({ 'x-app-key': 'new-key' })).status, 200)
  assert.equal((await health({ 'x-app-key': 'old-key' })).status, 200)
})
