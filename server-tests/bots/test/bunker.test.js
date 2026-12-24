import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { clickFurniture, levelOfFloor, repaintBunker, useFurniture, writeBunkers } from '../src/bunkers.js'
import { runSql } from '../src/database.js'
import { createFaction, fillTreasury, joinFaction } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const SAFE_PLACE = { x: 120.5, y: -60, z: 5.5 }
const DANGEROUS_PLACE = { x: 60.5, y: -60, z: 5.5 }
const LEAVE_SLOT = 10
const UPGRADE_SLOT = 12
const SKINS_SLOT = 14
const INVITE_SLOT = 16
const FIRST_CHEST = 2
const SECOND_CHEST = 3
const TROPICAL_SLOT = 1
const KITCHEN_SLOT = 13
const WORKS_LIMIT_MS = 20_000
const ENTRY_LIMIT_MS = 500
const BUILD_LIMIT_MS = 30_000
const UNLOAD_MS = 20_000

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

  await enter(leader, 'Taupes')
  assert.equal(levelOfFloor(leader), 1)
  await leader.type('/bunker', /You are already in a bunker/)

  await leaveByPanel(leader)
  assertIsAt(leader, SAFE_PLACE)
})

test('a bunker already built opens at once after a restart, unless its schematic changed', async () => {
  const leader = await server.join('Clock')
  await createFaction(server, leader, 'Horloges', 5)
  await enter(leader, 'Horloges')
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
  await enter(later, 'Horloges')
  assert.equal(levelOfFloor(later), 13)
  writeBunkers(['default', 'tropical'])
})

test('a crash after an upgrade that is not saved gives back the old level and the old blocks', async () => {
  const leader = await server.join('CrashedWorks')
  await createFaction(server, leader, 'Blaireaux', 5)
  await enter(leader, 'Blaireaux')
  await fillTreasury(server, leader, 15_000)
  await server.save()
  await payUpgrade(leader)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'CrashedWorks in the safe zone', WORKS_LIMIT_MS)
  await enter(leader, 'Blaireaux')
  assert.equal(levelOfFloor(leader), 2)
  await leaveByPanel(leader)
  await new Promise(resolve => setTimeout(resolve, UNLOAD_MS))

  await server.crashAndRestart()

  const back = await server.join('CrashedWorks')
  await back.type('/faction info Blaireaux', /Money: 15000\/15000/)
  await enter(back, 'Blaireaux')
  assert.equal(levelOfFloor(back), 1)
})

test('a player who disconnects in the bunker is back where they were', async () => {
  const leader = await server.join('Sleeper')
  await createFaction(server, leader, 'Loirs', 5)
  await enter(leader, 'Loirs')
  await leader.leave()

  const back = await server.join('Sleeper')

  await waitUntil(() => isAt(back, SAFE_PLACE), 'Sleeper in the safe zone')
})

test('a visitor needs an invitation, touches nothing, and leaves with the host', async () => {
  const leader = await server.join('Host')
  const visitor = await server.join('Visitor')
  await createFaction(server, leader, 'Ecureuils', 5)
  await server.teleport(visitor, SAFE_PLACE)
  await enter(leader, 'Ecureuils')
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
  await leaveByPanel(leader)
  await visitor.waitForMessage(/You left the bunker/)
  await waitUntil(() => isAt(visitor, SAFE_PLACE), 'Visitor in the safe zone')
  await visitor.type('/bunker join Ecureuils', /You have no valid invitation to this bunker/)
})

test('a member kicked while inside leaves at once', async () => {
  const leader = await server.join('Severe')
  const member = await server.join('Kicked')
  await createFaction(server, leader, 'Fouines', 5)
  await joinFaction(server, leader, member, 'Fouines')
  await enter(member, 'Fouines')

  await leader.type('/faction kick Kicked', /Kicked was kicked from the faction/)

  await waitUntil(() => isAt(member, SAFE_PLACE), 'Kicked in the safe zone')
})

test('an upgrade takes the money, warns everybody, then changes the bunker', async () => {
  const leader = await server.join('Builder')
  await createFaction(server, leader, 'Castors', 5)
  await enter(leader, 'Castors')
  await askUpgrade(leader)
  await leader.waitForMessage(/The faction does not have enough money/)
  await fillTreasury(server, leader, 15_000)

  await askUpgrade(leader)
  await leader.confirm()

  await leader.waitForMessage(/The bunker is about to change/)
  await leader.type('/faction info Castors', /Money: 0\/15000/)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'Builder in the safe zone', WORKS_LIMIT_MS)
  await enter(leader, 'Castors')
  assert.equal(levelOfFloor(leader), 2)
})

test('two members share a chest without any double', async () => {
  const leader = await server.join('LeftHand')
  const member = await server.join('RightHand')
  await createFaction(server, leader, 'Pies', 5)
  await joinFaction(server, leader, member, 'Pies')
  await enter(leader, 'Pies')
  await enter(member, 'Pies')
  await giveDiamond(leader)
  await openChest(leader)
  await openChest(member)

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
  await enter(leader, 'Hamsters')
  const menu = await useFurniture(leader, 'chest')

  assert.equal(menu.slots[FIRST_CHEST].name, 'chest')
  assert.equal(menu.slots[SECOND_CHEST].name, 'barrier')
})

test('a machine that is not unlocked gives nothing', async () => {
  const leader = await server.join('Hungry')
  await createFaction(server, leader, 'Loutres', 5)
  await enter(leader, 'Loutres')

  await useFurniture(leader, 'kitchen')
  await leader.click(KITCHEN_SLOT)
  await server.settle()

  assert.equal(leader.count('cooked_beef'), 0)
})

test('a look needs its permission, then waits before the next change', async () => {
  const leader = await server.join('Decorator')
  await createFaction(server, leader, 'Paons', 5)
  await enter(leader, 'Paons')
  await chooseTropical(leader)
  await leader.waitForMessage(/You do not own this look/)
  await server.runAndWait('lp user Decorator permission set fireland.bunker.skin.tropical true', /Set fireland|already has/)

  await chooseTropical(leader)

  await leader.waitForMessage(/The bunker has a new look: Tropical/)
  await waitUntil(() => isAt(leader, SAFE_PLACE), 'Decorator in the safe zone', WORKS_LIMIT_MS)
  await enter(leader, 'Paons')
  await useFurniture(leader, 'panel')
  await leader.openMenu(() => leader.click(SKINS_SLOT))
  await leader.click(0)
  await leader.waitForMessage(/Time between two changes of look: 1 d/)
})

test('an item stored in a chest and not saved is back in the inventory after a crash', async () => {
  const leader = await server.join('CrashedChest')
  await createFaction(server, leader, 'Martres', 5)
  await enter(leader, 'Martres')
  await giveDiamond(leader)
  await server.save()
  await openChest(leader)
  await leader.store('diamond')
  await server.settle()

  await server.crashAndRestart()

  const back = await server.join('CrashedChest')
  await waitUntil(() => isAt(back, SAFE_PLACE), 'CrashedChest in the safe zone')
  await enter(back, 'Martres')
  await openChest(back)
  assert.deepEqual([back.count('diamond'), storedDiamonds(back)], [1, 0])
})

test('an item stored in a chest and saved stays there after a crash, even with the chest open', async () => {
  const leader = await server.join('SavedChest')
  await createFaction(server, leader, 'Genettes', 5)
  await enter(leader, 'Genettes')
  await giveDiamond(leader)
  await openChest(leader)
  await leader.store('diamond')
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('SavedChest')
  await waitUntil(() => isAt(back, SAFE_PLACE), 'SavedChest in the safe zone')
  await enter(back, 'Genettes')
  await openChest(back)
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

test('a disbanded faction empties its bunker, and the next one takes its place', async () => {
  const leader = await server.join('Ending')
  const member = await server.join('Inside')
  await createFaction(server, leader, 'Dodos', 5)
  await joinFaction(server, leader, member, 'Dodos')
  await enter(member, 'Dodos')
  const place = await placeOf('Dodos')

  leader.bot.chat('/faction disband')
  await leader.confirm()

  await waitUntil(() => isAt(member, SAFE_PLACE), 'Inside in the safe zone')
  await createFaction(server, leader, 'Phenix', 5)
  await enter(leader, 'Phenix')
  assert.equal(await placeOf('Phenix'), place)
})

test('the decoration is never doubled, and the dropped items follow the bunker until its end', async () => {
  const leader = await server.join('Furnisher')
  await createFaction(server, leader, 'Herons', 5)
  await enter(leader, 'Herons')
  assert.deepEqual(await countDecoration(leader), [1, 1])
  await leader.leave()
  await server.save()

  await server.stop()
  await server.restart()

  const back = await server.join('Furnisher')
  await enter(back, 'Herons')
  assert.deepEqual(await countDecoration(back), [1, 1])
  await dropDiamond(back)
  await fillTreasury(server, back, 15_000)
  await askUpgrade(back)
  await back.confirm()
  await waitUntil(() => isAt(back, SAFE_PLACE), 'Furnisher in the safe zone', WORKS_LIMIT_MS)
  await enter(back, 'Herons')
  assert.deepEqual(await countDecoration(back), [1, 1])
  assert.equal(await countNear(back, 'item'), 1)

  back.bot.chat('/faction disband')
  await back.confirm()
  await waitUntil(() => isAt(back, SAFE_PLACE), 'Furnisher in the safe zone')
  await createFaction(server, back, 'Cygnes', 5)
  await enter(back, 'Cygnes')
  assert.deepEqual(await countDecoration(back), [1, 1])
  assert.equal(await countNear(back, 'item'), 0)
})

test('the staff enters any bunker without an invitation', async () => {
  const leader = await server.join('Owner')
  const staff = await server.join('Inspector')
  await createFaction(server, leader, 'Hermines', 5)
  await enter(leader, 'Hermines')
  await server.runAndWait('lp user Inspector permission set fireland.bunker.manage true', /Set fireland|already has/)
  await server.teleport(staff, DANGEROUS_PLACE)

  await staff.type('/bunker info Hermines', /Hermines: level 1, look default/)
  await staff.type('/bunker join Hermines', /You are in the bunker of Hermines/)
})

async function enter(player, faction) {
  await server.teleport(player, SAFE_PLACE)
  await player.type('/bunker', /You are in the bunker of|is being prepared/)
  await player.waitForMessage(new RegExp(`You are in the bunker of ${faction}`), BUILD_LIMIT_MS)
  await waitUntil(() => levelOfFloor(player) > 0, () => `the floor of the bunker under ${player.name}, at ${player.position}`)
}

async function leaveByPanel(player) {
  await useFurniture(player, 'panel')
  await player.click(LEAVE_SLOT)
  await player.waitForMessage(/You left the bunker/)
  await waitUntil(() => isAt(player, SAFE_PLACE), `${player.name} in the safe zone`)
}

async function askUpgrade(leader) {
  await useFurniture(leader, 'panel')
  await leader.click(UPGRADE_SLOT)
}

async function chooseTropical(leader) {
  await useFurniture(leader, 'panel')
  await leader.openMenu(() => leader.click(SKINS_SLOT))
  await leader.click(TROPICAL_SLOT)
}

async function openChest(player) {
  await useFurniture(player, 'chest')
  await player.openMenu(() => player.click(FIRST_CHEST))
}

function storedDiamonds(player) {
  const window = player.bot.currentWindow
  return window.slots.slice(0, window.inventoryStart).filter(slot => slot?.name === 'diamond').length
}

function takeDiamond(player) {
  const window = player.bot.currentWindow
  const slot = window.slots.slice(0, window.inventoryStart).findIndex(item => item?.name === 'diamond')
  return player.bot.clickWindow(slot, 0, 1)
}

async function giveDiamond(player) {
  await server.runAndWait(`give ${player.name} diamond`, /Gave 1 \[Diamond\]/)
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

async function prepareLevelSeven(factions) {
  for (const [player, faction] of factions) {
    const leader = await server.join(player)
    await createFaction(server, leader, faction, 8)
    await fillTreasury(server, leader, 38_000)
    await server.runAndWait(`tokens give ${player} 300`, /a maintenant/)
    await enter(leader, faction)
  }
  await server.stop()
  runSql('UPDATE faction_bunkers SET level = 7')
  await server.restart()
}

async function payUpgradeOf(player, faction) {
  const leader = await server.join(player)
  await enter(leader, faction)
  await payUpgrade(leader)
}

async function payUpgrade(leader) {
  await askUpgrade(leader)
  await leader.confirm()
  await leader.waitForMessage(/The bunker is about to change/)
}

async function placeOf(name) {
  return (await server.runAndWait(`bunker info ${name}`, /x=-?\d+ z=-?\d+/)).match(/x=-?\d+ z=-?\d+/)[0]
}

function isAt(player, place) {
  return Math.hypot(player.position.x - place.x, player.position.y - place.y, player.position.z - place.z) < 1
}

function assertIsAt(player, place) {
  assert.equal(isAt(player, place), true, `${player.name} is at ${player.position}`)
}
