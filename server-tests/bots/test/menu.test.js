import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { openMainMenu } from '../src/main-menu.js'
import { TestServer } from '../src/test-server.js'

const AMOUNT = 5
const BAG_SIZE = 27
const LEFT = 0
const OUTSIDE = -999
const BOOSTERS_ICON = 'firework_rocket'
const TOKENS_ICON = 'sunflower'
const BACK_ICON = 'arrow'
/** The kinds of click of the game. */
const SIMPLE = 0
const SHIFT = 1
const NUMBER_KEY = 2
const DROP = 4
const DRAG = 5
const DOUBLE = 6

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a player sorts their inventory under a menu', async () => {
  const player = await arrive('Sorter')
  const bag = player.bot.currentWindow.inventoryStart
  const hotbar = bag + BAG_SIZE

  await click(player, hotbar, LEFT, SIMPLE)
  await click(player, bag, LEFT, SIMPLE)
  assert.equal(await slotOfDiamonds(player), 9)

  await click(player, bag, LEFT, SHIFT)
  assert.equal(await slotOfDiamonds(player), 0)

  await click(player, hotbar, 3, NUMBER_KEY)
  assert.equal(await slotOfDiamonds(player), 3)

  await click(player, hotbar + 3, LEFT, SIMPLE)
  await drag(player, [bag, bag + 1])
  assert.deepEqual([await amountIn(player, 9), await amountIn(player, 10)], [2, 2])
  await click(player, bag + 1, LEFT, SIMPLE)
  await click(player, bag + 1, LEFT, SIMPLE)
  await click(player, bag + 1, LEFT, DOUBLE)
  await click(player, bag + 5, LEFT, SIMPLE)
  assert.equal(await slotOfDiamonds(player), 14)
  assert.equal(await countOnServer(player, 'diamond'), AMOUNT)
})

test('nothing leaves a menu and nothing gets lost in it', async () => {
  const player = await arrive('Thief')
  const icon = player.slotOf(BOOSTERS_ICON)
  const hotbar = player.bot.currentWindow.inventoryStart + BAG_SIZE

  await click(player, player.slotOf(TOKENS_ICON), LEFT, SHIFT)
  await click(player, icon, LEFT, DROP)
  await click(player, icon, 0, NUMBER_KEY)
  await click(player, icon, 5, NUMBER_KEY)
  await click(player, hotbar, LEFT, SIMPLE)
  await drag(player, [icon + 1, hotbar])
  await click(player, icon + 1, LEFT, DOUBLE)
  await click(player, icon, LEFT, DOUBLE)
  await click(player, hotbar, LEFT, SIMPLE)
  await click(player, hotbar, LEFT, SHIFT)

  assert.equal(await countOnServer(player, 'diamond'), AMOUNT)
  player.closeMenu()
  assert.equal(await countOnServer(player, BOOSTERS_ICON), 0)
  assert.equal(await countOnServer(player, TOKENS_ICON), 0)
  assert.equal(await countOnServer(player, 'diamond'), AMOUNT)
  assert.equal(await isOnGround(player), false)
})

test('a double click never gathers the icons of a menu', async () => {
  const player = await arrive('Gatherer', BOOSTERS_ICON)
  const hotbar = player.bot.currentWindow.inventoryStart + BAG_SIZE

  await click(player, hotbar, LEFT, SIMPLE)
  await click(player, hotbar, LEFT, DOUBLE)

  assert.equal(await countOnServer(player, BOOSTERS_ICON), AMOUNT)
})

test('an item held during a click on a button goes back in the inventory', async () => {
  const player = await arrive('Holder')
  await click(player, player.bot.currentWindow.inventoryStart + BAG_SIZE, LEFT, SIMPLE)
  assert.equal(await slotOfDiamonds(player), undefined)

  await player.follow(BACK_ICON)

  assert.equal(await slotOfDiamonds(player), 0)
  assert.equal(await isOnGround(player), false)
})

test('a player who closes a menu keeps the item that they hold', async () => {
  const player = await arrive('Closer')
  await click(player, player.bot.currentWindow.inventoryStart + BAG_SIZE, LEFT, SIMPLE)

  player.closeMenu()
  await player.bot.waitForTicks(10)

  assert.equal(await slotOfDiamonds(player), 0)
  assert.equal(await isOnGround(player), false)
})

/**
 * Connects a player with items in the first slot of the hotbar, and opens the menu of the boosters.
 */
async function arrive(name, item = 'diamond') {
  const player = await server.join(name)
  await server.runAndWait(`clear ${name}`, /Removed|No items were found/)
  await server.runAndWait(`give ${name} ${item} ${AMOUNT}`, /Gave/)
  await openMainMenu(server, player)
  await player.follow(BOOSTERS_ICON)
  await player.bot.waitForTicks(10)
  return player
}

/**
 * Sends a click as the game does. mineflayer cannot double click nor drag. The server ignores what the client says that it
 * changed, so nothing is sent for it.
 */
async function click(player, slot, mouseButton, mode) {
  send(player, slot, mouseButton, mode)
  await player.bot.waitForTicks(5)
}

async function drag(player, slots) {
  send(player, OUTSIDE, 0, DRAG)
  slots.forEach(slot => send(player, slot, 1, DRAG))
  await click(player, OUTSIDE, 2, DRAG)
}

function send(player, slot, mouseButton, mode) {
  player.bot._client.write('window_click', {
    windowId: player.bot.currentWindow.id, stateId: 0, slot, mouseButton, mode, changedSlots: [], cursorItem: undefined
  })
}

async function slotOfDiamonds(player) {
  const found = await server.ask(`data get entity ${player.name} Inventory[{id:"minecraft:diamond"}].Slot`, /data: (\d+)b/)
  return found ? Number(found[1]) : undefined
}

async function amountIn(player, slot) {
  const found = await server.ask(`data get entity ${player.name} Inventory[{Slot:${slot}b}].count`, /data: (\d+)/)
  return Number(found?.[1] ?? 0)
}

async function countOnServer(player, item) {
  const found = await server.ask(`clear ${player.name} ${item} 0`, /Found (\d+) matching/)
  return Number(found?.[1] ?? 0)
}

async function isOnGround(player) {
  return Boolean(await server.ask(`execute at ${player.name} if entity @e[type=item,distance=..5]`, /Test passed/))
}
