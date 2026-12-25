import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const COMPOSE_FILE = fileURLToPath(new URL('../../compose.yml', import.meta.url))

/**
 * Starts an empty MariaDB for the test server. It has its own port, so it never touches another database. In the CI it was
 * sometimes never ready, so a second one is tried, after the log of the first one is shown.
 */
export function startDatabase() {
  try {
    startEmpty()
  } catch (error) {
    console.error(`${error.message}\nThe database did not start, here is its log before a second try:\n${readLog()}`)
    startEmpty()
  }
}

/**
 * Deletes the MariaDB of the test server and everything in it.
 */
export function stopDatabase() {
  compose('down', '--volumes')
}

/**
 * Changes the database behind the back of the server, for what only time can do.
 *
 * @param {string} sql the statement
 */
export function runSql(sql) {
  compose('exec', '--no-TTY', 'mariadb', 'mariadb', '--user=root', '--password=pass', 'fireland', `--execute=${sql}`)
}

function startEmpty() {
  stopDatabase()
  compose('up', '--detach', '--wait')
}

function readLog() {
  return compose('logs', '--no-color', 'mariadb')
}

function compose(...args) {
  return execFileSync('docker', ['compose', '--file', COMPOSE_FILE, ...args], { encoding: 'utf8', stdio: 'pipe' })
}
