import { setTimeout as sleep } from 'node:timers/promises'

const PERIOD_MS = 50
const LIMIT_MS = 10_000

/**
 * Waits until a condition is true.
 *
 * @template T
 * @param {() => T} check returns something truthy once the condition is true
 * @param {string | (() => string)} description what is expected, for the error
 * @param {number} [limit] the longest wait, in milliseconds
 * @returns {Promise<T>} what the check returned
 */
export async function waitUntil(check, description, limit = LIMIT_MS) {
  const end = Date.now() + limit
  while (Date.now() < end) {
    const result = check()
    if (result) {
      return result
    }
    await sleep(PERIOD_MS)
  }
  throw new Error(`Not seen after ${limit} ms: ${typeof description === 'function' ? description() : description}`)
}
