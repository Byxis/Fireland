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
| `fireland.command.facture`, `fireland.command.booster` | Remove them |

`fireland.bank.bonus.1`, `.2` and `.3` keep their names. The moderators also have `fireland.command.jeton.admin`.

## Files of the other plugins

| File | Change |
|---|---|
| `AdvancedCrates/Crates/Vote.yml` | `jeton add 5 %player%` becomes `tokens give %player% 5`, seven times |
| `SuperbVote/config.yml` | `jeton add 2 %player%` becomes `tokens give %player% 2`, four times |
| `CrazyEnvoys/tiers/Normal.yml` | `jeton give 5 %Player%` becomes `tokens give %Player% 5` |
| `EliteLootbox/lootbox/test1.yml` | The same change, if this test box is kept |
| `CommandNPC/commands.yml` | For the sixteen bankers, `bank` typed by the player as an operator becomes `bank open %name` typed by the console |

## Shop of the website

The commands that give tokens are set on the site of the shop. `jeton add <amount> <player>` becomes
`tokens give <player> <amount>`.

## Tokens

The balances of `jetonsdb.yml` and the invoices of `jeton_history` are copied at the first start. Nothing is deleted, so keep
both until the balances are checked. The players listed in `economy.tokens.reset-at-copy` of `config.yml` start with zero. An old
booster that is still active is not copied.
