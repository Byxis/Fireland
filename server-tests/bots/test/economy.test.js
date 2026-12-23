import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'

const BOOSTERS_ICON = 'firework_rocket'
const FIRST_OFFER_SLOT = 20
const INTENDANT_PERMISSIONS = ['fireland.admin.intendant', 'fireland.command.intendant']
const PAID_BEFORE_BOOSTER = 'the payment and the booster are written in two transactions'

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a player sends money to another one', async () => {
  const sender = await server.join('Sender')
  const receiver = await server.join('Receiver')
  await giveMoney(sender, 100)

  await sender.type('/pay Receiver 40', /You sent 40 \$ to Receiver/)

  await receiver.waitForMessage(/Sender sent you 40 \$/)
  assert.equal(await sender.money(), '60')
  assert.equal(await receiver.money(), '40')
})

test('nobody sends more than they have', async () => {
  const sender = await server.join('TooPoor')
  await server.join('Expectant')
  await giveMoney(sender, 10)

  await sender.type('/pay Expectant 11', /You do not have enough money/)

  assert.equal(await sender.money(), '10')
})

test('the staff cannot make a balance of tokens negative without a confirmation', async () => {
  const player = await server.join('InDebt')
  await giveTokens(player, 3)

  await server.runAndWait(`tokens take ${player.name} 5`, /confirm/)
  assert.equal(await player.tokens(), 3)

  await server.runAndWait(`tokens take ${player.name} 5 confirm`, /a maintenant -2/)
  assert.equal(await player.tokens(), -2)
})

test('a booster costs its price and starts', async () => {
  const player = await server.join('Generous')
  await giveTokens(player, 1000)
  await openBoosterShop(player)

  await player.click(FIRST_OFFER_SLOT)

  await player.waitForMessage(/Your booster is active, thank you/)
  assert.equal(await player.tokens() < 1000, true)
  await server.runAndWait('booster stop', /Booster/)
})

test('a crash between the payment and the booster loses neither of them', { todo: PAID_BEFORE_BOOSTER }, async () => {
  const player = await server.join('Unlucky')
  await giveTokens(player, 1000)
  await server.save()
  await openBoosterShop(player)

  await server.runAndWait('servertest crash after-payment', /will crash after the next payment/)
  await player.click(FIRST_OFFER_SLOT)
  await server.waitForCrash()
  await server.restart()

  const back = await server.join('Unlucky')
  const menu = await back.openMenu(() => back.bot.chat('/booster'))
  const hasBooster = menu.slots[0].name === 'lime_wool'
  assert.equal(hasBooster || await back.tokens() === 1000, true, 'the tokens are gone and there is no booster')
})

async function giveMoney(player, amount) {
  await server.runAndWait(`eco give ${player.name} ${amount}`, new RegExp(`${player.name} a maintenant`))
}

async function giveTokens(player, amount) {
  await server.runAndWait(`tokens give ${player.name} ${amount}`, new RegExp(`${player.name} a maintenant`))
}

async function openBoosterShop(player) {
  for (const permission of INTENDANT_PERMISSIONS) {
    await server.runAndWait(`lp user ${player.name} permission set ${permission} true`, /Set fireland/)
  }
  const menu = await player.openMenu(() => player.bot.chat('/intendant'))
  await player.openMenu(() => player.click(menu.slots.findIndex(slot => slot?.name === BOOSTERS_ICON)))
}
