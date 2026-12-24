import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveMoney, reachLevelTen } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const PORT_SLOT = 11
const PORT = { x: 400.5, z: 0.5 }
const DEPARTURE = { x: 380.5, y: -60, z: 40.5 }

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a travel needs money, and is paid once at the arrival', async () => {
  const player = await server.join('Traveler')
  await choosePort(player)
  await player.waitForMessage(/You do not have enough money/)

  await giveMoney(server, player, 700)
  await choosePort(player)

  await player.waitForMessage(/You paid 500 \$/)
  await waitUntil(() => isAt(player, PORT), 'Traveler at the port')
  assert.equal(await player.money(), '200')
})

test('a player who moves stays there and pays nothing', async () => {
  const player = await server.join('Restless')
  await server.teleport(player, DEPARTURE)
  await giveMoney(server, player, 500)

  await choosePort(player)
  await player.waitForMessage(/Leaving in/)
  player.bot.setControlState('forward', true)
  await player.waitForMessage(/You moved, so the departure is cancelled/)
  player.bot.clearControlStates()

  assert.equal(await player.money(), '500')
  assert.equal(isAt(player, PORT), false)
})

test('nobody flees a fight or an infection with the heliport', async () => {
  const fugitive = await server.join('Fugitive')
  const hunter = await server.join('Hunter')
  await giveMoney(server, fugitive, 500)
  await reachLevelTen(server, fugitive)
  await reachLevelTen(server, hunter)
  await server.runAndWait('infection give Fugitive primary', /Fugitive est maintenant infecté/)
  await choosePort(fugitive)
  await fugitive.waitForMessage(/You cannot leave, because you are infected/)
  await server.runAndWait('infection cure Fugitive', /Fugitive/)

  await server.teleport(fugitive, DEPARTURE)
  await server.teleport(hunter, { ...DEPARTURE, z: DEPARTURE.z + 2 })
  await hunter.hit(fugitive)
  await choosePort(fugitive)

  await fugitive.waitForMessage(/You cannot leave, because you are in combat/)
  assert.equal(await fugitive.money(), '500')
})

test('a crash gives back the place and the money together', async () => {
  const player = await server.join('Stranded')
  await server.teleport(player, DEPARTURE)
  await giveMoney(server, player, 500)
  await server.save()
  await choosePort(player)
  await player.waitForMessage(/You paid 500 \$/)

  await server.crashAndRestart()

  const back = await server.join('Stranded')
  await waitUntil(() => isAt(back, DEPARTURE), 'Stranded at the departure')
  assert.equal(await back.money(), '500')
})

async function choosePort(player) {
  await player.openMenu(() => server.run(`heliport open ${player.name}`))
  await player.click(PORT_SLOT)
}

function isAt(player, place) {
  return Math.hypot(player.position.x - place.x, player.position.z - place.z) < 2
}
