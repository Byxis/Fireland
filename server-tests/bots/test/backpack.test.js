import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveAmmunition, giveItem } from '../src/items.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const BACKPACK = 'bundle'
const CONTENT = 'diamond'
const AMMUNITION = 'wheat_seeds'
const EMPTY_SLOT = 8
const TICKS_TO_FALL = 40

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a backpack keeps its content after a reconnection', async () => {
  const player = await equip('Traveller')
  await storeContent(player)
  assert.equal(player.count(CONTENT), 0)
  await player.leave()
  await server.settle()

  const back = await server.join('Traveller')

  assert.equal(await countInside(back), 5)
})

test('a second backpack prevents both from being opened', async () => {
  const player = await equip('Greedy')
  await giveItem(server, player, BACKPACK, 'sacados')

  await player.use(BACKPACK)

  await player.waitForMessage(/You can only carry one backpack at a time/)
})

test('a pouch opens next to a backpack, and neither enters the other', async () => {
  const player = await server.join('Prepared')
  await giveItem(server, player, BACKPACK, 'pochette')
  await waitUntil(() => player.count(BACKPACK) === 1, 'the pouch')
  await giveItem(server, player, BACKPACK, 'sacados')
  await waitUntil(() => player.count(BACKPACK) === 2, 'the backpack')
  await server.runAndWait(`give Prepared ${CONTENT} 5`, /Gave 5/)
  await waitUntil(() => player.count(CONTENT) === 5, 'the diamonds')

  const [pouch, backpack] = player.bot.inventory.items().filter(item => item.name === BACKPACK)
    .map(item => item.slot - player.bot.inventory.hotbarStart)
  await openSlot(player, pouch)
  await player.store(CONTENT)
  await player.waitForMessage(/This bag only accepts ammunition/)
  player.closeMenu()
  await openSlot(player, backpack)
  await player.store(CONTENT)
  await waitUntil(() => player.slotOf(CONTENT) >= 0, 'the diamonds inside')
  await player.store(BACKPACK)
  await player.waitForMessage(/A backpack does not fit in another one/)
  player.closeMenu()

  assert.equal(player.count(BACKPACK), 2)
})

test('a filled backpack does not enter a chest', async () => {
  const player = await equip('Hoarder')
  await storeContent(player)
  const { x, y, z } = player.position.floored().offset(1, 0, 0)
  await server.runAndWait(`setblock ${x} ${y} ${z} chest`, /Changed the block/)
  const chest = await waitUntil(() => player.bot.blockAt(player.position.floored().offset(1, 0, 0)), 'the chest')
  await waitUntil(() => player.bot.blockAt(chest.position).name === 'chest', 'the chest')
  player.bot.setQuickBarSlot(EMPTY_SLOT)
  await player.openMenu(() => player.bot.activateBlock(player.bot.blockAt(chest.position)))

  await player.store(BACKPACK)

  await player.waitForMessage(/Empty this backpack before storing it here/)
  player.closeMenu()
  await waitUntil(() => player.count(BACKPACK) === 1, 'the backpack kept')
})

test('a pouch only accepts ammunition', async () => {
  const player = await server.join('Shooter')
  await giveItem(server, player, BACKPACK, 'pochette')
  await giveAmmunition(server, player, AMMUNITION, 'CartoucheCal12', 6)
  await server.runAndWait(`give Shooter ${CONTENT} 5`, /Gave 5/)
  await waitUntil(() => player.count(CONTENT) === 5, 'the diamonds')
  await open(player)

  await player.store(CONTENT)
  await player.waitForMessage(/This bag only accepts ammunition/)
  await player.store(AMMUNITION)
  await waitUntil(() => player.slotOf(AMMUNITION) >= 0, 'the ammunition inside')
  assert.equal(player.slotOf(CONTENT), -1)

  player.closeMenu()
  await waitUntil(() => player.count(CONTENT) === 5, 'the diamonds kept')
  assert.equal(player.count(AMMUNITION), 0)
})

test('a crash puts back in the pocket what was stored after the save', async () => {
  const player = await equip('CrashedStore')
  await server.save()
  await storeContent(player)

  await server.crashAndRestart()

  const back = await server.join('CrashedStore')
  assert.equal(back.count(CONTENT) + await countInside(back), 5)
})

test('a crash puts back in the backpack what was taken after the save', async () => {
  const player = await equip('CrashedTake')
  await storeContent(player)
  await server.save()
  await open(player)
  await player.bot.clickWindow(player.slotOf(CONTENT), 0, 1)
  player.closeMenu()
  await waitUntil(() => player.count(CONTENT) === 5, 'the content taken')

  await server.crashAndRestart()

  const back = await server.join('CrashedTake')
  assert.equal(back.count(CONTENT), 0)
  assert.equal(await countInside(back), 5)
})

test('a crash while the backpack is open neither loses nor doubles its content', async () => {
  const player = await equip('CrashedOpen')
  await open(player)
  await player.store(CONTENT)
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('CrashedOpen')
  assert.equal(back.count(CONTENT) + await countInside(back), 5)
})

test('a backpack given to another player brings its content once', async () => {
  const giver = await equip('Giver')
  await storeContent(giver)
  const taker = await server.join('Taker')
  await server.teleport(giver, { x: 60.5, y: -60, z: 60.5 })
  await server.teleport(taker, { x: 62.5, y: -60, z: 60.5 })

  await giver.bot.lookAt(taker.position.offset(0, 1, 0), true)
  await giver.bot.tossStack(giver.bot.inventory.items().find(item => item.name === BACKPACK))

  await giver.bot.waitForTicks(TICKS_TO_FALL)
  server.run('execute at @e[type=item,limit=1] run tp Taker ~ ~ ~')
  await waitUntil(() => taker.count(BACKPACK) === 1, 'the backpack picked up')
  assert.equal(await countInside(taker), 5)
  assert.equal(giver.count(CONTENT) + giver.count(BACKPACK), 0)
})

async function equip(name) {
  const player = await server.join(name)
  await giveItem(server, player, BACKPACK, 'sacados')
  await server.runAndWait(`give ${name} ${CONTENT} 5`, /Gave 5/)
  await waitUntil(() => player.count(CONTENT) === 5, 'the diamonds')
  return player
}

async function open(player) {
  await player.hold(BACKPACK)
  await player.openMenu(() => player.bot.activateItem())
}

async function openSlot(player, slot) {
  player.bot.setQuickBarSlot(slot)
  await player.openMenu(() => player.bot.activateItem())
}

async function storeContent(player) {
  await open(player)
  await player.store(CONTENT)
  await waitUntil(() => player.slotOf(CONTENT) >= 0, 'the diamonds inside')
  player.closeMenu()
  await player.bot.waitForTicks(10)
}

async function countInside(player) {
  await open(player)
  const amount = player.bot.currentWindow.slots[player.slotOf(CONTENT)]?.count ?? 0
  player.closeMenu()
  return amount
}
