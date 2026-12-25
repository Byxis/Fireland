# Documentation

Each module documents itself in the same way:

| File | Question it answers |
|---|---|
| `<module>/README.md` | What does the module do, and how do I use it? |
| `<module>/docs/architecture.md` | What is inside? A C4 component diagram in Mermaid. |
| `<module>/docs/rfc/` | What are we about to build, and how? Written and accepted before the code. |
| `<module>/docs/adr/` | Why was one choice made over another? One decision per file. |

The [architecture](architecture.md) page shows the plugin as a whole, and [dependencies](dependencies.md) explains how the
libraries are checked. The [upgrade](upgrade.md) page lists what to do on the server to install version 6.

## Writing a document

- Start from the [RFC](templates/rfc.md) or the [ADR](templates/adr.md) template, and take the next number of the module.
- An accepted ADR does not change. To go back on a decision, write a new ADR and mark the old one as replaced.
- An RFC is accepted when its pull request is merged.

## Modules

- [core](../core/README.md)
- [analytics](../analytics/README.md)
- [common](../common/README.md)
- [economy](../economy/README.md)
- [faction](../faction/README.md)
- [hub](../hub/README.md)
- [items](../items/README.md)
- [nest](../nest/README.md)
- [notebook](../notebook/README.md)
- [progression](../progression/README.md)
- [survival](../survival/README.md)
- [trade](../trade/README.md)
- [world](../world/README.md)
- [server-tests](../server-tests/README.md), which is not in the jar
