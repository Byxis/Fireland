import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import {
  SAFE_PLACE, askUpgrade, enterBunker, giveDiamond, isAt, leaveBunker, levelOfFloor, openFirstChest,
  repaintBunker, storedDiamonds, writeBunkers
} from '../src/bunkers.js'
import { runSql } from '../src/database.js'
import { createFaction, fillTreasury } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const WORKS_LIMIT_MS = 20_000
const ENTRY_LIMIT_MS = 500
const UNLOAD_MS = 20_000

let server

before(async () => {
  server = await TestServer.start()
  writeBunkers(['default', 'tropical'])
})
after(async () => { await server.close() })

test('a bunker already built opens at once after a restart, unless its schematic changed', async () => {
  const leader = await server.join('Clock')
  await createFaction(server, leader, 'Horloges', 5)
  await enterBunker(server, leader, 'Horloges')
  await server.stop()
  await server.restart()

  const back = await server.join('Clock')
  await server.teleport(back, SAFE_PLACE)
  const before = Date.now()
  await back.type('/bunker', /You are in the bunker of Horloges/)
  const duration = Date.now() - before
  assert.equal(duration < ENTRY_LIMIT_MS, true, `the entry took ${duration} ms`)
  await waitUntil(() => levelOfFloor(back) === 1, 'the floor of the level 1')

  await server.stop()
  repaintBunker('default', 1, 13)
  await server.restart()
  const later = await server.join('Clock')
  await enterBunker(server, later, 'Horloges')
  assert.equal(levelOfFloor(later), 13)
  writeBunkers(['default', 'tropical'])
})

test('a crash after an upgrade that is not saved gives back the old level and the old blocks', async () => {
  const leader = await server.join('CrashedWorks')
  await createFaction(server, leader, 'Blaireaux', 5)
  await enterBunker(server, leader, 'Blaireaux')
  await fillTreasury(server, leader, 15_000)
  await server.save()
  await payUpgrade(leader)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'CrashedWorks in the safe zone', WORKS_LIMIT_MS)
  await enterBunker(server, leader, 'Blaireaux')
  assert.equal(levelOfFloor(leader), 2)
  await leaveBunker(leader)
  await new Promise(resolve => setTimeout(resolve, UNLOAD_MS))

  await server.crashAndRestart()

  const back = await server.join('CrashedWorks')
  await back.type('/faction info Blaireaux', /Money: 15000\/15000/)
  await enterBunker(server, back, 'Blaireaux')
  assert.equal(levelOfFloor(back), 1)
})

test('an item stored in a chest and not saved is back in the inventory after a crash', async () => {
  const leader = await server.join('CrashedChest')
  await createFaction(server, leader, 'Martres', 5)
  await enterBunker(server, leader, 'Martres')
  await giveDiamond(server, leader)
  await server.save()
  await openFirstChest(leader)
  await leader.store('diamond')
  await server.settle()

  await server.crashAndRestart()

  const back = await server.join('CrashedChest')
  await waitUntil(() => isAt(back, SAFE_PLACE), 'CrashedChest in the safe zone')
  await enterBunker(server, back, 'Martres')
  await openFirstChest(back)
  assert.deepEqual([back.count('diamond'), storedDiamonds(back)], [1, 0])
})

test('an item stored in a chest and saved stays there after a crash, even with the chest open', async () => {
  const leader = await server.join('SavedChest')
  await createFaction(server, leader, 'Genettes', 5)
  await enterBunker(server, leader, 'Genettes')
  await giveDiamond(server, leader)
  await openFirstChest(leader)
  await leader.store('diamond')
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('SavedChest')
  await waitUntil(() => isAt(back, SAFE_PLACE), 'SavedChest in the safe zone')
  await enterBunker(server, back, 'Genettes')
  await openFirstChest(back)
  assert.deepEqual([back.count('diamond'), storedDiamonds(back)], [0, 1])
})

test('an upgrade with tokens is kept by a crash only if it was saved', async () => {
  await prepareLevelSeven([['CrashedLevel', 'Visons'], ['SavedLevel', 'Putois']])

  await payUpgradeOf('SavedLevel', 'Putois')
  await server.save()
  await payUpgradeOf('CrashedLevel', 'Visons')
  await server.crashAndRestart()

  const crashed = await server.join('CrashedLevel')
  assert.equal(await crashed.tokens(), 300)
  await crashed.type('/faction info Visons', /Money: 38000\/38000/)
  await server.runAndWait('bunker info Visons', /niveau 7/)
  const saved = await server.join('SavedLevel')
  assert.equal(await saved.tokens(), 50)
  await saved.type('/faction info Putois', /Money: 0\/38000/)
  await server.runAndWait('bunker info Putois', /niveau 8/)
})

async function prepareLevelSeven(factions) {
  for (const [player, faction] of factions) {
    const leader = await server.join(player)
    await createFaction(server, leader, faction, 8)
    await fillTreasury(server, leader, 38_000)
    await server.runAndWait(`tokens give ${player} 300`, /a maintenant/)
    await enterBunker(server, leader, faction)
  }
  await server.stop()
  runSql('UPDATE faction_bunkers SET level = 7')
  await server.restart()
}

async function payUpgradeOf(player, faction) {
  const leader = await server.join(player)
  await enterBunker(server, leader, faction)
  await payUpgrade(leader)
}

async function payUpgrade(leader) {
  await askUpgrade(leader)
  await leader.confirm()
  await leader.waitForMessage(/The bunker is about to change/)
}
