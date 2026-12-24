# trade

The shops, the workshop and the recycling. The design uses `progression`, `economy` and `core`.

The parts move here one pull request at a time. The rotation of the skins is done. The rest is still in `src`, in the packages
`player.shop` and `player.workshop`.

- Design: [RFC 0001, the trade module](docs/rfc/0001-trade-module.md), a draft
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, shops and recipes in files](docs/adr/0001-shops-and-recipes-in-files.md), proposed, and
  [ADR 0002, the rotation of the skins is prepared in the game](docs/adr/0002-rotation-of-the-skins-in-the-game.md)

## Rotation of the skins

| Command | Permission | What it does |
|---|---|---|
| `/skins` | `fireland.skins.manage` | Opens the menu of the staff |

The menu has two views. Under each skin, a green or a gray pane tells whether it is chosen:

- **Skins on sale:** every skin of the shop `skin`. A click puts it on sale or withdraws it, at once.
- **Next rotation:** a click adds a skin or takes it out. The clock chooses the date, first tomorrow at 18:00. A left click adds a day, a
  right click removes one, and with Shift it is an hour. The dates use the time zone of the server.

At the date, the skins of the next rotation replace all the ones on sale, within 10 seconds. If the server was off, this happens at
the start. Then a new rotation can be prepared. A rotation with a date has at least one skin.

A player who paid receives the skin, even if the staff withdraws it at the same moment. A click on a skin that is not on sale any
more is refused, nothing is paid, and the shop shows its new content.
