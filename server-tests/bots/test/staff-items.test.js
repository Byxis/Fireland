import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveDiamond } from '../src/bunkers.js'
import { giveItem } from '../src/items.js'
import { FIRST_HOTBAR_SLOT, joinBoth, textOf } from '../src/spectator.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const BACKPACK = 'bundle'
const RIGHT_BUTTON = 1
const CHOSEN_SLOT = 64
const HELMET_SLOT = 36
const CHESTPLATE_SLOT = 37

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a moderator moves the items of a player with the clicks of a chest, without a word in the chat', async () => {
  const { player, spectator } = await joinBoth(server, 'Taker', 'Owner')
  await server.runAndWait('give Owner diamond 5', /Gave 5/)
  await spectator.enter()
  await spectator.see('Owner')

  await spectator.player.bot.clickWindow(FIRST_HOTBAR_SLOT, RIGHT_BUTTON, 0)
  await waitUntil(() => player.count('diamond') === 2, 'the half of the diamonds on the cursor')
  await spectator.player.click(CHOSEN_SLOT)
  await waitUntil(() => diamondsOf(spectator.player) === 3, 'the half in the chosen slot')
  await server.runAndWait('clear Taker diamond 0', /Found 3 matching/)
  await spectator.send(FIRST_HOTBAR_SLOT)
  await waitUntil(() => player.count('diamond') === 0, 'every diamond taken')
  await waitUntil(() => diamondsOf(spectator.player) === 5, 'the diamonds of the moderator')
  await assert.rejects(player.waitForMessage(/Taker/, 1000))
  assert.equal(spectator.shown(CHOSEN_SLOT).count, 5)

  await spectator.give('diamond')
  await waitUntil(() => player.count('diamond') === 5, 'the diamonds back')
  await waitUntil(() => diamondsOf(spectator.player) === 0, 'nothing left')
})

test('a moderator puts a piece of armor on a player, in its own slot only', async () => {
  const { spectator } = await joinBoth(server, 'Squire', 'Knight')
  await server.runAndWait('give Knight iron_helmet', /Gave 1/)
  await spectator.enter()
  await spectator.see('Knight')

  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await spectator.player.click(CHESTPLATE_SLOT)
  await server.settle()
  await server.runAndWait('execute if items entity Knight armor.chest iron_helmet', /Test failed/)
  await spectator.player.click(HELMET_SLOT)
  await server.settle()

  await server.runAndWait('execute if items entity Knight armor.head iron_helmet', /Test passed/)
})

test('an open backpack closes before a moderator takes it, and keeps its content', async () => {
  const { player, spectator } = await joinBoth(server, 'Customs', 'Smuggler')
  await giveItem(server, player, BACKPACK, 'pochette')
  await giveDiamond(server, player)
  await player.openMenu(() => player.use(BACKPACK))
  await player.store('diamond')
  await spectator.enter()
  await spectator.see('Smuggler')

  await spectator.send(FIRST_HOTBAR_SLOT)
  await waitUntil(() => player.count(BACKPACK) === 0, 'the backpack taken')
  await waitUntil(() => !player.bot.currentWindow, 'a closed backpack')
  await server.runAndWait('clear Smuggler diamond 0', /No items were found on player Smuggler/)

  spectator.player.closeMenu()
  await spectator.player.type('/mod off', /Staff mode over/)
  await waitUntil(() => spectator.player.bot.game.gameMode === 'survival', 'the moderator in the game')
  await spectator.player.openMenu(() => spectator.player.use(BACKPACK))
  assert.ok(spectator.player.slotOf('diamond') >= 0)
})

test('a player who is away finds the changes when they come back', async () => {
  const { player, spectator } = await joinBoth(server, 'Clerk', 'Absent')
  await server.runAndWait('give Absent diamond[custom_name="Star"] 3', /Gave 3/)
  await server.runAndWait('give Clerk emerald[custom_name="Gift"]', /Gave 1/)
  await leaveAndSee(player, spectator)

  await take(spectator, 3)
  await spectator.give('emerald')
  await waitUntil(() => spectator.shown(FIRST_HOTBAR_SLOT)?.name === 'emerald', 'the emerald given')
  await spectator.see('Absent')
  assert.match(textOf(spectator.shown(FIRST_HOTBAR_SLOT)), /Gift/)

  const back = await server.join('Absent')
  assert.equal(back.count('diamond'), 0)
  assert.equal(back.count('emerald'), 1)
  await spectator.player.waitForMessage(/This player has just connected/)
})

test('a crash before the save undoes both sides of a change', async () => {
  const { player, spectator } = await joinBoth(server, 'EarlyClerk', 'EarlyAbsent')
  await giveDiamond(server, player)
  await leaveAndSee(player, spectator)
  await take(spectator, 1)

  await server.crashAndRestart()

  await assertDiamonds('EarlyClerk', 0)
  await assertDiamonds('EarlyAbsent', 1)
})

test('a crash after the save keeps both sides of a change', async () => {
  const { player, spectator } = await joinBoth(server, 'LateClerk', 'LateAbsent')
  await giveDiamond(server, player)
  await leaveAndSee(player, spectator)
  await take(spectator, 1)
  await server.save()

  await server.crashAndRestart()

  await assertDiamonds('LateClerk', 1)
  await assertDiamonds('LateAbsent', 0)
})

test('a crash just after the connection of the player applies the change again', async () => {
  const { player, spectator } = await joinBoth(server, 'LastClerk', 'LastAbsent')
  await giveDiamond(server, player)
  await leaveAndSee(player, spectator)
  await take(spectator, 1)
  await server.save()
  assert.equal((await server.join('LastAbsent')).count('diamond'), 0)

  await server.crashAndRestart()

  await assertDiamonds('LastAbsent', 0)
  await assertDiamonds('LastAbsent', 0)
  await assertDiamonds('LastClerk', 1)
})

test('a save with an item on the cursor keeps it in one place after a crash', async () => {
  const { player, spectator } = await joinBoth(server, 'HeldClerk', 'HeldOwner')
  await giveDiamond(server, player)
  await spectator.enter()
  await hold(player, spectator)
  await server.save()
  assert.equal(spectator.player.bot.currentWindow.selectedItem?.name, 'diamond')

  await server.crashAndRestart()

  await assertDiamonds('HeldClerk', 1)
  await assertDiamonds('HeldOwner', 0)
})

test('a save with an item of an absent player on the cursor keeps it in one place after a crash', async () => {
  const { player, spectator } = await joinBoth(server, 'FarClerk', 'FarOwner')
  await giveDiamond(server, player)
  await leaveAndSee(player, spectator)
  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await server.settle()
  await server.save()

  await server.crashAndRestart()

  await assertDiamonds('FarClerk', 1)
  await assertDiamonds('FarOwner', 0)
})

test('a moderator who disconnects with an item on the cursor keeps it', async () => {
  const { player, spectator } = await joinBoth(server, 'GoneClerk', 'GoneOwner')
  await giveDiamond(server, player)
  await spectator.enter()
  await hold(player, spectator)

  await spectator.player.leave()

  await assertDiamonds('GoneClerk', 1)
  assert.equal(player.count('diamond'), 0)
})

async function hold(player, spectator) {
  await spectator.see(player.name)
  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await waitUntil(() => player.count('diamond') === 0, 'the diamond on the cursor')
}

async function leaveAndSee(player, spectator) {
  await player.leave()
  await server.settle()
  await spectator.enter()
  await spectator.see(player.name)
}

async function take(spectator, amount) {
  await spectator.send(FIRST_HOTBAR_SLOT)
  await waitUntil(() => diamondsOf(spectator.player) === amount, `${amount} diamonds taken`)
}

function diamondsOf(player) {
  const window = player.bot.currentWindow
  return window.slots.slice(window.inventoryStart).filter(slot => slot?.name === 'diamond')
    .reduce((sum, slot) => sum + slot.count, 0)
}

async function assertDiamonds(name, amount) {
  const player = await server.join(name)
  assert.equal(player.count('diamond'), amount, `the diamonds of ${name}`)
  await player.leave()
}
