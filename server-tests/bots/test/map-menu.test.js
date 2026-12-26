import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { Vec3 } from 'vec3'
import { BUILD, enterBuildMode, joinBuilder, prepareBuildWorld, waitForBlock } from '../src/builders.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const FLOOR = 63
/** Away from the places that an update must keep. */
const CENTER = 48
/** A corner has one post, and a side has one wall seen from both sides. */
const POSTS = 4
const WALLS = 8

let server

before(async () => {
  server = await TestServer.start()
  await prepareBuildWorld(server)
  server.run(`execute in ${BUILD} run forceload add 38 38 58 58`)
  await server.settle()
  server.run(`execute in ${BUILD} run fill 38 ${FLOOR} 38 58 ${FLOOR} 58 stone`)
  await waitForBlock(server, BUILD, `48 ${FLOOR} 48`, 'stone')
})
after(async () => { await server.close() })

test('a zone goes from two clicks to the next update with the menu only', async () => {
  const builder = await joinBuilder(server, 'Mason')
  const reviewer = await joinBuilder(server, 'Critic')
  await enterBuildMode(builder)
  await stand(builder, CENTER)
  await builder.openMenu(() => builder.bot.chat('/build'))
  await builder.click(builder.slotOf('debug_stick'))
  await builder.waitForMessage(/Click on the first corner/)
  await clickOn(builder, 40, 40)
  await builder.waitForMessage(/Click on the opposite corner/)
  await waitForBorder(builder, POSTS, WALLS)
  await clickOn(builder, 55, 55)
  assert.deepEqual((await builder.readDialog()).buttons, ['Create the zone', 'Cancel'])
  builder.clickDialog('Create the zone', '!?')
  await builder.readDialog()
  builder.clickDialog('Create the zone', 'Old Plaza')
  await builder.waitForMessage(/The zone old-plaza is created: 16 by 16 blocks/)
  assert.equal(builder.count('debug_stick'), 0)

  await builder.openMenu(() => builder.bot.chat('/build'))
  await builder.click(builder.slotOf('writable_book'))
  await builder.waitForMessage(/old-plaza is sent to the reviewers/)
  await reviewer.waitForMessage(/Mason sent the zone old-plaza. \[Go and see\]/)

  await reviewer.type('/build zone go old-plaza', /Build mode on/)
  await waitUntil(() => Math.floor(reviewer.position.x) === CENTER && Math.floor(reviewer.position.z) === CENTER,
    () => `the middle of the zone, not ${reviewer.position}`)
  await reviewer.openMenu(() => reviewer.bot.chat('/build'))
  await reviewer.click(reviewer.slotOf('red_concrete'))
  assert.equal((await reviewer.readDialog()).title, 'Refuse old-plaza')
  reviewer.clickDialog('Refuse', 'no roof')
  await builder.waitForMessage(/must change: no roof \[Go there\]/)

  await builder.openMenu(() => builder.bot.chat('/build'))
  await builder.click(builder.slotOf('writable_book'))
  await builder.waitForMessage(/old-plaza is sent to the reviewers/)
  await reviewer.openMenu(() => reviewer.bot.chat('/build'))
  await reviewer.click(reviewer.slotOf('lime_concrete'))
  await reviewer.waitForMessage(/old-plaza is approved as it is now/)

  await reviewer.openMenu(() => reviewer.bot.chat('/build'))
  await reviewer.click(reviewer.slotOf('barrier'))
  await reviewer.readDialog()
  reviewer.clickDialog('Yes')
  await reviewer.waitForMessage(/old-plaza is deleted/)
  await waitForBorder(builder, 0, 0)
  await builder.leave()
  await reviewer.leave()
})

test('each builder sees the borders and hides them', async () => {
  const builder = await joinBuilder(server, 'Painter')
  const other = await joinBuilder(server, 'Sculptor')
  await enterBuildMode(builder)
  await enterBuildMode(other)
  await stand(builder, CENTER)
  await stand(other, CENTER)
  builder.bot.chat('//pos1 40,64,40')
  await builder.bot.waitForTicks(10)
  builder.bot.chat('//pos2 55,64,55')
  await builder.bot.waitForTicks(10)
  await builder.type('/build zone create yard', /is created/)
  await waitForBorder(builder, POSTS, WALLS)
  await waitForBorder(other, POSTS, WALLS)

  await builder.openMenu(() => builder.bot.chat('/build'))
  await builder.openMenu(() => builder.click(builder.slotOf('arrow')))
  await builder.openMenu(() => builder.click(builder.slotOf('lime_dye')))
  await waitForBorder(builder, 0, 0)
  await waitForBorder(other, POSTS, WALLS)

  await stand(other, 38)
  await waitForBorder(other, POSTS, WALLS + 1)
  await other.type('/build off', /Build mode over/)
  await builder.leave()
  await server.settle()
  assert.ok(await server.ask(`execute in ${BUILD} unless entity @e[type=block_display,distance=0..]`, /Test passed/))
})

async function stand(player, x) {
  await server.runAndWait(`execute in ${BUILD} run tp ${player.name} ${x}.5 64 ${CENTER}.5`, /Teleported/)
  await player.bot.waitForTicks(10)
}

async function clickOn(player, x, z) {
  await player.bot.lookAt(new Vec3(x + 0.5, FLOOR + 1, z + 0.5), true)
  await player.bot.waitForTicks(5)
  player.bot.activateItem()
}

/** The real map has a text of its own, under the zero height, which a bot remembers. */
function count(player, kind) {
  return Object.values(player.bot.entities)
    .filter(entity => entity.name === kind && (kind !== 'text_display' || entity.position.y >= 0)).length
}

function waitForBorder(player, posts, walls) {
  return waitUntil(() => count(player, 'block_display') === posts && count(player, 'text_display') === walls,
    () => `${posts} posts and ${walls} walls, not ${count(player, 'block_display')} and ${count(player, 'text_display')}`)
}
