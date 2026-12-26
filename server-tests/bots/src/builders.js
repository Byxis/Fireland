import { setTimeout as sleep } from 'node:timers/promises'
import { giveDiamond } from './bunkers.js'
import { waitUntil } from './wait.js'

/** Where the builders stand on the real map before the mode. */
export const PLACE = { x: 60.5, y: -60, z: 60.5 }
/** The real map, for the console. */
export const MAP = 'minecraft:overworld'
/** The world of the builders, for the console. */
export const BUILD = 'minecraft:build'

const BLOCK_CHECKS = 40
const CHECK_PERIOD_MS = 250

/**
 * Puts a floor in the empty world of the builders, where they arrive, and saves it.
 *
 * @param {import('./test-server.js').TestServer} server the server
 */
export async function prepareBuildWorld(server) {
  server.run(`execute in ${BUILD} run forceload add -16 -16 15 15`)
  await server.settle()
  server.run(`execute in ${BUILD} run fill -10 63 -10 10 63 10 stone`)
  await waitForBlock(server, BUILD, '5 63 5', 'stone')
  await server.save()
}

/**
 * Connects an operator with a diamond, on the real map.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {string} name the name of the player
 * @returns {Promise<import('./test-player.js').TestPlayer>} the player
 */
export async function joinBuilder(server, name) {
  const player = await server.join(name)
  await server.runAndWait(`op ${name}`, new RegExp(`Made ${name} a server operator`))
  await server.teleport(player, PLACE)
  await giveDiamond(server, player)
  return player
}

/**
 * Brings a player into the build mode.
 *
 * @param {import('./test-player.js').TestPlayer} player the player
 */
export async function enterBuildMode(player) {
  await player.type('/build', /Build mode on/)
  await waitUntil(() => player.bot.game.gameMode === 'creative', `${player.name} in creative mode`)
  await player.bot.waitForChunksToLoad()
}

/**
 * Moves a builder inside the world of the builders, and waits until their game has answered the teleport. A look made
 * before this answer is turned back by it, and a click then aims somewhere else.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the builder, already in the world of the builders
 * @param {{x: number, y: number, z: number}} place the place
 */
export async function teleportBuilder(server, player, place) {
  let isThere = false
  const remember = () => { isThere ||= Math.hypot(player.position.x - place.x, player.position.z - place.z) < 1 }
  player.bot.on('forcedMove', remember)
  await server.runAndWait(`execute in ${BUILD} run tp ${player.name} ${place.x} ${place.y} ${place.z}`,
    new RegExp(`Teleported ${player.name} to`))
  await waitUntil(() => isThere, `${player.name} at ${place.x} ${place.y} ${place.z}`)
  player.bot.off('forcedMove', remember)
}

/**
 * Selects two corners with WorldEdit.
 *
 * @param {import('./test-player.js').TestPlayer} player the player
 * @param {string} first the first corner, such as 1,64,1
 * @param {string} second the second corner
 */
export async function select(player, first, second) {
  player.bot.chat(`//pos1 ${first}`)
  player.bot.chat(`//pos2 ${second}`)
  await player.bot.waitForTicks(10)
}

/**
 * Tells whether a block is at a place.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {string} world the world, for the console
 * @param {string} place the place, such as 1 64 1
 * @param {string} block the expected block
 * @returns {Promise<boolean>} true if it is there
 */
export async function isBlock(server, world, place, block) {
  return Boolean(await server.ask(`execute in ${world} if block ${place} ${block}`, /Test passed/))
}

/**
 * Waits until a block is at a place.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {string} world the world, for the console
 * @param {string} place the place, such as 1 64 1
 * @param {string} block the expected block
 */
export async function waitForBlock(server, world, place, block) {
  for (let attempt = 0; attempt < BLOCK_CHECKS; attempt++) {
    if (await isBlock(server, world, place, block)) {
      return
    }
    await sleep(CHECK_PERIOD_MS)
  }
  throw new Error(`No ${block} at ${place} in ${world}`)
}
