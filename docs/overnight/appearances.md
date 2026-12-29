# Pickaxe appearances

Work is on `codex/overnight-appearances`, based on the merged workshop playtest at `96b4b46`.

## Catalog

| Component | Finished designs | Next batch |
| --- | ---: | --- |
| Left tip | 3 | Carved antler and a toothed brass cutter |
| Head bridge | 3 | Bone truss and a wound escapement |
| Right tip | 3 | Tine fork and a cog blade |
| Connector | 3 | Rawhide binding and a bearing |
| Handle | 3 | Wrapped yew and a ratchet grip |

The count includes the original bronze design once. Each additional finish has a separate 32px loose icon and a hand-drawn socket layer. Molten Fissure has an animated lava seam in dark basalt. Ice Shard has split, faceted crystals with a traveling glint. Forged iron is a separate existing item and contributes nothing to the count. The goal is about 200 distinct finishes per component.

## Add a finish

1. Append a namespaced ID and description to [catalog.json](../../tools/asset_sources/pickaxe-finishes/catalog.json). IDs and their order within each slot are permanent. The generated index rejects removal and reordering. Source filenames use the part after `examplemod:`.
2. In that directory add a `.pixels` source like [ice_shard](../../tools/asset_sources/pickaxe-finishes/ice_shard.pixels). Use one symbol per opaque six-digit RGB color. A dot is transparent. For animation specify a palette color per frame on the affected symbols, the sequence starting at zero and a frame duration in ticks. Keep the silhouette fixed.
3. Draw `[left_tip x y]` and `[left_tip.fitted x y]` independently. The coordinates are the top-left corner in a native 32×32 canvas. Other available slots are `bridge`, `right_tip`, `connector` and `handle`. A finish can cover a subset. Keep a clear border, use connected clusters and cover each required [socket](../../tools/pickaxe_appearances.py) without touching another slot's pixels.
4. Run the commands below from the checkout root. Review `build/pickaxe-finishes.png` at native and 5× sizes, then check the models in Minecraft. Count only designs that read differently in the hotbar. The tool rejects identical silhouettes, including recolors, for loose and fitted pieces independently.

```sh
python -m pip install -r tools/requirements-assets.txt
python tools/finish_item_assets.py
python tools/pickaxe_appearances.py
python tools/test_pickaxe_appearances.py
python tools/generate_workshop_materials.py --check
python tools/finish_item_assets.py --check
python tools/audit_minecraft_assets.py
python tools/test_asset_guardrails.py
```

## Checkpoints on 29 December 2026 UTC

- 06:04 • Common tip artwork adapter at `94656f7`. A headless Java 25 probe read all 302 opaque bronze pixels. The geode branch has this initial adapter for standalone work.
- 06:20 • Art sources, five socket selectors, loose item selectors, first-frame study pixels and review sheet. Three designs per component. The sheet is a source-art preview. Minecraft window verification and acquisition wiring are pending.
- 06:20 • All four repository asset checks and five focused generator tests passed, including exact tip pixels, model wiring, socket coverage, alpha, repeated silhouettes and incomplete source pairs.
