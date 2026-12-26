/**
 * Gives an item of WeaponMechanics to a player, as the plugin reads it. The material is free, since the bots do not need
 * the look of the real one.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 * @param {string} material the material, different for each item that a test holds
 * @param {string} title the title of the item in items.yml
 * @param {number} [amount] the amount
 */
export async function giveItem(server, player, material, title, amount = 1) {
  await giveWithData(server, player, material, `"weaponmechanics:weapon-title":"${title}"`, amount)
}

/**
 * Gives ammunition of WeaponMechanics that is loaded one by one, such as a cartridge.
 *
 * @param {import('./test-server.js').TestServer} server the server
 * @param {import('./test-player.js').TestPlayer} player the player
 * @param {string} material the material, different for each item that a test holds
 * @param {string} title the title of the bullet in items.yml
 * @param {number} amount the amount
 */
export async function giveAmmunition(server, player, material, title, amount) {
  await giveWithData(server, player, material, `"weaponmechanics:ammo-name":"${title}"`, amount)
}

async function giveWithData(server, player, material, values, amount) {
  const data = `{PublicBukkitValues:{${values}}}`
  await server.runAndWait(`give ${player.name} ${material}[custom_data=${data}] ${amount}`, new RegExp(`Gave ${amount}`))
}
