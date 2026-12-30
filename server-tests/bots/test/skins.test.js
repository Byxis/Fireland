import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { runSql } from '../src/database.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const ROW_SIZE = 9
const FIRST_SKIN = 0
const SECOND_SKIN = 1
const OTHER_VIEW_SLOT = 49
const DATE_SLOT = 50
const FIRST_ARTICLE_SLOT = 9
const FIRST_PRICE = 300
const SECOND_PRICE = 450
const FIRST_PERMISSION = 'weaponmechanics.skin.AK12.Cristal'

let server

before(async () => {
  server = await TestServer.start()
  runSql(`DELETE FROM trade_skins_on_sale; INSERT INTO trade_skins_on_sale VALUES ('${FIRST_PERMISSION}')`)
})
after(async () => { await server.close() })

test('a skin that the staff withdraws cannot be bought from a shop that is already open', async () => {
  const staff = await joinStaff('SkinStaff')
  const buyer = await joinBuyer('LateBuyer', FIRST_PRICE)
  await openShop(buyer)

  await openRotation(staff)
  await staff.click(FIRST_SKIN)
  await waitUntil(() => stateOf(staff, FIRST_SKIN) === 'gray_stained_glass_pane', 'the skin withdrawn')
  await buyer.click(FIRST_ARTICLE_SLOT)

  await buyer.waitForMessage(/no longer on sale/)
  await waitUntil(() => buyer.bot.currentWindow?.slots[FIRST_ARTICLE_SLOT] === null, 'the shop without the skin')
  assert.equal(await buyer.tokens(), FIRST_PRICE)

  await staff.click(FIRST_SKIN)
  await waitUntil(() => stateOf(staff, FIRST_SKIN) === 'lime_stained_glass_pane', 'the skin on sale again')
  await openShop(buyer)
  await buyer.click(FIRST_ARTICLE_SLOT)
  await buyer.waitForMessage(/AK12 Cristal is yours/)
  assert.equal(await buyer.tokens(), 0)
})

test('the prepared rotation survives a crash and starts at its date', async () => {
  const staff = await joinStaff('Planner')
  await openRotation(staff)
  await staff.openMenu(() => staff.click(OTHER_VIEW_SLOT))
  await staff.click(SECOND_SKIN)
  await waitUntil(() => stateOf(staff, SECOND_SKIN) === 'lime_stained_glass_pane', 'the skin in the next rotation')
  await staff.click(DATE_SLOT)
  await waitUntil(() => staff.slotOf('barrier') !== -1, 'the button that cancels the date')

  await server.crashAndRestart()
  const buyer = await joinBuyer('Patient', SECOND_PRICE)
  await openShop(buyer)

  runSql("UPDATE trade_skin_rotation SET starts_at = '2026-01-01 00:00:00'")
  await server.waitForLog(/The shop of the skins changed, 1 skins are on sale/)

  await buyer.click(FIRST_ARTICLE_SLOT)
  await buyer.waitForMessage(/no longer on sale/)
  assert.equal(await buyer.tokens(), SECOND_PRICE)
  await waitUntil(() => buyer.bot.currentWindow?.slots[FIRST_ARTICLE_SLOT], 'the new skin in the shop')
  await buyer.click(FIRST_ARTICLE_SLOT)
  await buyer.waitForMessage(/Barrett M107 Snow is yours/)
  assert.equal(await buyer.tokens(), 0)
})

async function joinStaff(name) {
  const player = await server.join(name)
  await allow(player, 'fireland.skins.manage')
  return player
}

async function joinBuyer(name, tokens) {
  const player = await server.join(name)
  await allow(player, 'fireland.command.shop')
  await server.runAndWait(`tokens give ${name} ${tokens}`, new RegExp(`${name} a maintenant`))
  return player
}

async function allow(player, permission) {
  await server.runAndWait(`lp user ${player.name} permission set ${permission} true`, /Set fireland/)
}

async function openShop(player) {
  const shop = await player.openMenu(() => player.bot.chat('/shop skin'))
  await waitUntil(() => shop.slots[FIRST_ARTICLE_SLOT], 'the articles of the shop')
  return shop
}

async function openRotation(player) {
  const menu = await player.openMenu(() => player.bot.chat('/skins'))
  await waitUntil(() => menu.slots[FIRST_SKIN], 'the skins of the menu')
}

function stateOf(player, slot) {
  return player.bot.currentWindow.slots[slot + ROW_SIZE]?.name
}
