import { waitUntil } from './wait.js'

const RIGHT_CLICK = 0
const SHIFT_CLICK = 1
const LEFT_CLICK = 1

/** Where the moderators and the players of the scenarios start. */
export const PLACE = { x: 60.5, y: -60, z: 60.5 }
/** A place too far to be seen from the other one. */
export const FAR_PLACE = { x: 460.5, y: -60, z: 60.5 }
/** The slot of a sheet that shows the first item of the hotbar. */
export const FIRST_HOTBAR_SLOT = 27

/**
 * Connects a moderator and a player at the same place.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {string} moderatorName the name of the moderator
 * @param {string} playerName the name of the player
 * @returns {Promise<{player: import('./test-player.js').TestPlayer, spectator: Spectator}>} both
 */
export async function joinBoth(server, moderatorName, playerName) {
  const moderator = await server.join(moderatorName)
  const player = await server.join(playerName)
  await server.runAndWait(`op ${moderatorName}`, new RegExp(`Made ${moderatorName} a server operator`))
  await server.teleport(moderator, PLACE)
  await server.teleport(player, PLACE)
  return { player, spectator: new Spectator(moderator) }
}

/**
 * Gets everything that an item says, to search a text in it.
 *
 * @param {object} item the item
 * @returns {string} its name, its lines and its data
 */
export function textOf(item) {
  return JSON.stringify(item)
}

/**
 * Remembers through whose eyes a player looks, from the camera that the server sends.
 */
export class Spectator {
  /**
   * @param {import('./test-player.js').TestPlayer} player the player
   */
  constructor(player) {
    this.player = player
    this.camera = null
    player.bot._client.on('camera', packet => { this.camera = packet.cameraId })
  }

  /**
   * Enters the staff mode.
   */
  async enter() {
    await this.player.type('/mod', /Staff mode on/)
    await waitUntil(() => this.player.bot.game.gameMode === 'spectator', `${this.player.name} as a spectator`)
  }

  /**
   * Opens the sheet of a player, connected or not.
   *
   * @param {string} name the name of the player
   * @returns {Promise<import('prismarine-windows').Window>} the sheet
   */
  async see(name) {
    return this.player.openMenu(() => this.player.bot.chat(`/mod see ${name}`))
  }

  /**
   * Reads a slot of the open sheet.
   *
   * @param {number} slot the slot, from the top left
   * @returns {object|null} the item
   */
  shown(slot) {
    return this.player.bot.currentWindow?.slots[slot]
  }

  /**
   * Sends a stack of the moderator to the player of the open sheet, with Shift and a click in the inventory under it.
   *
   * @param {string} item the material
   */
  async give(item) {
    const window = this.player.bot.currentWindow
    await this.send(window.slots.findIndex((slot, index) => index >= window.inventoryStart && slot?.name === item))
  }

  /**
   * Sends a stack to the other side of the open sheet, with Shift and a click.
   *
   * @param {number} slot the slot of the window
   */
  async send(slot) {
    await this.player.bot.clickWindow(slot, 0, SHIFT_CLICK)
  }

  /**
   * Tells if the player looks through the eyes of another one.
   *
   * @param {import('./test-player.js').TestPlayer} target the other player
   * @returns {boolean} whether the server moved the camera there
   */
  isWatching(target) {
    return this.camera === target.bot.entity.id
  }

  /**
   * Clicks on another player to look through their eyes.
   *
   * @param {import('./test-player.js').TestPlayer} target the other player
   */
  async leftClick(target) {
    await this.#clickOn(target, { mouse: LEFT_CLICK })
  }

  /**
   * Clicks on another player with the other button.
   *
   * @param {import('./test-player.js').TestPlayer} target the other player
   */
  async rightClick(target) {
    await this.#clickOn(target, { mouse: RIGHT_CLICK, hand: 0 })
  }

  /**
   * Sneaks for a moment, which stops the view.
   */
  async sneak() {
    this.player.bot.setControlState('sneak', true)
    await this.player.bot.waitForTicks(5)
    this.player.bot.setControlState('sneak', false)
    await this.player.bot.waitForTicks(5)
  }

  async #clickOn(target, click) {
    const { name, bot } = this.player
    const entity = await waitUntil(() => bot.players[target.name]?.entity, `${target.name} seen by ${name}`)
    bot._client.write('use_entity', { target: entity.id, sneaking: false, ...click })
  }
}
