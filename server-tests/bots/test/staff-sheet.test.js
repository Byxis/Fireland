import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { giveDiamond } from '../src/bunkers.js'
import { reachLevelTen } from '../src/factions.js'
import { giveItem } from '../src/items.js'
import { Spectator } from '../src/spectator.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const PLACE = { x: 60.5, y: -60, z: 60.5 }
const FAR_PLACE = { x: 460.5, y: -60, z: 60.5 }
const FIRST_HOTBAR_SLOT = 27
const STATE_SLOT = 46
const HELMET_SLOT = 36
const COMBAT_SLOT = 47
const MONEY_SLOT = 48
const BANK_SLOT = 49
const BACKPACK_SLOT = 50
const GO_SLOT = 52

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a moderator goes to a player and follows them into another world, until they sneak', async () => {
  const { player, spectator } = await joinBoth('Follower', 'Traveller')
  await server.teleport(player, FAR_PLACE)

  await spectator.player.type('/mod Traveller', /You watch Traveller/)
  await waitUntil(() => spectator.isWatching(player), 'the view of Traveller')
  await server.runAndWait('execute in minecraft:the_nether run tp Traveller 8.5 100 8.5', /Teleported Traveller/)
  await waitUntil(() => spectator.player.bot.game.dimension.includes('nether'), 'the moderator in the nether')
  await waitUntil(() => spectator.isWatching(player), 'the view of Traveller in the nether')

  await spectator.sneak()
  await waitUntil(() => !spectator.isWatching(player), 'the end of the view')
  await server.teleport(player, PLACE)
  await server.settle()
  assert.ok(spectator.player.bot.game.dimension.includes('nether'))
})

test('a left click on a player watches them, and /mod off stops it', async () => {
  const { player, spectator } = await joinBoth('Clicker', 'Clicked')
  await enter(spectator)

  await spectator.leftClick(player)
  await waitUntil(() => spectator.isWatching(player), 'the view of Clicked')
  await spectator.player.type('/mod off', /Staff mode over/)
  await server.teleport(player, FAR_PLACE)
  await server.settle()

  assert.equal(spectator.isWatching(player), false)
  assert.ok(spectator.player.position.x < 100)
})

test('a right click on a player shows their items, which stay in their inventory', async () => {
  const { player, spectator } = await joinBoth('Reader', 'Read')
  await giveDiamond(server, player)
  await server.runAndWait('item replace entity Read armor.head with iron_helmet', /Replaced a slot/)
  await enter(spectator)

  await spectator.player.openMenu(() => spectator.rightClick(player))
  assert.equal(shown(spectator, FIRST_HOTBAR_SLOT).name, 'diamond')
  assert.equal(shown(spectator, HELMET_SLOT).name, 'iron_helmet')
  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await server.settle()
  assert.equal(player.count('diamond'), 1)
  assert.equal(spectator.player.count('diamond'), 0)

  await server.runAndWait('give Read emerald', /Gave 1/)
  await waitUntil(() => shown(spectator, FIRST_HOTBAR_SLOT + 1)?.name === 'emerald', 'the new item in the sheet')
  await spectator.player.click(GO_SLOT)
  await waitUntil(() => spectator.isWatching(player), 'the view of Read')
})

test('the list and the sheet show a combat', async () => {
  const { player, spectator } = await joinBoth('Referee', 'Victim')
  const attacker = await server.join('Attacker')
  await reachLevelTen(server, player)
  await reachLevelTen(server, attacker)
  await server.teleport(attacker, { ...PLACE, x: 62.5 })
  await enter(spectator)
  await attacker.hit(player)
  await player.waitForMessage(/You are in combat/)

  const list = await spectator.player.openMenu(() => spectator.player.bot.chat('/mod'))
  assert.match(textOf(list.slots[0]), /In combat/)
  assert.match(textOf(list.slots[1]), /In combat/)
  spectator.player.closeMenu()

  await spectator.player.openMenu(() => spectator.player.bot.chat('/mod see Victim'))
  assert.match(textOf(shown(spectator, COMBAT_SLOT)), /Attacker/)
  assert.match(textOf(shown(spectator, MONEY_SLOT)), /Level/)
})

test('the sheet closes when the player leaves, then shows what they had', async () => {
  const { player, spectator } = await joinBoth('Archivist', 'Leaver')
  await giveDiamond(server, player)
  await giveItem(server, player, 'bundle', 'pochette')
  await server.runAndWait('item replace entity Leaver armor.head with iron_helmet[damage=7,custom_name="Hat"]', /Replaced a slot/)
  await enter(spectator)
  await spectator.player.openMenu(() => spectator.player.bot.chat('/mod see Leaver'))

  await player.leave()
  await spectator.player.waitForMessage(/This player has just disconnected/)

  await spectator.player.openMenu(() => spectator.player.bot.chat('/mod see Leaver'))
  assert.equal(shown(spectator, FIRST_HOTBAR_SLOT).name, 'diamond')
  assert.match(textOf(shown(spectator, HELMET_SLOT)), /Hat/)
  await spectator.player.click(FIRST_HOTBAR_SLOT)
  await spectator.player.click(BACKPACK_SLOT)
  await spectator.player.waitForMessage(/This backpack was never opened/)

  await spectator.player.click(MONEY_SLOT)
  await spectator.player.waitForMessage(/Leaver.*\$/)
  await spectator.player.openMenu(() => spectator.player.bot.chat('/mod see Leaver'))
  await spectator.player.openMenu(() => spectator.player.click(BANK_SLOT))
  await spectator.player.openMenu(() => spectator.player.bot.chat('/mod see Leaver'))

  const back = await server.join('Leaver')
  assert.equal(back.count('diamond'), 1)
  assert.equal(spectator.player.count('diamond'), 0)
  await spectator.player.waitForMessage(/This player has just connected/)
})

test('the sheet of a player who is away tells what they held', async () => {
  const { player, spectator } = await joinBoth('Checker', 'Hider')
  await giveDiamond(server, player)
  await player.bot.clickWindow(player.bot.inventory.items().find(item => item.name === 'diamond').slot, 0, 0)
  await server.settle()
  await player.leave()
  await server.settle()

  await enter(spectator)
  await spectator.player.openMenu(() => spectator.player.bot.chat('/mod see Hider'))

  assert.equal(shown(spectator, FIRST_HOTBAR_SLOT), null)
  assert.match(textOf(shown(spectator, STATE_SLOT)), /Held when they left/)
  assert.match(textOf(shown(spectator, STATE_SLOT)), /minecraft\.diamond/)
})

async function joinBoth(moderatorName, playerName) {
  const moderator = await server.join(moderatorName)
  const player = await server.join(playerName)
  await server.runAndWait(`op ${moderatorName}`, new RegExp(`Made ${moderatorName} a server operator`))
  await server.teleport(moderator, PLACE)
  await server.teleport(player, PLACE)
  return { player, spectator: new Spectator(moderator) }
}

async function enter(spectator) {
  await spectator.player.type('/mod', /Staff mode on/)
  await waitUntil(() => spectator.player.bot.game.gameMode === 'spectator', `${spectator.player.name} as a spectator`)
}

function shown(spectator, slot) {
  return spectator.player.bot.currentWindow?.slots[slot]
}

function textOf(item) {
  return JSON.stringify(item)
}
