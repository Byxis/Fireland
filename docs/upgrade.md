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
| `fireland.chat.admin` | `fireland.chat.everyone` |
| `fireland.command.n` | `fireland.staff.vision` |
| `fireland.command.flyspeed` | `fireland.staff.fly` |
| `fireland.command.Rename` | `fireland.staff.rename` |
| `fireland.command.stack` | `fireland.staff.stack` |
| Two names in the code, for the elytra | `fireland.staff.boost` |
| `fireland.command.intendant`, `fireland.admin.intendant` | `fireland.hub.open` |
| Operator, for `/frestart` | `fireland.restart.manage` |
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
| `CommandNPC/commands.yml` | For the steward, `intendant %name` becomes `hub open %name`, typed by the console |

## Shop of the website

The commands that give tokens are set on the site of the shop. `jeton add <amount> <player>` becomes
`tokens give <player> <amount>`.

## Save with the world

In `config/paper-global.yml`, set `player-auto-save.rate` to `0`. Fireland saves the inventories with the world, at the same moment
as the money. Keep `ticks-per.autosave` in `bukkit.yml`: it is the time between two saves.

## Rules and first connection

Fireland has its own `/rules`. In `plugins/Essentials/config.yml`, add `rules` to `disabled-commands`. Every player answers the language,
the rules and the age at their next connection, the old ones too. To change a rule, see [hub](../hub/README.md#first-connection).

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

## Items

1. **Resource pack:** copy the files of [resource-pack](../resource-pack/README.md) into it, then upload it. The pack also names the
   "Thirst" effect: without it, a thirsty player sees the vanilla "Unluck" effect.
2. **PhatLoots:** convert the items made before version 6, such as the plans. The game does not recognize them otherwise.
   1. Copy the folder `plugins/PhatLoots/LootTables`, because the command writes the files.
   2. Wait one minute after the start, then run `/items convert-loots` with the permission `fireland.item.convert`.
   3. The command shows the names that it could not match. Replace these items by hand, or leave them if they are only objects.

Running the command again is safe: an item that is already converted does not change.
