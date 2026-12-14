# Big and Massive Ancient Geodes

[Size draft #106](https://github.com/Stonewizzard/mod/pull/106) · [Regional challenges #107](https://github.com/Stonewizzard/mod/pull/107) · [Field archaeology](field.md)

![Minecraft comparison showing Massive Banded, Big Mossy and ordinary Sandstone, from left to right](../visuals/geodes/specimen-sizes.png)

## Playtest

1. Take any fresh geode from Creative. Sneak and use it while looking into the air to cycle through Big (2×2×2), Massive (3×3×3) and ordinary. Keep the same Creative entry for each geology. A geode that already contains a sealed study keeps its size.
2. Place the bottom northwest corner. Leave air to the east, south and above, including space for the player to stand outside the footprint. For a Massive geode, leave room to climb up and inspect the crown.
3. Try a drill stroke on an upper block across from the placement corner. Sneak and use any exposed face with both hands empty to lift the whole study. Place it again and check the bore. The find, size, condition, progress and pose should all match.
4. Try a Mossy geode on level ground. Brush through to the braid and call a Rootsnout from the far side. For a Hardened one, give a Cruncher a clear approach to the lower edge.

[Native client run](https://github.com/Stonewizzard/mod/actions/runs/49150027912) at `3bbce9d` placed three carried geodes, previewed a drill stroke on a non-owner block, then removed nine clay cells at 100% condition.

| Drill preview | After the stroke |
| --- | --- |
| ![Highlighted drill footprint](../visuals/geodes/specimen-massive-aim.png) | ![Fresh bore](../visuals/geodes/specimen-massive-cut.png) |

## Scope and trade-offs

- Only newly opened Badlands station caches roll size in Survival in this trial. Four of the 32 high-bit patterns in the existing sample seed give Big, one gives Massive. The remainder stay ordinary. The shell, reward, rarity and next random draw are unchanged. Regional prototypes in #107 have no new world spawns yet.
- A single block entity owns all 4,096 excavation cells and one find. An ordinary cell spans one Minecraft pixel per axis, a Big cell two and a Massive cell three. The local collision grid stays at pixel resolution even where a cell crosses a block boundary. Old block states and items default to ordinary.
- Size changes physical reach and viewing angles. It does not multiply the number of strokes or improve the reward. Check the top and bottom access in Survival before tuning rewards. Keep eye level, tool reach and the extra space needed for the player and helpers in mind.
- The size test registers in the field group. Use `ANCIENT_GAME_TESTS=field ./gradlew runGameTestServer` for small changes. Run the full suite for shared save, state or registration changes. Test teardown across a chunk boundary, including partial unloading, before release.
