LumenTotemRefill
================

![LumenTotemRefill](docs/thumbnail.png)

**Report issues to:** https://github.com/lumenmcsmp/LumenTotemRefill/issues

A Totem of Undying saves you, and the next one is already in your offhand. When a totem is used up and your offhand is empty, the mod moves another totem there, taken from your inventory or from a shulker box you carry. No keys, no commands, no menus.

- **Server-side only.** Vanilla clients work; players do not install anything.
- Looks in loose totems first, then in shulker boxes in your inventory and hotbar (the box keeps everything else). `looseFirst` flips the order.
- Shows "Totem refilled (N left)" above the hotbar (`notify`), in English or Spanish depending on the language of the player's game (any `es_*` is Spanish).
- Never replaces something already in your offhand.
- Other mods can add a place to look (a backpack, for example) with `LumenTotemRefill.register(TotemSource)` (asked after the built-in ones, in registration order; the same instance twice is ignored; `unregister` removes it). A source that throws is skipped.

## Config
`config/lumentotemrefill.json`, read when the server starts:

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch |
| `notify` | `true` | Show the "N left" message |
| `looseFirst` | `true` | Use loose totems before shulker boxes |

## Build
`./gradlew build`. Headless test with a real tick loop: `./gradlew runServerTest`.

License: MIT.
