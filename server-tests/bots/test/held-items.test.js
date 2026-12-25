import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'

const AMOUNT = 4
const LEFT = 0
const RIGHT = 1
const GRID_SLOT = 1
const INVENTORY_ITEMS = 36

let server
let places = 0

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a crash loses nothing that a player held during the save', async () => {
  const cursor = await arrive('OnCursor')
  const grid = await arrive('InGrid')
  const table = await arrive('InTable', 'crafting_table')
  const chest = await arrive('FromChest', 'chest')
  const full = await arrive('FullBag', 'chest')

  await holdOwnDiamonds(cursor)
  await holdOwnDiamonds(grid)
  await grid.click(GRID_SLOT)
  await holdOwnDiamonds(table)
  await table.click(GRID_SLOT)
  await holdDiamondsOfChest(chest)
  await fillBag(full)
  await holdDiamondsOfChest(full)
  await server.save()
  assert.equal(cursor.bot.inventory.selectedItem?.count, AMOUNT)
  await chest.click(0)

  await server.crashAndRestart()

  for (const name of ['OnCursor', 'InGrid', 'InTable', 'FromChest']) {
    assert.equal((await server.join(name)).count('diamond'), AMOUNT, name)
  }
  assert.equal(await countInChest(chest), 0)
  const back = await server.join('FullBag')
  assert.equal(await countOnGround('FullBag'), 1)
  await makeRoom(back)
  assert.equal(back.count('diamond'), AMOUNT)
})

test('nothing is given twice when the server does not crash', async () => {
  const player = await arrive('NotCrashed')
  await holdOwnDiamonds(player)
  await player.bot.clickWindow(GRID_SLOT, RIGHT, 0)
  await server.save()
  await player.leave()
  await server.settle()

  const back = await server.join('NotCrashed')
  assert.equal(back.count('diamond'), AMOUNT)
  await back.leave()
  await server.settle()
  assert.equal((await server.join('NotCrashed')).count('diamond'), AMOUNT)
  assert.equal(await countOnGround('NotCrashed'), 0)
})

test('a player who leaves keeps what they held', async () => {
  const names = ['LeavesCursor', 'LeavesGrid', 'LeavesTable']
  const [cursor, grid, table] = [await arrive(names[0]), await arrive(names[1]), await arrive(names[2], 'crafting_table')]
  await holdOwnDiamonds(cursor)
  await holdOwnDiamonds(grid)
  await grid.click(GRID_SLOT)
  await holdOwnDiamonds(table)
  await table.click(GRID_SLOT)
  await server.settle()

  for (const player of [cursor, grid, table]) {
    await player.leave()
  }
  await server.settle()

  for (const name of names) {
    assert.equal((await server.join(name)).count('diamond'), AMOUNT, name)
    assert.equal(await countOnGround(name), 0, name)
  }
})

test('a normal stop loses nothing that a player held', async () => {
  const cursor = await arrive('StopsCursor')
  const table = await arrive('StopsTable', 'crafting_table')
  await holdOwnDiamonds(cursor)
  await holdOwnDiamonds(table)
  await table.click(GRID_SLOT)
  await server.settle()

  await server.stop()
  await server.restart()

  for (const name of ['StopsCursor', 'StopsTable']) {
    assert.equal((await server.join(name)).count('diamond'), AMOUNT, name)
  }
})

async function arrive(name, block) {
  const player = await server.join(name)
  player.place = { x: 200.5 + 10 * places++, y: -60, z: 5.5 }
  await server.teleport(player, player.place)
  if (block) {
    await server.runAndWait(`execute in minecraft:overworld run setblock ${blockOf(player)} ${block}`, /Changed the block/)
    await player.bot.waitForTicks(10)
  }
  player.block = block
  return player
}

function blockOf({ place }) {
  return `${place.x + 1.5} ${place.y} ${place.z - 0.5}`
}

async function open(player) {
  if (player.block) {
    await player.openMenu(() => player.bot.activateBlock(player.bot.blockAt(player.position.offset(2, 0, 0))))
  }
}

async function holdDiamonds(player) {
  const window = player.bot.currentWindow ?? player.bot.inventory
  await player.bot.clickWindow(window.slots.findIndex(slot => slot?.name === 'diamond'), LEFT, 0)
}

async function holdOwnDiamonds(player) {
  await server.runAndWait(`give ${player.name} diamond ${AMOUNT}`, /Gave/)
  await player.bot.waitForTicks(10)
  await open(player)
  await holdDiamonds(player)
}

async function holdDiamondsOfChest(player) {
  await server.runAndWait(`execute in minecraft:overworld run item replace block ${blockOf(player)} container.0 with diamond ${AMOUNT}`,
    /Replaced/)
  await open(player)
  await holdDiamonds(player)
}

async function fillBag(player) {
  await server.runAndWait(`give ${player.name} dirt ${64 * INVENTORY_ITEMS}`, /Gave/)
  await player.bot.waitForTicks(10)
}

async function makeRoom(player) {
  await server.runAndWait(`clear ${player.name} dirt 64`, /Removed/)
  await player.bot.waitForTicks(60)
}

async function countInChest(player) {
  const found = await server.ask(`execute in minecraft:overworld run data get block ${blockOf(player)} Items`, /diamond.*count: (\d+)|count: (\d+).*diamond/)
  return Number(found?.[1] ?? found?.[2] ?? 0)
}

async function countOnGround(name) {
  const found = await server.ask(`execute at ${name} if entity @e[type=item,distance=..5]`, /count: (\d+)/i)
  return Number(found?.[1] ?? 0)
}
