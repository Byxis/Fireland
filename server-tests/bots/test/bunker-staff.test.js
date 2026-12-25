import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { SAFE_PLACE, enterBunker, isAt, leaveBunker, levelOfFloor, useFurniture, writeBunkers } from '../src/bunkers.js'
import { runSql } from '../src/database.js'
import { createFaction, joinFaction } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const KITCHEN_SLOT = 13
const STEAKS = 32
const WORKS_LIMIT_MS = 20_000

let server

before(async () => {
  server = await TestServer.start()
  writeBunkers()
})
after(async () => { await server.close() })

test('the staff changes the level for free, and the members leave during the works', async () => {
  const leader = await server.join('Lucky')
  await createFaction(server, leader, 'Lynx', 5)
  await server.runAndWait('bunker level set 2 Lynx', /Cette faction n'a pas encore de bunker/)
  await enterBunker(server, leader, 'Lynx')

  await server.runAndWait('bunker level set 2 Lynx', /Le bunker de Lynx passe au niveau 2/)
  await server.runAndWait('bunker level add 1 Lynx', /Le bunker est en travaux/)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'Lucky in the safe zone', WORKS_LIMIT_MS)
  await enterBunker(server, leader, 'Lynx')
  assert.equal(levelOfFloor(leader), 2)

  await server.runAndWait('bunker level add 12 Lynx', /Ce niveau n'existe pas/)
  await server.runAndWait('bunker level add 1 Lynx', /Le bunker de Lynx passe au niveau 3/)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'Lucky in the safe zone', WORKS_LIMIT_MS)
  await enterBunker(server, leader, 'Lynx')
  assert.equal(levelOfFloor(leader), 3)
  await leader.type('/faction info Lynx', /Money: 0\/15000/)
})

test('the staff invites a visitor for one visit, who stays when the members leave', async () => {
  const leader = await server.join('Keeper')
  const member = await server.join('Helper')
  const visitor = await server.join('Tourist')
  await createFaction(server, leader, 'Marmottes', 5)
  await joinFaction(server, leader, member, 'Marmottes')
  await enterBunker(server, leader, 'Marmottes')
  await server.teleport(visitor, SAFE_PLACE)
  await server.runAndWait('bunker invite Helper Marmottes', /Ce joueur est dans la faction/)

  await server.runAndWait('bunker invite Tourist Marmottes', /peut entrer une fois dans le bunker de Marmottes/)
  await visitor.waitForMessage(/The staff invites you into the bunker of Marmottes/)
  await visitor.type('/bunker join Marmottes', /You are in the bunker of Marmottes/)
  await visitor.bot.waitForChunksToLoad()
  await leaveBunker(leader)
  await server.settle()
  assert.equal(levelOfFloor(visitor), 1)

  await leaveBunker(visitor)
  await visitor.type('/bunker join Marmottes', /You have no valid invitation to this bunker/)
})

test('the staff uses the machines, and a crash gives back only what was not saved', async () => {
  await prepareKitchens([['CrashedCook', 'Mulots'], ['SavedCook', 'Musaraignes']])
  const staff = await server.join('Taster')
  await server.runAndWait('lp user Taster permission set fireland.bunker.manage true', /Set fireland|already has/)

  await takeSteaks(staff, 'Musaraignes')
  await server.save()
  await takeSteaks(staff, 'Mulots')
  assert.equal(staff.count('cooked_beef'), 2 * STEAKS)
  await server.crashAndRestart()

  const back = await server.join('Taster')
  await waitUntil(() => back.count('cooked_beef') === STEAKS, 'the saved steaks')
  await openKitchen(back, 'Musaraignes')
  await back.click(KITCHEN_SLOT)
  await back.waitForMessage(/There is nothing to take for now/)
  await leaveBunker(back)
  await takeSteaks(back, 'Mulots')
  assert.equal(back.count('cooked_beef'), 2 * STEAKS)
})

async function prepareKitchens(factions) {
  for (const [player, faction] of factions) {
    const leader = await server.join(player)
    await createFaction(server, leader, faction, 5)
    await enterBunker(server, leader, faction)
    await server.runAndWait(`bunker level set 2 ${faction}`, /passe au niveau 2/)
    await waitUntil(() => isAt(leader, SAFE_PLACE), `${player} in the safe zone`, WORKS_LIMIT_MS)
    await enterBunker(server, leader, faction)
  }
  await server.stop()
  runSql('UPDATE faction_bunker_stocks SET since = since - INTERVAL 2 DAY')
  await server.restart()
}

async function takeSteaks(player, faction) {
  await openKitchen(player, faction)
  await player.click(KITCHEN_SLOT)
  await player.waitForMessage(new RegExp(`You took ${STEAKS}`))
  await leaveBunker(player)
}

async function openKitchen(player, faction) {
  await server.teleport(player, SAFE_PLACE)
  await player.type(`/bunker join ${faction}`, /You are in the bunker of|is being prepared/)
  await player.waitForMessage(new RegExp(`You are in the bunker of ${faction}`))
  await waitUntil(() => levelOfFloor(player) === 2, `the floor of the bunker of ${faction}`)
  await useFurniture(player, 'kitchen')
}
