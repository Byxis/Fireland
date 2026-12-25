import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const GROUND = -61
const SHOVEL = 'iron_shovel'
const JUNK = ['bone', 'clock', 'heart_of_the_sea', 'gold_nugget', 'disc_fragment_5', 'flint']
const DIGGING_TICKS = 160
const CLICK_PAUSE_TICKS = 25

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a shovel digs a stash, which gives something and disappears', async () => {
  const player = await arrive('Digger', 300)
  await bury(player, 300)
  await server.runAndWait('give Digger stick', /Gave 1/)
  await player.hold('stick')
  await dig(player, 300)
  await player.waitForMessage(/You need a shovel to dig here/)

  await giveShovel(player)
  await dig(player, 300)
  await pickUp(player)
  await dig(player, 300)
  await player.bot.waitForTicks(DIGGING_TICKS)

  assert.equal(findsOf(player), 1, 'nothing more in the same place')
  assert.equal(damageOfShovel(player), 13)
  assert.equal(player.bot.blockAt(at(player, 300))?.name, 'grass_block', 'the map did not change')
})

test('a step stops the digging', async () => {
  const player = await arrive('Walker', 340)
  await bury(player, 340)
  await giveShovel(player)

  await dig(player, 340)
  await player.bot.waitForTicks(40)
  await server.teleport(player, { x: 342.5, y: GROUND + 1, z: 2.5 })

  await player.waitForMessage(/You stopped digging/)
  await player.bot.waitForTicks(DIGGING_TICKS)
  assert.equal(findsOf(player), 0)
})

test('the digging brings the monsters', async () => {
  const player = await arrive('Noisy', 380)
  await bury(player, 380)
  await giveShovel(player)
  await server.runAndWait('time set night', /Set the time/)
  await server.runAndWait(`execute in minecraft:overworld run summon zombie 400 ${GROUND + 1} 2 {Tags:["heard"]}`,
    /Summoned new Zombie/)
  await player.bot.waitForTicks(100)
  assert.ok(distanceToZombie(player) > 8, 'the zombie does not notice a player who stands still')

  await dig(player, 380)

  await waitUntil(() => distanceToZombie(player) < 5, 'the zombie next to the player', 20_000)
  await server.runAndWait('kill @e[tag=heard]', /Killed/)
  await server.runAndWait('time set day', /Set the time/)
})

test('a crash brings back the stash and the shovel, and takes back the find', async () => {
  const player = await arrive('Unlucky', 420)
  await bury(player, 420)
  await giveShovel(player)
  await server.save()
  await dig(player, 420)
  await pickUp(player)

  await server.crashAndRestart()

  const back = await server.join('Unlucky')
  await back.bot.waitForChunksToLoad()
  assert.equal(findsOf(back), 0)
  assert.equal(damageOfShovel(back), 0)
  await back.hold(SHOVEL)
  await dig(back, 420)
  await pickUp(back)
})

async function arrive(name, x) {
  const player = await server.join(name)
  await server.teleport(player, { x: x + 0.5, y: GROUND + 1, z: 2.5 })
  return player
}

async function bury(player, x) {
  await server.runAndWait(`op ${player.name}`, /Made .* a server operator/)
  await player.bot.lookAt(at(player, x).offset(0.5, 1, 0.5), true)
  await player.bot.waitForTicks(5)
  await player.type('/stash create', /The stash is buried here/)
  await server.runAndWait(`deop ${player.name}`, /no longer a server operator/)
}

async function dig(player, x) {
  await player.bot.waitForTicks(CLICK_PAUSE_TICKS)
  await player.bot.activateBlock(player.bot.blockAt(at(player, x)))
}

async function pickUp(player) {
  const find = await waitUntil(() => player.bot.nearestEntity(entity => entity.name === 'item' && isClose(player, entity)),
    'the find on the ground', 15_000)
  await player.bot.waitForTicks(20)
  await server.teleport(player, find.position)
  await waitUntil(() => findsOf(player) === 1, 'the find in the inventory')
}

async function giveShovel(player) {
  await server.runAndWait(`give ${player.name} ${SHOVEL}[custom_data={PublicBukkitValues:{"fireland:item":"shovel"}}]`,
    /Gave 1/)
  await player.hold(SHOVEL)
}

function findsOf(player) {
  return JUNK.reduce((total, item) => total + player.count(item), 0)
}

function damageOfShovel(player) {
  return player.bot.inventory.items().find(item => item.name === SHOVEL)?.durabilityUsed ?? 0
}

function isClose(player, entity) {
  return entity.position.distanceTo(player.position) < 5
}

function distanceToZombie(player) {
  const zombie = Object.values(player.bot.entities).find(entity => entity.name === 'zombie')
  return zombie ? zombie.position.distanceTo(player.position) : Infinity
}

function at(player, x) {
  return player.bot.entity.position.clone().set(x, GROUND, 0)
}
