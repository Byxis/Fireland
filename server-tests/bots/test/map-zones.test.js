import assert from 'node:assert/strict'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { after, before, test } from 'node:test'
import nbt from 'prismarine-nbt'
import {
  BUILD, enterBuildMode, isBlock, joinBuilder, prepareBuildWorld, select, waitForBlock
} from '../src/builders.js'
import { schematic } from '../src/schematic.js'
import { FOLDER, TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const IMPORTS = join(FOLDER, 'plugins', 'Fireland', 'map', 'imports')
const APPROVED = join(FOLDER, 'plugins', 'Fireland', 'map', 'approved')
/** The real map of the test server has four layers of blocks, and the world of the builders is empty. */
const LAYERS = 4
const SIDE = 16
const MARGIN = 16

let server

before(async () => {
  server = await TestServer.start()
  await prepareBuildWorld(server)
})
after(async () => { await server.close() })

test('a zone goes from the builder to its file', async () => {
  const builder = await joinBuilder(server, 'Architect')
  const reviewer = await joinBuilder(server, 'Judge')
  await enterBuildMode(builder)
  await createZone(builder, 'harbor', 96)
  server.run(`execute in ${BUILD} run forceload add 100 100`)
  await server.settle()
  await select(builder, '100,70,100', '101,70,101')
  builder.bot.chat('//set gold_block')
  await waitForBlock(server, BUILD, '101 70 101', 'gold_block')
  await server.runAndWait(`execute in ${BUILD} run summon armor_stand 100.5 71 100.5`, /Summoned/)
  await server.runAndWait(`execute in ${BUILD} run summon villager 101.5 71 100.5`, /Summoned/)
  server.run(`execute in ${BUILD} run setblock 104 70 104 gold_block`)
  await waitForBlock(server, BUILD, '104 70 104', 'gold_block')
  builder.bot.chat('/build zone go harbor')
  await waitUntil(() => Math.floor(builder.position.x) === 104 && Math.floor(builder.position.z) === 104,
    () => `the middle of the zone, not ${builder.position}`)
  await builder.type('/build note a burnt truck here', /Note left here/)

  await reviewer.type('/map approve harbor', /is not submitted/)
  const inside = SIDE * SIDE * LAYERS + 5
  const around = ((SIDE + 2 * MARGIN) ** 2 - SIDE ** 2) * LAYERS
  await builder.type('/build zone submit harbor', /is sent to the reviewers/)
  await builder.waitForMessage(new RegExp(`changes ${inside} blocks`))
  await builder.waitForMessage(new RegExp(`${around} blocks also changed`))
  await reviewer.waitForMessage(/Architect sent the zone harbor/)

  await reviewer.type('/map refuse harbor the roof is too high', /goes back to the builders/)
  await builder.waitForMessage(/must change: the roof is too high/)
  await builder.type('/build zone submit harbor', /is sent to the reviewers/)
  await reviewer.type('/map approve harbor', /is approved as it is now/)

  const zone = await readApproved('harbor')
  assert.deepEqual([zone.Width, zone.Length, zone.Height], [SIDE, SIDE, 384])
  assert.ok(Object.keys(zone.Blocks.Palette).includes('minecraft:gold_block'))
  assert.deepEqual(zone.Entities.map(entity => entity.Id), ['minecraft:armor_stand'])
  await builder.type('/build note remove', /The nearest note is removed/)
  await builder.type('/build note remove', /There is no note/)
})

test('a build made outside the game becomes a zone at its own place', async () => {
  const reviewer = await joinBuilder(server, 'Importer')
  await enterBuildMode(reviewer)
  server.run(`execute in ${BUILD} run forceload add 400 400`)
  await server.settle()
  server.run(`execute in ${BUILD} run setblock 400 80 400 stone`)
  server.run(`execute in ${BUILD} run setblock 400 72 400 stone`)
  writeFileSync(join(IMPORTS, 'kiosk.schem'), schematic({ x: 5, y: 4, z: 6 }, { x: 400, y: 70, z: 400 },
    (x, y) => y === 0 ? 'minecraft:bricks' : 'minecraft:air', [{ id: 'minecraft:armor_stand', x: 2.5, y: 1, z: 2.5 }]))
  await reviewer.type('/map import missing', /There is no file missing.schem/)

  await reviewer.type('/map import kiosk', /kiosk is in the world of the builders: 5 by 6 blocks/)

  assert.ok(await isBlock(server, BUILD, '404 70 405', 'bricks'))
  assert.ok(await isBlock(server, BUILD, '400 72 400', 'air'))
  assert.ok(await isBlock(server, BUILD, '400 80 400', 'stone'))
  assert.ok(await server.ask(
    `execute in ${BUILD} positioned 402.5 71 402.5 if entity @e[type=armor_stand,distance=..1]`, /Test passed/))
  await reviewer.type('/build zone submit kiosk', /is sent to the reviewers/)
  await reviewer.type('/map approve kiosk', /is approved as it is now/)
})

test('the line above the hotbar gives the zone', async () => {
  const builder = await joinBuilder(server, 'Reader')
  await enterBuildMode(builder)
  await builder.waitForMessage(/Outside any zone/)
  await createZone(builder, 'market', 160)

  await builder.type('/build zone go market', /market, in progress/)
})

test('a zone and its approval stay after a crash', async () => {
  const builder = await joinBuilder(server, 'Unlucky')
  await enterBuildMode(builder)
  await createZone(builder, 'tower', 224)
  await builder.type('/build zone submit tower', /is sent to the reviewers/)
  await builder.type('/map approve tower', /is approved as it is now/)
  await createZone(builder, 'bridge', 288)
  await builder.type('/build zone submit bridge', /is sent to the reviewers/)

  await server.crashAndRestart()

  assert.ok(existsSync(join(APPROVED, 'tower.schem')))
  const back = await server.join('Unlucky')
  await back.waitForMessage(/Unlucky sent the zone bridge/)
  await back.type('/build zone go tower', /tower, approved/)
})

async function createZone(builder, name, start) {
  await select(builder, `${start},70,${start}`, `${start + SIDE - 1},70,${start + SIDE - 1}`)
  await builder.type(`/build zone create ${name}`, /is created: 16 by 16 blocks/)
}

async function readApproved(name) {
  const { parsed } = await nbt.parse(readFileSync(join(APPROVED, `${name}.schem`)))
  const root = nbt.simplify(parsed)
  return root.Schematic ?? root
}
