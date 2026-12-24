import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { setTimeout as sleep } from 'node:timers/promises'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const THIRST_EFFECT = 'BadLuck'
const TASK_PERIOD_MS = 2_500
const MOST_FOOD_WITHOUT_SPRINT = 6
const FULL_FOOD = 20

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('above 30, nothing is shown', async () => {
  const player = await server.join('NotThirsty')

  await setThirst(player, 32)
  await sleep(TASK_PERIOD_MS)

  assert.equal(player.hasEffect(THIRST_EFFECT), false)
  assert.equal(player.bot.food, FULL_FOOD)
})

test('at 30, the effect appears and the hunger bar prevents the sprint', async () => {
  const player = await server.join('Thirsty')

  await setThirst(player, 30)

  await waitUntil(() => player.hasEffect(THIRST_EFFECT), 'the effect of the thirst')
  await waitUntil(() => player.bot.food <= MOST_FOOD_WITHOUT_SPRINT, 'a hunger bar too low to sprint')
})

test('a clean bottle ends the thirst and shows the real hunger again', async () => {
  const player = await server.join('Drinker')
  await fillAtCauldron(player)
  await setThirst(player, 30)
  await waitUntil(() => player.hasEffect(THIRST_EFFECT), 'the effect of the thirst')

  await player.drink()

  await waitUntil(() => !player.hasEffect(THIRST_EFFECT), 'no more effect')
  await waitUntil(() => player.bot.food === FULL_FOOD, 'the real hunger')
  await waitUntil(() => Math.round(player.bot.experience.progress * 100) === 65, 'the gauge at 65')
})

test('a full cauldron stays full', async () => {
  const player = await server.join('Filler')

  const cauldron = await fillAtCauldron(player)

  assert.equal(Number(player.bot.blockAt(cauldron).getProperties().level), 3)
  assert.equal(player.count('potion'), 1)
})

test('milk does not remove the thirst', async () => {
  const player = await server.join('MilkDrinker')
  await server.runAndWait(`give ${player.name} milk_bucket`, /Gave 1/)
  await setThirst(player, 20)
  await waitUntil(() => player.hasEffect(THIRST_EFFECT), 'the effect of the thirst')

  await player.drink()
  await sleep(TASK_PERIOD_MS)

  assert.equal(player.hasEffect(THIRST_EFFECT), true)
})

test('a creative player can always sprint', async () => {
  const player = await server.join('Creative')
  await server.runAndWait(`gamemode creative ${player.name}`, /game mode/)

  await setThirst(player, 30)
  await sleep(TASK_PERIOD_MS)

  assert.equal(player.bot.food, FULL_FOOD)
})

test('at zero, the player loses health but does not die', async () => {
  const player = await server.join('Parched')

  await setThirst(player, 0)

  await player.waitForMessage(/You are thirsty/, 25_000)
  await waitUntil(() => player.bot.health <= 1, 'almost no health', 60_000)
  await sleep(2 * TASK_PERIOD_MS)
  assert.equal(player.bot.health > 0, true)
})

test('the gauge is full after a death', async () => {
  const player = await server.join('Reborn')
  await setThirst(player, 20)

  const respawn = new Promise(resolve => player.bot.once('spawn', resolve))
  server.run(`kill ${player.name}`)
  await respawn

  await waitUntil(() => player.bot.experience.progress > 0.99, 'a full gauge')
  assert.equal(player.hasEffect(THIRST_EFFECT), false)
})

test('the gauge is kept after a reconnection', async () => {
  const player = await server.join('Returning')
  await setThirst(player, 40)
  await player.leave()
  await server.settle()

  const back = await server.join('Returning')

  await waitUntil(() => Math.round(back.bot.experience.progress * 100) === 40, 'the gauge at 40')
})

test('a player who stands still does not get thirsty', async () => {
  const player = await server.join('Still')
  await setThirst(player, 50)

  await sleep(2 * TASK_PERIOD_MS)

  assert.equal(Math.round(player.bot.experience.progress * 100), 50)
})

test('walking makes the player thirsty', async () => {
  const player = await server.join('Walker')
  await setThirst(player, 50)

  player.bot.setControlState('forward', true)
  await sleep(4 * TASK_PERIOD_MS)
  player.bot.clearControlStates()

  assert.equal(player.bot.experience.progress < 0.5, true)
})

test('a player without the permission does not know /thirst', async () => {
  const player = await server.join('NoRights')

  await player.type(`/thirst ${player.name} 100`, /Unknown or incomplete command/)
})

async function setThirst(player, amount) {
  await server.runAndWait(`thirst ${player.name} ${amount}`, new RegExp(`La soif de ${player.name}`))
}

async function fillAtCauldron(player) {
  const cauldron = player.bot.entity.position.floored().offset(1, 0, 0)
  const { x, y, z } = cauldron
  await server.runAndWait(`setblock ${x} ${y} ${z} water_cauldron[level=3]`, /Changed the block|Could not set the block/)
  await server.runAndWait(`give ${player.name} glass_bottle`, /Gave 1/)
  await waitUntil(() => player.bot.blockAt(cauldron)?.name === 'water_cauldron', 'the cauldron')
  await player.hold('glass_bottle')
  await player.bot.activateBlock(player.bot.blockAt(cauldron))
  await waitUntil(() => player.count('potion') === 1, 'a bottle of water')
  return cauldron
}
