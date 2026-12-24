import { gzipSync } from 'node:zlib'
import nbt from 'prismarine-nbt'

const DATA_VERSION = 4556

/**
 * Writes a schematic that WorldEdit can paste.
 *
 * @param {{x: number, y: number, z: number}} size the size in blocks
 * @param {{x: number, y: number, z: number}} offset the first corner, seen from the place where it is pasted
 * @param {(x: number, y: number, z: number) => string} blockAt gives the block of a place, seen from the first corner
 * @param {{id: string, x: number, y: number, z: number, data?: object}[]} [entities] what stands or hangs there, seen from
 *     the first corner, with its data in the NBT of prismarine-nbt
 * @returns {Buffer} the content of the file
 */
export function schematic(size, offset, blockAt, entities = []) {
  const palette = new Map()
  const blocks = []
  for (let y = 0; y < size.y; y++) {
    for (let z = 0; z < size.z; z++) {
      for (let x = 0; x < size.x; x++) {
        const block = blockAt(x, y, z)
        if (!palette.has(block)) {
          palette.set(block, palette.size)
        }
        blocks.push(palette.get(block))
      }
    }
  }
  const numbers = Object.fromEntries([...palette].map(([block, index]) => [block, nbt.int(index)]))
  return gzipSync(nbt.writeUncompressed(nbt.comp({
    Schematic: nbt.comp({
      Version: nbt.int(3),
      DataVersion: nbt.int(DATA_VERSION),
      Width: nbt.short(size.x),
      Height: nbt.short(size.y),
      Length: nbt.short(size.z),
      Offset: nbt.intArray([offset.x, offset.y, offset.z]),
      Blocks: nbt.comp({ Palette: nbt.comp(numbers), Data: nbt.byteArray(blocks), BlockEntities: nbt.list(nbt.comp([])) }),
      Entities: nbt.list(nbt.comp(entities.map(({ id, x, y, z, data }) => ({
        Id: nbt.string(id),
        Pos: nbt.list(nbt.double([x, y, z])),
        Data: nbt.comp({ id: nbt.string(id), Rotation: nbt.list(nbt.float([0, 0])), ...data })
      }))))
    })
  }, '')))
}
