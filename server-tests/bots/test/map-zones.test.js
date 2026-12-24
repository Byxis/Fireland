import assert from 'node:assert/strict'
import { existsSync, readFileSync } from 'node:fs'
import { join } from 'node:path'
import { after, before, test } from 'node:test'
import nbt from 'prismarine-nbt'
import {
  BUILD, enterBuildMode, joinBuilder, prepareBuildWorld, select, waitForBlock
} from '../src/builders.js'
import { FOLDER, TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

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
  await select(builder, '100,70,100', '101,70,101')
  builder.bot.chat('//set gold_block')
  await waitForBlock(server, BUILD, '101 70 101', 'gold_block')
  await server.runAndWait(`execute in ${BUILD} run summon armor_stand 100.5 71 100.5`, /Summoned/)
  await server.runAndWait(`execute in ${BUILD} run summon villager 101.5 71 100.5`, /Summoned/)
  builder.bot.chat('/build zone go harbor')
  await waitUntil(() => Math.floor(builder.position.x) === 104 && Math.floor(builder.position.z) === 104,
    () => `the middle of the zone, not ${builder.position}`)
  await builder.type('/build note a burnt truck here', /Note left here/)

  await reviewer.type('/map approve harbor', /is not submitted/)
  const inside = SIDE * SIDE * LAYERS + 4
  const around = ((SIDE + 2 * MARGIN) ** 2 - SIDE ** 2) * LAYERS
  await builder.type('/build zone submit harbor', /is submitted/)
  await builder.waitForMessage(new RegExp(`changes ${inside} blocks`))
  await builder.waitForMessage(new RegExp(`${around} blocks also changed`))
  await reviewer.waitForMessage(/Architect submitted the zone harbor/)

  await reviewer.type('/map refuse harbor the roof is too high', /goes back to the builders/)
  await builder.waitForMessage(/must change: the roof is too high/)
  await builder.type('/build', /harbor, to change the roof is too high/)
  await builder.type('/build zone submit harbor', /is submitted/)
  await reviewer.type('/map approve harbor', /is approved as it is now/)

  const zone = await readApproved('harbor')
  assert.deepEqual([zone.Width, zone.Length, zone.Height], [SIDE, SIDE, 384])
  assert.ok(Object.keys(zone.Blocks.Palette).includes('minecraft:gold_block'))
  assert.deepEqual(zone.Entities.map(entity => entity.Id), ['minecraft:armor_stand'])
  await builder.type('/build note remove', /The nearest note is removed/)
  await builder.type('/build note remove', /There is no note/)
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
  await builder.type('/build zone submit tower', /is submitted/)
  await builder.type('/map approve tower', /is approved as it is now/)
  await createZone(builder, 'bridge', 288)
  await builder.type('/build zone submit bridge', /is submitted/)

  await server.crashAndRestart()

  assert.ok(existsSync(join(APPROVED, 'tower.schem')))
  const back = await server.join('Unlucky')
  await back.waitForMessage(/Unlucky submitted the zone bridge/)
  await back.type('/build', /Build mode on|tower, approved/)
  await back.type('/build', /tower, approved/)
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
