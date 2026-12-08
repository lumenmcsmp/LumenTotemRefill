# Changelog

## 0.1.1
- A totem source from another mod that throws is logged and skipped; it can no longer stop the refill or crash the tick.
- Sources registered by other mods before this mod initialised are no longer wiped when `looseFirst` is false; the built-in order is now read from the config on every refill. Registering the same source twice is ignored, and `LumenTotemRefill.unregister` was added.
- A broken `config/lumentotemrefill.json` is no longer overwritten with the defaults.
- A shulker box with more than 27 slots in its data keeps the extra items when a totem is taken from it.

## 0.1.0
- English and Spanish (es_ar) messages, chosen from the player's client language.
- First release: after a Totem of Undying is used, the next one is moved to the offhand from the inventory or from a shulker box. Server-side only. Extension point `LumenTotemRefill.register(TotemSource)` for backpack mods.
