import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const CRAFTING_PANEL = 0
const TICKS_FOR_A_MESSAGE = 20

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('the button of the recipes opens the notebook and closes the recipes', async () => {
  const player = await server.join('Reader')
  const received = listen(player)

  player.bot._client.write('recipe_book', { bookId: CRAFTING_PANEL, bookOpen: true, filterActive: false })

  await waitUntil(() => received.books === 1, 'the notebook')
  assert.equal(received.panel.crafting.open, false)
})

test('the first infection opens a page of the guide, and a crash after a save keeps it', async () => {
  const player = await server.join('Learner')
  await infect(player)
  await player.waitForMessage(/New page in the notebook: Infection/)
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('Learner')
  await server.runAndWait('infection cure Learner', /Learner/)
  await infect(back)
  await back.bot.waitForTicks(TICKS_FOR_A_MESSAGE)
  await assert.rejects(back.waitForMessage(/New page in the notebook/, 100))
})

test('/carnet opens the notebook, but not a paper never read', async () => {
  const player = await server.join('Curious')
  const received = listen(player)

  player.bot.chat('/carnet')
  await waitUntil(() => received.books === 1, 'the notebook')
  await player.type('/notebook read secret', /You have not found this paper yet/)

  assert.equal(received.books, 1)
})

function listen(player) {
  const received = { books: 0 }
  player.bot._client.on('open_book', () => { received.books++ })
  player.bot._client.on('recipe_book_settings', packet => { received.panel = packet })
  return received
}

async function infect(player) {
  await server.runAndWait(`infection give ${player.name} primary`, new RegExp(player.name))
}
