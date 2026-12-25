import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'

const FIRST_LEVEL_SLOT = 0
const QUEST_ICON = 'item_frame'
const LOCKED_BONUS_ICON = 'barrier'

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('the reward of a level is given once', async () => {
  const player = await server.join('Rewarded')
  await setLevel(player, 5)
  await player.openMenu(() => player.bot.chat('/level'))

  await player.click(FIRST_LEVEL_SLOT)
  await player.waitForMessage(/You received the reward of level 1/)
  await player.click(FIRST_LEVEL_SLOT)
  await player.waitForMessage(/You already took this reward/)

  assert.equal(await player.money(), '10')
})

test('a level that is not reached gives nothing', async () => {
  const player = await server.join('TooLow')
  await setLevel(player, 10)
  await player.openMenu(() => player.bot.chat('/level'))

  await player.click(FIRST_LEVEL_SLOT + 19)

  await player.waitForMessage(/You did not reach this level/)
})

test('level 25 gives ten tokens', async () => {
  const player = await server.join('TokenWinner')
  await setLevel(player, 25)
  await player.openMenu(() => player.bot.chat('/level'))

  await player.click(FIRST_LEVEL_SLOT + 24)
  await player.waitForMessage(/You received the reward of level 25/)

  assert.equal(await player.tokens(), 10)
})

test('the experience goes to the next level', async () => {
  const player = await server.join('Learner')

  await server.runAndWait(`level add ${player.name} 30`, new RegExp(`${player.name} est au niveau 1, avec 10 points`))
})

test('the staff cannot change the level of a player who is not connected', async () => {
  await server.runAndWait('level set Nobody 5', /Nobody n'est pas connecté/)
})

test('the first nation is free, and everybody knows it', async () => {
  const witness = await server.join('Witness')
  const player = await server.join('NewCitizen')

  player.bot.chat('/nation')
  const dialog = await player.readDialog()
  assert.equal(dialog.title, 'Choose your nation')
  assert.deepEqual(dialog.buttons, ['the State', 'the Outcasts', 'the Neutrals', 'Cancel'])
  player.clickDialog('the State')

  await witness.waitForMessage(/NewCitizen joined the State/)
})

test('another nation costs tokens and money, and cannot be the same one', async () => {
  const player = await server.join('Traveller')
  await joinState(player)
  await server.runAndWait(`eco give ${player.name} 1500`, /a maintenant/)
  await server.runAndWait(`tokens give ${player.name} 7`, /a maintenant/)

  player.bot.chat('/nation')
  assert.equal((await player.readDialog()).title, 'Change your nation')
  player.clickDialog('Pay')
  assert.deepEqual((await player.readDialog()).buttons, ['the Outcasts', 'the Neutrals', 'Cancel'])
  player.clickDialog('the Outcasts')
  await player.waitForMessage(/Traveller joined the Outcasts/)

  assert.equal(await player.money(), '500')
  assert.equal(await player.tokens(), 2)
})

test('without enough money, the tokens are not taken either', async () => {
  const player = await server.join('Poor')
  await joinState(player)
  await server.runAndWait(`tokens give ${player.name} 7`, /a maintenant/)

  player.bot.chat('/nation')
  await player.readDialog()
  player.clickDialog('Pay')
  await player.waitForMessage(/You do not have enough money, and nothing was taken/)

  assert.equal(await player.tokens(), 7)
})

test('a paid choice is kept when the window is closed', async () => {
  const player = await server.join('Hesitant')
  await joinState(player)
  await server.runAndWait(`eco give ${player.name} 1000`, /a maintenant/)
  await server.runAndWait(`tokens give ${player.name} 5`, /a maintenant/)
  player.bot.chat('/nation')
  await player.readDialog()
  player.clickDialog('Pay')
  await player.readDialog()

  player.closeDialog()
  player.bot.chat('/nation')

  assert.equal((await player.readDialog()).title, 'Choose your nation')
})

test('the staff gives new quests of the day', async () => {
  const player = await server.join('Quester')

  await server.runAndWait(`quests reset ${player.name}`, new RegExp(`${player.name} a de nouvelles quêtes`))

  const menu = await player.openMenu(() => player.bot.chat('/quests'))
  assert.equal(namesIn(menu).filter(name => name === QUEST_ICON).length, 4)
  assert.equal(namesIn(menu).includes(LOCKED_BONUS_ICON), true)
})

function namesIn(menu) {
  return menu.slots.slice(0, menu.inventoryStart).map(slot => slot?.name)
}

async function setLevel(player, level) {
  await server.runAndWait(`level set ${player.name} ${level}`, new RegExp(`${player.name} est au niveau ${level}`))
}

async function joinState(player) {
  player.bot.chat('/nation')
  await player.readDialog()
  player.clickDialog('the State')
  await player.waitForMessage(/joined the State/)
}
