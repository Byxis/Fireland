import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { setTimeout as sleep } from 'node:timers/promises'
import { giveItem } from '../src/items.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const INFECTION_EFFECT = 'Infested'
const VACCINATED_EFFECT = 'Luck'
const IMMUNITY_SECONDS = 600
const AWAY_MS = 10_000
const SYRINGE = 'sugar'
const STEP_SOUND = 'block.grass.step'
const GROWL_SOUND = 'entity.zombie.ambient'
const IMAGINATION_LIMIT_MS = 120_000

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('an infection is announced, shown, and removed by the staff', async () => {
  const player = await server.join('Sick')

  await infect(player, 'primary')
  await player.waitForMessage(/You caught the Primary infection/)
  await waitUntil(() => player.hasEffect(INFECTION_EFFECT), 'the effect of the infection')

  await server.runAndWait('infection cure Sick', /Sick/)
  await waitUntil(() => !player.hasEffect(INFECTION_EFFECT), 'no more effect')
})

test('an infected player alone hears steps and sees a creature, which vanishes when they come closer', async () => {
  const sick = await server.join('Dreamer')
  const friend = await server.join('Awake')

  await infect(sick, 'primary')
  const creature = await waitUntil(() => creatureSeenBy(sick), 'an imagined creature', IMAGINATION_LIMIT_MS)
  assert.equal(creatureSeenBy(friend), undefined)
  assert.ok(!await server.ask('execute if entity @e[type=zombie]', /Test passed/))
  assert.ok(creature.position.distanceTo(sick.position) > 8)

  await server.teleport(sick, creature.position.offset(3, 0, 0))
  await waitUntil(() => !creatureSeenBy(sick), 'no more creature', 1_000)

  await waitUntil(() => sick.hasHeard(STEP_SOUND), 'imagined steps', IMAGINATION_LIMIT_MS)
  assert.ok(sick.hasHeard(GROWL_SOUND))
  assert.ok(!friend.hasHeard(STEP_SOUND) && !friend.hasHeard(GROWL_SOUND))
})

test('the antidote heals the primary infection, not the mycelial one', async () => {
  const player = await server.join('Patient')
  await giveItem(server, player, SYRINGE, 'Seringueantidote', 2)

  await infect(player, 'mycelial')
  await use(player)
  await player.waitForMessage(/This remedy would do nothing now/)
  assert.equal(player.count(SYRINGE), 2)

  await infect(player, 'primary')
  await use(player)
  await player.waitForMessage(/Your infection is healed/)
  await waitUntil(() => player.count(SYRINGE) === 1, 'one syringe used')
  await waitUntil(() => !player.hasEffect(INFECTION_EFFECT), 'no more effect')
})

test('the combat stimulant gives speed for two minutes and heals for ten seconds', async () => {
  const player = await server.join('Stimulated')
  await giveItem(server, player, SYRINGE, 'Stimulant')

  await use(player)

  await player.waitForMessage(/The stimulant is working/)
  await waitUntil(() => player.effectSeconds('Speed') === 120, 'the speed')
  assert.equal(player.effectSeconds('Regeneration'), 10)
})

test('a friend is healed with a single syringe', async () => {
  const healer = await server.join('Healer')
  const friend = await server.join('Friend')
  await infect(friend, 'mycelial')
  await giveItem(server, healer, SYRINGE, 'Seringueantifongique', 2)

  await healer.useOn(friend, SYRINGE)

  await healer.waitForMessage(/You used .* on Friend/)
  await friend.waitForMessage(/Your infection is healed/)
  await waitUntil(() => healer.count(SYRINGE) === 1, 'one syringe used')
})

test('a vaccine protects a healthy player, and makes an infection worse', async () => {
  const healthy = await server.join('Healthy')
  const infected = await server.join('TooLate')
  await giveItem(server, healthy, SYRINGE, 'Vaccinprototype', 2)
  await giveItem(server, infected, SYRINGE, 'Vaccinprototype')
  await infect(infected, 'primary')

  await use(healthy)
  await healthy.waitForMessage(/You are immune/)
  await use(healthy)
  await healthy.waitForMessage(/This remedy would do nothing now/)
  assert.equal(healthy.count(SYRINGE), 1)

  await use(infected)
  await infected.waitForMessage(/The vaccine made your infection worse/)
  await infected.waitForMessage(/You caught the Bubonic infection/)
})

test('the vaccinated state shows the time left, which goes on while the player is away', async () => {
  const player = await server.join('Vaccinated')
  await giveItem(server, player, SYRINGE, 'Vaccinprototype')

  await use(player)
  await waitUntil(() => player.effectSeconds(VACCINATED_EFFECT) === IMMUNITY_SECONDS, 'the ten minutes of immunity')
  await player.leave()
  await server.settle()
  await sleep(AWAY_MS)

  const back = await server.join('Vaccinated')
  await waitUntil(() => back.hasEffect(VACCINATED_EFFECT), 'the state after the return')
  await waitUntil(() => back.effectSeconds(VACCINATED_EFFECT) <= IMMUNITY_SECONDS - AWAY_MS / 1000, 'the corrected time')
})

test('the berserker serum kills an infected player and is not dropped', async () => {
  const player = await server.join('Berserker')
  await giveItem(server, player, SYRINGE, 'Serumberserker')
  await infect(player, 'primary')

  await use(player)

  await player.waitForMessage(/the serum killed you/)
  await waitUntil(() => player.health === 0, 'the death')
  await respawn(player)
  assert.equal(player.count(SYRINGE), 0)
  assert.equal(player.hasEffect(INFECTION_EFFECT), false)
})

test('leaving does not end an infection', async () => {
  const player = await server.join('Absent')
  await infect(player, 'keratinic')
  await player.leave()
  await server.settle()

  const back = await server.join('Absent')

  await waitUntil(() => back.hasEffect(INFECTION_EFFECT), 'the effect of the infection')
})

test('a crash gives back the infection and the syringe together', async () => {
  const player = await server.join('CrashedCure')
  await giveItem(server, player, SYRINGE, 'Seringueantidote')
  await infect(player, 'primary')
  await server.save()
  await use(player)
  await player.waitForMessage(/Your infection is healed/)

  await server.crashAndRestart()

  const back = await server.join('CrashedCure')
  await waitUntil(() => back.hasEffect(INFECTION_EFFECT), 'the effect of the infection')
  assert.equal(back.count(SYRINGE), 1)
})

test('a crash after a save keeps a healed player healthy and without the syringe', async () => {
  const player = await server.join('SavedCure')
  await giveItem(server, player, SYRINGE, 'Seringueantidote')
  await infect(player, 'primary')
  await use(player)
  await player.waitForMessage(/Your infection is healed/)
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('SavedCure')
  await server.settle()
  assert.equal(back.hasEffect(INFECTION_EFFECT), false)
  assert.equal(back.count(SYRINGE), 0)
})

async function infect(player, kind) {
  await server.runAndWait(`infection give ${player.name} ${kind}`, new RegExp(`${player.name} est maintenant infecté`))
}

function creatureSeenBy(player) {
  return Object.values(player.bot.entities).find(entity => entity.name === 'zombie')
}

async function use(player) {
  await player.bot.waitForTicks(25)
  await player.use(SYRINGE)
}

async function respawn(player) {
  await player.bot.waitForTicks(20)
  player.bot.respawn()
  await player.bot.waitForTicks(20)
}
