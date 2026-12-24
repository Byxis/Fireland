import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { reachLevelTen } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const GROUND = -60
const HAND_READER = 'dead_horn_coral_wall_fan'
const GREEN_READER = 'dead_tube_coral_wall_fan'
const BLUE_READER = 'dead_brain_coral_wall_fan'
const GREEN_PASS = { material: 'music_disc_cat', id: 'green_pass' }
const BLUE_PASS = { material: 'music_disc_wait', id: 'blue_pass' }
const READER_PAUSE_TICKS = 25

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('an empty hand opens a door, which closes by itself', async () => {
  const player = await server.join('Visitor')
  await build(player, 300, HAND_READER)
  await server.runAndWait('give Visitor stone', /Gave 1/)
  await player.hold('stone')

  await touch(player, 300)
  await player.waitForMessage(/Place your hand, without holding anything/)
  assert.equal(isOpen(player, 300), false)

  await player.bot.unequip('hand')
  await touch(player, 300)
  await waitUntil(() => isOpen(player, 300), 'the door open')
  await waitUntil(() => !isOpen(player, 300), 'the door closed again')
})

test('a reader asks for its pass and for a level', async () => {
  const player = await server.join('Badge')
  await build(player, 320, GREEN_READER)
  await touch(player, 320)
  await player.waitForMessage(/This door needs: .*Pass Vert/)
  await givePass(player, BLUE_PASS)
  await touch(player, 320)
  await player.waitForMessage(/Wrong pass!/)
  await givePass(player, GREEN_PASS)
  await touch(player, 320)
  await waitUntil(() => isOpen(player, 320), 'the green door open')
  assert.equal(player.count(GREEN_PASS.material), 1, 'the pass is not used up')

  await build(player, 330, BLUE_READER)
  await player.hold(BLUE_PASS.material)
  await touch(player, 330)
  await player.waitForMessage(/You must be level 25 to open this door/)
  assert.equal(isOpen(player, 330), false)
})

test('the hand of a player infected or in combat is refused', async () => {
  const player = await server.join('Refused')
  const other = await server.join('Pursuer')
  await reachLevelTen(server, player)
  await reachLevelTen(server, other)
  await build(player, 340, HAND_READER)

  await server.runAndWait('infection give Refused primary', /Refused est maintenant infecté/)
  await touch(player, 340)
  await player.waitForMessage(/Access denied, because you are infected/)
  await server.runAndWait('infection cure Refused', /Refused/)

  await server.teleport(other, { x: 340.5, y: GROUND, z: 4.5 })
  await other.hit(player)
  await touch(player, 340)
  await player.waitForMessage(/Access denied, because you are in combat/)
  assert.equal(isOpen(player, 340), false)
})

test('a door saved while it was open is closed after a crash', async () => {
  const player = await server.join('Burglar')
  await build(player, 360, GREEN_READER)
  await givePass(player, GREEN_PASS)
  await touch(player, 360)
  await waitUntil(() => isOpen(player, 360), 'the door open')
  await server.save()
  assert.equal(isOpen(player, 360), true, 'the door is still open during the save')

  await server.crashAndRestart()

  const back = await server.join('Burglar')
  await back.bot.waitForChunksToLoad()
  await waitUntil(() => doorOf(back, 360)?.name === 'iron_door', 'the door in sight')
  assert.equal(isOpen(back, 360), false)
})

async function build(player, x, reader) {
  await server.teleport(player, { x: x + 0.5, y: GROUND, z: 2.5 })
  const wall = GROUND + 1
  await place(x, wall, 0, 'stone')
  await place(x + 1, GROUND, 0, 'iron_door[half=lower]')
  await place(x + 1, wall, 0, 'iron_door[half=upper]')
  await place(x, wall, 1, `${reader}[facing=south,waterlogged=false]`)
  await waitUntil(() => player.bot.blockAt(at(player, x, wall, 1))?.name === reader, 'the reader')
}

async function place(x, y, z, block) {
  await server.runAndWait(`execute in minecraft:overworld run setblock ${x} ${y} ${z} ${block}`, /Changed the block/)
}

async function touch(player, x) {
  await player.bot.waitForTicks(READER_PAUSE_TICKS)
  await player.bot.activateBlock(player.bot.blockAt(at(player, x, GROUND + 1, 1)))
}

async function givePass(player, { material, id }) {
  const data = `{PublicBukkitValues:{"fireland:item":"${id}"}}`
  await server.runAndWait(`give ${player.name} ${material}[custom_data=${data}]`, /Gave 1/)
  await player.hold(material)
}

function isOpen(player, x) {
  return doorOf(player, x).getProperties().open === true
}

function doorOf(player, x) {
  return player.bot.blockAt(at(player, x + 1, GROUND, 0))
}

function at(player, x, y, z) {
  return player.bot.entity.position.clone().set(x, y, z)
}
