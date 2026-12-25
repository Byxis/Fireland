import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const HEARTBEAT = 'entity.player.heartbeat'
const LOW_HEALTH = 7
const NORMAL_WARNING = 5

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('under 7 health, the heart beats and the edge of the screen is red until the player is healed', async () => {
  const player = await server.join('Wounded')
  const warnings = []
  player.bot._client.on('world_border_warning_reach', ({ warningBlocks }) => warnings.push(warningBlocks))
  await server.settle()
  assert.equal(player.hasHeard(HEARTBEAT), false)
  assert.deepEqual(warnings.filter(isRed), [])

  await server.runAndWait('damage Wounded 15', /Applied 15/)

  await waitUntil(() => player.bot.health < LOW_HEALTH, 'a low health')
  await waitUntil(() => player.hasHeard(HEARTBEAT), 'the heart')
  await waitUntil(() => warnings.some(isRed), 'a red edge')

  await server.runAndWait('effect give Wounded minecraft:instant_health 1 5', /Applied effect/)

  await waitUntil(() => player.bot.health > LOW_HEALTH, 'a player healed')
  await waitUntil(() => !isRed(warnings.at(-1)), 'a normal edge')
})

test('a right click on a player shows their health', async () => {
  const reader = await server.join('Reader')
  const target = await server.join('Target')
  await server.teleport(target, { x: 41.5, y: -60, z: 40.5 })
  await server.teleport(reader, { x: 40.5, y: -60, z: 40.5 })
  const entity = await waitUntil(() => reader.bot.players.Target?.entity, 'the target in sight')

  reader.bot.activateEntity(entity)

  await reader.waitForMessage(/Target: 20❤/)
})

function isRed(warning) {
  return warning > NORMAL_WARNING
}
