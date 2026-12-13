import { test } from 'node:test'
import assert from 'node:assert/strict'
import worker from './src/index.ts'

const env = { SUPABASE_URL: 'https://storage.invalid', SUPABASE_ANON_KEY: 'test' }
const id = 'a0118000-0000-4000-8000-000000000001'
const update = data => new Request('https://worker.invalid/v1/me/appearance', {
  method: 'PUT', headers: {authorization: 'Bearer test'}, body: JSON.stringify(data)
})

test('anonymous writes rejected', async () => {
  const request = update({ hideBadge: true })
  request.headers.delete('authorization')
  assert.equal((await worker.fetch(request, env)).status, 401)
})

test('role claims never reach storage', async t => {
  const mock = t.mock.method(globalThis, 'fetch', async () => Response.json({id}))
  for (const payload of [{role:'Founder'}, {badges:['Developer']}, {hideBadge:'false'}]) {
    assert.equal((await worker.fetch(update(payload), env)).status, 400)
  }
  assert.equal(mock.mock.callCount(), 3)
})

test('hide badge preserves the existing frame and uses the authenticated ID', async t => {
  let saved
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    if (url.endsWith('/user')) return Response.json({id})
    if (options.method !== 'POST') return Response.json([{avatar_frame:'orbit'}])
    saved = JSON.parse(options.body)
    return new Response(null, {status:204})
  })
  assert.equal((await worker.fetch(update({hideBadge:true}), env)).status, 200)
  assert.equal(saved.user_id, id)
  assert.equal(saved.avatar_frame, 'orbit')
  assert.equal(saved.hide_badge, true)
})
