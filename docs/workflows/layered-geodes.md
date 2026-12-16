# Layered Ancient Geodes

[The 64-geode catalog](https://github.com/Stonewizzard/mod/pull/128) builds on [the layered excavation trial](https://github.com/Stonewizzard/mod/pull/118) and [the regional field trials](regional-geodes.md).

[First rows](../visuals/geodes-64/creative-geodes.png) · [Layered and all 32 named geodes](../visuals/geodes-64/creative-geodes-bottom.png) · [Main tab](../visuals/geodes-64/creative-public.png) · [Minecraft capture run](https://github.com/Stonewizzard/mod/actions/runs/49722876122)

## Playtest

Open **Ancient Discoveries: Geodes** in Creative. The first 32 entries are the original shells and the random **Layered Ancient Geode**. The next 32 use fixed mineral sequences. Each placement rolls a fresh pose and modifiers for a buried left pickaxe tip. Each of the 64 geodes has its own icon. Use the table below to check the exact layers and base. The separate vault reward stays in **Ancient Discoveries Testing**.

Layered sits in the fifth slot of row four. Its gold and violet bands cross a teal core. [Compare Layered in the offhand with Banded](../visuals/geodes-64/creative-layered-banded.png) or [with Brine](../visuals/geodes-64/creative-layered-brine.png). [Dropped Brine](../visuals/geodes-64/creative-brine-dropped.png) uses the same sprite. Take a fresh Layered template from Creative if a saved stack still has the old Banded model.

All 32 named sequences can be solved with tools alone. Brush the two resin bands on Amber layers and hammer the three gold stars on Starfall layers. None uses Amber, Brood, Starfall or Wooded as the full base.

| Geode | Layers from top to bottom | Base |
| --- | --- | --- |
| Brine | Salt | Riverbed |
| Halite | Salt | Shale |
| Saltmarsh | Salt → Reeded | Bog |
| Evaporite | Salt → Rippled → Tufa | Rippled |
| Rime | Frostbound | Dripstone |
| Iceberg | Frostbound | Coral |
| Snowfield | Frostbound → Sandstone | Banded |
| Permafrost | Frostbound → Mossy → Bog | Petrified |
| Sunstone | Amber | Mica |
| Copal | Amber | Honeycomb |
| Rosin | Amber → Mycelial | Petrified |
| Sundew | Amber → Coral → Reeded | Bog |
| Obsidian | Cinder | Mirror |
| Scoria | Cinder | Tufa |
| Kiln | Cinder → Hardened | Basalt |
| Caldera | Cinder → Basalt → Faulted | Spired |
| Thunderhead | Fulgurite | Lodestone |
| Stormglass | Fulgurite | Rippled |
| Aftershock | Fulgurite → Spired | Faulted |
| Tempest | Fulgurite → Frostbound → Riverbed | Whispering |
| Moonstone | Starfall | Orbit |
| Eclipse | Starfall | Void |
| Meteorite | Starfall → Faulted | Cinder |
| Aurora | Starfall → Mica → Lodestone | Frostbound |
| Morel | Mycelial | Reeded |
| Truffle | Mycelial | Bog |
| Lichen | Mycelial → Mossy | Shale |
| Fairyring | Mycelial → Honeycomb → Amber | Orbit |
| Atoll | Coral | Salt |
| Lagoon | Coral | Riverbed |
| Nacre | Coral → Mica | Mirror |
| Reef | Coral → Salt → Dripstone | Basalt |

For a surprise, pick **Layered Ancient Geode**. It shares the Banded inventory sprite. Place a fresh copy for a new mix. Look down from above, use an empty hand to read the clue, and watch the tool preview. Only the uppermost mineral layer responds. Try drilling the four Frostbound vents, hammering three rising Whispering notes and brushing away a Salt crust. This exposes the actual regional puzzle underneath. Sneak and use with empty hands to move the whole find. The next placement resumes the excavation.

To choose that stack over Basalt, use the following command in a cheats-enabled test world.

```mcfunction
/give @s examplemod:excavation_specimen[minecraft:custom_data={"examplemod:unopened_geode":"LAYERED","examplemod:layers":"FROSTBOUND/WHISPERING/SALT/BASALT"}]
```

Read from top to bottom. Include one to three layer names and one final base name. Repeated layers work. For example, try `MICA/CINDER/VOID` or `FULGURITE/MOSSY/WOODED`. Each placement of a command template still rolls a fresh pose and tip. For a repeatable seal in a test, use `RegionalStudies.layered(42L, Deposit.BASALT, GeodeShell.FROSTBOUND, GeodeShell.WHISPERING, GeodeShell.SALT)`.

- Both layers and bases accept SALT, SHALE, MICA, FAULTED, FROSTBOUND, RIVERBED, AMBER, BASALT, CINDER, WHISPERING, BROOD, MIRROR, ORBIT, VOID, STARFALL, REEDED, CORAL, HONEYCOMB, TUFA, DRIPSTONE, BOG, PETRIFIED, FULGURITE, LODESTONE and MYCELIAL.
- Extra layers also accept SANDSTONE, HARDENED, BANDED, SPIRED, RIPPLED and MOSSY. The last four correspond to bases PLAIN, ERODED, DESERT and WOODED. A thin cap borrows one action from its source, so animal-themed caps only need tools.
- A full WOODED base needs a Rootsnout. AMBER, BROOD and STARFALL bases still require the Creative stand-ins from #107. Random templates skip these four bases. All four can appear as thin layers.

## Compatibility and scope

The original 16³ grid and first 4096 cut bits keep their addresses. A layer adds one physical cell above each occupied column, following the original slopes. The block stays one block tall by dividing its height into 17–19 rows. Extra rows take up to 96 additional bytes of cut data. The immutable top-to-bottom `Layers` string and the normal `Removed` mask reconstruct the next cue without a second progress counter. A strike cannot tunnel into a lower cap or damage the buried find. Removing the last layer leaves all regional keys, dust and the sealed tip intact. Keep the selected layer order and the original skyline stable when extending these rules.

This trial adds no Survival sources, reward bonuses or changes to regular geodes. It covers single-block geodes. The separate [large-geode branch](https://github.com/Stonewizzard/mod/pull/106) also changes picking and rendering. Reconcile the vertical row count with its footprint transform before combining the two.

The field group includes `RegionalTests.verifyLayers`. It solves all 32 named sequences through recovery, checking the icon and name after the last cap comes off. It exercises every source shell, visible top access, native hit positions, partial cuts, reloads, the exposed base, a Survival drill stroke and recovery with unchanged rolls. During playtesting check whether the brightest points read clearly on steep terrain and how long stacked brush trials take relative to a regular find.
