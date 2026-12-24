import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { reachLevelTen } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const ARRIVAL = { x: 120.5, y: -60, z: 5.5 }
const FIRST_JOIN = { x: 0.5, y: -60, z: 0.5 }
const NEUTRAL_BASE = { x: 240.5, y: -60, z: 0.5 }
const OUTSIDE = { x: 80.5, y: -60, z: 5.5 }
const FULL_HEALTH = 20
const PROTECTION_MS = 5_500

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a new player arrives at the first place with a compass, once', async () => {
  const player = await server.join('Newcomer')

  await waitUntil(() => isAt(player, FIRST_JOIN), 'Newcomer at the first place')
  await waitUntil(() => player.count('compass') === 1, 'one compass')

  await server.teleport(player, OUTSIDE)
  await player.leave()
  await server.settle()
  const back = await server.join('Newcomer')
  assert.equal(isAt(back, OUTSIDE), true, `Newcomer is at ${back.position}`)
  assert.equal(back.count('compass'), 1)
})

test('a player who never saw a safe zone comes back to life in the neutral base', async () => {
  const player = await server.join('Lost')
  await server.teleport(player, OUTSIDE)

  await die(player)

  await waitUntil(() => isAt(player, NEUTRAL_BASE), () => `Lost in the neutral base, not at ${player.position}`)
})

test('a player comes back to life in the last safe zone they visited', async () => {
  const player = await server.join('Visitor')
  await visitSafeZone(player)

  await die(player)

  await waitUntil(() => isAt(player, ARRIVAL), () => `Visitor in the safe zone, not at ${player.position}`)
})

test('nobody is hurt in a safe zone, nor just after leaving it', async () => {
  const [attacker, victim] = await fighters('Bandit', 'Sheltered')

  await server.teleport(attacker, { x: 120.5, y: -60, z: 5.5 })
  await server.teleport(victim, { x: 122.5, y: -60, z: 5.5 })
  await attacker.hit(victim)
  assert.equal(victim.health, FULL_HEALTH)

  await server.teleport(attacker, OUTSIDE)
  await server.teleport(victim, { x: OUTSIDE.x + 2, y: OUTSIDE.y, z: OUTSIDE.z })
  await attacker.hit(victim)
  assert.equal(victim.health, FULL_HEALTH)

  await new Promise(resolve => setTimeout(resolve, PROTECTION_MS))
  await attacker.hit(victim)
  await waitUntil(() => victim.health < FULL_HEALTH, 'a wound outside')
})

test('the staff sends a player to a safe zone', async () => {
  const player = await server.join('Sent')

  await server.runAndWait('safezone send Sent', /Sent/)

  await waitUntil(() => isAt(player, ARRIVAL), () => `Sent in the safe zone, not at ${player.position}`)
})

test('a crash forgets a safe zone visited after the save', async () => {
  const player = await server.join('CrashedVisit')
  await server.teleport(player, OUTSIDE)
  await server.save()
  await visitSafeZone(player)

  await server.crashAndRestart()

  const back = await server.join('CrashedVisit')
  assert.equal(isAt(back, OUTSIDE), true, `CrashedVisit is at ${back.position}`)
  await die(back)
  await waitUntil(() => isAt(back, NEUTRAL_BASE), () => `CrashedVisit in the base, not at ${back.position}`)
})

test('a crash before the first save welcomes a new player again, with a single compass', async () => {
  await server.join('CrashedStart')
  await server.settle()

  await server.crashAndRestart()

  const back = await server.join('CrashedStart')
  await waitUntil(() => isAt(back, FIRST_JOIN), 'CrashedStart at the first place')
  await server.settle()
  assert.equal(back.count('compass'), 1)
})

async function visitSafeZone(player) {
  await server.teleport(player, ARRIVAL)
  await player.bot.waitForTicks(40)
  await server.teleport(player, OUTSIDE)
}

async function die(player) {
  await server.runAndWait(`kill ${player.name}`, new RegExp(`Killed ${player.name}`))
  await player.bot.waitForTicks(20)
  player.bot.respawn()
}

async function fighters(...names) {
  const players = []
  for (const name of names) {
    const player = await server.join(name)
    await reachLevelTen(server, player)
    players.push(player)
  }
  return players
}

function isAt(player, place) {
  return Math.hypot(player.position.x - place.x, player.position.y - place.y, player.position.z - place.z) < 1
}
