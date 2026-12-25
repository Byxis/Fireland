const PERMISSION = 'fireland.hub.open'

/**
 * Opens the main menu of the game, with the permission that its command needs.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 */
export async function openMainMenu(server, player) {
  await server.runAndWait(`lp user ${player.name} permission set ${PERMISSION} true`, /Set fireland|already has/)
  await player.openMenu(() => player.bot.chat('/hub'))
}
