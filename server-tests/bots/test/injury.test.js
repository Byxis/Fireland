import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveItem } from '../src/items.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const BROKEN_LEG_EFFECT = 'Oozing'
const MORPHINE = 'sugar'
const FALLS = 12

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a fall ends up breaking a leg, and morphine heals it', async () => {
  const player = await server.join('Faller')
  await giveItem(server, player, MORPHINE, 'Seringuemorphine', 2)
  await player.use(MORPHINE)
  await player.waitForMessage(/There is no broken leg to heal/)
  assert.equal(player.count(MORPHINE), 2)

  await breakLeg(player)
  await player.use(MORPHINE)

  await player.waitForMessage(/You healed your leg/)
  await waitUntil(() => !player.hasEffect(BROKEN_LEG_EFFECT), 'no more effect')
  await waitUntil(() => player.count(MORPHINE) === 1, 'one syringe used')
})

test('a friend heals a broken leg', async () => {
  const injured = await server.join('Injured')
  const nurse = await server.join('Nurse')
  await giveItem(server, nurse, MORPHINE, 'Seringuemorphine')
  await breakLeg(injured)
  await server.teleport(nurse, { x: 41.5, y: -60, z: 40.5 })

  await nurse.useOn(injured, MORPHINE)

  await nurse.waitForMessage(/You healed the leg of Injured/)
  await injured.waitForMessage(/Nurse healed your leg/)
})

test('a broken leg stays after a reconnection and heals with the death', async () => {
  const player = await server.join('Limping')
  await breakLeg(player)
  await player.leave()
  await server.settle()

  const back = await server.join('Limping')
  await waitUntil(() => back.hasEffect(BROKEN_LEG_EFFECT), 'the broken leg')
  await server.runAndWait('kill Limping', /Killed Limping/)
  await back.bot.waitForTicks(20)
  back.bot.respawn()

  await waitUntil(() => !back.hasEffect(BROKEN_LEG_EFFECT), 'no more broken leg')
})

test('a crash gives back the broken leg and the morphine together', async () => {
  const player = await server.join('CrashedLeg')
  await giveItem(server, player, MORPHINE, 'Seringuemorphine')
  await breakLeg(player)
  await server.save()
  await player.use(MORPHINE)
  await player.waitForMessage(/You healed your leg/)

  await server.crashAndRestart()

  const back = await server.join('CrashedLeg')
  await waitUntil(() => back.hasEffect(BROKEN_LEG_EFFECT), 'the broken leg')
  assert.equal(back.count(MORPHINE), 1)
})

async function breakLeg(player) {
  await server.runAndWait(`effect give ${player.name} minecraft:instant_health 1 5`, /Applied effect/)
  for (let fall = 0; fall < FALLS && !player.hasEffect(BROKEN_LEG_EFFECT); fall++) {
    await server.teleport(player, { x: 40.5, y: -44, z: 40.5 })
    await waitUntil(() => player.bot.entity.onGround && player.position.y < -59, `${player.name} on the ground`)
    await server.runAndWait(`effect give ${player.name} minecraft:instant_health 1 5`, /Applied effect/)
  }
  await waitUntil(() => player.hasEffect(BROKEN_LEG_EFFECT), `a broken leg after ${FALLS} falls`)
}
