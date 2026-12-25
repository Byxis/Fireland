import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { setTimeout as sleep } from 'node:timers/promises'
import { createFaction, reachLevelTen } from '../src/factions.js'
import { enterBunker, giveDiamond, isAt, writeBunkers } from '../src/bunkers.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const PLACE = { x: 60.5, y: -60, z: 60.5 }
const WORKSHOP = { x: 5.5, y: 64, z: 5.5 }
const MAP = 'minecraft:overworld'
const BUILD = 'minecraft:build'
const OPERATION_LIMIT = 100_000

let server

before(async () => {
  server = await TestServer.start()
  writeBunkers()
  server.run(`execute in ${BUILD} run forceload add -16 -16 15 15`)
  await server.settle()
  server.run(`execute in ${BUILD} run fill -10 63 -10 10 63 10 stone`)
  await waitForBlock(BUILD, '5 63 5', 'stone')
  await server.save()
})
after(async () => { await server.close() })

test('a builder builds with an empty inventory, and gets their own back where they entered', async () => {
  const builder = await joinBuilder('Builder')

  await enter(builder)
  assert.equal(builder.bot.inventory.items().length, 0)
  await takeCreativeItems(builder)

  await leave(builder)
  assertOwnInventory(builder)
})

test('a builder comes back where they were building', async () => {
  const builder = await joinBuilder('Returning')
  await enter(builder)
  await goToWorkshop(builder)
  await leave(builder)

  await enter(builder)

  await waitUntil(() => isAt(builder, WORKSHOP), () => `the last place, not ${builder.position}`)
  await leave(builder)
})

test('a builder leaves the world only with the mode, and nobody else enters it', async () => {
  const builder = await joinBuilder('Locked')
  const player = await joinBuilder('Curious')
  await enter(builder)

  server.run(`execute in ${MAP} run tp Locked 60 -60 60`)
  await builder.waitForMessage(/Leave the build mode first/)
  server.run(`execute in ${BUILD} run tp Curious 0 64 0`)
  await player.waitForMessage(/This world is for the builders/)
  server.run('gamemode survival Locked')
  await server.settle()

  assert.equal(builder.bot.game.gameMode, 'creative')
  assert.ok(isAt(player, PLACE))
  await leave(builder)
})

test('the commands of the game are refused in the mode, and a builder does not die', async () => {
  const builder = await joinBuilder('Commander')
  await enter(builder)

  await builder.type('/balance', /This command does not work in the build mode/)
  await builder.type('/bank', /This command does not work in the build mode/)
  await builder.type('/minecraft:give @s diamond', /This command does not work in the build mode/)
  server.run('kill Commander')
  await server.settle()

  assert.equal(builder.health, 20)
  assert.equal(builder.bot.game.gameMode, 'creative')
  await leave(builder)
  assertOwnInventory(builder)
})

test('a player in combat or in a bunker cannot build', async () => {
  const builder = await joinBuilder('Busy')
  const opponent = await server.join('Rival')
  await reachLevelTen(server, builder)
  await reachLevelTen(server, opponent)
  await server.teleport(opponent, { ...PLACE, x: 62.5 })
  await opponent.hit(builder)
  await builder.waitForMessage(/You are in combat/)

  await builder.type('/build', /You cannot build during a combat/)
  await builder.type('/mod', /Staff mode on/)
  await builder.type('/build', /Leave the staff mode first/)
  await builder.type('/mod off', /Staff mode over/)

  await createFaction(server, builder, 'Builders', 5)
  await enterBunker(server, builder, 'Builders')
  await builder.type('/build', /Leave this place before building/)
})

test('the staff mode ends the build mode first', async () => {
  const builder = await joinBuilder('Moderator')
  await enter(builder)
  await takeCreativeItems(builder)

  await builder.type('/mod', /Staff mode on/)
  await waitUntil(() => isAt(builder, PLACE), 'the place of the game')
  await builder.type('/mod off', /Staff mode over/)
  await server.settle()
  assert.equal(builder.position.y, PLACE.y)

  assertOwnInventory(builder)
  await builder.type('/build off', /You are not in the build mode/)
})

test('WorldEdit works in the world of the builders and not on the closed map, even for an operator', async () => {
  const builder = await joinBuilder('Editor')
  await select(builder, '50,-50,50', '52,-50,52')
  await builder.type('//set gold_block', /The real map is closed/)
  await server.settle()
  assert.ok(await isBlock(MAP, '51 -50 51', 'air'))

  await enter(builder)
  await goToWorkshop(builder)
  await select(builder, '1,70,1', '3,70,3')
  builder.bot.chat('//set gold_block')
  await waitForBlock(BUILD, '2 70 2', 'gold_block')
  builder.bot.chat('//undo')
  await waitForBlock(BUILD, '2 70 2', 'air')
  await leave(builder)
})

test('an undo does not change the map once it is closed again', async () => {
  const builder = await joinBuilder('Undoer')
  await quitOthers(builder)
  await builder.type('/map open', /the real map is open/)
  await select(builder, '50,-45,50', '52,-45,52')
  builder.bot.chat('//set gold_block')
  await waitForBlock(MAP, '51 -45 51', 'gold_block')

  await builder.type('/map close', /The real map is closed/)
  await builder.type('//undo', /The real map is closed/)
  await server.settle()

  assert.ok(await isBlock(MAP, '51 -45 51', 'gold_block'))
})

test('the size of an operation is limited only while somebody plays', async () => {
  const builder = await joinBuilder('Large')
  await quitOthers(builder)
  await enter(builder)
  await goToWorkshop(builder)
  await select(builder, '-20,100,-20', '35,135,35')
  const player = await server.join('Playing')
  assert.ok(56 * 36 * 56 > OPERATION_LIMIT)

  await builder.type('//set glass', /[Mm]ax/)
  await player.leave()
  await server.settle()
  builder.bot.chat('//set glass')
  await waitForBlock(BUILD, '35 135 35', 'glass')
  await leave(builder)
})

test('the map opens for a maintenance without any player, and stays open after a restart', async () => {
  const builder = await joinBuilder('Reviewer')
  await quitOthers(builder)
  const player = await server.join('Ordinary')
  await builder.type('/map open', /Still connected: Ordinary/)
  await player.leave()
  await server.settle()
  await builder.type('/map open', /the real map is open/)

  await server.stop()
  await server.restart()

  const back = await server.join('Reviewer')
  await back.waitForMessage(/The real map is open for a maintenance/)
  await select(back, '50,-40,50', '52,-40,52')
  back.bot.chat('//set gold_block')
  await waitForBlock(MAP, '51 -40 51', 'gold_block')
  await back.type('/map close', /The real map is closed/)
  await back.type('//set stone', /The real map is closed/)
})

test('a block placed by hand in creative mode is refused on the closed map', async () => {
  const builder = await joinBuilder('Handy')
  server.run('gamemode creative Handy')
  await waitUntil(() => builder.bot.game.gameMode === 'creative', 'the creative mode')
  const ground = builder.bot.blockAt(builder.position.offset(1, -1, 0).floored())

  builder.bot.dig(ground).catch(() => {})
  await builder.waitForMessage(/The real map is closed/)

  assert.ok(await isBlock(MAP, `${ground.position.x} ${ground.position.y} ${ground.position.z}`, ground.name))
})

test('the decoration of the closed map stays, even for an operator with WorldEdit', async () => {
  const builder = await joinBuilder('Decorator')
  await server.runAndWait(`execute in ${MAP} run summon armor_stand 62.5 -60 60.5 {Tags:["decor"]}`, /Summoned/)
  server.run(`execute in ${MAP} run setblock 60 -59 63 stone`)
  await server.runAndWait(`execute in ${MAP} run summon item_frame 60 -59 62 {Tags:["decor"],Facing:2b,`
    + 'Item:{id:"minecraft:diamond",count:1}}', /Summoned/)
  await builder.type('/remove itemframes 10', /The real map is closed/)
  await builder.type('/butcher -r 10', /The real map is closed/)

  server.run('gamemode creative Decorator')
  await waitUntil(() => builder.bot.game.gameMode === 'creative', 'the creative mode')
  await hit(builder, 'armor_stand')
  await builder.waitForMessage(/The real map is closed/)
  await hit(builder, 'item_frame')
  await builder.waitForMessage(/The real map is closed/)

  assert.ok(await server.ask(`execute in ${MAP} if entity @e[type=armor_stand,tag=decor]`, /Test passed/))
  assert.ok(await server.ask(`execute in ${MAP} as @e[type=item_frame,tag=decor] run data get entity @s Item`, /minecraft:diamond/))
})

test('the effects of the creative mode stay in it, and a creature hit there gives nothing', async () => {
  const builder = await joinBuilder('Drinker')
  await server.runAndWait('effect give Drinker minecraft:haste 600 1', /Applied effect/)
  await enter(builder)
  await goToWorkshop(builder)
  assert.ok(await server.ask('data get entity Drinker active_effects', /Found no elements/))
  await server.runAndWait('effect give Drinker minecraft:strength 600 4', /Applied effect/)
  await server.runAndWait(`execute in ${BUILD} run summon zombie 7.5 64 5.5 {NoAI:1b,Tags:["target"]}`, /Summoned/)

  await hit(builder, 'zombie')

  assert.ok(await server.ask(`execute in ${BUILD} unless entity @e[tag=target]`, /Test passed/))
  await leave(builder)
  assert.ok(await server.ask('execute if entity @a[name=Drinker,nbt={active_effects:[{id:"minecraft:haste"}]}]', /Test passed/))
  assert.ok(await server.ask('execute unless entity @a[name=Drinker,nbt={active_effects:[{id:"minecraft:strength"}]}]', /Test passed/))
})

test('a normal stop keeps the mode and what waits', async () => {
  const builder = await joinBuilder('Stopper')
  await enter(builder)
  await takeCreativeItems(builder)

  await server.stop()
  await server.restart()

  await assertStillBuilding('Stopper')
})

test('a crash after a save keeps the mode and what waits', async () => {
  const builder = await joinBuilder('CrashedAfter')
  await enter(builder)
  await takeCreativeItems(builder)
  await server.save()

  await server.crashAndRestart()

  await assertStillBuilding('CrashedAfter')
})

test('a crash before a save forgets the mode, with the inventory in place', async () => {
  const builder = await joinBuilder('CrashedBefore')
  await server.save()
  await enter(builder)
  await takeCreativeItems(builder)

  await server.crashAndRestart()

  await assertPlaying('CrashedBefore')
})

test('a crash after the end of the mode copies nothing', async () => {
  const builder = await joinBuilder('CrashedLate')
  await enter(builder)
  await takeCreativeItems(builder)
  await server.save()
  await leave(builder)

  await server.crashAndRestart()

  await assertStillBuilding('CrashedLate')
})

async function joinBuilder(name) {
  const player = await server.join(name)
  await server.runAndWait(`op ${name}`, new RegExp(`Made ${name} a server operator`))
  await server.teleport(player, PLACE)
  await giveDiamond(server, player)
  return player
}

async function enter(player) {
  await player.type('/build', /Build mode on/)
  await waitUntil(() => player.bot.game.gameMode === 'creative', `${player.name} in creative mode`)
  await player.bot.waitForChunksToLoad()
}

async function leave(player) {
  await player.type('/build off', /Build mode over/)
  await waitUntil(() => player.bot.game.gameMode === 'survival', `${player.name} in the game`)
  await waitUntil(() => isAt(player, PLACE), () => `${player.name} at their place, not at ${player.position}`)
  await server.settle()
  assert.equal(player.position.y, PLACE.y)
}

async function goToWorkshop(player) {
  await server.runAndWait(`execute in ${BUILD} run tp ${player.name} 5.5 64 5.5`, new RegExp(`Teleported ${player.name}`))
  await waitUntil(() => isAt(player, WORKSHOP), `${player.name} in the workshop`)
}

async function hit(player, type) {
  const target = await waitUntil(() => player.bot.nearestEntity(entity => entity.name === type), `a ${type} seen by ${player.name}`)
  await player.bot.lookAt(target.position, true)
  await player.bot.waitForTicks(12)
  player.bot.attack(target)
  await player.bot.waitForTicks(12)
}

async function takeCreativeItems(player) {
  await server.runAndWait(`give ${player.name} tnt 64`, new RegExp(`Gave 64 .*${player.name}`))
  await waitUntil(() => player.count('tnt') === 64, `the creative items of ${player.name}`)
}

function assertOwnInventory(player) {
  assert.equal(player.count('diamond'), 1)
  assert.equal(player.count('tnt'), 0)
}

async function assertStillBuilding(name) {
  const player = await server.join(name)
  await waitUntil(() => player.bot.game.gameMode === 'creative', `${name} in creative mode`)
  assert.equal(player.count('diamond'), 0)
  assert.equal(player.count('tnt'), 64)
  await leave(player)
  assertOwnInventory(player)
}

async function assertPlaying(name) {
  const player = await server.join(name)
  await waitUntil(() => isAt(player, PLACE), () => `${name} at their place, not at ${player.position}`)
  assert.equal(player.bot.game.gameMode, 'survival')
  assertOwnInventory(player)
  await player.type('/build off', /You are not in the build mode/)
}

async function quitOthers(player) {
  await server.runAndWait(`kick @a[name=!${player.name}] End`, /Kicked|No player was found/)
  await server.settle()
}

async function select(player, first, second) {
  player.bot.chat(`//pos1 ${first}`)
  player.bot.chat(`//pos2 ${second}`)
  await player.bot.waitForTicks(10)
}

async function isBlock(world, place, block) {
  return Boolean(await server.ask(`execute in ${world} if block ${place} ${block}`, /Test passed/))
}

async function waitForBlock(world, place, block) {
  for (let attempt = 0; attempt < 40; attempt++) {
    if (await isBlock(world, place, block)) {
      return
    }
    await sleep(250)
  }
  throw new Error(`No ${block} at ${place} in ${world}`)
}
