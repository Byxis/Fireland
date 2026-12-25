import { waitUntil } from './wait.js'

const RIGHT_CLICK = 0
const LEFT_CLICK = 1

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
