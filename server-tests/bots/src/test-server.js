import { spawn } from 'node:child_process'
import { once } from 'node:events'
import { cpSync, existsSync, mkdirSync, readdirSync, rmSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { createInterface } from 'node:readline'
import { fileURLToPath } from 'node:url'
import { stripVTControlCharacters } from 'node:util'
import { startDatabase, stopDatabase } from './database.js'
import { TestPlayer } from './test-player.js'
import { waitUntil } from './wait.js'

const FILES = fileURLToPath(new URL('../../build/server-files', import.meta.url))
/** The folder of the running server. */
export const FOLDER = fileURLToPath(new URL('../../build/server', import.meta.url))
const KEPT_BETWEEN_RUNS = ['cache', 'libraries', 'versions', 'plugins']
const START_LIMIT_MS = 180_000
const STOP_LIMIT_MS = 60_000

/**
 * A real Paper server with Fireland, an empty database and an empty world.
 */
export class TestServer {
  #process
  #log = []
  #players = []

  /**
   * Starts a new server. The files prepared by Gradle must exist, and the Minecraft EULA must be accepted.
   *
   * @returns {Promise<TestServer>} the server, ready for the players
   */
  static async start() {
    if (process.env.EULA !== 'TRUE') {
      throw new Error('Set EULA=TRUE to accept the Minecraft EULA: https://aka.ms/MinecraftEULA')
    }
    if (!existsSync(FILES)) {
      throw new Error('Run ./gradlew :server-tests:prepareServer first')
    }
    deleteOldFiles()
    cpSync(FILES, FOLDER, { recursive: true })
    writeFileSync(join(FOLDER, 'eula.txt'), 'eula=true\n')
    startDatabase()
    const server = new TestServer()
    try {
      await server.restart()
      await server.runAndWait('gamerule doMobSpawning false', /doMobSpawning is now set to: false/)
    } catch (error) {
      await server.close()
      throw error
    }
    return server
  }

  /**
   * Starts the server again with the same world and the same database, after a stop or a crash.
   */
  async restart() {
    this.#log = []
    const java = process.env.JAVA_HOME ? join(process.env.JAVA_HOME, 'bin', 'java') : 'java'
    this.#process = spawn(java, ['-Xmx2G', '-XX:TieredStopAtLevel=1', '-Dfireland.servertests=true', '-Dstdout.encoding=UTF-8',
      '-jar', 'paper.jar', 'nogui'],
      { cwd: FOLDER, stdio: ['pipe', 'pipe', 'inherit'] })
    createInterface({ input: this.#process.stdout }).on('line', line => this.#log.push(stripVTControlCharacters(line)))
    await this.waitForLog(/Done \(|Failed to start/, START_LIMIT_MS)
    const failure = this.#log.find(line => /Failed to start|Error occurred while enabling|Error initializing plugin|Could not load/.test(line))
    if (failure) {
      throw new Error(`${failure}\nThe whole log is in ${join(FOLDER, 'logs', 'latest.log')}`)
    }
  }

  /**
   * Types a command in the console.
   *
   * @param {string} command the command, without slash
   */
  run(command) {
    this.#process.stdin.write(`${command}\n`)
  }

  /**
   * Types a command in the console and waits for its answer.
   *
   * @param {string} command the command, without slash
   * @param {RegExp} answer what the log must show after the command
   * @returns {Promise<string>} the line of the log
   */
  async runAndWait(command, answer) {
    this.#log = []
    this.run(command)
    return this.waitForLog(answer)
  }

  /**
   * Types a command that says nothing when it finds nothing, such as a test of entities.
   *
   * @param {string} command the command, without slash
   * @param {RegExp} pattern the answer
   * @returns {Promise<RegExpMatchArray | null | undefined>} the answer, or nothing if the command did not answer
   */
  async ask(command, pattern) {
    this.#log = []
    this.run(command)
    this.run('say asked')
    await this.waitForLog(/\[Server\] asked/)
    return this.#log.find(line => pattern.test(line))?.match(pattern)
  }

  /**
   * Waits for a line of the log.
   *
   * @param {RegExp} pattern the expected text
   * @param {number} [limit] the longest wait, in milliseconds
   * @returns {Promise<string>} the line
   */
  waitForLog(pattern, limit) {
    return waitUntil(() => this.#log.find(line => pattern.test(line)), `${pattern} in the log`, limit)
  }

  /**
   * Connects a new bot.
   *
   * @param {string} name the name of the player
   * @returns {Promise<TestPlayer>} the player, in the world
   */
  async join(name) {
    const player = this.connect(name)
    await player.arrive()
    return player
  }

  /**
   * Connects a bot without waiting until it is in the world.
   *
   * @param {string} name the name of the player
   * @param {boolean} [answersWelcome] whether the bot answers the first questions by itself
   * @returns {TestPlayer} the player
   */
  connect(name, answersWelcome) {
    const player = TestPlayer.connect(name, answersWelcome)
    this.#players.push(player)
    return player
  }

  /**
   * Moves a player, and waits until they arrive.
   *
   * @param {TestPlayer} player the player
   * @param {{x: number, y: number, z: number}} place the place, in the main world
   */
  async teleport(player, place) {
    await this.runAndWait(`execute in minecraft:overworld run tp ${player.name} ${place.x} ${place.y} ${place.z}`,
      new RegExp(`Teleported ${player.name} to`))
    await waitUntil(() => Math.hypot(player.position.x - place.x, player.position.z - place.z) < 1,
      `${player.name} at ${place.x} ${place.y} ${place.z}`)
    await player.bot.waitForChunksToLoad()
  }

  /**
   * Saves the world and everything that follows it. Waits first, since the command may otherwise overtake the last click of
   * a player.
   */
  async save() {
    await this.settle()
    await this.runAndWait('save-all flush', /Saved the game/)
    await this.settle()
  }

  /**
   * Waits for the work that the server does off its main thread, such as the writes in the database.
   */
  async settle() {
    await new Promise(resolve => setTimeout(resolve, 1_000))
  }

  /**
   * Stops the server without saving anything, then starts it again.
   */
  async crashAndRestart() {
    this.run('servertest crash')
    await this.waitForCrash()
    await this.restart()
  }

  /**
   * Waits for a crash that a command prepared.
   */
  async waitForCrash() {
    await this.#waitForExit()
  }

  /**
   * Stops the server like an administrator, and keeps the world and the database.
   */
  async stop() {
    this.run('stop')
    await this.#waitForExit()
  }

  /**
   * Stops everything and deletes the database.
   */
  async close() {
    this.#players.forEach(player => player.forget())
    if (this.#isRunning()) {
      this.#process.kill('SIGKILL')
      await this.#waitForExit()
    }
    stopDatabase()
  }

  #isRunning() {
    return this.#process?.exitCode === null && this.#process.signalCode === null
  }

  async #waitForExit() {
    if (this.#isRunning()) {
      await once(this.#process, 'exit', { signal: AbortSignal.timeout(STOP_LIMIT_MS) })
    }
    this.#players.forEach(player => player.forget())
    this.#players = []
  }
}

function deleteOldFiles() {
  const plugins = join(FOLDER, 'plugins')
  mkdirSync(plugins, { recursive: true })
  const isOld = file => file.endsWith('.jar') || file === 'Fireland'
  const permissions = join(plugins, 'LuckPerms', 'luckperms-h2-v2.mv.db')
  const old = [
    ...readdirSync(FOLDER).filter(file => !KEPT_BETWEEN_RUNS.includes(file)).map(file => join(FOLDER, file)),
    ...readdirSync(plugins).filter(isOld).map(file => join(plugins, file)),
    permissions
  ]
  old.forEach(path => rmSync(path, { recursive: true, force: true }))
}
