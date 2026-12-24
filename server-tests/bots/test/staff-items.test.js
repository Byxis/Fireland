import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveDiamond } from '../src/bunkers.js'
import { giveItem } from '../src/items.js'
import { FIRST_HOTBAR_SLOT, joinBoth, textOf } from '../src/spectator.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const BACKPACK = 'bundle'
const GIVE_SLOT = 51
const RIGHT_BUTTON = 1

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a moderator takes one item, then the stack, and gives it back, without a word in the chat', async () => {
  const { player, spectator } = await joinBoth(server, 'Taker', 'Owner')
  await server.runAndWait('give Owner diamond 5', /Gave 5/)
  await spectator.enter()
  await spectator.see('Owner')

  await spectator.player.bot.clickWindow(FIRST_HOTBAR_SLOT, RIGHT_BUTTON, 0)
  await waitUntil(() => player.count('diamond') === 4, 'one diamond taken')
  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await waitUntil(() => player.count('diamond') === 0, 'every diamond taken')
  await waitUntil(() => diamondsOf(spectator.player) === 5, 'the diamonds of the moderator')
  await assert.rejects(player.waitForMessage(/Taker/, 1000))

  await spectator.player.openMenu(() => spectator.player.click(GIVE_SLOT))
  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await waitUntil(() => player.count('diamond') === 5, 'the diamonds back')
  await waitUntil(() => diamondsOf(spectator.player) === 0, 'nothing left')
})

test('an open backpack closes before a moderator takes it, and keeps its content', async () => {
  const { player, spectator } = await joinBoth(server, 'Customs', 'Smuggler')
  await giveItem(server, player, BACKPACK, 'pochette')
  await giveDiamond(server, player)
  await player.openMenu(() => player.use(BACKPACK))
  await player.store('diamond')
  await spectator.enter()
  await spectator.see('Smuggler')

  await spectator.player.click(FIRST_HOTBAR_SLOT)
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
  await spectator.player.openMenu(() => spectator.player.click(GIVE_SLOT))
  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await waitUntil(() => spectator.shown(FIRST_HOTBAR_SLOT)?.name !== 'emerald', 'the emerald given')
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

async function leaveAndSee(player, spectator) {
  await player.leave()
  await server.settle()
  await spectator.enter()
  await spectator.see(player.name)
}

async function take(spectator, amount) {
  await spectator.player.click(FIRST_HOTBAR_SLOT)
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
