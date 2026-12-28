# Kingdom Depths Companion

A client mod for **Kingdom Depths**, the dungeon crawler on the Kingdom server. You don't need it to play. It gives you a proper dungeon HUD and frees up your hotbar.

![The Last Bastion with the skill bar, orbs and a free hotbar](docs/bastion.png)

## What it does

- **Skill bar.** Your four abilities get their own bar above the XP bar, each with its own key and cooldown. All nine hotbar slots are free for potions, scrolls and spare weapons.
- **Minimap.** The rooms you've found, your party, the Warden and the way down. Press `B` for the whole floor.
- **Life and resource orbs** instead of hearts and hunger, which don't mean anything in the Depths.
- **Rarity colours** behind your items in every inventory, and a green arrow on anything better than what you're wearing.
- **Buffs** with the time they have left.
- **Potion key.** Drink a healing draught from anywhere in your bags.
- **Ability effects for all four classes.** Real fire, ice, lightning and light, floors that split open, chains, bone, blood and ghosts. Off, low, medium or crazy, under `O`. It's only the look: damage, range and timing are the server's.

Everything can be moved, resized or hidden. Press `O`.

| Bags | Floor map |
|---|---|
| ![Rarity colours and an upgrade arrow](docs/bags.png) | ![The floor map](docs/map.png) |

## Keys

| Key | |
|---|---|
| `Z` `X` `C` `R` | Abilities 1 to 4 |
| `G` | Drink a healing draught |
| `B` | Floor map |
| `K` | Codex |
| `O` | Move and resize the HUD, change keys |

You can change all of them, either under `O` → *Keys...* or in Minecraft's own Controls.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.1.2 or 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the jar for your version from the [latest release](https://github.com/Afosii/kingdom-depths-companion/releases/latest) into your `mods` folder.
3. Join the server and walk into the Depths.

Outside the Depths, and on every other server, it does nothing.

## Is it cheating?

No. The server decides all damage, loot and cooldowns, and it only tells the mod things you could already see. Rooms you haven't found and secrets are never sent. The ability keys go through the same checks as the hotbar.

## Building

Needs Java 25 and Gradle 9.

```
gradle build
```

The jar ends up in `build/libs`. Releases are built by GitHub from the tagged source.

## License

[MIT](LICENSE)
