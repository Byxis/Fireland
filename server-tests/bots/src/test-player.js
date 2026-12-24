import mineflayer from 'mineflayer'
import nbt from 'prismarine-nbt'
import { waitUntil } from './wait.js'

const PROTOCOL_VERSION = '1.21.9'
const PORT = 25599
const TICKS_TO_RESPAWN = 10
const WELCOME_ANSWERS = ['fireland:welcome/english', 'fireland:welcome/accept', 'fireland:welcome/old-enough']

/**
 * A bot that plays like a person: it types commands, reads the chat and clicks in the menus.
 */
export class TestPlayer {
  #messages = []
  #dialog
  #menu
  #link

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
    bot.on('windowOpen', window => { this.#menu = window })
    bot.on('error', error => { this.error ??= error })
    bot.on('end', reason => { this.error ??= new Error(`${this.name} is disconnected: ${reason}`) })
    bot.on('kicked', reason => { this.error = new Error(`${this.name} was kicked: ${JSON.stringify(reason)}`) })
    bot._client.on('system_chat', ({ content }) => { this.#link = findLink(content) ?? this.#link })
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
   * @returns {Promise<string>} the message
   */
  async type(command, answer) {
    this.#messages = []
    this.bot.chat(command)
    return this.waitForMessage(answer)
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
    return (await this.type('/balance', /Your money:/)).match(/money: (.+) \$/)[1]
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
   * @returns {Promise<{title: string, buttons: string[]}>} what the player reads
   */
  async readDialog() {
    const dialog = nbt.simplify(await waitUntil(() => this.#dialog, `a dialog for ${this.name}`))
    return { title: textOf(dialog.title), buttons: buttonsOf(dialog).map(button => textOf(button.label)) }
  }

  /**
   * Clicks a button of the open dialog.
   *
   * @param {string} label the text of the button
   */
  clickDialog(label) {
    const index = buttonsOf(nbt.simplify(this.#dialog)).findIndex(button => textOf(button.label) === label)
    const { actions, yes, no } = this.#dialog.value
    const action = (actions?.value.value ?? [yes.value, no.value])[index].action.value
    this.#dialog = undefined
    this.#messages = []
    this.bot._client.writeRaw(customClickPacket(this.bot._client, action.id.value, action.additions))
  }

  /**
   * Clicks the last link received in the chat that calls the server, such as an invitation.
   */
  async clickLink() {
    const { id, payload } = await waitUntil(() => this.#link, `a link for ${this.name}`)
    this.#link = undefined
    this.#messages = []
    this.bot._client.writeRaw(customClickPacket(this.bot._client, id, payload))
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
   * Clicks the nearest item frame.
   */
  async clickFrame() {
    const frame = await waitUntil(() => this.bot.nearestEntity(entity => entity.name === 'item_frame'), 'an item frame')
    await this.bot.lookAt(frame.position, true)
    this.#messages = []
    this.bot.useOn(frame)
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

function buttonsOf(dialog) {
  return dialog.actions ?? [dialog.yes, dialog.no]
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
function findLink(tag) {
  if (typeof tag?.value !== 'object') {
    return undefined
  }
  const action = tag.value.click_event?.value
  if (action?.action.value === 'custom') {
    return { id: action.id.value, payload: action.payload }
  }
  return Object.values(tag.value).reduce((found, child) => found ?? findLink(nested(child)), undefined)
}

function nested(child) {
  return child?.type === undefined ? { value: child } : child
}

function customClickPacket(client, id, data) {
  const packet = client.serializer.createPacketBuffer({ name: 'custom_click_action', params: { id, nbt: data } })
  const content = data ? packet : Buffer.concat([packet, Buffer.from([0])])
  const flag = content.indexOf(id) + id.length
  content[flag] = content.length - flag - 1
  return content
}
