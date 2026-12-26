import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { reachLevelTen } from '../src/factions.js'
import { giveItem } from '../src/items.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const FULL_HEALTH = 20
const LOOT = 'diamond'
const FIGHT_END_MS = 40_000
const FIREARM = 'iron_hoe'
const HOTBAR = 36
const LEFT_HAND = 45
const BLOCKS = 32 * 64
const FILLER = 'dirt'
const SETTLE_TICKS = 10

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a player below the level 10 can neither attack nor be attacked', async () => {
  const beginner = await server.join('Beginner')
  const veteran = await server.join('Veteran')
  await reachLevelTen(server, veteran)
  await bringTogether(beginner, veteran)

  await beginner.hit(veteran)
  await beginner.waitForMessage(/Your level is too low to attack a player/)
  await veteran.hit(beginner)
  await veteran.waitForMessage(/The level of this player is too low/)

  assert.equal(beginner.health, FULL_HEALTH)
  assert.equal(veteran.health, FULL_HEALTH)
})

test('a hit puts both players in combat, until the end of the delay', async () => {
  const [attacker, victim] = await fighters('Attacker', 'Victim')

  await attacker.hit(victim)

  await attacker.waitForMessage(/You are in combat for (30|29) s/)
  await victim.waitForMessage(/You are in combat for (30|29) s/)
  await waitUntil(() => victim.health < FULL_HEALTH, 'a wound')
  await victim.waitForMessage(/You are no longer in combat/, FIGHT_END_MS)
  await victim.leave()
  await server.settle()
  const back = await server.join('Victim')
  assert.notEqual(back.health, 0)
})

test('leaving in combat kills, drops the items once, and is announced', async () => {
  const [attacker, coward] = await fighters('Winner', 'Coward')
  await server.runAndWait(`give Coward ${LOOT} 5`, /Gave 5/)
  await attacker.hit(coward)
  await coward.waitForMessage(/You are in combat/)

  await coward.leave()

  await attacker.waitForMessage(/Coward died by leaving the server during a combat/)
  assert.equal(await countDropped(), 5)
  const back = await server.join('Coward')
  await server.settle()
  assert.equal(back.count(LOOT), 0)
})

test('a crash after a flight neither loses nor doubles the items', async () => {
  const [attacker, coward] = await fighters('Robber', 'CrashedFlight')
  await server.runAndWait(`give CrashedFlight ${LOOT} 5`, /Gave 5/)
  await server.save()
  await attacker.hit(coward)
  await coward.waitForMessage(/You are in combat/)
  await coward.leave()
  await attacker.waitForMessage(/CrashedFlight died/)
  await server.settle()

  await server.crashAndRestart()

  const back = await server.join('CrashedFlight')
  await server.settle()
  const dropped = await countDropped()
  assert.equal(back.count(LOOT) + dropped, 5)
})

test('a fourth firearm goes from the hotbar to the inventory, however it came', async () => {
  const player = await server.join('Armed')
  await giveItem(server, player, FIREARM, 'Glock17', 3)
  await waitUntil(() => player.count(FIREARM) === 3, 'three firearms')
  assert.equal(readyFirearms(player), 3)

  await giveItem(server, player, FIREARM, 'Glock17')
  await player.waitForMessage(/You can only have 3 firearms ready to shoot/)
  await waitUntil(() => player.count(FIREARM) === 4 && readyFirearms(player) === 3, 'the fourth one put away')

  const stored = player.bot.inventory.items().find(item => item.name === FIREARM && item.slot < HOTBAR).slot
  await player.bot.moveSlotItem(stored, LEFT_HAND)
  await player.bot.waitForTicks(SETTLE_TICKS)
  assert.equal(readyFirearms(player), 3)
  assert.equal(player.count(FIREARM), 4)
})

test('with a full inventory, a fourth firearm takes the place of another item', async () => {
  const player = await server.join('Loaded')
  await giveItem(server, player, FIREARM, 'Glock17', 3)
  await server.runAndWait(`give Loaded ${FILLER} ${BLOCKS + 64}`, /Gave/)
  await server.runAndWait('item replace entity Loaded hotbar.8 with air', /Replaced/)
  await waitUntil(() => player.count(FILLER) === BLOCKS, 'the blocks')

  await giveItem(server, player, FIREARM, 'Glock17')

  await player.waitForMessage(/You can only have 3 firearms ready to shoot/)
  await waitUntil(() => player.count(FIREARM) === 4 && readyFirearms(player) === 3, 'the exchange')
  assert.equal(player.count(FILLER), BLOCKS)
})

test('a crash after the exchange neither loses nor doubles a firearm', async () => {
  const player = await server.join('CrashedArms')
  await giveItem(server, player, FIREARM, 'Glock17', 3)
  await server.save()
  await giveItem(server, player, FIREARM, 'Glock17')
  await player.waitForMessage(/You can only have 3 firearms ready to shoot/)
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('CrashedArms')
  await waitUntil(() => back.count(FIREARM) === 4, 'the four firearms')
  assert.equal(readyFirearms(back), 3)
})

function readyFirearms(player) {
  return player.bot.inventory.slots.filter((item, slot) => slot >= HOTBAR && slot <= LEFT_HAND && item?.name === FIREARM).length
}

async function fighters(attackerName, victimName) {
  const attacker = await server.join(attackerName)
  const victim = await server.join(victimName)
  await reachLevelTen(server, attacker)
  await reachLevelTen(server, victim)
  await bringTogether(attacker, victim)
  return [attacker, victim]
}

async function bringTogether(first, second) {
  await server.teleport(first, { x: 60.5, y: -60, z: 60.5 })
  await server.teleport(second, { x: 62.5, y: -60, z: 60.5 })
}

async function countDropped() {
  await server.runAndWait('forceload add 60 60', /force loaded|No chunks/)
  await server.settle()
  const answer = await server.ask(
    'execute positioned 61 -60 60 run data get entity @e[type=item,distance=..20,limit=1] Item.count', /entity data: (\d+)/)
  return Number(answer?.[1] ?? 0)
}
