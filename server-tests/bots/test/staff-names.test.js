import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveDiamond } from '../src/bunkers.js'
import { createFaction, reachLevelTen } from '../src/factions.js'
import { FIRST_HOTBAR_SLOT, joinBoth, PLACE, textOf } from '../src/spectator.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a moderator in the mode sees every name, the factions and the combats', async () => {
  const { player, spectator } = await joinBoth(server, 'Namer', 'Named')
  const attacker = await server.join('Rival')
  await reachLevelTen(server, attacker)
  await createFaction(server, player, 'Wolves', 5)
  await server.teleport(player, PLACE)
  await server.teleport(spectator.player, { ...PLACE, x: PLACE.x + 30 })
  await server.teleport(attacker, { ...PLACE, x: PLACE.x + 15 })
  await waitUntil(() => nameTag(spectator.player, 'Named').nameTagVisibility === 'never', 'a hidden name')

  await spectator.enter()
  await waitUntil(() => nameTag(spectator.player, 'Named').nameTagVisibility === 'always', 'a visible name')
  assert.match(textOf(nameTag(spectator.player, 'Named').suffix), /Wolves/)
  assert.equal(nameTag(attacker, 'Named').nameTagVisibility, 'never')

  await server.teleport(attacker, { ...PLACE, x: 62.5 })
  await attacker.hit(player)
  await waitUntil(() => /⚔/.test(textOf(nameTag(spectator.player, 'Named').prefix)), 'the sign of the combat')

  await spectator.player.type('/mod off', /Staff mode over/)
  await waitUntil(() => nameTag(spectator.player, 'Named').nameTagVisibility === 'never', 'a hidden name')
})

test('the line above the hotbar describes the watched player', async () => {
  const { player, spectator } = await joinBoth(server, 'BarReader', 'BarTarget')
  const lines = []
  spectator.player.bot._client.on('action_bar', packet => lines.push(textOf(packet)))
  await giveDiamond(server, player)
  player.bot.setQuickBarSlot(0)

  await spectator.enter()
  await waitUntil(() => lines.some(line => /Staff mode/.test(line)), () => `the mode in ${lines}`)
  await spectator.player.type('/mod BarTarget', /You watch BarTarget/)
  await waitUntil(() => lines.some(line => /BarTarget/.test(line) && /20/.test(line) && /minecraft.diamond/.test(line)),
    () => `the player in ${lines.slice(-3)}`)
})

test('the statistics keep what a moderator does', async () => {
  const { player, spectator } = await joinBoth(server, 'Traced', 'Searched')
  await giveDiamond(server, player)
  await spectator.enter()
  await spectator.see('Searched')
  await spectator.send(FIRST_HOTBAR_SLOT)
  await waitUntil(() => player.count('diamond') === 0, 'the diamond taken')

  spectator.player.closeMenu()
  await spectator.player.type('/stats flush', /./)
  await server.settle()
  await spectator.player.type('/stats top STAFF_TOOK', /Searched: diamond/)
})

function nameTag(viewer, name) {
  return Object.values(viewer.bot.teams).find(team => name in team.membersMap) ?? {}
}
