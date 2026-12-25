import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveItem } from '../src/items.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const LAMP_TITLE = 'lampedepoche'
const LAMP_OFF = 'rabbit_hide'
const LAMP_ON = 'end_rod'
const BATTERY = 'sugar'
const PARACHUTE_CLOSED = 'poppy'
const PARACHUTE_OPEN = 'dandelion'
const LAMP_DELAY_TICKS = 25
const LANDING_LIMIT_MS = 30000

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a lamp is turned on, stays on after a crash, and is turned off', async () => {
  const player = await server.join('Lighter')
  await giveItem(server, player, LAMP_OFF, LAMP_TITLE)
  await player.use(LAMP_OFF)
  await waitUntil(() => player.count(LAMP_ON) === 1, 'the lamp turned on')
  assert.equal(player.count(LAMP_OFF), 0)

  await server.save()
  await server.crashAndRestart()

  const back = await server.join('Lighter')
  await waitUntil(() => back.count(LAMP_ON) === 1, 'the lamp still on')
  await back.use(LAMP_ON)
  await waitUntil(() => back.count(LAMP_OFF) === 1, 'the lamp turned off')
  assert.equal(back.count(LAMP_ON), 0)
})

test('a lamp lights where its holder looks, for the players around, and gives the real blocks back', async () => {
  const holder = await server.join('Beamer')
  const friend = await server.join('Witness')
  await server.runAndWait('time set 18000', /Set the time to 18000/)
  await server.teleport(holder, { x: 30.5, y: -60, z: 30.5 })
  await server.teleport(friend, { x: 32.5, y: -60, z: 30.5 })
  await giveItem(server, holder, LAMP_OFF, LAMP_TITLE)
  await holder.bot.lookAt(holder.position.offset(0, 1.6, -20), true)
  await holder.use(LAMP_OFF)

  await waitUntil(() => lightsSeenBy(holder).length === 4, 'the beam for its holder')
  await waitUntil(() => lightsSeenBy(friend).length === 4, 'the beam for a friend')
  await server.runAndWait('execute if block 30 -59 12 air run say still air', /still air/)

  await server.runAndWait('setblock 30 -59 25 stone', /Changed the block/)
  await waitUntil(() => lightsSeenBy(friend).every(({ z }) => z > 25), 'the beam stopped by the wall')

  await holder.bot.waitForTicks(LAMP_DELAY_TICKS)
  await holder.use(LAMP_ON)
  await waitUntil(() => lightsSeenBy(holder).length + lightsSeenBy(friend).length === 0, 'no light left')
})

test('an empty lamp stays off until a battery refills it', async () => {
  const player = await server.join('Refiller')
  await giveEmptyLamp(player)
  await giveItem(server, player, BATTERY, 'pile', 2)

  await player.use(LAMP_OFF)
  await player.waitForMessage(/The battery of your lamp is empty/)
  assert.equal(player.count(LAMP_ON), 0)

  await putOn(player, BATTERY, LAMP_OFF)
  await player.bot.waitForTicks(LAMP_DELAY_TICKS)
  await player.use(LAMP_OFF)

  await waitUntil(() => player.count(LAMP_ON) === 1, 'the lamp turned on')
  await waitUntil(() => player.count(BATTERY) === 1, 'one battery used')
})

test('a parachute opens in the air only, and its player lands without a wound', async () => {
  const player = await server.join('Jumper')
  await giveItem(server, player, PARACHUTE_CLOSED, 'parachute')
  await player.use(PARACHUTE_CLOSED)
  await player.bot.waitForTicks(10)
  assert.equal(player.count(PARACHUTE_OPEN), 0, 'closed on the ground')

  await server.teleport(player, { x: 60.5, y: -40, z: 60.5 })
  await player.use(PARACHUTE_CLOSED)
  await waitUntil(() => player.count(PARACHUTE_OPEN) === 1, 'the parachute open')

  await waitUntil(() => player.count(PARACHUTE_CLOSED) === 1, 'the parachute closed again', LANDING_LIMIT_MS)
  assert.equal(player.health, 20)
})

function lightsSeenBy(player) {
  const { id } = player.bot.registry.blocksByName.light
  return player.bot.findBlocks({ matching: id, maxDistance: 32, count: 20 })
}

async function giveEmptyLamp(player) {
  const data = `{PublicBukkitValues:{"weaponmechanics:weapon-title":"${LAMP_TITLE}","fireland:remaining":0.0d}}`
  await server.runAndWait(`give ${player.name} ${LAMP_OFF}[custom_data=${data}]`, /Gave 1/)
}

async function putOn(player, item, target) {
  const slotOf = name => player.bot.inventory.items().find(stack => stack.name === name).slot
  const [from, to] = [slotOf(item), slotOf(target)]
  await player.click(from)
  await player.click(to)
  await player.click(from)
}
