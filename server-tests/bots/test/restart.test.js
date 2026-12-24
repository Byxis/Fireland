import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const RESTART_LIMIT_MS = 75_000

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a planned restart can be cancelled, then saves and stops the server', async () => {
  const player = await server.join('Patient')
  server.run('frestart 5')
  await player.waitForMessage(/The server restarts in/)
  server.run('frestart stop')
  await player.waitForMessage(/The planned restart is cancelled/)
  await server.runAndWait('give Patient diamond', /Gave 1/)

  server.run('frestart 1')
  await waitUntil(() => player.error, 'the kick', RESTART_LIMIT_MS)
  assert.match(player.error.message, /The server is restarting/)
  await server.waitForCrash()
  await server.restart()

  const back = await server.join('Patient')
  assert.equal(back.count('diamond'), 1)
})
