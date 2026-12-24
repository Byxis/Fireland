import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { runSql } from '../src/database.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const FIRST_SKIN = 0
const SECOND_SKIN = 1
const OTHER_VIEW_SLOT = 49
const DATE_SLOT = 50
const FIRST_ARTICLE_SLOT = 19
const PRICE = 200

let server

before(async () => {
  server = await TestServer.start()
  runSql(`CREATE TABLE item_shop (item_name VARCHAR(100), shop VARCHAR(100), price INT, sell INT,
      do_show BOOLEAN NOT NULL DEFAULT TRUE, currency VARCHAR(1), PRIMARY KEY (item_name, shop));
    INSERT INTO items (item_name, item, durability, command)
      VALUES ('Desert', 'FEATHER', 0, 'csp.skin.Desert'), ('Winter', 'PAPER', 0, 'csp.skin.Winter');
    INSERT INTO item_shop VALUES ('Desert', 'skin', ${PRICE}, 0, TRUE, 'J'), ('Winter', 'skin', ${PRICE}, 0, FALSE, 'J')`)
})
after(async () => { await server.close() })

test('a skin that the staff withdraws cannot be bought from a shop that is already open', async () => {
  const staff = await joinStaff('SkinStaff')
  const buyer = await joinBuyer('LateBuyer')
  await openShop(buyer)

  await openRotation(staff)
  await staff.click(FIRST_SKIN)
  await waitUntil(() => glintOf(staff, FIRST_SKIN) === false, 'the skin withdrawn')
  await buyer.click(FIRST_ARTICLE_SLOT)

  await buyer.waitForMessage(/no longer on sale/)
  await waitUntil(() => buyer.bot.currentWindow?.slots[FIRST_ARTICLE_SLOT] === null, 'the shop without the skin')
  assert.equal(await buyer.tokens(), PRICE)

  await staff.click(FIRST_SKIN)
  await waitUntil(() => glintOf(staff, FIRST_SKIN), 'the skin on sale again')
  await openShop(buyer)
  await buyer.click(FIRST_ARTICLE_SLOT)
  await buyer.waitForMessage(/Desert is yours/)
  assert.equal(await buyer.tokens(), 0)
})

test('the prepared rotation survives a crash and starts at its date', async () => {
  const staff = await joinStaff('Planner')
  await openRotation(staff)
  await staff.openMenu(() => staff.click(OTHER_VIEW_SLOT))
  await staff.click(SECOND_SKIN)
  await waitUntil(() => glintOf(staff, SECOND_SKIN), 'the skin in the next rotation')
  await staff.click(DATE_SLOT)
  await waitUntil(() => staff.slotOf('barrier') !== -1, 'the button that cancels the date')

  await server.crashAndRestart()
  const buyer = await joinBuyer('Patient')
  assert.equal((await openShop(buyer)).slots[FIRST_ARTICLE_SLOT].name, 'feather')

  runSql("UPDATE trade_skin_rotation SET starts_at = '2026-01-01 00:00:00'")
  await server.waitForLog(/The shop of the skins changed, 1 skins are on sale/)

  await buyer.click(FIRST_ARTICLE_SLOT)
  await buyer.waitForMessage(/no longer on sale/)
  await waitUntil(() => buyer.bot.currentWindow?.slots[FIRST_ARTICLE_SLOT]?.name === 'paper', 'the new skin in the shop')
  assert.equal(await buyer.tokens(), PRICE)
})

async function joinStaff(name) {
  const player = await server.join(name)
  await allow(player, 'fireland.skins.manage')
  return player
}

async function joinBuyer(name) {
  const player = await server.join(name)
  await allow(player, 'fireland.command.shop')
  await server.runAndWait(`tokens give ${name} ${PRICE}`, new RegExp(`${name} a maintenant`))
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

/**
 * Tells whether a skin is chosen in the menu of the staff. A slot is empty for a moment after a click, so it may be undefined.
 */
function glintOf(player, slot) {
  const components = player.bot.currentWindow.slots[slot]?.components ?? []
  return components.find(({ type }) => type === 'enchantment_glint_override')?.data
}
