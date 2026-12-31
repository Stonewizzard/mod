# Cast a connector

If you made eight batches of alloy for a 31-ingot Ancient Anvil, you have one Ancient Ingot left. Cast it with one copper ingot to make a **Artificial Tool Connector** for [a pickaxe](PICKAXE_REFITTING.md). It fits the same socket as the hammered version and has no ancient rolls. This route spends one water level and saves two XP and two hammer strikes at a basic anvil. Try it beside a [Ruined Ancient Forge](RUINED_ANCIENT_FORGE.md). Leave the hearth entrance clear.

## Build the bay

Craft a Casting Bench in a 3×3 grid. Pick up Ruined Forge Bricks to unlock the recipe.

| Left | Middle | Right |
| --- | --- | --- |
| | Cauldron | |
| Copper ingot | Iron ingot | Copper ingot |
| Ruined Forge Bricks | Ruined Forge Bricks | Ruined Forge Bricks |

Place a fourth Ruined Forge Bricks block under the bench. Stand in front of the bench and put two more cauldrons at its height. Fill the left cauldron with lava and the right with water. The lava stays contained and supplies heat for further batches. One full water bath lasts three casts.

## Work the metal

1. Use each ingot on the bench, in either order. An empty hand takes back a single staged ingot. Adding the second starts five seconds of heating.
2. Watch the solid pieces melt. When the latch rises, use the bench with an empty hand. The crucible tips and fills the connector mold over 2¼ seconds.
3. After the stream stops, use the bench again to slide the tray under the water spout and quench. If the bath is dry, refill it and retry. The hot casting waits indefinitely. Watch the steam fade over 3½ seconds.
4. At the chime, use an empty hand to lift the connector. A second player can operate the same bench, including collection.

The bench holds one batch. Removing the foundation pauses processing. Heat is needed through the start of the pour. Water is charged only when quenching starts. Breaking an unfinished bench refunds both original ingots if both have been loaded. Water already spent stays spent. After cooling, only the finished connector comes back. The timer and batch persist on save.

The first casting experiment makes a plain part. It leaves modifier strength, growth grades and native finishes alone. Automatic tilt, specialized coolants, donor finishes and skill bonuses remain design experiments.

## Retest

Run the server GameTest `examplemod:casting_bench` and the `casting-bench` native client route. The latter supplies a platform, cauldrons, materials and camera positions in a disposable world. Real Survival inputs place the bench, load, pour, try a dry quench, fill the bath, quench and collect.
