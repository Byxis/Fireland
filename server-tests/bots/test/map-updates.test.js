import assert from 'node:assert/strict'
import { existsSync, readdirSync } from 'node:fs'
import { join } from 'node:path'
import { after, before, test } from 'node:test'
import {
  BUILD, enterBuildMode, isBlock, joinBuilder, MAP, prepareBuildWorld, select, waitForBlock
} from '../src/builders.js'
import { FOLDER, TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const UPDATES = join(FOLDER, 'plugins', 'Fireland', 'map', 'updates')
const UPDATE_LIMIT_MS = 120_000

let server

before(async () => {
  server = await TestServer.start()
  await prepareBuildWorld(server)
})
after(async () => { await server.close() })

test('an update changes the real map at the restart, and an undo takes it back', async () => {
  const builder = await joinBuilder(server, 'Mason')
  server.run(`execute in ${MAP} run forceload add 96 96 111 111`)
  await server.settle()
  server.run(`execute in ${MAP} run setblock 98 -60 98 chest{Items:[{Slot:0b,id:"minecraft:apple",count:1}]}`)
  server.run(`execute in ${MAP} run setblock 99 -60 98 chest{Items:[{Slot:0b,id:"minecraft:apple",count:2}]}`)
  await server.runAndWait(`execute in ${MAP} run summon armor_stand 105.5 -60 105.5 {Tags:["old"]}`, /Summoned/)
  await enterBuildMode(builder)
  await createZone(builder, 'harbor', 96, 16)

  await builder.type('/build zone refresh harbor', /the work inside is lost/)
  assert.equal(await isBlock(server, BUILD, '100 -61 100', 'grass_block'), false)
  await builder.type('/build zone refresh harbor confirm', /is the same as the real map/)
  await waitForBlock(server, BUILD, '100 -61 100', 'grass_block')
  await waitForBlock(server, BUILD, '98 -60 98', 'chest')
  assert.ok(await hasEntity(BUILD, 'old', 105))
  await builder.type('/build zone check harbor', /no block|changes 0 blocks/)

  server.run(`execute in ${BUILD} run setblock 100 -60 100 gold_block`)
  server.run(`execute in ${BUILD} run setblock 101 -60 100 oak_sign{front_text:{messages:["Port","","",""]}}`)
  server.run(`execute in ${BUILD} run setblock 98 -60 98 chest`)
  server.run(`execute in ${BUILD} run setblock 99 -60 98 stone`)
  server.run(`execute in ${BUILD} run setblock 102 -60 98 barrel{CustomName:"Port",Items:[{Slot:0b,id:"minecraft:diamond",count:64}]}`)
  server.run(`execute in ${BUILD} run setblock 103 -60 98 decorated_pot{item:{id:"minecraft:diamond",count:64}}`)
  server.run(`execute in ${BUILD} run fillbiome 104 -64 104 107 -57 107 minecraft:desert`)
  server.run(`execute in ${BUILD} positioned 105.5 -60 105.5 run kill @e[tag=old,distance=..2]`)
  await server.runAndWait(`execute in ${BUILD} run summon armor_stand 106.5 -60 106.5 {Tags:["new"]}`, /Summoned/)
  await approve(builder, 'harbor')
  await builder.type('/map publish winter', /winter comes at the next restart, with: harbor/)
  assert.equal(await isBlock(server, MAP, '100 -60 100', 'gold_block'), false)
  assert.ok(await hasEntity(MAP, 'old', 105))
  server.run(`execute in ${MAP} run forceload remove all`)

  await restartWithUpdate('winter')

  server.run(`execute in ${MAP} run forceload add 96 96 111 111`)
  await waitForBlock(server, MAP, '100 -60 100', 'gold_block')
  assert.ok(await server.ask(`execute in ${MAP} run data get block 101 -60 100 front_text`, /Port/))
  assert.ok(await isBlock(server, MAP, '99 -60 98', 'stone'))
  assert.ok(await isBlock(server, MAP, '102 -60 98', 'barrel{CustomName:"Port"}'))
  assert.equal(await isBlock(server, MAP, '102 -60 98', 'barrel{Items:[{}]}'), false)
  assert.ok(await isBlock(server, MAP, '103 -60 98', 'decorated_pot'))
  assert.equal(await isBlock(server, MAP, '103 -60 98', 'decorated_pot{item:{}}'), false)
  assert.ok(await server.ask(`execute in ${MAP} run data get block 98 -60 98 Items`, /minecraft:apple/))
  assert.ok(await server.ask(`execute in ${MAP} if biome 105 -60 105 minecraft:desert`, /Test passed/))
  assert.ok(await hasEntity(MAP, 'new', 106))
  assert.equal(await hasEntity(MAP, 'old', 105), false)
  const back = await server.join('Mason')
  await back.waitForMessage(/The map changed at the last restart/)

  await back.type('/map undo', /brings back the map from before winter/)
  server.run(`execute in ${MAP} run forceload remove all`)
  await restartWithUpdate('undo:winter')
  server.run(`execute in ${MAP} run forceload add 96 96 111 111`)

  await waitForBlock(server, MAP, '100 -60 100', 'air')
  assert.ok(await server.ask(`execute in ${MAP} run data get block 99 -60 98 Items`, /minecraft:apple.*count: 2|count: 2.*minecraft:apple/))
  assert.ok(await server.ask(`execute in ${MAP} run data get block 98 -60 98 Items`, /minecraft:apple/))
  assert.equal(await isBlock(server, MAP, '101 -60 100', 'oak_sign'), false)
  assert.ok(await server.ask(`execute in ${MAP} unless biome 105 -60 105 minecraft:desert`, /Test passed/))
  assert.ok(await hasEntity(MAP, 'old', 105))
  assert.equal(await hasEntity(MAP, 'new', 106), false)
  const last = await server.join('Mason')
  await last.type('/map undo', /Only the last update can be undone/)
})

test('a server killed in the middle of an update ends it at the next start, and nobody enters before', async () => {
  const builder = await joinBuilder(server, 'Digger')
  await enterBuildMode(builder)
  for (const [name, start] of [['east', 512], ['west', 768]]) {
    await createZone(builder, name, start, 160)
    await builder.type(`/build zone refresh ${name} confirm`, /is the same as the real map/, UPDATE_LIMIT_MS)
    builder.bot.chat(`/build zone go ${name}`)
    await waitUntil(() => Math.abs(builder.position.x - start - 80) < 2, `the middle of ${name}`)
    await builder.bot.waitForChunksToLoad()
    await select(builder, `${start},-60,${start}`, `${start + 159},-50,${start + 159}`)
    builder.bot.chat('//set gold_block')
    await waitForBlock(server, BUILD, `${start + 159} -50 ${start + 159}`, 'gold_block')
    await approve(builder, name)
  }
  await builder.type('/map publish spring', /spring comes at the next restart, with: east, west/)
  const sleeper = await server.join('Sleeper')
  await server.teleport(sleeper, { x: 600.5, y: -60, z: 600.5 })
  await server.stop()

  await server.restart()
  await server.waitForLog(/The real map changes: spring/)
  const early = server.connect('Early')
  await waitUntil(() => early.error, 'the refusal')
  assert.match(early.error.message, /The map is being updated/)
  await waitUntil(() => existsSync(join(UPDATES, 'spring', 'before'))
    && readdirSync(join(UPDATES, 'spring', 'before')).includes('west.schem'), 'the end of the copies', UPDATE_LIMIT_MS)
  await server.crashAndRestart()

  await server.waitForLog(/The real map changed: spring/, UPDATE_LIMIT_MS)
  server.run(`execute in ${MAP} run forceload add 512 512`)
  server.run(`execute in ${MAP} run forceload add 927 927`)
  await waitForBlock(server, MAP, '512 -60 512', 'gold_block')
  await waitForBlock(server, MAP, '927 -50 927', 'gold_block')
  const above = await server.join('Sleeper')
  await waitUntil(() => above.position.y === -49, () => `Sleeper above the gold, not at ${above.position}`)
  const back = await server.join('Digger')
  await back.type('/map undo', /brings back the map from before spring/)
  await restartWithUpdate('undo:spring')
  await waitForBlock(server, MAP, '512 -60 512', 'air')
  await waitForBlock(server, MAP, '927 -50 927', 'air')
  await waitForBlock(server, MAP, '927 -61 927', 'grass_block')
})

async function restartWithUpdate(mark) {
  await server.stop()
  await server.restart()
  await server.waitForLog(new RegExp(`The real map changed: ${mark}`), UPDATE_LIMIT_MS)
}

async function approve(builder, zone) {
  await builder.type(`/build zone submit ${zone}`, /is submitted/, UPDATE_LIMIT_MS)
  await builder.type(`/map approve ${zone}`, /is approved as it is now/, UPDATE_LIMIT_MS)
}

async function hasEntity(world, tag, place) {
  return Boolean(await server.ask(
    `execute in ${world} positioned ${place}.5 -60 ${place}.5 if entity @e[tag=${tag},distance=..2]`, /Test passed/))
}

async function createZone(builder, name, start, side) {
  await select(builder, `${start},70,${start}`, `${start + side - 1},70,${start + side - 1}`)
  await builder.type(`/build zone create ${name}`, new RegExp(`is created: ${side} by ${side} blocks`))
}
