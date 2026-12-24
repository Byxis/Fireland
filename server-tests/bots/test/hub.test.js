import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const LANGUAGE_TITLE = 'Language / Langue'
const RESTART_LIMIT_MS = 75_000
const PLAIN_SLOT_OF_THE_QUESTS = 10
const FIRST_SLOT_OF_THE_CARD = 0
const LAST_SLOT_OF_THE_CARD = 10

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('the first connection asks the language, the rules and the age, only once', async () => {
  const player = server.connect('Curious', false)

  await answer(player, LANGUAGE_TITLE, 'English')
  await answer(player, 'Rules of the server', 'I accept the rules')
  await answer(player, 'Your age', /or older/)
  await player.arrive()
  await player.leave()

  const back = server.connect('Curious', false)
  await back.arrive()
})

test('a player who refuses the rules does not enter, and is asked again', async () => {
  const player = server.connect('Rebel', false)
  await answer(player, LANGUAGE_TITLE, 'English')
  await answer(player, 'Rules of the server', 'I refuse')

  await waitUntil(() => player.error, 'the refusal')
  assert.match(player.error.message, /You must accept the rules/)

  const back = server.connect('Rebel', false)
  await answer(back, 'Rules of the server', 'I accept the rules')
  await answer(back, 'Your age', /or older/)
  await back.arrive()
})

test('a player too young is blocked until the staff unblocks them', async () => {
  const player = server.connect('Kid', false)
  await answer(player, LANGUAGE_TITLE, 'English')
  await answer(player, 'Rules of the server', 'I accept the rules')
  await answer(player, 'Your age', /under/)
  await answer(player, 'Your age', 'I confirm')
  await waitUntil(() => player.error, 'the refusal')
  assert.match(player.error.message, /Fireland is only for players/)

  const blocked = server.connect('Kid', false)
  await waitUntil(() => blocked.error, 'the second refusal')
  assert.match(blocked.error.message, /Fireland is only for players/)
})

test('the language of the texts changes at once and is kept', async () => {
  const player = await server.join('Polyglot')

  player.bot.chat('/language fr')
  await player.waitForMessage(/français/)
  await player.leave()
  await server.settle()

  const back = await server.join('Polyglot')
  await back.type('/tokens', /jetons/i)
  await back.type('/language en', /Fireland now speaks English/)
  await back.type('/tokens', /Your tokens/)
})

test('the board on the right hides and comes back', async () => {
  const player = await server.join('Reader')
  await waitUntil(() => player.bot.scoreboard.sidebar, 'the board')

  await player.type('/sidebar', /The board on the right is hidden/)
  await waitUntil(() => !player.bot.scoreboard.sidebar, 'no board')
  await player.type('/sidebar', /The board on the right is shown/)
  await waitUntil(() => player.bot.scoreboard.sidebar, 'the board')
})

test('the main menu asks for the nation first, and is drawn for a player with the resource pack', async () => {
  const player = await server.join('Guest')

  await player.type('/hub', /Unknown or incomplete command/)
  server.run('hub open Guest')
  assert.equal((await player.readDialog()).title, 'Choose your nation')
  player.clickDialog('the State')
  await player.waitForMessage(/State/)
  await player.openMenu(() => server.run('hub open Guest'))
  assert.equal(player.slotOf('bell'), PLAIN_SLOT_OF_THE_QUESTS)

  player.loadResourcePack()
  await server.settle()
  await player.openMenu(() => server.run('hub open Guest'))
  assert.equal(player.slotOf('bell'), FIRST_SLOT_OF_THE_CARD)
  await player.openMenu(() => player.click(LAST_SLOT_OF_THE_CARD))
  assert.notEqual(player.slotOf('item_frame'), -1)
})

test('the staff commands group and rename the items', async () => {
  const staff = await server.join('Admin')
  await server.runAndWait('op Admin', /Made Admin a server operator/)
  await server.runAndWait('item replace entity Admin hotbar.0 with diamond 3', /Replaced/)
  await server.runAndWait('item replace entity Admin hotbar.4 with diamond 2', /Replaced/)

  await staff.type('/stack', /Items grouped, free slots gained: 1/)
  assert.equal(staff.count('diamond'), 5)
  await staff.hold('diamond')
  await staff.type('/rename Shiny', /This item is now called Shiny/)
  await staff.type('/n', /Night vision on/)
  await staff.type('/n', /Night vision off/)
})

test('a message with @everyone is highlighted for the staff only', async () => {
  const staff = await server.join('Herald')
  const reader = await server.join('Listener')
  await server.runAndWait('op Herald', /Made Herald a server operator/)

  staff.bot.chat('Hello @everyone')
  await reader.waitForMessage(/Hello @everyone/)
  reader.bot.chat('Hello @Herald')
  await staff.waitForMessage(/Hello @Herald/)
})

test('a planned restart can be cancelled, then saves and stops the server', async () => {
  const player = await server.join('Patient')
  server.run('frestart 5')
  await player.waitForMessage(/The server restarts in/)
  server.run('frestart stop')
  await player.waitForMessage(/The planned restart is cancelled/)
  await server.runAndWait('give Patient diamond', /Gave 1/)

  server.run('frestart 1')
  await waitUntil(() => player.error, 'the kick', RESTART_LIMIT_MS)
  assert.match(player.error.message, /The server is restarting/)
  await server.waitForCrash()
  await server.restart()

  const back = await server.join('Patient')
  assert.equal(back.count('diamond'), 1)
})

async function answer(player, title, button) {
  const dialog = await player.readDialog()
  assert.equal(dialog.title, title)
  const label = dialog.buttons.find(text => button instanceof RegExp ? button.test(text) : text === button)
  assert.notEqual(label, undefined, `${button} is not in ${dialog.buttons}`)
  player.clickDialog(label)
}
