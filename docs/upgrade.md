# Upgrade to version 6

What to do by hand on the server, besides the jar. Each pull request that needs a step adds it here.

## Permissions

Replace these names in LuckPerms. Nothing is needed for the players: they can use `/tokens`, `/invoices` and `/booster`.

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
| `fireland.command.faction.color` | `fireland.faction.color`, for the ranks Strategist and Veteran |
| `fireland.admin.faction` | `fireland.faction.manage` |
| `fireland.command.faction.create`, `.join`, `.invite`... | Remove them: everyone has `fireland.faction.use` |
| `fireland.essaim.admin`, `fireland.command.essaim` | `fireland.nest.manage` |
| `fireland.essaim.access.<nest>` | `fireland.nest.access.<nest>`, the same nests, with `yokai` instead of `yōkai` |
| `fireland.command.facture`, `fireland.command.booster` | Remove them |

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

## Shop of the website

The commands that give tokens are set on the site of the shop. `jeton add <amount> <player>` becomes
`tokens give <player> <amount>`.

## Save with the world

In `config/paper-global.yml`, set `player-auto-save.rate` to `0`. Fireland saves the inventories with the world, at the same moment
as the money. Keep `ticks-per.autosave` in `bukkit.yml`: it is the time between two saves.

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

## Factions

1. **Start:** the factions, their bunkers and their zones start from nothing. The old tables stay in the database, but nothing reads them.
2. **Skins:** version 5 wrote `csp.skin.Faction` in LuckPerms for each member. Now a player has it only while their faction owns the perk,
   so remove what is left: `lp bulkupdate users delete "permission ~~ csp.skin.Faction"`, then the confirmation that LuckPerms asks for.
3. **Prices and limits:** they are in `factions.yml`, created at the first start.
4. **File:** delete `plugins/Fireland/factiondb.yml`, which is not used any more.

## Nests

1. **Files:** `essaim.yml` is copied to `plugins/Fireland/nests` at the first start, one file for each nest. Nothing is deleted there.
   The console lists what to check by hand, and `/essaim reload` reads the files again.
2. **Map:** the nest `territoire-du-yōkai` is now `territoire-du-yokai`, because a name has no accent. Change its command blocks. The
   other command blocks do not change.
3. **Frames:** look at each frame that opens a nest and run `/essaim frame <nest>`, in front of the nests and in their halls. The
   name of the item inside does nothing any more.
4. **Nests under construction:** `abysses` and `territoire-du-yokai` are closed by the copy. Run `/essaim open <nest>` when they are
   ready. `/essaim info <nest>` lists what is missing.
5. **ReviveMe:** `nest.revival-permission` of `config.yml` must be the permission that lets a player revive another one. Check its
   name in the plugin.
6. **Pets:** the reset before the opening clears the pets won in the nests, and keeps those that were bought. For each of
   `aberration`, `chimerealpha`, `effigie`, `exploseuralpha`, `martyr`,
   `mycorisalpha`, `pondeuse`, `putrifieuralpha`, `sujetdelta`, `vautouralpha`, `vessel` and `vilerin`:
   `lp bulkupdate users delete "permission == fireland.pet.<name>"`, then the confirmation that LuckPerms asks for.

## Items

1. **Resource pack:** copy the files of [resource-pack](../resource-pack/README.md) into it, then upload it. The pack also names the
   "Thirst" effect: without it, a thirsty player sees the vanilla "Unluck" effect.
2. **PhatLoots:** convert the items made before version 6, such as the plans. The game does not recognize them otherwise.
   1. Copy the folder `plugins/PhatLoots/LootTables`, because the command writes the files.
   2. Wait one minute after the start, then run `/items convert-loots` with the permission `fireland.item.convert`.
   3. The command shows the names that it could not match. Replace these items by hand, or leave them if they are only objects.

Running the command again is safe: an item that is already converted does not change.
