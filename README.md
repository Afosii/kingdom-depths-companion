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
- **Ability effects for all four classes.** Real fire, ice, lightning and light, floors that split open, chains, bone, blood and ghosts. Off, low, medium or crazy, in the HUD settings (`O` or `J`). It's only the look: damage, range and timing are the server's.
- **Bosses, Wardens, elites and the Necromancer's servants** wear horns, crowns, chains and fire that the game itself can't give them.
- **The way down** as running light on the floor and a line on the maps, and a soul light where a friend has fallen.

![Bosses, servants and a raised friend with the mod](docs/looks.jpg)

Everything can be moved, resized or hidden. Press `O` (`J` on 26.2 and newer).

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
| `O` | Move and resize the HUD, change keys (`J` on 26.2 and newer, where Minecraft uses `O` itself) |

You can change all of them, either in the HUD settings → *Keys...* or in Minecraft's own Controls.

## Installing

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for your Minecraft version: 1.21.11, 26.1.2, 26.2, 26.3 or 26.4.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the jar for your version from the [latest release](https://github.com/Afosii/kingdom-depths-companion/releases/latest) into your `mods` folder.
3. Join the server and walk into the Depths.

Outside the Depths, and on every other server, it does nothing.

## Is it cheating?

No. The server decides all damage, loot and cooldowns, and it only tells the mod things you could already see. Rooms you haven't found and secrets are never sent. The ability keys go through the same checks as the hotbar.

## Building

Needs Java 25 and Gradle 9. `main` is for Minecraft 26.1.2; every other version has a branch of its own, named after it.

```
gradle build
```

The jar ends up in `build/libs`. Releases are built by GitHub from the tagged source.

## License

[MIT](LICENSE)
