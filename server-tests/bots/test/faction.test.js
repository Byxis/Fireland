import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { reachLevelTen, createFaction, fillTreasury, giveMoney, joinFaction } from '../src/factions.js'
import { PLACE } from '../src/spectator.js'
import { TestServer } from '../src/test-server.js'
import { waitUntil } from '../src/wait.js'

const MONEY_SLOT = 30
const UPGRADES_SLOT = 35
const PROTECTION_SLOT = 10

let server

before(async () => { server = await TestServer.start() })
after(async () => { await server.close() })

test('a faction needs a level and money', async () => {
  const player = await server.join('Founder')
  await player.type('/faction create Loups', /You need the level 10/)

  await reachLevelTen(server, player)
  await player.type('/faction create Loups', /You do not have enough money on you/)

  await giveMoney(server, player, 1000)
  await player.type('/faction create Loups', /Founder created the faction Loups/)
  assert.equal(await player.money(), '0')
})

test('two factions cannot have names that look the same', async () => {
  const player = await server.join('Copycat')
  await reachLevelTen(server, player)
  await giveMoney(server, player, 1000)

  await player.type('/faction create loups', /Another faction already has this name/)
  await player.type('/faction create Lôups', /name/)

  assert.equal(await player.money(), '1000')
})

test('a member joins with an invitation, gets a role, and leaves', async () => {
  const leader = await server.join('LeaderA')
  const member = await server.join('MemberA')
  await createFaction(server, leader, 'Ours')
  await member.type('/faction join Ours', /You need the level 10|You have no valid invitation/)
  await joinFaction(server, leader, member, 'Ours')

  await member.type('/faction kick LeaderA', /Your role in the faction does not allow it/)
  await leader.type('/faction promote MemberA', /MemberA is now moderator/)
  await member.type('/faction kick LeaderA', /You cannot kick this player|does not allow/)
  await leader.type('/faction leave', /A leader does not leave/)
  await member.type('/faction leave', /You are no longer in the faction Ours/)
})

test('the leader gives the faction to a moderator after a confirmation', async () => {
  const leader = await server.join('OldLeader')
  const heir = await server.join('NewLeader')
  await createFaction(server, leader, 'Aigles')
  await joinFaction(server, leader, heir, 'Aigles')
  await leader.type('/faction promote NewLeader', /NewLeader is now moderator/)

  leader.bot.chat('/faction promote NewLeader')
  await leader.confirm()

  await heir.waitForMessage(/NewLeader is now leader/)
  await leader.type('/faction leave', /You are no longer in the faction Aigles/)
})

test('a member kicked while away learns it when they come back', async () => {
  const leader = await server.join('Strict')
  const member = await server.join('Away')
  await createFaction(server, leader, 'Lynx')
  await joinFaction(server, leader, member, 'Lynx')
  await member.leave()

  await leader.type('/faction kick Away', /Away was kicked from the faction/)

  const back = await server.join('Away')
  await back.waitForMessage(/You are no longer in the faction Lynx/)
})

test('the treasury takes only what fits, and only the leader takes money back', async () => {
  const leader = await server.join('Banker')
  const member = await server.join('Saver')
  await createFaction(server, leader, 'Castors')
  await joinFaction(server, leader, member, 'Castors')
  await giveMoney(server, member, 2500)

  await member.type('/faction deposit 2500', /You deposited 2000\$\. The faction has 2000\/2000/)
  assert.equal(await member.money(), '500')
  await member.type('/faction withdraw 100', /Your role in the faction does not allow it/)

  await leader.openMenu(() => leader.bot.chat('/faction'))
  await leader.openMenu(() => leader.bot.clickWindow(MONEY_SLOT, 1, 0))
  await leader.waitForMessage(/You withdrew 100\$/)
  await leader.openMenu(() => leader.bot.clickWindow(MONEY_SLOT, 0, 0))
  await leader.waitForMessage(/You deposited 100\$/)
  leader.bot.closeWindow(leader.bot.currentWindow)
  assert.equal(await leader.money(), '0')
})

test('the members can hurt each other until the faction buys the protection', async () => {
  const leader = await server.join('Shield')
  const member = await server.join('Friend')
  await createFaction(server, leader, 'Tortues', 2)
  await joinFaction(server, leader, member, 'Tortues')
  await putFaceToFace(leader, member)

  await leader.hit(member)
  assert.equal(member.health < 20, true, 'the member is hurt before the perk')

  await fillTreasury(server, leader, 5000)
  await leader.type('/faction perk friendly-fire', /The faction unlocked/)
  await heal(member)
  await leader.hit(member)
  assert.equal(member.health, 20, 'the member is protected by the perk')

  await toggleProtection(leader)
  await member.waitForMessage(/The members of the faction can hurt each other/)
  await leader.hit(member)
  assert.equal(member.health < 20, true, 'the member is hurt again')
})

test('a new name costs half of the maximum', async () => {
  const leader = await server.join('Renamer')
  await createFaction(server, leader, 'Renards')
  await fillTreasury(server, leader, 1500)

  await leader.type('/faction rename Fennecs', /The faction is now called Fennecs/)

  await leader.type('/faction info Fennecs', /Money: 500\/2000/)
  await leader.type('/faction info Renards', /does not exist/)
})

test('the prefix is shown in the chat as soon as it is bought', async () => {
  const leader = await server.join('Speaker')
  await createFaction(server, leader, 'Corbeaux', 3)
  await fillTreasury(server, leader, 2000)
  await leader.type('/faction perk chat-prefix', /The faction unlocked/)

  await leader.type('hello everyone', /Corbeaux > .*hello everyone/)
})

test('a deposit that a crash cancels is back in the pocket', async () => {
  const leader = await server.join('CrashedDeposit')
  await createFaction(server, leader, 'Hiboux')
  await giveMoney(server, leader, 500)
  await server.save()
  await leader.type('/faction deposit 500', /You deposited 500\$/)

  await server.crashAndRestart()

  const back = await server.join('CrashedDeposit')
  assert.equal(await back.money(), '500')
  await back.type('/faction info Hiboux', /Money: 0\/2000/)
})

test('a saved deposit stays in the faction after a crash', async () => {
  const leader = await server.join('SavedDeposit')
  await createFaction(server, leader, 'Chouettes', 1)
  await fillTreasury(server, leader, 500)
  await server.save()

  await server.crashAndRestart()

  const back = await server.join('SavedDeposit')
  assert.equal(await back.money(), '0')
  await back.type('/faction info Chouettes', /Money: 500\/3000/)
})

test('a deposit is not lost nor doubled when only its author has left before a crash', async () => {
  const leader = await server.join('LeftAfter')
  const member = await server.join('StillHere')
  await createFaction(server, leader, 'Blaireaux')
  await joinFaction(server, leader, member, 'Blaireaux')
  await giveMoney(server, member, 300)
  await server.save()
  await member.type('/faction deposit 300', /You deposited 300\$/)
  await leader.leave()
  await server.settle()

  await server.crashAndRestart()

  const back = await server.join('StillHere')
  const pocket = Number(await back.money())
  const faction = Number((await back.type('/faction info Blaireaux', /Money: /)).match(/Money: (\d+)/)[1])
  assert.equal(pocket + faction, 300)
})

test('a faction that disbands frees its members and its name', async () => {
  const leader = await server.join('Quitter')
  const member = await server.join('Orphan')
  await createFaction(server, leader, 'Belettes')
  await joinFaction(server, leader, member, 'Belettes')

  leader.bot.chat('/faction disband')
  await leader.confirm()

  await member.waitForMessage(/The faction Belettes no longer exists/)
  await createFaction(server, member, 'Belettes')
})

test('the staff manages a faction from the console', async () => {
  const leader = await server.join('Managed')
  const player = await server.join('Placed')
  await createFaction(server, leader, 'Loutres')

  server.run('faction admin add Placed Loutres')
  await player.waitForMessage(/Placed joined the faction Loutres/)
  server.run('faction admin promote Placed')
  await player.waitForMessage(/Placed is now leader/)
  server.run('faction admin promote Managed')
  await leader.waitForMessage(/Managed is now leader/)
  server.run('faction admin demote Placed')
  await player.waitForMessage(/Placed is now member/)
  server.run('faction admin kick Placed')
  await player.waitForMessage(/You were kicked from the faction Loutres/)
  server.run('faction admin disband Loutres')
  await leader.waitForMessage(/The faction Loutres no longer exists/)
})

test('the staff changes the level and the money of a faction, and nobody pays', async () => {
  const leader = await server.join('Assisted')
  await createFaction(server, leader, 'Ecureuils')

  await server.runAndWait('faction admin level set 1 Ecureuils', /C'est fait pour la faction Ecureuils/)
  await server.runAndWait('faction admin deposit 5000 Ecureuils', /3000\$ ajoutés à la faction Ecureuils/)
  await leader.type('/faction info Ecureuils', /Money: 3000\/3000/)
  await server.runAndWait('faction admin withdraw 1000 Ecureuils', /C'est fait pour la faction Ecureuils/)
  await server.runAndWait('faction admin level add 99 Ecureuils', /Ce niveau n'existe pas/)

  await leader.type('/faction info Ecureuils', /Money: 2000\/3000/)
  assert.equal(await leader.money(), '0')
})

async function putFaceToFace(one, other) {
  await server.teleport(one, { x: 20.5, y: -60, z: 0.5 })
  await server.teleport(other, { x: 20.5, y: -60, z: 2.5 })
}

async function heal(player) {
  await server.runAndWait(`effect give ${player.name} instant_health 1 5 true`, /Applied effect/)
  await player.bot.waitForTicks(20)
}

async function toggleProtection(leader) {
  await leader.openMenu(() => leader.bot.chat('/faction'))
  await leader.openMenu(() => leader.click(UPGRADES_SLOT))
  await leader.openMenu(() => leader.click(PROTECTION_SLOT))
  leader.bot.closeWindow(leader.bot.currentWindow)
}

test('a name is read up close, and from afar only between members who bought it', async () => {
  const leader = await server.join('Tagger')
  const member = await server.join('Tagged')
  await createFaction(server, leader, 'Ibis', 5)
  await joinFaction(server, leader, member, 'Ibis')
  await server.teleport(leader, PLACE)
  await server.teleport(member, { ...PLACE, x: PLACE.x + 30 })
  await waitUntil(() => nameTag(leader, 'Tagged').nameTagVisibility === 'never', 'a hidden name')

  await server.teleport(member, { ...PLACE, x: PLACE.x + 3 })
  await waitUntil(() => nameTag(leader, 'Tagged').nameTagVisibility === 'always', 'a name up close')

  await server.teleport(member, { ...PLACE, x: PLACE.x + 30 })
  await fillTreasury(server, leader, 6000)
  await leader.type('/faction perk names', /The faction unlocked/)
  await waitUntil(() => nameTag(leader, 'Tagged').nameTagVisibility === 'hide_for_other_teams', 'a name between members')
})

function nameTag(viewer, name) {
  return Object.values(viewer.bot.teams).find(team => name in team.membersMap) ?? {}
}
