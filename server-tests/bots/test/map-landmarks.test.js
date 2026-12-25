import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { after, before, test } from 'node:test'
import { Vec3 } from 'vec3'
import { BUILD, enterBuildMode, isBlock, joinBuilder, MAP, prepareBuildWorld, select, waitForBlock } from '../src/builders.js'
import { FOLDER, TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const WORK_LIMIT_MS = 60_000
const LINKS = join(FOLDER, 'plugins', 'PhatLoots', 'Chests', 'food.txt')

let server

before(async () => {
  server = await TestServer.start()
  await prepareBuildWorld(server)
})
after(async () => { await server.close() })

test('a zone that breaks the game is refused, and the loot chests follow the update and its undo', async () => {
  let builder = await joinBuilder(server, 'Keeper')
  await server.teleport(builder, { x: 397.5, y: -60, z: -3.5 })
  onMap('setblock 394 -60 -6 barrel{Items:[{Slot:0b,id:"minecraft:apple",count:3}]}')
  onMap('setblock 396 -60 -6 chest')
  onMap('setblock 398 -60 -6 chest')
  onMap('setblock 393 -60 -1 stone')
  onMap('summon item_frame 393 -60 0 {Facing:3b,BukkitValues:{"fireland:nest":"cave"}}')
  onMap('fill 399 -61 1 405 -61 7 white_stained_glass')
  onMap('fill 399 -62 1 405 -62 7 white_wool')
  onMap('setblock 442 -60 -6 barrel')
  await server.runAndWait('loot make food', /food/)
  await link(builder, 396)
  await link(builder, 398)
  await server.teleport(builder, { x: 402.5, y: -60, z: 4.5 })
  await builder.type('/zone create pier 3', /pier/)
  await server.save()

  await enterBuildMode(builder)
  await createZone(builder, 'port', 392)
  await createZone(builder, 'late', 440)
  await builder.type('/build zone refresh port confirm', /is the same as the real map/, WORK_LIMIT_MS)
  await builder.type('/build zone refresh late confirm', /is the same as the real map/, WORK_LIMIT_MS)
  assert.deepEqual(linksOf('build'), ['396', '398'])
  builder.bot.chat('/build zone go port')
  await waitForName('400.5 -58.6 0.5')
  await waitForName('398.5 -58.6 -5.5')

  inBuild('setblock 394 -60 -6 air')
  inBuild('setblock 396 -60 -6 air')
  inBuild('setblock 393 -60 -1 air')
  inBuild('setblock 400 -60 0 stone')
  inBuild('fill 399 -61 1 405 -61 7 dirt')
  inBuild('setblock 406 -60 -7 dead_tube_coral_wall_fan[facing=south]')
  await builder.type('/build zone submit port', /is sent to the reviewers/, WORK_LIMIT_MS)
  await builder.waitForMessage(/barrel with items inside at 394 -60 -6/)
  await builder.waitForMessage(/loot chest food at 396 -60 -6/)
  await builder.waitForMessage(/entrance of the nest cave at 393 -60 0/)
  await builder.waitForMessage(/heliport Port at 400 -60 0/)
  await builder.waitForMessage(/mast of Pier at 402 -60 4/)
  await builder.waitForMessage(/reader without an iron door at 406 -60 -7/)
  await builder.type('/map approve port confirm', /The zone port is not approved/, WORK_LIMIT_MS)

  inBuild('setblock 394 -60 -6 barrel')
  inBuild('setblock 393 -60 -1 bricks')
  inBuild('setblock 400 -60 0 air')
  inBuild('fill 399 -61 1 405 -61 7 blue_stained_glass')
  inBuild('setblock 406 -60 -7 air')
  inBuild('setblock 404 -60 -6 chest')
  await server.runAndWait(`execute in ${BUILD} run tp Keeper 403.5 -60 -3.5`, /Teleported Keeper/)
  await link(builder, 404)
  await builder.type('/map approve port', /These loot chests would disappear/, WORK_LIMIT_MS)
  await builder.type('/map approve port confirm', /is approved as it is now/, WORK_LIMIT_MS)
  inBuild('setblock 442 -60 -6 stone')
  await builder.type('/build zone submit late', /is sent to the reviewers/, WORK_LIMIT_MS)
  await builder.type('/map approve late', /is approved as it is now/, WORK_LIMIT_MS)
  onMap('forceload add 442 -6')
  await server.settle()
  onMap('item replace block 442 -60 -6 container.0 with minecraft:apple')
  await builder.type('/map publish docks', /with: late, port/)

  await restartWithUpdate('docks')

  onMap('forceload add 392 -8 407 7')
  await waitForBlock(server, MAP, '393 -60 -1', 'bricks')
  assert.ok(await isBlock(server, MAP, '399 -61 1', 'white_stained_glass'))
  assert.ok(await isBlock(server, MAP, '442 -60 -6', 'barrel'))
  assert.ok(await server.ask(`execute in ${MAP} run data get block 394 -60 -6 Items`, /minecraft:apple/))
  assert.ok(await server.ask(`execute in ${MAP} positioned 393.5 -60 0 if entity @e[type=item_frame,distance=..2]`, /Test passed/))
  assert.deepEqual(linksOf('world'), ['398', '404'])
  builder = await server.join('Keeper')
  await builder.waitForMessage(/Left out of the update.*late/)

  await builder.type('/map undo', /brings back the map from before docks/)
  await restartWithUpdate('undo:docks')

  await waitForBlock(server, MAP, '393 -60 -1', 'stone')
  assert.ok(await isBlock(server, MAP, '396 -60 -6', 'chest'))
  assert.deepEqual(linksOf('world'), ['396', '398'])
})

function onMap(command) {
  server.run(`execute in ${MAP} run ${command}`)
}

function inBuild(command) {
  server.run(`execute in ${BUILD} run ${command}`)
}

async function link(builder, x) {
  await waitUntil(() => builder.bot.blockAt(new Vec3(x, -60, -6))?.name === 'chest', `the chest at ${x}`)
  await builder.bot.lookAt(new Vec3(x + 0.5, -59.6, -5.5), true)
  await builder.bot.waitForTicks(5)
  await builder.type('/loot link food', /food/)
}

function linksOf(world) {
  return readFileSync(LINKS, 'utf8').split('\n').filter(line => line.startsWith(`${world}'`))
    .map(line => line.split("'")[1]).sort()
}

async function waitForName(place) {
  await server.settle()
  assert.ok(await server.ask(
    `execute in ${BUILD} positioned ${place} if entity @e[type=text_display,distance=..1]`, /Test passed/), `a name at ${place}`)
}

async function restartWithUpdate(mark) {
  await server.stop()
  await server.restart()
  await server.waitForLog(new RegExp(`The real map changed: ${mark}`), WORK_LIMIT_MS)
}

async function createZone(builder, name, start) {
  await select(builder, `${start},70,-8`, `${start + 15},70,7`)
  await builder.type(`/build zone create ${name}`, /is created: 16 by 16 blocks/)
}
