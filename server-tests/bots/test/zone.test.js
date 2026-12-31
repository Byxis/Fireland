import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { runSql } from '../src/database.js'
import { createFaction, fillTreasury, giveMoney, joinFaction } from '../src/factions.js'
import { TestServer } from '../src/test-server.js'

const CAPTURE_LIMIT_MS = 90_000
const CAPTURE_PRICE = 4000
const TRAVEL_PRICE = 20_000
const ZONES_SLOT = 32
const HARBOR = { x: 300.5, y: -60, z: 0.5 }
const MINE = { x: 500.5, y: -60, z: 0.5 }
const TOWER = { x: 700.5, y: -60, z: 0.5 }
const FAR = { x: 400.5, y: -60, z: 0.5 }
const PRESENCE_TICKS = 40

let server
let staff

before(async () => {
  server = await TestServer.start()
  staff = await server.join('Staff')
  await server.runAndWait('op Staff', /Made Staff a server operator/)
  await createZone('harbor', HARBOR)
  await createZone('mine', MINE)
  await createZone('tower', TOWER)
  await server.save()
})
after(async () => { await server.close() })

test('the staff cannot create a zone twice, nor with a wrong name or value', async () => {
  await staff.type('/zone create harbor 5', /The zone harbor already exists/)
  await staff.type('/zone create Port 5', /The name of a zone only has small letters/)
  await staff.type('/zone set harbor capture-minutes 0', /The value capture-minutes is at least 1/)
})

test('a player without permission does not see the command', async () => {
  const player = await server.join('Nobody')
  await player.type('/zone create mine2 5', /Unknown or incomplete command/)
})

test('a faction without the perk captures nothing', async () => {
  const leader = await server.join('NoPerk')
  await createFaction(server, leader, 'Vers')
  await server.teleport(leader, HARBOR)
  await leader.waitForMessage(/You enter the zone Harbor/)

  await assert.rejects(leader.waitForMessage(/is capturing the zone/, 8_000))
})

test('a capture gives the zone, and a crash before the save takes it back', async () => {
  const leader = await capturer('Crashed', 'Loups')
  await server.save()
  await capture(leader, HARBOR, 'Harbor', 'Loups')
  await server.crashAndRestart()

  const back = await server.join('Crashed')
  await leaveAndReturn(back, HARBOR)
  await back.waitForMessage(/You enter the zone Harbor\./)
})

test('a saved capture is kept after a crash, and pays each day once', async () => {
  const leader = await capturer('Saved', 'Tigres')
  await capture(leader, MINE, 'Mine', 'Tigres')
  await server.save()
  await server.crashAndRestart()

  const back = await server.join('Saved')
  await server.teleport(back, MINE)
  await back.waitForMessage(/You enter the zone Mine, controlled by Tigres/)
  assert.equal(await treasury(back, 'Tigres'), 0)

  await server.stop()
  runSql("UPDATE faction_zone_owners SET paid_on = paid_on - INTERVAL 1 DAY WHERE zone = 'mine'")
  await server.restart()
  const later = await server.join('Saved')
  assert.equal(await treasury(later, 'Tigres'), 500)

  await server.stop()
  await server.restart()
  assert.equal(await treasury(await server.join('Saved'), 'Tigres'), 500)
})

test('a zone held until the end pays the faction and the participants, even those who are away', async () => {
  const leader = await capturer('Holder', 'Pumas')
  await capture(leader, HARBOR, 'Harbor', 'Pumas')
  await server.stop()
  runSql("UPDATE faction_zone_owners SET captured_at = captured_at - INTERVAL 8 DAY, paid_on = paid_on - INTERVAL 8 DAY WHERE zone = 'harbor'")

  await server.restart()
  await server.settle()

  const back = await server.join('Holder')
  assert.equal(await back.tokens(), 20)
  assert.equal(await treasury(back, 'Pumas') > 2000, true)
  const witness = await server.join('Witness')
  await server.teleport(witness, HARBOR)
  await witness.waitForMessage(/You enter the zone Harbor\./)
})

test('two factions in the circle stop the capture', async () => {
  const one = await capturer('OneSide', 'Chats')
  const other = await capturer('OtherSide', 'Chiens')
  await server.teleport(one, TOWER)
  await one.waitForMessage(/The faction Chats is capturing the zone Tower/, 20_000)
  await server.teleport(other, TOWER)
  await one.bot.waitForTicks(40)

  const before = await barOf(one)
  await one.bot.waitForTicks(100)

  assert.equal(await barOf(one), before)
  await one.leave()
  await other.leave()
})

test('a member teleports to a zone of the faction once an hour, for a price', async () => {
  const leader = await server.join('Traveler')
  const member = await server.join('Companion')
  await createFaction(server, leader, 'Cigognes', 6)
  await joinFaction(server, leader, member, 'Cigognes')
  await fillTreasury(server, leader, CAPTURE_PRICE)
  await leader.type('/faction perk zone-capture', /The faction unlocked/)
  await fillTreasury(server, leader, TRAVEL_PRICE)
  await leader.type('/faction perk zone-teleport', /The faction unlocked/)
  staff = await server.join('Staff')
  await server.runAndWait('zone delete tower', /Tower/i)
  await createZone('tower', TOWER)
  await capture(leader, TOWER, 'Tower', 'Cigognes')
  await server.teleport(leader, FAR)
  await giveMoney(server, leader, 1200)

  await askTravel(leader, 'Tower')
  await leader.waitForMessage(/arrival place of this zone is not chosen/)
  await server.teleport(staff, { ...TOWER, x: TOWER.x + 3 })
  await staff.type('/zone set tower teleport', /now arrives here/)
  await askTravel(leader, 'Tower')
  await leader.bot.waitForTicks(80)
  assert.equal(Math.abs(leader.position.x - TOWER.x - 3) < 2, true, `the leader is at ${leader.position}`)
  assert.equal(await leader.money(), '700')

  await askTravel(leader, 'Tower')
  await leader.waitForMessage(/You can teleport to a zone in \d+ min/)
})

async function createZone(name, place) {
  await server.teleport(staff, place)
  await staff.type(`/zone create ${name} 5`, new RegExp(`The zone ${name} is created`))
}

async function capturer(player, faction) {
  const leader = await server.join(player)
  await createFaction(server, leader, faction, 2)
  await fillTreasury(server, leader, CAPTURE_PRICE)
  await leader.type('/faction perk zone-capture', /The faction unlocked/)
  return leader
}

async function leaveAndReturn(player, place) {
  await server.teleport(player, FAR)
  await player.bot.waitForTicks(PRESENCE_TICKS)
  await server.teleport(player, place)
}

async function capture(player, place, zone, faction) {
  await server.teleport(player, place)
  await player.waitForMessage(new RegExp(`The faction ${faction} captured the zone ${zone}`), CAPTURE_LIMIT_MS)
}

async function treasury(player, faction) {
  return Number((await player.type(`/faction info ${faction}`, /Money: /)).match(/Money: (\d+)/)[1])
}

async function askTravel(player, zone) {
  await player.openMenu(() => player.bot.chat('/faction'))
  await player.openMenu(() => player.click(ZONES_SLOT))
  const slot = player.bot.currentWindow.slots.findIndex(item => JSON.stringify(item ?? '').includes(zone))
  await player.click(slot)
}

async function barOf(player) {
  return Object.values(player.bot.bossBars).map(bar => bar.title?.toString()).join()
}
