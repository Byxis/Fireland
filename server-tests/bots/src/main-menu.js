const PERMISSIONS = ['fireland.admin.intendant', 'fireland.command.intendant']

/**
 * Opens the main menu of the game, with the permission that its command needs.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 */
export async function openMainMenu(server, player) {
  for (const permission of PERMISSIONS) {
    await server.runAndWait(`lp user ${player.name} permission set ${permission} true`, /Set fireland|already has/)
  }
  await player.openMenu(() => player.bot.chat('/intendant'))
}
