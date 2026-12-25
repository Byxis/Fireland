import assert from 'node:assert/strict'
import { after, before, beforeEach, test } from 'node:test'
import { createFaction, joinFaction } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const DOORSTEP = { x: 90.5, y: -60, z: 88.5 }
const ENTRANCE = { x: 90.5, y: -60, z: 90.5 }
const HALL = { x: 0.5, y: 64, z: 0.5 }
const TROPHY = 'paper'
const LUGGAGE = 'diamond'
const TRAVEL_LIMIT_MS = 15_000
const START_BUTTON = 'lime_stained_glass_pane'
const INVITE_BUTTON = 'yellow_stained_glass_pane'
const LEAVE_BUTTON = 'red_stained_glass_pane'
const ESCAPE_SLOT = 10
const DEADLY_SLOT = 13
const FIRST_GUEST_SLOT = 0
const SPAWN_MS = 4_000
const NEAR_HALL = 'execute in minecraft:essaim positioned 0 64 0'
const MONSTERS = '@e[type=zombie,distance=..30]'

let server

before(async () => {
  server = await TestServer.start()
  await prepareMap()
})
beforeEach(() => server.run('essaim close cave'))
after(async () => { await server.close() })

test('the frame refuses a player without faction, then one who has not unlocked the nest', async () => {
  await openNest()
  const player = await server.join('Stranger')
  await server.teleport(player, DOORSTEP)
  await player.clickFrame()
  await player.waitForMessage(/A faction is needed/)

  await createFaction(server, player, 'Curieux')
  await player.clickFrame()
  await player.waitForMessage(/not unlocked yet/)
})

test('a move during the countdown cancels the travel', async () => {
  await openNest()
  const player = await explorer('Restless', 'Agites')
  await server.teleport(player, DOORSTEP)
  await player.clickFrame()
  await player.bot.waitForTicks(20)
  await server.teleport(player, { x: 93.5, y: -60, z: 88.5 })
  await new Promise(resolve => setTimeout(resolve, TRAVEL_LIMIT_MS))

  assert.equal(isAt(player, HALL), false)
})

test('a group enters, clears a wave, wins and comes back with the reward', async () => {
  await openNest()
  const leader = await explorer('Guide', 'Speleos')
  const member = await server.join('Follower')
  await joinFaction(server, leader, member, 'Speleos')
  await unlock(member)
  const before = await leader.tokens()

  await enter(leader)
  await server.teleport(member, DOORSTEP)
  await member.clickFrame()
  await member.waitForMessage(/A group is already in this nest/)
  await invite(leader, member)
  await startExpedition(leader)
  await member.waitForMessage(/The expedition starts/)
  await clearWave()
  server.run('essaim finish cave')

  await leader.waitForMessage(/Expedition complete/)
  await member.waitForMessage(/You receive 12 tokens/)
  assert.equal(await leader.tokens(), before + 12)
  await waitUntil(() => leader.count(TROPHY) === 1 && member.count(TROPHY) === 1, 'a trophy each')
  await leaveByFrame(leader)
  await leaveByFrame(member)
})

test('a crash before the save cancels the success, its tokens and its trophy together', async () => {
  await openNest()
  const leader = await explorer('CrashedHero', 'Malchanceux')
  const before = await leader.tokens()
  await server.save()
  await enter(leader)
  await startExpedition(leader)
  server.run('essaim finish cave')
  await leader.waitForMessage(/You receive 12 tokens/)

  await server.crashAndRestart()

  const back = await server.join('CrashedHero')
  assert.equal(await back.tokens(), before)
  assert.equal(back.count(TROPHY), 0)
  assert.equal(isAt(back, HALL), false)
  await openNest()
  await enter(back)
  await startExpedition(back)
  server.run('essaim finish cave')
  await back.waitForMessage(/You receive 12 tokens/)
})

test('a crash after the save keeps the success, its tokens and its trophy, and frees the player', async () => {
  await openNest()
  const leader = await explorer('SavedHero', 'Chanceux')
  const before = await leader.tokens()
  await enter(leader)
  await startExpedition(leader)
  server.run('essaim finish cave')
  await leader.waitForMessage(/You receive 12 tokens/)
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('SavedHero')
  assert.equal(await back.tokens(), before + 12)
  assert.equal(back.count(TROPHY), 1)
  await waitUntil(() => !isAt(back, HALL), 'SavedHero out of the nest')
})

test('a death with the first difficulty keeps the inventory and ends the lonely expedition', async () => {
  await openNest()
  const leader = await explorer('Clumsy', 'Maladroits')
  await server.runAndWait(`give Clumsy ${LUGGAGE} 3`, /Gave 3/)
  await enter(leader)
  await startExpedition(leader)

  await server.runAndWait('kill Clumsy', /Killed Clumsy/)
  await leader.bot.waitForTicks(20)
  leader.bot.respawn()

  await waitUntil(() => leader.bot.game.dimension !== 'essaim', 'Clumsy in the main world')
  await waitUntil(() => leader.count(LUGGAGE) === 3, 'the luggage')
  await server.runAndWait('essaim info cave', /libre/)
})

test('a disconnection during an expedition kills', async () => {
  await openNest()
  const leader = await explorer('Quitter', 'Fuyards')
  await enter(leader)
  await startExpedition(leader)
  await leader.leave()
  await server.settle()

  await server.runAndWait('essaim info cave', /libre/)
  const back = await server.join('Quitter')
  await waitUntil(() => !isAt(back, HALL), 'Quitter out of the nest')
})

test('the staff forces a player into a started expedition, beside the leader and with the reward', async () => {
  await openNest()
  const leader = await explorer('Captain', 'Marins')
  const late = await server.join('Latecomer')
  const before = await late.tokens()
  await enter(leader)
  await startExpedition(leader)
  await server.runAndWait('execute in minecraft:essaim run tp Captain 7.5 64 -7.5', /Teleported Captain/)

  await server.runAndWait('essaim forcejoin cave Latecomer', /Latecomer/)
  await waitUntil(() => isAt(late, { x: 7.5, y: 64, z: -7.5 }), () => `Latecomer beside the leader, not at ${late.position}`)
  server.run('essaim finish cave')

  await late.waitForMessage(/You receive 12 tokens/)
  assert.equal(await late.tokens(), before + 12)
})

test('a death with the second difficulty loses the inventory, and nothing stays on the ground', async () => {
  await openNest()
  const leader = await explorer('Doomed', 'Condamnes')
  await server.runAndWait(`give Doomed ${LUGGAGE} 3`, /Gave 3/)
  await enter(leader)
  await startExpedition(leader, DEADLY_SLOT)

  await server.runAndWait('kill Doomed', /Killed Doomed/)
  await leader.bot.waitForTicks(40)
  leader.bot.respawn()

  await waitUntil(() => leader.bot.game.dimension !== 'essaim', 'Doomed in the main world')
  assert.equal(leader.count(LUGGAGE), 0)
  assert.equal(await server.ask(`${NEAR_HALL} if entity @e[type=item,distance=..30]`, /Count: (\d+)/), undefined)
})

test('a second connection with the same account does not save a player from the second difficulty', async () => {
  await openNest()
  const leader = await explorer('Twin', 'Jumeaux')
  await server.runAndWait(`give Twin ${LUGGAGE} 3`, /Gave 3/)
  await enter(leader)
  await startExpedition(leader, DEADLY_SLOT)

  const twin = await server.join('Twin')

  assert.equal(twin.count(LUGGAGE), 0)
  await server.runAndWait('essaim info cave', /libre/)
})

test('a kick by the staff brings the player back to the entrance with their inventory', async () => {
  await openNest()
  const leader = await explorer('Kicked', 'Expulses')
  await server.runAndWait(`give Kicked ${LUGGAGE} 3`, /Gave 3/)
  await enter(leader)
  await startExpedition(leader, DEADLY_SLOT)
  await server.runAndWait('kick Kicked', /Kicked Kicked/)

  const back = await server.join('Kicked')

  assert.equal(back.count(LUGGAGE), 3)
  assert.equal(isAt(back, ENTRANCE), true)
})

test('a moderator who enters the staff mode leaves the group, stays inside, and comes back to the entrance', async () => {
  await openNest()
  const moderator = await explorer('NestMod', 'Guetteurs')
  const member = await server.join('Follower2')
  await server.runAndWait('op NestMod', /Made NestMod/)
  await enter(moderator)
  await startExpedition(moderator)
  await server.runAndWait('give NestMod diamond', /Gave 1/)

  await moderator.type('/mod', /Staff mode on/)
  await server.settle()
  assert.ok(isAt(moderator, HALL))
  await moderator.type('/mod off', /Staff mode over/)

  await waitUntil(() => isAt(moderator, ENTRANCE), () => `NestMod at the entrance, not at ${moderator.position}`)
  assert.equal(moderator.count(LUGGAGE), 1)
  assert.equal(member.health, 20)
})

test('the staff mode cancels a trip', async () => {
  await openNest()
  const moderator = await explorer('TripMod', 'Voyageurs')
  await server.runAndWait('op TripMod', /Made TripMod/)
  await server.teleport(moderator, DOORSTEP)
  await moderator.clickFrame()
  await moderator.bot.waitForTicks(20)

  await moderator.type('/mod', /Staff mode on/)
  await new Promise(resolve => setTimeout(resolve, TRAVEL_LIMIT_MS))
  await moderator.type('/mod off', /Staff mode over/)

  await waitUntil(() => isAt(moderator, DOORSTEP), () => `TripMod at the door, not at ${moderator.position}`)
})

async function prepareMap() {
  await server.runAndWait('forceload add 90 90', /force loaded/)
  await server.runAndWait('setblock 90 -59 86 stone', /Changed/)
  await server.runAndWait(`summon item_frame 90 -59 87 ${frame()}`, /Summoned/)
  await server.runAndWait('execute in minecraft:essaim run forceload add -16 -16 16 16', /force loaded/)
  await server.runAndWait('execute in minecraft:essaim run fill -10 63 -10 10 63 10 stone', /filled/)
  await server.runAndWait('execute in minecraft:essaim run setblock 0 65 -2 stone', /Changed/)
  await server.runAndWait(`execute in minecraft:essaim run summon item_frame 0 65 -1 ${frame()}`, /Summoned/)
}

function frame() {
  return '{Facing:3b,Fixed:1b,BukkitValues:{"fireland:nest":"cave"}}'
}

async function openNest() {
  await server.settle()
  await server.runAndWait('essaim open cave', /ouvert/)
}

async function explorer(name, faction) {
  const player = await server.join(name)
  await createFaction(server, player, faction)
  await unlock(player)
  return player
}

async function unlock(player) {
  await server.runAndWait(`lp user ${player.name} permission set fireland.nest.access.cave true`, /Set fireland|already has/)
}

async function enter(player) {
  await server.teleport(player, DOORSTEP)
  await player.clickFrame()
  await player.waitForMessage(/Welcome to the nest Cave/, TRAVEL_LIMIT_MS)
  await waitUntil(() => isAt(player, HALL), () => `${player.name} in the hall, not at ${player.position}`)
  await player.bot.waitForChunksToLoad()
}

async function invite(leader, member) {
  await leader.openMenu(() => leader.clickFrame())
  await leader.follow(INVITE_BUTTON)
  await leader.click(FIRST_GUEST_SLOT)
  await member.waitForMessage(/invites you to the nest Cave/)
  assert.equal(isAt(member, HALL), false)
  await member.clickFrame()
  await leader.waitForMessage(/Follower joined the group/, TRAVEL_LIMIT_MS)
  await waitUntil(() => isAt(member, HALL), 'the member in the hall')
}

async function startExpedition(leader, difficulty = ESCAPE_SLOT) {
  await leader.openMenu(() => leader.clickFrame())
  await leader.follow(START_BUTTON)
  await leader.click(difficulty)
  await leader.waitForMessage(/The expedition starts/)
}

async function clearWave() {
  server.run('essaim spawner activate cave first')
  await new Promise(resolve => setTimeout(resolve, SPAWN_MS))
  assert.equal((await server.ask(`${NEAR_HALL} if entity ${MONSTERS}`, /Count: (\d+)/))?.[1], '2')
  await server.runAndWait(`${NEAR_HALL} run kill ${MONSTERS}`, /Killed/)
  await server.settle()
  await server.runAndWait('execute in minecraft:essaim if block 5 64 0 gold_block run say open', /\[Server\] open/)
}

async function leaveByFrame(player) {
  await player.openMenu(() => player.clickFrame())
  await player.click(player.slotOf(LEAVE_BUTTON))
  await waitUntil(() => isAt(player, ENTRANCE), () => `${player.name} at the entrance, not at ${player.position}`)
}

function isAt(player, place) {
  return Math.hypot(player.position.x - place.x, player.position.y - place.y, player.position.z - place.z) < 1.5
}
