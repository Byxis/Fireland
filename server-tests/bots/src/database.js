import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const COMPOSE_FILE = fileURLToPath(new URL('../../compose.yml', import.meta.url))

/**
 * Starts an empty MariaDB for the test server. It has its own port, so it never touches another database.
 */
export function startDatabase() {
  stopDatabase()
  compose('up', '--detach', '--wait')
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

function compose(...args) {
  execFileSync('docker', ['compose', '--file', COMPOSE_FILE, ...args], { stdio: 'pipe' })
}
