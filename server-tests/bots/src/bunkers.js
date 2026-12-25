import { mkdirSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import nbt from 'prismarine-nbt'
import { schematic } from './schematic.js'
import { FOLDER } from './test-server.js'
import { waitUntil } from './wait.js'

/** A place where a bunker can be entered. */
export const SAFE_PLACE = { x: 120.5, y: -60, z: 5.5 }

const SCHEMATICS = join(FOLDER, 'plugins', 'Fireland', 'bunker')
const SIZE = { x: 101, y: 40, z: 101 }
const OFFSET = { x: -100, y: 0, z: -50 }
const FLOOR = 13
const ENTRANCE = { x: 51, z: 48 }
const FLOORS = ['stone', 'white_concrete', 'red_concrete', 'green_concrete', 'blue_concrete', 'yellow_concrete',
  'lime_concrete', 'pink_concrete', 'cyan_concrete', 'orange_concrete', 'purple_concrete', 'brown_concrete', 'black_concrete']
const FURNITURE = {
  panel: { x: -2, block: 'dead_horn_coral_wall_fan[facing=south,waterlogged=false]' },
  chest: { x: -1, block: 'chest[facing=south]' },
  kitchen: { x: 0, block: 'smoker[facing=south,lit=false]' },
  workshop: { x: 1, block: 'smithing_table' },
  laboratory: { x: 2, block: 'brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]' }
}
const DECORATION = [
  { id: 'minecraft:armor_stand', x: 53.5, y: 14, z: 49.5 },
  {
    id: 'minecraft:item_frame',
    x: 48.5,
    y: 15.5,
    z: 46.03,
    data: { Facing: nbt.byte(3), block_pos: nbt.intArray([48, 15, 46]) }
  }
]
const LEAVE_SLOT = 10
const UPGRADE_SLOT = 12
const FIRST_CHEST = 2
const BUILD_LIMIT_MS = 30_000

/**
 * Writes the schematics of a small bunker: a floor whose color tells the level, the furniture in front of the entrance,
 * an armor stand and an item frame.
 *
 * @param {string[]} [skins] the looks to write
 */
export function writeBunkers(skins = ['default']) {
  mkdirSync(SCHEMATICS, { recursive: true })
  for (const skin of skins) {
    FLOORS.forEach((_, index) => repaintBunker(skin, index + 1, index + 1))
  }
  writeFileSync(join(SCHEMATICS, 'emptyspace.schem'), schematic(SIZE, OFFSET, () => 'minecraft:air'))
}

/**
 * Writes the schematic of a level with the floor of any level.
 *
 * @param {string} skin the look
 * @param {number} level the level of the file
 * @param {number} color the level whose floor is painted
 */
export function repaintBunker(skin, level, color) {
  writeFileSync(join(SCHEMATICS, `${skin}${level}.schem`),
    schematic(SIZE, OFFSET, (x, y, z) => `minecraft:${blockAt(FLOORS[color - 1], x, y, z)}`, DECORATION))
}

/**
 * Reads the level of the bunker from the color of its floor.
 *
 * @param {import('./test-player.js').TestPlayer} player a player who stands in the bunker
 * @returns {number} the level, or 0 if the floor is unknown
 */
export function levelOfFloor(player) {
  const floor = player.bot.blockAt(player.bot.entity.position.offset(0, -1, 0))
  return FLOORS.indexOf(floor?.name) + 1
}

/**
 * Clicks a piece of furniture of the bunker.
 *
 * @param {import('./test-player.js').TestPlayer} player a player who stands at the entrance
 * @param {keyof FURNITURE} name the furniture
 * @returns {Promise<import('prismarine-windows').Window>} the menu that opens
 */
export async function useFurniture(player, name) {
  return player.openMenu(() => clickFurniture(player, name))
}

/**
 * Clicks a piece of furniture without waiting for a menu.
 *
 * @param {import('./test-player.js').TestPlayer} player a player who stands at the entrance
 * @param {keyof FURNITURE} name the furniture
 */
export function clickFurniture(player, name) {
  const block = player.bot.blockAt(player.bot.entity.position.offset(FURNITURE[name].x, 0, -2))
  return player.bot.activateBlock(block)
}

/**
 * Brings a player to the safe place, then into the bunker of a faction, and waits until it is built.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 * @param {string} faction the name of the faction
 */
export async function enterBunker(server, player, faction) {
  await server.teleport(player, SAFE_PLACE)
  await player.type('/bunker', /You are in the bunker of|is being prepared/)
  await player.waitForMessage(new RegExp(`You are in the bunker of ${faction}`), BUILD_LIMIT_MS)
  await waitUntil(() => levelOfFloor(player) > 0, () => `the floor of the bunker under ${player.name}, at ${player.position}`)
}

/**
 * Leaves the bunker with its panel, and waits for the return to the safe place.
 *
 * @param {import('./test-player.js').TestPlayer} player a player who stands at the entrance
 */
export async function leaveBunker(player) {
  await useFurniture(player, 'panel')
  await player.click(LEAVE_SLOT)
  await player.waitForMessage(/You left the bunker/)
  await waitUntil(() => isAt(player, SAFE_PLACE), `${player.name} in the safe zone`)
}

/**
 * Asks for the next level of the bunker with its panel. The leader must still confirm.
 *
 * @param {import('./test-player.js').TestPlayer} leader the leader, at the entrance
 */
export async function askUpgrade(leader) {
  await useFurniture(leader, 'panel')
  await leader.click(UPGRADE_SLOT)
}

/**
 * Opens the first chest of the bunker.
 *
 * @param {import('./test-player.js').TestPlayer} player a player who stands at the entrance
 */
export async function openFirstChest(player) {
  await useFurniture(player, 'chest')
  await player.openMenu(() => player.click(FIRST_CHEST))
}

/**
 * Counts the diamonds of the open chest.
 *
 * @param {import('./test-player.js').TestPlayer} player the player who opened the chest
 * @returns {number} the slots that hold a diamond
 */
export function storedDiamonds(player) {
  const window = player.bot.currentWindow
  return window.slots.slice(0, window.inventoryStart).filter(slot => slot?.name === 'diamond').length
}

/**
 * Gives one diamond to a player.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 */
export async function giveDiamond(server, player) {
  const before = player.count('diamond')
  await server.runAndWait(`give ${player.name} diamond`, /Gave 1 \[Diamond\]/)
  await waitUntil(() => player.count('diamond') > before, `the diamond of ${player.name}`)
}

/**
 * Tells whether a player stands at a place.
 *
 * @param {import('./test-player.js').TestPlayer} player the player
 * @param {{ x: number, y: number, z: number }} place the place
 * @returns {boolean} true within one block
 */
export function isAt(player, place) {
  return Math.hypot(player.position.x - place.x, player.position.y - place.y, player.position.z - place.z) < 1
}

function blockAt(floor, x, y, z) {
  const isWall = x === 0 || z === 0 || x === SIZE.x - 1 || z === SIZE.z - 1 || y === SIZE.y - 1
  if (isWall || y < FLOOR) {
    return 'stone_bricks'
  }
  if (y === FLOOR) {
    return floor
  }
  if (z === ENTRANCE.z - 3) {
    return 'stone_bricks'
  }
  const furniture = Object.values(FURNITURE).find(piece => ENTRANCE.x + piece.x === x)
  return y === FLOOR + 1 && z === ENTRANCE.z - 2 && furniture ? furniture.block : 'air'
}
