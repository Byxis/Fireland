# RFC 0001: tests on a real server, with bots

- Status: draft, accepted when its pull request is merged
- Date: 2026-12-23

## Goal

Each pull request ends with a list of steps to do by hand in the game. Many of them only need a player who types a command, clicks
in a menu, reads a message or reconnects, and some need the server to crash at a precise moment. A program does them on a real
Paper server, in about 12 minutes, and always in the same way.

Left out: what a person must judge (looks, sounds, the resource pack, whether the game is fun), and what needs a plugin or a map
that only the real server has. These steps stay in the lists.

## Design

```mermaid
flowchart TD
    dev(["<b>Developer</b><br/>[Person]"]):::person
    subgraph tests ["server-tests"]
        scenarios["<b>Scenarios</b><br/>[Node.js]<br/>One file for each area of the game"]:::inside
        bots["<b>Bots</b><br/>[mineflayer]<br/>Real players for the server"]:::inside
        command["<b>FirelandServerTests.jar</b><br/>[Paper plugin]<br/>The /servertest command"]:::inside
    end
    paper["<b>Paper</b><br/>[Server]<br/>Fireland.jar and the free plugins"]:::outside
    database[("<b>MariaDB</b><br/>[Docker]<br/>Empty, on its own port")]:::outside

    dev -- npm test --> scenarios
    scenarios -- Plays with --> bots
    scenarios -- Starts, stops, types in the console --> paper
    bots -- Minecraft protocol --> paper
    command -- Crashes --> paper
    paper -- JDBC --> database

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

### The server

Gradle downloads Paper and the plugins in fixed versions, and `prepareServer` puts them in one folder with the settings of
`server/`. Each file of scenarios starts with a new flat world and an empty database, then runs its scenarios on the same server.
A new player for each scenario keeps them independent.

The server runs directly with Java and not in Docker, because the tests must kill it and start it again quickly. It only
listens to the local machine, and its ports are not the ones of the Docker test server, so both can run.

### The bots

[mineflayer](https://github.com/PrismarineJS/mineflayer) speaks the protocol of the game. For the server, a bot is a normal
player: commands, menus, dialogs, movements and effects take the same path as with a person. The scenarios check what the player
sees, and not the database, so they still hold when a table changes.

### The command

`/servertest` only does what no command of the server does:

| Command | Effect |
|---|---|
| `/servertest crash` | Stops the server at once, without saving anything |
| `/servertest crash after-payment` | The same, right after the next payment in tokens and before the purchase is delivered |

Everything else is triggered with the normal commands (`/thirst`, `/level set`, `/time set`, `/damage`...). A new moment to crash
is added when a scenario needs it.

### Never in production

1. The command is in its own jar. `Fireland.jar` does not contain it, and `./gradlew deploy` only uploads `Fireland.jar`.
2. If somebody copies this jar to a server, it refuses to start without `-Dfireland.servertests=true`, and says so in the log.
3. The command needs the permission `fireland.servertests.use`, which only operators have.

## What the bots cannot check

| Not checked | Why |
|---|---|
| Weapons, hits, headshots, rewards that are weapons | WeaponMechanics is not in a public repository that Gradle can use |
| MCPets, CrazyEnvoys, the crates, the votes | Same reason, or paid |
| The creatures of the server | MythicMobs is there, but not its files. A scenario can add its own creature |
| Shops, quests in a place, essaims, zones, bunkers | They need the regions and the map of the server |
| Icons, names of the resource pack, sounds, look of the menus | A bot does not draw anything |
| The feeling of the movements | The sprint is checked by its cause (hunger bar at 3), not by the speed of a real client |

## Edge cases

- **The server does not start, or a plugin fails:** the run stops at once and names the log.
- **A scenario fails after a crash:** the next scenario may fail too. The first failure is the one to read.
- **A run is interrupted:** the next one deletes the old world and the old database first.

## Tests

The switch of the command and the refusal to start are tested without a server. The scenarios are themselves tests: the first
ones take the steps of the pull requests 34, 38, 42 and 43.

## Decided

- **CI (2026-12-23):** the scenarios run for each pull request, in their own job of about 12 minutes. The CI accepts the Minecraft
  EULA.

## Open questions

1. Add WeaponMechanics from a private place, to check the weapons too?
2. Give the bots a copy of the files of MythicMobs and WorldGuard, for the creatures, the quests in a place and the shops?
