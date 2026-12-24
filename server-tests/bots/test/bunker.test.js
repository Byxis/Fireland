import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import {
  SAFE_PLACE, askUpgrade, clickFurniture, enterBunker, giveDiamond, isAt, leaveBunker, levelOfFloor,
  openFirstChest, storedDiamonds, useFurniture, writeBunkers
} from '../src/bunkers.js'
import { createFaction, fillTreasury, joinFaction } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const DANGEROUS_PLACE = { x: 60.5, y: -60, z: 5.5 }
const SKINS_SLOT = 14
const INVITE_SLOT = 16
const FIRST_CHEST = 2
const SECOND_CHEST = 3
const TROPICAL_SLOT = 1
const KITCHEN_SLOT = 13
const WORKS_LIMIT_MS = 20_000

let server

before(async () => {
  server = await TestServer.start()
  writeBunkers(['default', 'tropical'])
})
after(async () => { await server.close() })

test('a faction below the level 5 has no bunker', async () => {
  const leader = await server.join('TooSmall')
  await createFaction(server, leader, 'Souris', 4)
  await server.teleport(leader, SAFE_PLACE)

  await leader.type('/bunker', /Your faction needs the level 5/)
})

test('a member enters from a safe zone only, and comes back to the same place', async () => {
  const leader = await server.join('Digger')
  await createFaction(server, leader, 'Taupes', 5)
  await server.teleport(leader, DANGEROUS_PLACE)
  await leader.type('/bunker', /You must be in a safe zone/)

  await enterBunker(server, leader, 'Taupes')
  assert.equal(levelOfFloor(leader), 1)
  await leader.type('/bunker', /You are already in a bunker/)

  await leaveBunker(leader)
  assertIsAt(leader, SAFE_PLACE)
})

test('a player who disconnects in the bunker is back where they were', async () => {
  const leader = await server.join('Sleeper')
  await createFaction(server, leader, 'Loirs', 5)
  await enterBunker(server, leader, 'Loirs')
  await leader.leave()

  const back = await server.join('Sleeper')

  await waitUntil(() => isAt(back, SAFE_PLACE), 'Sleeper in the safe zone')
})

test('a visitor needs an invitation, touches nothing, and leaves with the host', async () => {
  const leader = await server.join('Host')
  const visitor = await server.join('Visitor')
  await createFaction(server, leader, 'Ecureuils', 5)
  await server.teleport(visitor, SAFE_PLACE)
  await enterBunker(server, leader, 'Ecureuils')
  await visitor.type('/bunker join Ecureuils', /You have no valid invitation to this bunker/)

  await useFurniture(leader, 'panel')
  await leader.openMenu(() => leader.click(INVITE_SLOT))
  const heads = leader.bot.currentWindow.slots.slice(0, 45)
  await leader.click(heads.findIndex(head => JSON.stringify(head ?? '').includes('Visitor')))
  await visitor.waitForMessage(/Host invites you into the bunker of Ecureuils/)
  leader.bot.closeWindow(leader.bot.currentWindow)
  await visitor.type('/bunker join Ecureuils', /You are in the bunker of Ecureuils/)
  await visitor.bot.waitForChunksToLoad()

  clickFurniture(visitor, 'kitchen')
  await visitor.waitForMessage(/Only the members of the faction can do it/)
  await visitor.type('/bunker', /You have no faction/)
  await leaveBunker(leader)
  await visitor.waitForMessage(/You left the bunker/)
  await waitUntil(() => isAt(visitor, SAFE_PLACE), 'Visitor in the safe zone')
  await visitor.type('/bunker join Ecureuils', /You have no valid invitation to this bunker/)
})

test('a member kicked while inside leaves at once', async () => {
  const leader = await server.join('Severe')
  const member = await server.join('Kicked')
  await createFaction(server, leader, 'Fouines', 5)
  await joinFaction(server, leader, member, 'Fouines')
  await enterBunker(server, member, 'Fouines')

  await leader.type('/faction kick Kicked', /Kicked was kicked from the faction/)

  await waitUntil(() => isAt(member, SAFE_PLACE), 'Kicked in the safe zone')
})

test('an upgrade takes the money, warns everybody, then changes the bunker', async () => {
  const leader = await server.join('Builder')
  await createFaction(server, leader, 'Castors', 5)
  await enterBunker(server, leader, 'Castors')
  await askUpgrade(leader)
  await leader.waitForMessage(/The faction does not have enough money/)
  await fillTreasury(server, leader, 15_000)

  await askUpgrade(leader)
  await leader.confirm()

  await leader.waitForMessage(/The bunker is about to change/)
  await leader.type('/faction info Castors', /Money: 0\/15000/)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'Builder in the safe zone', WORKS_LIMIT_MS)
  await enterBunker(server, leader, 'Castors')
  assert.equal(levelOfFloor(leader), 2)
})

test('two members share a chest without any double', async () => {
  const leader = await server.join('LeftHand')
  const member = await server.join('RightHand')
  await createFaction(server, leader, 'Pies', 5)
  await joinFaction(server, leader, member, 'Pies')
  await enterBunker(server, leader, 'Pies')
  await enterBunker(server, member, 'Pies')
  await giveDiamond(server, leader)
  await openFirstChest(leader)
  await openFirstChest(member)

  await leader.store('diamond')
  await waitUntil(() => storedDiamonds(member) === 1, 'the diamond seen by RightHand')
  await Promise.all([takeDiamond(leader), takeDiamond(member)])
  await server.settle()

  assert.equal(leader.count('diamond') + member.count('diamond'), 1)
  assert.equal(storedDiamonds(member), 0)
})

test('a chest above the level of the bunker stays closed', async () => {
  const leader = await server.join('Greedy')
  await createFaction(server, leader, 'Hamsters', 5)
  await enterBunker(server, leader, 'Hamsters')
  const menu = await useFurniture(leader, 'chest')

  assert.equal(menu.slots[FIRST_CHEST].name, 'chest')
  assert.equal(menu.slots[SECOND_CHEST].name, 'barrier')
})

test('a machine that is not unlocked gives nothing', async () => {
  const leader = await server.join('Hungry')
  await createFaction(server, leader, 'Loutres', 5)
  await enterBunker(server, leader, 'Loutres')

  await useFurniture(leader, 'kitchen')
  await leader.click(KITCHEN_SLOT)
  await server.settle()

  assert.equal(leader.count('cooked_beef'), 0)
})

test('a look needs its permission, then waits before the next change', async () => {
  const leader = await server.join('Decorator')
  await createFaction(server, leader, 'Paons', 5)
  await enterBunker(server, leader, 'Paons')
  await chooseTropical(leader)
  await leader.waitForMessage(/You do not own this look/)
  await server.runAndWait('lp user Decorator permission set fireland.bunker.skin.tropical true', /Set fireland|already has/)

  await chooseTropical(leader)

  await leader.waitForMessage(/The bunker has a new look: Tropical/)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'Decorator in the safe zone', WORKS_LIMIT_MS)
  await enterBunker(server, leader, 'Paons')
  await useFurniture(leader, 'panel')
  await leader.openMenu(() => leader.click(SKINS_SLOT))
  await leader.click(0)
  await leader.waitForMessage(/Time between two changes of look: 1 d/)
})

test('a disbanded faction empties its bunker, and the next one takes its place', async () => {
  const leader = await server.join('Ending')
  const member = await server.join('Inside')
  await createFaction(server, leader, 'Dodos', 5)
  await joinFaction(server, leader, member, 'Dodos')
  await enterBunker(server, member, 'Dodos')
  const place = await placeOf('Dodos')

  leader.bot.chat('/faction disband')
  await leader.confirm()

  await waitUntil(() => isAt(member, SAFE_PLACE), 'Inside in the safe zone')
  await createFaction(server, leader, 'Phenix', 5)
  await enterBunker(server, leader, 'Phenix')
  assert.equal(await placeOf('Phenix'), place)
})

test('the decoration is never doubled, and the dropped items follow the bunker until its end', async () => {
  const leader = await server.join('Furnisher')
  await createFaction(server, leader, 'Herons', 5)
  await enterBunker(server, leader, 'Herons')
  assert.deepEqual(await countDecoration(leader), [1, 1])
  await leader.leave()
  await server.save()

  await server.stop()
  await server.restart()

  const back = await server.join('Furnisher')
  await enterBunker(server, back, 'Herons')
  assert.deepEqual(await countDecoration(back), [1, 1])
  await dropDiamond(back)
  await fillTreasury(server, back, 15_000)
  await askUpgrade(back)
  await back.confirm()
  await waitUntil(() => isAt(back, SAFE_PLACE), 'Furnisher in the safe zone', WORKS_LIMIT_MS)
  await enterBunker(server, back, 'Herons')
  assert.deepEqual(await countDecoration(back), [1, 1])
  assert.equal(await countNear(back, 'item'), 1)

  back.bot.chat('/faction disband')
  await back.confirm()
  await waitUntil(() => isAt(back, SAFE_PLACE), 'Furnisher in the safe zone')
  await createFaction(server, back, 'Cygnes', 5)
  await enterBunker(server, back, 'Cygnes')
  assert.deepEqual(await countDecoration(back), [1, 1])
  assert.equal(await countNear(back, 'item'), 0)
})

test('the staff enters any bunker without an invitation', async () => {
  const leader = await server.join('Owner')
  const staff = await server.join('Inspector')
  await createFaction(server, leader, 'Hermines', 5)
  await enterBunker(server, leader, 'Hermines')
  await server.runAndWait('lp user Inspector permission set fireland.bunker.manage true', /Set fireland|already has/)
  await server.teleport(staff, DANGEROUS_PLACE)

  await staff.type('/bunker info Hermines', /Hermines: level 1, look default/)
  await staff.type('/bunker join Hermines', /You are in the bunker of Hermines/)
})

async function chooseTropical(leader) {
  await useFurniture(leader, 'panel')
  await leader.openMenu(() => leader.click(SKINS_SLOT))
  await leader.click(TROPICAL_SLOT)
}

function takeDiamond(player) {
  const window = player.bot.currentWindow
  const slot = window.slots.slice(0, window.inventoryStart).findIndex(item => item?.name === 'diamond')
  return player.bot.clickWindow(slot, 0, 1)
}

async function dropDiamond(player) {
  await server.runAndWait(`execute at ${player.name} run summon item ~4 ~ ~ {Item:{id:"diamond",count:1},PickupDelay:32767}`,
    /Summoned/)
}

async function countDecoration(player) {
  return [await countNear(player, 'armor_stand'), await countNear(player, 'item_frame')]
}

async function countNear(player, type) {
  const answer = await server.ask(`execute at ${player.name} if entity @e[type=${type},distance=..20]`, /Count: (\d+)/)
  return Number(answer?.[1] ?? 0)
}

async function placeOf(name) {
  return (await server.runAndWait(`bunker info ${name}`, /x=-?\d+ z=-?\d+/)).match(/x=-?\d+ z=-?\d+/)[0]
}

function assertIsAt(player, place) {
  assert.equal(isAt(player, place), true, `${player.name} is at ${player.position}`)
}
