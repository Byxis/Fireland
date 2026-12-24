import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const RINGING = 'fireland:ear_ringing'

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a big wound puts blood on the screen, which fades', async () => {
  const player = await joinWithImages('Wounded')

  await hurt(player, 4)
  await hurt(player, 7)

  await player.waitForImage('blood_light_0')
  await player.waitForImage('blood_light_3')
  await waitUntil(() => player.lastImage === 'nothing', 'a clear screen')
})

test('several small hits within a second bleed together', async () => {
  const player = await joinWithImages('Riddled')

  server.run(`damage ${player.name} 4 minecraft:generic`)
  server.run(`damage ${player.name} 7 minecraft:generic`)

  await player.waitForImage('blood_light_0')
  assert.equal(player.lastImage, 'blood_light_0')
})

test('an explosion makes a white veil and a ringing for who is next to it', async () => {
  const player = await joinWithImages('Shaken')
  const friend = await joinWithImages('Quiet')
  await server.teleport(player, { x: 100, y: -60, z: 100 })

  await server.runAndWait('execute in minecraft:overworld run summon tnt 102 -60 100 {fuse:0,explosion_power:2f}', /Summoned/)

  await player.waitForImage('flash_7')
  assert.ok(player.hasHeard(RINGING))
  assert.equal(friend.lastImage, undefined)
})

test('the smoke of the spores is seen without a mask, and leaves with them', async () => {
  const player = await joinWithImages('Breathing')
  await server.teleport(player, { x: 200, y: -60, z: 200 })

  await server.runAndWait('execute in minecraft:overworld run setblock 200 -56 200 spore_blossom', /Changed the block/)
  await player.waitForImage('spores_4')

  await server.runAndWait('execute in minecraft:overworld run setblock 200 -56 200 air', /Changed the block/)
  await waitUntil(() => player.lastImage === 'nothing', 'a clear screen')
})

test('a player without the resource pack sees nothing', async () => {
  const player = await server.join('Packless')

  await hurt(player, 12)
  await player.bot.waitForTicks(20)

  assert.equal(player.lastImage, undefined)
})

test('a new life starts with a clear screen', async () => {
  const player = await joinWithImages('Reborn')

  await hurt(player, 100)
  await player.waitForImage('blood_heavy_0')
  await player.bot.waitForTicks(20)
  player.bot.respawn()

  await waitUntil(() => player.lastImage === 'nothing', 'a clear screen')
})

async function joinWithImages(name) {
  const player = await server.join(name)
  player.loadResourcePack()
  await player.bot.waitForTicks(5)
  return player
}

async function hurt(player, damage) {
  await server.runAndWait(`damage ${player.name} ${damage}`, new RegExp(`${damage}(\\.0)? damage`))
  await player.bot.waitForTicks(25)
}
