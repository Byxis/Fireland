import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import minecraft from 'minecraft-protocol'
import { enterBunker, giveDiamond, isAt, SAFE_PLACE, writeBunkers } from '../src/bunkers.js'
import { createFaction, reachLevelTen } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const PLACE = { x: 60.5, y: -60, z: 60.5 }
const FAR_PLACE = { x: 90.5, y: -40, z: 90.5 }

let server

before(async () => {
  server = await TestServer.start()
  writeBunkers()
})
after(async () => { await server.close() })

test('only the staff sees a moderator, and the players read no false departure', async () => {
  const moderator = await joinStaff('Watcher')
  const colleague = await joinStaff('Colleague')
  const player = await server.join('Watched')
  assert.ok(player.bot.players.Watcher)

  await enter(moderator)

  await waitUntil(() => !player.bot.players.Watcher, 'a hidden moderator')
  assert.ok(colleague.bot.players.Watcher)
  const late = await server.join('Latecomer')
  assert.equal(late.bot.players.Watcher, undefined)
  await assert.rejects(player.waitForMessage(/Watcher/, 500))

  await leave(moderator, PLACE)
  await waitUntil(() => player.bot.players.Watcher, 'a visible moderator')
})

test('a moderator who falls comes back to the ground', async () => {
  const moderator = await joinStaff('Faller')
  await server.runAndWait('execute in minecraft:overworld run tp Faller 60.5 60 60.5', /Teleported Faller/)

  await enter(moderator)

  await leave(moderator, PLACE)
  assert.equal(moderator.health, 20)
})

test('a moderator on the edge of a roof comes back on the roof', async () => {
  const moderator = await joinStaff('Roofer')
  const edge = { x: 71.2, y: -49, z: 60.5 }
  await server.runAndWait('execute in minecraft:overworld run setblock 70 -50 60 stone', /Changed the block/)
  await server.teleport(moderator, edge)

  await enter(moderator)

  await leave(moderator, edge)
})

test('a moderator who falls comes back to the surface of the water, or to their respawn point above the void', async () => {
  const moderator = await joinStaff('Diver')
  await server.runAndWait('execute in minecraft:overworld run fill 28 -60 60 32 -57 64 water', /filled 100/)
  await server.runAndWait('execute in minecraft:overworld run tp Diver 30.5 -30 62.5', /Teleported Diver/)
  await enter(moderator)
  await moderator.type('/mod off', /Staff mode over/)
  await waitUntil(() => Math.abs(moderator.position.y + 56) < 2 && moderator.position.x === 30.5,
    () => `Diver on the water, not at ${moderator.position}`)

  await server.runAndWait('execute in minecraft:overworld run fill 20 -64 80 20 -61 80 air', /filled 4/)
  await server.runAndWait('execute in minecraft:overworld run tp Diver 20.5 -50 80.5', /Teleported Diver/)
  await enter(moderator)
  await moderator.type('/mod off', /Staff mode over/)
  await waitUntil(() => moderator.position.x !== 20.5 && moderator.position.y >= -60, 'the respawn point')
})

test('the list of the servers does not count a moderator', async () => {
  const moderator = await joinStaff('Uncounted')
  const before = (await readServerList()).players

  await enter(moderator)

  const { players } = await readServerList()
  assert.equal(players.online, before.online - 1)
  assert.equal((players.sample ?? []).some(player => player.name === 'Uncounted'), false)
  await leave(moderator, PLACE)
})

test('a moderator comes back above the blocks built at their place', async () => {
  const moderator = await joinStaff('Buried')
  await server.teleport(moderator, { ...PLACE, x: 40.5 })
  await enter(moderator)
  await server.runAndWait('execute in minecraft:overworld run fill 40 -60 60 40 -57 60 stone', /filled 4/)

  await leave(moderator, { ...PLACE, x: 40.5, y: -56 })
})

test('a moderator in the mode cannot die or change their game mode', async () => {
  const moderator = await joinStaff('Immortal')
  await enter(moderator)

  await server.runAndWait('execute in minecraft:overworld run tp Immortal 60.5 -300 60.5', /Teleported Immortal/)
  server.run('kill Immortal')
  await server.settle()
  server.run('gamemode creative Immortal')
  await moderator.waitForMessage(/The game mode does not change in the staff mode/)

  assert.equal(moderator.bot.game.gameMode, 'spectator')
  assert.equal(moderator.health, 20)
  await leave(moderator, PLACE)
})

test('the mode ends a combat, so a disconnection does not kill', async () => {
  const moderator = await joinStaff('Fighter')
  const player = await server.join('Opponent')
  await reachLevelTen(server, moderator)
  await reachLevelTen(server, player)
  await server.teleport(player, { ...PLACE, x: 62.5 })
  await giveDiamond(server, moderator)
  await player.hit(moderator)
  await moderator.waitForMessage(/You are in combat/)

  await enter(moderator)
  await moderator.leave()

  const back = await server.join('Fighter')
  await server.settle()
  assert.equal(back.count('diamond'), 1)
  await waitUntil(() => isAt(back, PLACE), 'the place of the fight')
})

test('a moderator in a bunker comes back to where its exit leads', async () => {
  const moderator = await joinStaff('Visitor')
  await createFaction(server, moderator, 'Watchers', 5)
  await enterBunker(server, moderator, 'Watchers')

  await enter(moderator)

  await leave(moderator, SAFE_PLACE)
})

test('a normal stop ends the mode', async () => {
  const moderator = await joinStaff('Stopper')
  await giveDiamond(server, moderator)
  await enter(moderator)
  await server.teleport(moderator, FAR_PLACE)

  await server.stop()
  await server.restart()

  await assertBack('Stopper', 1)
})

test('a crash after a save brings the moderator back with everything', async () => {
  const moderator = await joinStaff('CrashedAfter')
  await giveDiamond(server, moderator)
  await enter(moderator)
  await server.teleport(moderator, FAR_PLACE)
  await server.save()

  await server.crashAndRestart()

  await assertBack('CrashedAfter', 1)
})

test('a crash before a save forgets the mode', async () => {
  const moderator = await joinStaff('CrashedBefore')
  await giveDiamond(server, moderator)
  await server.save()
  await enter(moderator)
  await server.teleport(moderator, FAR_PLACE)

  await server.crashAndRestart()

  await assertBack('CrashedBefore', 1)
})

test('a crash after the end of the mode never brings it back wrongly', async () => {
  const moderator = await joinStaff('CrashedLate')
  await giveDiamond(server, moderator)
  await enter(moderator)
  await server.teleport(moderator, FAR_PLACE)
  await server.save()
  await leave(moderator, PLACE)

  await server.crashAndRestart()

  await assertBack('CrashedLate', 1)
  await (await server.join('CrashedLate')).type('/mod off', /You are not in the staff mode/)
})

async function joinStaff(name) {
  const player = await server.join(name)
  await server.runAndWait(`op ${name}`, new RegExp(`Made ${name} a server operator`))
  await server.teleport(player, PLACE)
  return player
}

function readServerList() {
  return minecraft.ping({ host: '127.0.0.1', port: 25599, version: '1.21.9' })
}

async function enter(player) {
  await player.type('/mod', /Staff mode on/)
  await waitUntil(() => player.bot.game.gameMode === 'spectator', `${player.name} as a spectator`)
}

async function leave(player, place) {
  await player.type('/mod off', /Staff mode over/)
  await waitUntil(() => player.bot.game.gameMode === 'survival', `${player.name} in the game`)
  await waitUntil(() => isAt(player, place), () => `${player.name} at their place, not at ${player.position}`)
}

async function assertBack(name, diamonds) {
  const player = await server.join(name)
  await waitUntil(() => isAt(player, PLACE), () => `${name} at their place, not at ${player.position}`)
  assert.equal(player.bot.game.gameMode, 'survival')
  assert.equal(player.count('diamond'), diamonds)
  await player.leave()
}
