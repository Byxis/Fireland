const LEVEL_NEEDED = 10
const CREATION_PRICE = 1000
const LEVEL_PRICES = [2000, 3000, 5000, 8000, 12000, 15000, 20000, 28000, 38000, 50000, 70000]

/**
 * Gives pocket money to a player.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 * @param {number} amount the amount in dollars
 */
export async function giveMoney(server, player, amount) {
  await server.runAndWait(`eco give ${player.name} ${amount}`, new RegExp(`${player.name} a maintenant`))
}

/**
 * Gives a player the level that a faction and a fight ask for.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 */
export async function reachLevelTen(server, player) {
  await server.runAndWait(`level set ${player.name} ${LEVEL_NEEDED}`, new RegExp(`${player.name} est au niveau`))
}

/**
 * Creates a faction and brings it to a level, all paid by its leader.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} leader the leader
 * @param {string} name the name of the faction
 * @param {number} [level] the level to reach
 */
export async function createFaction(server, leader, name, level = 0) {
  await reachLevelTen(server, leader)
  await giveMoney(server, leader, CREATION_PRICE)
  await leader.type(`/faction create ${name}`, new RegExp(`${leader.name} created the faction ${name}`))
  for (let next = 1; next <= level; next++) {
    await fillTreasury(server, leader, LEVEL_PRICES[next - 1])
    await leader.type('/faction upgrade', new RegExp(`reached the level ${next}\\.`))
  }
}

/**
 * Puts money in the faction of a player.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} member the member who pays
 * @param {number} amount the amount in dollars
 */
export async function fillTreasury(server, member, amount) {
  await giveMoney(server, member, amount)
  await member.type(`/faction deposit ${amount}`, new RegExp(`You deposited ${amount} \\$`))
}

/**
 * Brings a player into the faction of another one.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} leader the member who invites
 * @param {import('./test-player.js').TestPlayer} player the new member
 * @param {string} faction the name of the faction
 */
export async function joinFaction(server, leader, player, faction) {
  await reachLevelTen(server, player)
  await leader.type(`/faction invite ${player.name}`, /is invited into the faction/)
  await player.type(`/faction join ${faction}`, new RegExp(`${player.name} joined the faction ${faction}`))
}
