import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'

const FIRST_LOCKER = 13

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a player who leaves is saved', async () => {
  const player = await server.join('Leaver')
  await give(player, 100)
  await storeDiamond(player)
  await player.leave()
  await server.settle()

  await server.crashAndRestart()

  const back = await server.join('Leaver')
  assert.equal(await back.money(), '100')
  assert.equal(await countStoredDiamonds(back), 1)
})

test('the save of the world saves everything', async () => {
  const player = await server.join('Saved')
  await give(player, 100)
  await storeDiamond(player)
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('Saved')
  assert.equal(await back.money(), '100')
  assert.equal(await countStoredDiamonds(back), 1)
  assert.equal(back.count('diamond'), 0)
})

test('a crash brings the money and the items back to the same save', async () => {
  const player = await server.join('Crashed')
  await giveDiamond(player)
  await server.save()
  await give(player, 50)
  await storeCarriedDiamond(player)

  await server.crashAndRestart()

  const back = await server.join('Crashed')
  assert.equal(await back.money(), '0')
  assert.equal(back.count('diamond'), 1)
  assert.equal(await countStoredDiamonds(back), 0)
})

test('a locker that is open is saved too', async () => {
  const player = await server.join('Opened')
  await giveDiamond(player)
  await openLocker(player)
  await player.store('diamond')
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('Opened')
  assert.equal(back.count('diamond'), 0)
  assert.equal(await countStoredDiamonds(back), 1)
})

test('everybody is saved when one player leaves', async () => {
  const leaver = await server.join('FirstOfTwo')
  const stayer = await server.join('SecondOfTwo')
  await server.save()
  await give(leaver, 70)
  await give(stayer, 70)
  await leaver.leave()
  await server.settle()

  await server.crashAndRestart()

  assert.equal(await (await server.join('FirstOfTwo')).money(), '70')
  assert.equal(await (await server.join('SecondOfTwo')).money(), '70')
})

test('a normal stop saves everything, even an open locker', async () => {
  const player = await server.join('Stopped')
  await give(player, 10)
  await giveDiamond(player)
  await openLocker(player)
  await player.store('diamond')

  await server.stop()
  await server.restart()

  const back = await server.join('Stopped')
  assert.equal(await back.money(), '10')
  assert.equal(await countStoredDiamonds(back), 1)
})

async function give(player, amount) {
  await server.runAndWait(`eco give ${player.name} ${amount}`, new RegExp(`${player.name} a maintenant`))
}

async function giveDiamond(player) {
  await server.runAndWait(`give ${player.name} diamond`, /Gave 1 \[Diamond\]/)
}

async function openLocker(player) {
  await player.openMenu(() => server.run(`bank open ${player.name}`))
  await player.openMenu(() => player.click(FIRST_LOCKER))
}

async function storeCarriedDiamond(player) {
  await openLocker(player)
  await player.store('diamond')
  player.bot.closeWindow(player.bot.currentWindow)
  await server.settle()
}

async function storeDiamond(player) {
  await giveDiamond(player)
  await storeCarriedDiamond(player)
}

async function countStoredDiamonds(player) {
  await openLocker(player)
  const window = player.bot.currentWindow
  const stored = window.slots.slice(0, window.inventoryStart).filter(slot => slot?.name === 'diamond').length
  player.bot.closeWindow(window)
  return stored
}
