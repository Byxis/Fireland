# server-tests

Bots that play on a real Paper server with Fireland, and check what a player sees. This module is not part of `Fireland.jar`.
The design is in [RFC 0001](docs/rfc/0001-server-tests.md).

## Before the first run

- Java 25 in `JAVA_HOME`, which WorldEdit needs, Node.js 22 or newer, and Docker for the database.
- About 2 GB of free memory.
- `EULA=TRUE` in the environment, to accept the [Minecraft EULA](https://aka.ms/MinecraftEULA).

## Run

```sh
./gradlew :server-tests:prepareServer
cd server-tests/bots
npm ci
npm test
```

The whole run takes about 30 minutes on 4 cores, mostly to start the server again after the crashes.

Run `prepareServer` again after each change of the code. For one file or one scenario:

```sh
node --test test/thirst.test.js
node --test --test-name-pattern="a full cauldron" test/thirst.test.js
```

The server is in `server-tests/build/server`, and its log in `logs/latest.log`. It uses the port 25599, and the database the port
13306, so the Docker test server can run at the same time.

The CI also plays every scenario for each pull request, on five machines that share the files, the largest ones first, see
[server-tests.yml](../.github/workflows/server-tests.yml). When one fails, the logs of the server are in the files of the run.

## Files

| Folder | Content |
|---|---|
| `src` | The plugin that adds `/servertest`, in its own jar |
| `server` | The settings of the test server |
| `bots/src` | Starts and stops the server, and makes the bots play |
| `bots/test` | The scenarios, one file for each area |

## Add a scenario

```js
test('a player sends money to another one', async () => {
  const sender = await server.join('Sender')
  const receiver = await server.join('Receiver')
  await server.runAndWait('eco give Sender 100', /Sender a maintenant/)

  await sender.type('/pay Receiver 40', /You sent 40 \$ to Receiver/)

  assert.equal(await receiver.money(), '40')
})
```

The bots play in English, and the console answers in French. Give each player a new name of at most 16 characters, because the
scenarios of a file share the same server.

WeaponMechanics is not on the test server. `giveItem` in `bots/src/items.js` gives an item with the same data as the real one, which is
enough for Fireland to recognize it.

## Update the versions

The versions are in [libs.versions.toml](../gradle/libs.versions.toml), under `paper-server` and `server-*`. They should follow the
ones of the real server. `paper-server-sha256` comes from the [downloads of Paper](https://papermc.io/downloads/paper), and
`server-worldedit` is the identifier of a version on Modrinth, because its builds for Bukkit and Fabric have the same number.
`mineflayer` must know the version of the game: `PROTOCOL_VERSION` in `bots/src/test-player.js` is one with the same protocol.
