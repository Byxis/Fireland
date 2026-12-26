import { randomUUID } from 'node:crypto'
import { setTimeout as sleep } from 'node:timers/promises'
import mineflayer from 'mineflayer'
import nbt from 'prismarine-nbt'
import { waitUntil } from './wait.js'

const PROTOCOL_VERSION = '1.21.9'
const PORT = 25599
const TICKS_TO_RESPAWN = 10
/** The server only knows the buttons of a dialog one tick after it shows it, and loses a click that comes before. */
const MILLISECONDS_TO_READ = 250
/** The slots of the body and of the saddle, which carry the images of the screen. */
const SCREEN_SLOTS = [6, 7]
const WELCOME_ANSWERS = ['fireland:welcome/english', 'fireland:welcome/accept', 'fireland:welcome/old-enough']

/**
 * A bot that plays like a person: it types commands, reads the chat and clicks in the menus.
 */
export class TestPlayer {
  #messages = []
  #sounds = new Set()
  #images = []
  #dialog
  #menu

  /**
   * Connects a bot, which may first have to answer the questions of the first connection.
   *
   * @param {string} name the name of the player
   * @param {boolean} [answersWelcome] whether the bot accepts everything by itself, in English
   * @returns {TestPlayer} the player, not in the world yet
   */
  static connect(name, answersWelcome = true) {
    return new TestPlayer(mineflayer.createBot({
      host: '127.0.0.1',
      port: PORT,
      username: name,
      auth: 'offline',
      version: PROTOCOL_VERSION
    }), name, answersWelcome)
  }

  constructor(bot, name, answersWelcome) {
    this.bot = bot
    this.name = name
    bot.on('messagestr', message => this.#messages.push(message))
    bot._client.on('player_chat', ({ unsignedChatContent }) => {
      if (unsignedChatContent) {
        this.#messages.push(textOf(nbt.simplify(unsignedChatContent)))
      }
    })
    bot._client.on('action_bar', ({ text }) => this.#messages.push(textOf(nbt.simplify(text))))
    for (const packet of ['sound_effect', 'entity_sound_effect']) {
      bot._client.on(packet, ({ sound }) => this.#sounds.add(nameOf(sound, bot.registry)))
    }
    bot._client.on('entity_equipment', packet => this.#rememberImages(packet))
    bot.on('windowOpen', window => { this.#menu = window })
    bot.on('error', error => { this.error ??= error })
    bot.on('end', reason => { this.error ??= new Error(`${this.name} is disconnected: ${reason}`) })
    bot.on('kicked', reason => { this.error = new Error(`${this.name} was kicked: ${JSON.stringify(reason)}`) })
    bot._client.on('show_dialog', packet => {
      this.#dialog = packet.dialog.data ?? packet.dialog
      if (answersWelcome) {
        this.#answerWelcome()
      }
    })
  }

  /**
   * Waits until the player is in the world, even one who died by leaving and comes back to life at once.
   */
  async arrive() {
    await waitUntil(() => this.error || this.bot.player?.entity, `${this.name} in the world`, 30_000)
    if (this.error) {
      throw this.error
    }
    await this.bot.waitForTicks(TICKS_TO_RESPAWN)
    await this.bot.waitForChunksToLoad()
  }

  /**
   * Types a command and waits for its answer in the chat.
   *
   * @param {string} command the command, with its slash
   * @param {RegExp} answer the expected message
   * @param {number} [limit] the longest wait, in milliseconds
   * @returns {Promise<string>} the message
   */
  async type(command, answer, limit) {
    this.#messages = []
    this.bot.chat(command)
    return this.waitForMessage(answer, limit)
  }

  /**
   * Waits for a message received since the last command or click.
   *
   * @param {RegExp} pattern the expected text
   * @param {number} [limit] the longest wait, in milliseconds
   * @returns {Promise<string>} the message
   */
  waitForMessage(pattern, limit) {
    return waitUntil(() => this.#messages.find(message => pattern.test(message)),
      () => `${pattern} for ${this.name}, who read: ${this.#messages.join(' | ')}`, limit)
  }

  /**
   * Reads the pocket money, like the player does.
   *
   * @returns {Promise<string>} the amount as it is written
   */
  async money() {
    return (await this.type('/balance', /Your money:/)).match(/money: (.+)\$/)[1]
  }

  /**
   * Reads the tokens, like the player does.
   *
   * @returns {Promise<number>} the balance
   */
  async tokens() {
    return Number((await this.type('/tokens', /Your tokens:/)).match(/tokens: (-?\d+)/)[1])
  }

  /**
   * Tells the server that the player loaded its resource pack, as the game does. The bot does not need the files.
   */
  loadResourcePack() {
    this.bot._client.write('resource_pack_receive', { uuid: randomUUID(), result: 0 })
  }

  /**
   * Runs what opens a menu, and waits for the menu and its items.
   *
   * @param {() => void} action opens the menu
   * @returns {Promise<import('prismarine-windows').Window>} the menu
   */
  async openMenu(action) {
    this.#menu = undefined
    action()
    return waitUntil(() => this.#menu, `a menu for ${this.name}`)
  }

  /**
   * Clicks a slot of the open menu.
   *
   * @param {number} slot the slot, from the top left
   */
  async click(slot) {
    this.#messages = []
    await this.bot.clickWindow(slot, 0, 0)
  }

  /**
   * Finds the first button of the open menu that shows an item.
   *
   * @param {string} item the material
   * @returns {number} the slot, or -1 if there is none
   */
  slotOf(item) {
    const window = this.bot.currentWindow
    return window.slots.slice(0, window.inventoryStart).findIndex(slot => slot?.name === item)
  }

  /**
   * Opens a menu from the button of another one.
   *
   * @param {string} item the material of the button
   * @returns {Promise<import('prismarine-windows').Window>} the new menu
   */
  async follow(item) {
    return this.openMenu(() => this.click(this.slotOf(item)))
  }

  /**
   * Closes the open menu.
   */
  closeMenu() {
    this.bot.closeWindow(this.bot.currentWindow)
  }

  /**
   * Moves an item from the inventory to the open chest with Shift and a click, then gives the server the time to do it,
   * since a command of the console may otherwise overtake the click.
   *
   * @param {string} item the material
   */
  async store(item) {
    const window = this.bot.currentWindow
    const found = window.slots.findIndex((slot, index) => index >= window.inventoryStart && slot?.name === item)
    await this.bot.clickWindow(found, 0, 1)
    await this.bot.waitForTicks(10)
  }

  /**
   * Counts the items of a material in the inventory.
   *
   * @param {string} item the material
   * @returns {number} the amount
   */
  count(item) {
    return this.bot.inventory.items().filter(found => found.name === item)
      .reduce((total, found) => total + found.count, 0)
  }

  /**
   * Takes an item in hand.
   *
   * @param {string} item the material
   */
  async hold(item) {
    const found = await waitUntil(() => this.bot.inventory.items().find(stack => stack.name === item), item)
    await this.bot.equip(found, 'hand')
  }

  /**
   * Drinks the first bottle or bucket of the inventory.
   */
  async drink() {
    await this.hold(this.count('milk_bucket') > 0 ? 'milk_bucket' : 'potion')
    this.bot.activateItem()
    await waitUntil(() => this.count('milk_bucket') + this.count('potion') === 0, `${this.name} has drunk`)
  }

  /**
   * Waits for a dialog and gives the names of its buttons.
   *
   * @returns {Promise<{title: string, buttons: string[], blocksAfterClick: boolean}>} what the player reads, and whether
   *   the game waits for another dialog after a click, which hides the reason of a disconnection
   */
  async readDialog() {
    await waitUntil(() => this.#dialog, `a dialog for ${this.name}`)
    await sleep(MILLISECONDS_TO_READ)
    const dialog = nbt.simplify(this.#dialog)
    return {
      title: textOf(dialog.title),
      buttons: buttonsOf(dialog).map(button => textOf(button.label)),
      blocksAfterClick: dialog.after_action === 'wait_for_response'
    }
  }

  /**
   * Clicks a button of the open dialog.
   *
   * @param {string} label the text of the button
   * @param {string} [text] what the player typed in the field called text
   */
  clickDialog(label, text) {
    const index = buttonsOf(nbt.simplify(this.#dialog)).findIndex(button => textOf(button.label) === label)
    const { actions, yes, no, exit_action: exit } = this.#dialog.value
    const buttons = [...(actions?.value.value ?? [yes.value, no.value]), exit?.value]
    const action = buttons[index].action.value
    this.#dialog = undefined
    this.#messages = []
    const typed = text === undefined ? {} : { text: { type: 'string', value: text } }
    const data = action.additions && { ...action.additions, value: { ...action.additions.value, ...typed } }
    this.bot._client.writeRaw(customClickPacket(this.bot._client, action.id.value, data))
  }

  #answerWelcome() {
    const button = buttonsOf(nbt.simplify(this.#dialog)).find(({ action }) => WELCOME_ANSWERS.includes(action?.id))
    if (button) {
      this.clickDialog(textOf(button.label))
    }
  }

  /**
   * Closes the open dialog without any choice.
   */
  closeDialog() {
    this.#dialog = undefined
  }

  /**
   * Tells whether the player has an effect.
   *
   * @param {string} name the name of the effect
   * @returns {boolean} true if the effect is active
   */
  hasEffect(name) {
    const { id } = this.bot.registry.effectsByName[name]
    return this.bot.entity.effects[id] !== undefined
  }

  /**
   * Tells how long an effect still lasts, when the server showed it for the last time.
   *
   * @param {string} name the name of the effect in minecraft-data
   * @returns {number} the time in seconds, or 0 without this effect
   */
  effectSeconds(name) {
    const { id } = this.bot.registry.effectsByName[name]
    return (this.bot.entity.effects[id]?.duration ?? 0) / 20
  }

  /**
   * Tells whether the player has heard a sound since they joined.
   *
   * @param {string} name the name of the sound, without its namespace
   * @returns {boolean} true if it was played at least once
   */
  hasHeard(name) {
    return this.#sounds.has(name)
  }

  /**
   * Waits until an image was drawn over the view of the player.
   *
   * @param {string} name the name of the file, without its extension
   * @returns {Promise<boolean>} true once it was drawn
   */
  waitForImage(name) {
    return waitUntil(() => this.#images.includes(name), `${name} for ${this.name}, who saw: ${this.#images.join(', ')}`)
  }

  /**
   * Tells which image was drawn last over the view, or that it was removed.
   *
   * @returns {string | undefined} the name of the file, `nothing`, or undefined when no image was ever drawn
   */
  get lastImage() {
    return this.#images.at(-1)
  }

  #rememberImages({ entityId, equipments }) {
    if (entityId === this.bot.entity?.id) {
      this.#images.push(...equipments.filter(({ slot }) => SCREEN_SLOTS.includes(slot)).map(({ item }) => imageOf(item)))
    }
  }

  /**
   * Accepts what a dialog asks to confirm.
   */
  async confirm() {
    await this.readDialog()
    this.clickDialog('Confirm')
  }

  /**
   * Tells where the player stands.
   *
   * @returns {import('vec3').Vec3} the place
   */
  get position() {
    return this.bot.entity.position
  }

  /**
   * Tells the health of the player.
   *
   * @returns {number} the health, 20 at most
   */
  get health() {
    return this.bot.health
  }

  /**
   * Hits another player in reach with a full blow.
   *
   * @param {TestPlayer} target the other player
   */
  async hit(target) {
    const entity = await waitUntil(() => this.bot.players[target.name]?.entity, `${target.name} seen by ${this.name}`)
    await this.bot.lookAt(entity.position.offset(0, 1.5, 0), true)
    await this.bot.waitForTicks(12)
    this.bot.attack(entity)
    await this.bot.waitForTicks(12)
  }

  /**
   * Uses the item in hand with a right click.
   *
   * @param {string} item the material of the item to take in hand first
   */
  async use(item) {
    await this.hold(item)
    this.#messages = []
    this.bot.activateItem()
  }

  /**
   * Clicks the nearest item frame.
   */
  async clickFrame() {
    const frame = await waitUntil(() => this.bot.nearestEntity(entity => entity.name === 'item_frame'), 'an item frame')
    await this.bot.lookAt(frame.position, true)
    this.#messages = []
    this.bot.useOn(frame)
  }

  /**
   * Uses an item on another player in reach.
   *
   * @param {TestPlayer} target the other player
   * @param {string} item the material of the item to take in hand first
   */
  async useOn(target, item) {
    const entity = await waitUntil(() => this.bot.players[target.name]?.entity, `${target.name} seen by ${this.name}`)
    await this.hold(item)
    await this.bot.lookAt(entity.position.offset(0, 1.5, 0), true)
    this.#messages = []
    this.bot.useOn(entity)
  }

  /**
   * Leaves the server.
   */
  async leave() {
    this.bot.quit()
    await waitUntil(() => this.bot._client.ended, `${this.name} gone`)
  }

  /**
   * Drops the connection of a server that is gone.
   */
  forget() {
    this.bot.end()
  }
}

/**
 * Finds the name of a sound, which the game sends as a name or as a number. The numbers of minecraft-data start at 1, and the
 * ones of the game at 0.
 */
function nameOf(sound, registry) {
  return sound.data?.soundName.replace('minecraft:', '') ?? registry.sounds[sound.soundId + 1]?.name
}

function imageOf(item) {
  const overlay = item.components?.find(({ type }) => type === 'equippable')?.data.cameraOverlay
  return overlay?.replace('fireland:misc/', '') ?? 'nothing'
}

function buttonsOf(dialog) {
  const buttons = dialog.actions ?? [dialog.yes, dialog.no]
  return dialog.exit_action ? [...buttons, dialog.exit_action] : buttons
}

function textOf(component) {
  if (typeof component === 'string') {
    return component
  }
  const values = (component.with ?? []).map(textOf).join(' ')
  return (component.text ?? component[''] ?? '') + values + (component.extra ?? []).map(textOf).join('')
}

/**
 * Writes the packet of a click in a dialog. The game expects the length of the data where minecraft-protocol 1.68 writes a
 * flag, so the flag is replaced. One byte is enough, because the data of a button is shorter than 128 bytes. Without data, the
 * game expects the end of a tag, which is one zero.
 */
function customClickPacket(client, id, data) {
  const packet = client.serializer.createPacketBuffer({ name: 'custom_click_action', params: { id, nbt: data } })
  const content = data ? packet : Buffer.concat([packet, Buffer.from([0])])
  const flag = content.indexOf(id) + id.length
  content[flag] = content.length - flag - 1
  return content
}
