import { mkdirSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import nbt from 'prismarine-nbt'
import { schematic } from './schematic.js'
import { FOLDER } from './test-server.js'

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
