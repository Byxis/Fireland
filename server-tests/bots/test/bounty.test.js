import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { createFaction, giveMoney, joinFaction, reachLevelTen } from '../src/factions.js'
import { openMainMenu } from '../src/main-menu.js'
import { TestServer } from '../src/test-server.js'

const OFFER_SLOT = 24
const AMOUNT_SLOT = 13
const THOUSAND_LESS = 10
const HUNDRED_MORE = 15
const THOUSAND_MORE = 16
const CONFIRM_SLOT = 22

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('an offer takes the money, stays within the pocket, and tells the target', async () => {
  const payer = await server.join('Payer')
  const target = await server.join('Target')
  await giveMoney(server, payer, 1100)
  await chooseTarget(payer, 'Target')
  assert.equal(payer.bot.currentWindow.slots[CONFIRM_SLOT]?.name === 'lime_dye', false)

  await payer.openMenu(() => payer.click(THOUSAND_LESS))
  await payer.openMenu(() => payer.click(THOUSAND_MORE))
  await payer.openMenu(() => payer.click(THOUSAND_MORE))
  assert.match(loreOf(payer, AMOUNT_SLOT), /1100/)
  await payer.click(CONFIRM_SLOT)

  await payer.waitForMessage(/You offer 1100\$ for the head of Target/)
  await target.waitForMessage(/A bounty of 1100\$ was put on your head/)
  assert.equal(await payer.money(), '0')
})

test('a bounty is offered on a stranger, never on a member of the faction', async () => {
  const leader = await server.join('Chief')
  const member = await server.join('Buddy')
  await server.join('Outsider')
  await createFaction(server, leader, 'Loups')
  await joinFaction(server, leader, member, 'Loups')

  await openProfileOf(leader, 'Buddy')
  assert.notEqual(leader.bot.currentWindow.slots[OFFER_SLOT]?.name, 'crossbow')

  await openProfileOf(leader, 'Outsider')
  assert.equal(leader.bot.currentWindow.slots[OFFER_SLOT]?.name, 'crossbow')
})

test('a target who leaves before the payment costs nothing', async () => {
  const payer = await server.join('Careful')
  const target = await server.join('Runaway')
  await giveMoney(server, payer, 100)
  await chooseTarget(payer, 'Runaway')
  await payer.openMenu(() => payer.click(HUNDRED_MORE))
  await target.leave()

  await payer.click(CONFIRM_SLOT)

  await payer.waitForMessage(/This player is not connected any more/)
  assert.equal(await payer.money(), '100')
})

test('a wanted player stays among the survivors after leaving', async () => {
  const payer = await server.join('Tracker')
  const target = await server.join('Fugitive')
  await giveMoney(server, payer, 100)
  await offer(payer, 'Fugitive')
  await target.leave()

  await openSurvivors(payer)
  assert.match(loreOf(payer, slotOfPlayer(payer, 'Fugitive')), /Bounty[^]*Offline/i)
})

test('a fall keeps the bounty, and a killer earns it once', async () => {
  const payer = await server.join('Sponsor')
  const target = await server.join('Wanted')
  const killer = await server.join('Hunter')
  await giveMoney(server, payer, 100)
  await offer(payer, 'Wanted')

  await server.runAndWait('damage Wanted 100 minecraft:fall', /Applied 100/)
  await respawn(target)
  await kill(killer, target)

  await killer.waitForMessage(/You receive a bounty of 100\$ for killing Wanted/)
  await target.waitForMessage(/Hunter receives a bounty of 100\$ for killing you/)
  assert.equal(await killer.money(), '100')
  await respawn(target)
  await kill(killer, target)
  await respawn(target)
  assert.equal(await killer.money(), '100')
})

test('a member of the faction does not earn the bounty, even just after leaving it', async () => {
  const payer = await server.join('Rival')
  const leader = await server.join('Boss')
  const member = await server.join('Traitor')
  await createFaction(server, leader, 'Renards')
  await joinFaction(server, leader, member, 'Renards')
  await giveMoney(server, payer, 100)
  await offer(payer, 'Boss')

  await kill(member, leader)
  await respawn(leader)
  assert.equal(await member.money(), '0')
  await member.type('/faction leave', /You are no longer in the faction/)
  await kill(member, leader)
  await respawn(leader)
  assert.equal(await member.money(), '0')
})

test('a crash cancels an offer that was not saved', async () => {
  const payer = await server.join('CrashedOffer')
  await server.join('Spared')
  await giveMoney(server, payer, 100)
  await server.save()
  await offer(payer, 'Spared')

  await server.crashAndRestart()

  const back = await server.join('CrashedOffer')
  assert.equal(await back.money(), '100')
  await server.join('Spared')
  await openSurvivors(back)
  assert.doesNotMatch(loreOf(back, slotOfPlayer(back, 'Spared')), /Bounty/)
})

test('a crash gives back a bounty whose payment was not saved', async () => {
  const payer = await server.join('CrashedPrize')
  const target = await server.join('Twice')
  const killer = await server.join('Unpaid')
  await giveMoney(server, payer, 100)
  await offer(payer, 'Twice')
  await server.save()
  await kill(killer, target)
  await killer.waitForMessage(/You receive a bounty of 100\$/)

  await server.crashAndRestart()

  const back = await server.join('Unpaid')
  assert.equal(await back.money(), '0')
  await server.join('Twice')
  await openSurvivors(back)
  assert.match(loreOf(back, slotOfPlayer(back, 'Twice')), /Bounty/)
})

async function openSurvivors(player) {
  await openMainMenu(server, player)
  await player.follow('spyglass')
}

async function openProfileOf(player, name) {
  await openSurvivors(player)
  await player.openMenu(() => player.click(slotOfPlayer(player, name)))
}

async function chooseTarget(player, target) {
  await openProfileOf(player, target)
  await player.openMenu(() => player.click(OFFER_SLOT))
}

async function offer(player, target) {
  await chooseTarget(player, target)
  await player.openMenu(() => player.click(HUNDRED_MORE))
  await player.click(CONFIRM_SLOT)
  await player.waitForMessage(/You offer 100\$/)
}

function slotOfPlayer(player, name) {
  const window = player.bot.currentWindow
  return window.slots.slice(0, window.inventoryStart).findIndex(item => JSON.stringify(item ?? '').includes(name))
}

function loreOf(player, slot) {
  return JSON.stringify(player.bot.currentWindow.slots[slot])
}

async function kill(killer, target) {
  await reachLevelTen(server, killer)
  await reachLevelTen(server, target)
  await server.runAndWait(`damage ${target.name} 100 minecraft:player_attack by ${killer.name}`, /Applied 100/)
}

async function respawn(player) {
  await player.bot.waitForTicks(20)
  player.bot.respawn()
  await player.bot.waitForTicks(20)
}
