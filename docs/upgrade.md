# Upgrade to version 6

What to do by hand on the server, besides the jar. Each pull request that needs a step adds it here.

## Permissions

Replace these names in LuckPerms. Nothing is needed for the players: they can use `/tokens`, `/invoices`, `/booster` and
`/ambientsound`.

| Before | Now |
|---|---|
| `fireland.command.jeton.admin` | `fireland.tokens.manage` |
| `fireland.admin.facture` | `fireland.invoices.others` |
| `fireland.command.bank` | `fireland.bank.open` |
| `fireland.command.bank.see` | `fireland.bank.see` |
| `fireland.command.bank.set` | `fireland.bank.set` |
| `fireland.admin.booster` | `fireland.booster.manage` |
| `essentials.eco` | `fireland.money.manage` |
| `essentials.balance.others` | `fireland.money.others` |
| `fireland.command.stats` | `fireland.analytics.view` and `fireland.analytics.map` |
| `fireland.workshop.reduction.33` | `fireland.workshop.reduction.30` |
| `fireland.admin.level` | `fireland.level.manage` |
| `fireland.admin`, for `/rank` | `fireland.rank.manage` |
| `fireland.command.thirst`, `fireland.thirst.admin` | `fireland.thirst.set` |
| `fireland.chat.admin` | `fireland.chat.everyone` |
| `fireland.command.n` | `fireland.staff.vision` |
| `fireland.command.flyspeed` | `fireland.staff.fly` |
| `fireland.command.Rename` | `fireland.staff.rename` |
| `fireland.command.stack` | `fireland.staff.stack` |
| Two names in the code, for the elytra | `fireland.staff.boost` |
| `fireland.command.intendant`, `fireland.admin.intendant` | `fireland.hub.open` |
| Operator, for `/frestart` | `fireland.restart.manage` |
| `fireland.command.backpack` | `fireland.backpack.see` |
| `fireland.command.infect` | `fireland.infection.give` |
| `fireland.command.cure` | `fireland.infection.cure` |
| `fireland.command.notes` | `fireland.note.edit` |
| `fireland.command.heliport` | `fireland.heliport.open` |
| `fireland.command.faction.color` | `fireland.faction.color`, for the ranks Strategist and Veteran |
| `fireland.admin.faction` | `fireland.faction.manage` |
| `fireland.command.faction.create`, `.join`, `.invite`... | Remove them: everyone has `fireland.faction.use` |
| `fireland.essaim.admin`, `fireland.command.essaim` | `fireland.nest.manage` |
| `fireland.essaim.access.<nest>` | `fireland.nest.access.<nest>`, the same nests, with `yokai` instead of `yōkai` |
| `fireland.command.facture`, `fireland.command.booster`, `fireland.command.ambientsound`, `fireland.command.rally.admin`, `fireland.admin.rally` | Remove them |

`fireland.bank.bonus.1`, `.2` and `.3` keep their names, and so do `fireland.thirst.1`, `.2` and `.3`. The moderators also have `fireland.command.jeton.admin`.

## Files of the other plugins

| File | Change |
|---|---|
| `AdvancedCrates/Crates/Vote.yml` | `jeton add 5 %player%` becomes `tokens give %player% 5`, seven times |
| `SuperbVote/config.yml` | `jeton add 2 %player%` becomes `tokens give %player% 2`, four times |
| `CrazyEnvoys/tiers/Normal.yml` | `jeton give 5 %Player%` becomes `tokens give %Player% 5` |
| `CrazyEnvoys/tiers/Normal.yml` | `level add xp 300 %Player%` becomes `level add %Player% 300` |
| `EliteLootbox/lootbox/test1.yml` | The same change, if this test box is kept |
| `CommandNPC/commands.yml` | For the sixteen bankers, `bank` typed by the player as an operator becomes `bank open %name` typed by the console |
| `CommandNPC/commands.yml` | For the steward, `intendant %name` becomes `hub open %name`, typed by the console |
| `CommandNPC/commands.yml` | For the nine heliports, `heliport` typed by the player as an operator becomes `heliport open %name` typed by the console |

## Resource pack

Upload the resource pack with the new `assets` folder before the new jar starts. The plugin knows that a player loaded the pack, not
which version: with the old one, the titles of the menus show squares. A player who refuses the pack sees plain menus.

## Noise of the shots

`/rally` does not exist any more: the plugin listens to the shots itself. In the files of `plugins/WeaponMechanics/weapons`, remove
every line that runs `rally`, otherwise each shot sends an unknown command. In `plugins/Fireland/config.yml`, the section
`discretion` is not read any more: the values are in `stealth.yml`.

## End of the old code

1. **Command:** `/fireland reload` does not exist any more. A file is read when the server starts, except those that a command reads again.
2. **Villagers:** clicking on a villager named "Banquier", "Héliport", "Utilitaire" and so on does nothing any more. The NPCs of
   CommandNPC do the same. Remove the villagers that are left.
3. **Files:** `plugins/Fireland/playerdb.yml` and `playerEnderchest.yml` are not read any more. Keep `jetonsdb.yml` as long as version 5
   may come back.
4. **Repair kit:** check on the test server that `wm repair <player> INVENTORY` works when the console types it. The free
   WeaponMechanics 4.2.3 does not have this command.

## Shop of the website

The commands that give tokens are set on the site of the shop. `jeton add <amount> <player>` becomes
`tokens give <player> <amount>`.

## Save with the world

In `config/paper-global.yml`, set `player-auto-save.rate` to `0`. Fireland saves the inventories with the world, at the same moment
as the money. Keep `ticks-per.autosave` in `bukkit.yml`: it is the time between two saves, `6000` ticks for five minutes.

In `config/paper-world-defaults.yml`, Paper must not write a chunk between two of these saves. Otherwise, after a crash, an item put
in a chest could be in the chest and in the inventory:

```yaml
chunks:
  auto-save-interval: 1728000
  delay-chunk-unloads-by: 6m
```

The first value stops the save of each chunk on its own. Never set it to `0`, which stops every save. The second one keeps a chunk
in memory a little longer than the time between two saves, which costs some memory. Check that no file
`paper-world.yml` in the folder of a world changes them.

## Rules and first connection

Fireland has its own `/rules`. In `plugins/Essentials/config.yml`, add `rules` to `disabled-commands`. Every player answers the language,
the rules and the age at their next connection, the old ones too. To change a rule, see [hub](../hub/README.md#first-connection).

## Staff mode

- Give `fireland.staff.mod` to the staff. It allows `/mod`, and shows who is in the mode.
- For the buttons of the sheet of a player, give also `fireland.bank.see`, `fireland.backpack.see` and `fireland.money.others`.
- Turn off the locator bar in every world with `/gamerule locatorBar false`. It would show where the players are.
- `/mod` replaces `/vanish` and `/invsee` of EssentialsX. Decide if the staff keeps `essentials.vanish` and `essentials.invsee`: the
  second one can change an inventory without a trace.

## Build mode and closed map

The real map is closed to the builders from the first start, also to the operators. To go on building on it before the opening, a
reviewer types `/map open`, then `/map close` once the map is ready.

Create the world of the builders when the map is ready:

1. **Copy:** stop the server and copy the folder of the real map as `build`. In the copy, delete `uid.dat`, otherwise the server does not
   load it, and the folders `playerdata`, `stats` and `advancements`.
2. **Load:** make the plugin that manages the worlds load `build` at each start.
3. **Quiet:** in `build`, set the gamerules `doMobSpawning`, `doFireTick`, `doDaylightCycle` and `doWeatherCycle` to `false`, and
   `randomTickSpeed` to `0`. Then type `/time set noon` and `/weather clear` there, because the copy keeps the hour of the real map.
4. **Permissions:** give `fireland.build.use` to the builders, and `fireland.map.publish` to Byxis and Fyrelix. Give the permissions of
   WorldEdit and Axiom to the builders with the LuckPerms context `world=build`: `axiom.default`, `axiom.entity.*` and
   `axiom.blueprint.*` for Axiom.
5. **Axiom:** in its configuration, set `blueprint-sharing` to `true`. Its free access is asked on its Discord, then renewed.

If the plugin that manages the worlds can be started before PhatLoots, do it. Otherwise PhatLoots does not find `build` when it starts, and
Fireland reads the chests of this world again.

Builders who add loot chests need `phatloots.link` and `phatloots.unlink`, also with the context `world=build`. Do not give them
`phatloots.manage`: it changes the content of the tables everywhere. If `build.yml` exists already, add `PhatLoots` to `allowed-plugins`.

The updates of the map are written at a restart, see [hub](../hub/README.md#updates). Each one keeps a copy of its zones in
`plugins/Fireland/map/updates`. Put the folder `map` in the backups, with the worlds. An old update can be deleted, except the last one,
which `/map undo` needs.

The other settings are in `build.yml`, created at the first start. `map` names the world of the real map. If it is not `world`, change it, and
`closed-worlds` too. Without the world `build`, `/build` only says that it does not exist.

## Planned restart

`/frestart` asks the server to restart. For that, `settings.restart-script` of `spigot.yml` must name a script that starts the server.
Without it, the server only stops, and what hosts it must start it again. The alias `/restart` is now only the command of the server.

## Pocket money

Fireland replaces the economy of EssentialsX. In `plugins/Essentials/config.yml`, turn off its commands:

```yaml
disabled-commands:
  - balance
  - balancetop
  - eco
  - pay
  - paytoggle
  - payconfirmtoggle
```

The balances of `plugins/Essentials/userdata` are copied at the first start. Nothing is deleted there. `/eco give <player> <amount>`
does not change, so the vote plugin needs nothing. `/baltop` now also counts the money of
the bank.

## Tokens

The balances of `jetonsdb.yml` and the invoices of `jeton_history` are copied at the first start. Nothing is deleted, so keep
both until the balances are checked. The players listed in `economy.tokens.reset-at-copy` of `config.yml` start with zero. An old
booster that is still active is not copied.

## Progression

1. **Levels, nations and quests:** they start from zero, because nothing is copied from `player_level`, `player_level_rewards` and
   `playerdb.yml`.
2. **Messages of the paid ranks:** they are now in `rank-messages.yml`. If the texts of `rank-message.yml` were changed on the
   server, write them again there. `§` codes become tags such as `<red>`, and `{player}` becomes `<player>`.
3. **Places of the quests:** the "Radio tower" and "Wandering" quests of `quests.yml` use the places of the old map. Change them
   before the opening.

## Backpacks

The content of the backpacks made before version 6 is not copied: they are empty when they open. `/backpack` no longer gives a
backpack, it shows the ones of a player. Use the command of WeaponMechanics to give one. The places are in `backpacks.yml`,
created at the first start.

## Equipment

The values of the lamp, the parachute and the compass are in `equipment.yml`, created at the first start. Only the objects of
WeaponMechanics work: an ordinary compass, poppy, dandelion or end rod does nothing special any more.

## Infection

1. **Commands:** `/infect <player> <kind>` becomes `/infection give <player> <kind>`, and `/cure <player>` becomes
   `/infection cure <player>`. Change them in the command blocks and in the files of the other plugins that use them.
2. **Infected players:** they start healthy. The part `infected` of `config.yml` is no longer read and can be removed.
3. **Values:** they are in `infections.yml` and `armor.yml`, created at the first start.
4. **Hallucinations:** to turn them off, set `enabled` to `false` in the part `hallucinations` of `infections.yml`, then restart.
4. **Repair kit:** only the kit of WeaponMechanics repairs the weapons. An ordinary iron ingot no longer does.

## Broken legs

1. **Injured players:** they start with healthy legs. The part `legs` of `playerdb.yml` is no longer read and can be removed.
2. **Values:** they are in `injuries.yml`, created at the first start.

## World

1. **Protected worlds:** write the name of each world of the map in `protection.worlds` of `world.yml`, and in `night.worlds` if the
   night is announced there. In a world that is not listed, the players can craft, and open the furnaces and the barrels.
2. **Notes:** they start empty, because the old ones are at the places of the old map. `note.yml` is no longer read. Write each note
   again with `/fnote`, in French and in English.
3. **Ambient sounds:** they are now on for everybody, until a player types `/ambientsound`.
4. **Safe zones:** in `safe-zones.yml`, write each world of the map in `worlds`, then the arrival and the nation of each region
   whose name starts with `safe-zone_`. Set the base of each nation, and the place of the tutorial. The shipped bases are those of the
   old map.
5. **End of the tutorial:** find what teleports the player out of it, which is not in the code of Fireland. Replace it with
   `safezone send <player>` typed by the console, with the name of the player in the syntax of that plugin.
6. **Auctions:** remove the permissions that version 5 left to the players, with
   `lp bulkupdate users delete "permission == crazyauctions.sell"`. The permission now exists only during the visit of a safe zone.
   No group may have it.
7. **Respawn:** if EssentialsSpawn is installed, set `respawn-listener-priority` to `none` in `plugins/Essentials/config.yml`. Otherwise
   it can replace the respawn point of Fireland.
8. **First join:** every player goes to the tutorial once, because `playerdb.yml` is not copied.
9. **Pass doors:** in `doors.yml`, write each world of the map in `worlds`. A pass made before version 6 is an ordinary music disc: it no
   longer opens anything. When the players try the readers, the log gives the position of those that have no iron door next to them.
10. **Heliport:** set the place and the price of each destination in `heliport.yml`. The shipped places are those of the old map.
    `heliport`, `time.doorpass` and `time.handpass` of `config.yml` are no longer read.
11. **Buried stashes:** in `stashes.yml`, write each world of the map in `worlds`, with the number of stashes and the size of the map. The shop
    `armurier` of the shipped `shops.yml` sells the `shovel`, without which nobody can dig: add it to a `shops.yml` written before. The first stashes take about two hours to
    appear everywhere. Upload the resource pack, which draws the red cross on the ground.

## Notebook

1. **Pages:** they are in `notebook.yml`, and their texts in `notebook_fr.yml` and `notebook_en.yml`, created at the first start. The
   names of the creatures must be the ones of MythicMobs.
2. **Places:** there is none until the regions of the new map exist. Write each one in `places`, with its texts in both files.
3. **Notes:** with `/fnote`, give a name to each note that a place waits for. The log lists the names that no note has.
4. **Resource pack:** merge the notebook of `resource-pack/assets`. If the pack of the server already changes `gui/book.png` or the button of
   the recipes, choose which one stays.
5. **Story:** the letter of a complete page is the value `letter` of its texts. Without it, the page has no letter.
6. **Nests:** each shipped nest has its page in `nests` of `notebook.yml`. Add a line there, and a title in both files, for a new nest.
7. **Old files:** a test server that already has the three files of the notebook does not start without the part `nests`. Delete them, so
   that they are created again.
8. **Symbol of the tokens:** the notebook shows the character `⛁` of the game font, like the sidebar, so it has the drawing of the
   pack of the server.

## Factions

1. **Start:** the factions, their bunkers and their zones start from nothing. The old tables stay in the database, but nothing reads them.
2. **Skins:** version 5 wrote `csp.skin.Faction` in LuckPerms for each member. Now a player has it only while their faction owns the perk,
   so remove what is left: `lp bulkupdate users delete "permission ~~ csp.skin.Faction"`, then the confirmation that LuckPerms asks for.
3. **Prices and limits:** they are in `factions.yml`, created at the first start.
4. **File:** delete `plugins/Fireland/factiondb.yml`, which is not used any more.
5. **Files of an earlier build of version 6:** if `factions.yml` or `hub.yml` already exists in `plugins/Fireland`, delete it, or copy
   into it the new values: `skin-permission`, `perks.faction-chat`, the maximum money of the levels 10 and 11, and `names` in
   `hub.yml`. The server does not start without them.

## Bunkers

1. **World:** the bunkers use the world `bunker`, as before. Its name is in `bunkers.yml`. Start from an empty world, because the places
   are given again from the first one. Building there must stay forbidden by WorldGuard.
2. **Schematics:** keep them in `plugins/Fireland/bunker`, with the same names: `<skin><level>.schem` such as `tropical3.schem`, and
   `emptyspace.schem`. When the one of a skin is missing, `default<level>.schem` is used and the log names the file.
3. **Permissions:** replace `fireland.bunker.mod` with `fireland.bunker.manage`. The permissions of the skins do not change.
4. **Prices and production:** they are in `bunkers.yml`, created at the first start.
5. **Items:** the steaks and the medicine of the machines are now items of `items.yml`. If this file already exists on the server, add
   `steak` and `medicine` there, otherwise the server does not start.

## Capture zones

1. **Permission:** give `fireland.zone.manage` to the staff who places the zones.
2. **File:** `zones.yml` replaces `zone-capture.yml`, which can be deleted. The capture time of the old file was really divided by
   1.5: a zone of 7.5 minutes took 5. Now the value is the real time.
3. **Places:** no zone exists at first. For each one, stand at the foot of its mast and run `/zone create <zone> <radius>`. Then
   stand where the players must arrive and run `/zone set <zone> teleport`. Change its gains with `/zone set <zone> <value> <number>`.
4. **Blocks:** the mast keeps its look: stained glass on wool in a square of 7 by 7 blocks around it, and four banners on it, 6 blocks
   above the glass.
5. **WorldGuard:** the regions `zonecapture-...` and `zoneenter-...` are not used any more, so they can be deleted.

## Nests

1. **Files:** `essaim.yml` is copied to `plugins/Fireland/nests` at the first start, one file for each nest. Nothing is deleted there.
   The console lists what to check by hand, and `/essaim reload` reads the files again. The level of a nest comes from the
   shipped file when `essaim.yml` asks for none. A test server that already has the folder `nests` or `infections.yml` keeps
   its own values: delete them to get the new ones.
2. **Map:** the nest `territoire-du-yōkai` is now `territoire-du-yokai`, because a name has no accent. Change its command blocks. The
   other command blocks do not change.
3. **Frames:** look at each frame that opens a nest and run `/essaim frame <nest>`, in front of the nests and in their halls. The
   name of the item inside does nothing any more.
4. **Nests under construction:** `abysses` and `territoire-du-yokai` are closed by the copy. Run `/essaim open <nest>` when they are
   ready. `/essaim info <nest>` lists what is missing. The leader of an expedition to `abysses` needs an amethyst shard: a server
   that already has `plugins/Fireland/nests/abysses.yml` adds there a condition of `type: item`, `item: AMETHYST_SHARD`,
   `who: leader`.
5. **ReviveMe:** `nest.revival-permission` of `config.yml` must be the permission that lets a player revive another one. Check its
   name in the plugin.
6. **Pets:** the reset before the opening clears the pets won in the nests, and keeps those that were bought. For each of
   `aberration`, `chimerealpha`, `effigie`, `exploseuralpha`, `martyr`,
   `mycorisalpha`, `pondeuse`, `putrifieuralpha`, `sujetdelta`, `vautouralpha`, `vessel` and `vilerin`:
   `lp bulkupdate users delete "permission == fireland.pet.<name>"`, then the confirmation that LuckPerms asks for.

## Bounties

1. **Start:** the bounties start from nothing. Delete `plugins/Fireland/prime.yml`, which is not used any more.
2. **Permission:** `fireland.bounty.self` lets a player put a bounty on themselves, for the tests. Nobody has it, not even the operators.

## Skins

1. **Permission:** give `fireland.skins.manage` to the staff who chooses the skins on sale with `/skins`.
2. **Time zone:** the date of a rotation is in the time of Paris, whatever the one of the machine is. Check that the first date
   proposed is tomorrow at 18:00 in Paris.

## Nations

1. **Permission:** give `fireland.nation.manage` to the staff who offers changes of nation with `/nation allow <player>`.

## Shops and workshop

1. **NPCs:** the shops open with `/shop <shop> <player>` and the workshop with `/workshop open <player>`, typed by the console
   of CommandNPC. Replace the old commands of the NPCs. `/shop` alone lists the names of the shops, which are the keys of
   `shops.yml`.
2. **Permissions:** `fireland.command.shop` and `fireland.command.workshop` stay for the console and the staff. Give
   `fireland.command.workshop.admin` to the staff who teaches or forgets recipes, and `fireland.shop.free` to the builders who
   take items for free in creative mode. `fireland.workshop.craftlimit.<n>` and `fireland.workshop.reduction.<n>` keep their
   meaning.
3. **Files:** `shops.yml`, `recipes.yml` and `recycling.yml` are written in `plugins/Fireland` at the first start. Check the
   prices and the names of the shops in them. The prices are whole numbers.
4. **Skins:** the skins are articles of the shop `skin` in `shops.yml`. The old tables `item_shop` and `items` are not read
   any more. The skins on sale at the update are written by the script `003_create_the_skins_on_sale.sql`.
5. **Workshop:** the learned plans and the crafts in progress start from zero, in the tables `trade_crafts` and
   `trade_recipes`. The old tables `player_workshop` and `player_crafting` are not read any more.

6. **Manuals:** put `manual_apprentice` in the loot of the boss of the port factory, `manual_artisan` in the side rooms of the
   nuclear plant and of the crypt, and `manual_expert` in the side room of the Latus bunker and in the hold of the aircraft
   carrier. The rank permission `fireland.workshop.craftlimit.<n>` gives at most three places, because the manuals add six and
   the bench has nine.

## Items

1. **Resource pack:** copy the files of [resource-pack](../resource-pack/README.md) into it, then upload it. The pack also names the
   "Thirst", "Infection", "Broken leg" and "Vaccinated" effects: without it, the players see the vanilla "Unluck", "Infested", "Oozing"
   and "Luck" effects.
   Upload it **before** the plugin starts: with an older pack, purple and black squares hide the whole screen of a player who wears
   a gas mask, is wounded, or breathes spores. If the pack already has an `assets/fireland/sounds.json`, add `ear_ringing` to it
   instead of replacing the file.
2. **PhatLoots:** convert the items made before version 6, such as the plans. The game does not recognize them otherwise.
   1. Copy the folder `plugins/PhatLoots/LootTables`, because the command writes the files.
   2. Wait one minute after the start, then run `/items convert-loots` with the permission `fireland.item.convert`.
   3. The command shows the names that it could not match. Replace these items by hand, or leave them if they are only objects.

Running the command again is safe: an item that is already converted does not change.
