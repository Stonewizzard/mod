# From the pyramid to the quarry

> This page records the individual branch trials. See the [later combined tests and current revisions](morning-review.md) for follow-up results.

[Watch a Rootsnout revive and pull both knots](../visuals/sites/rootsnout.mp4)

## Finding the station in Survival

1. Open desert pyramid chests. Each eligible chest has a 1 in 8 chart roll in addition to the existing 1 in 10 direct study roll. A nearly full chest skips the chart if 26 or more stacks are already present.
2. Use the blank chart in the Overworld. A successful reading binds it to a single station. Read again for a direction and approximate distance. Near the site, the pitch rises and the chart picks up the carved red block above a teal band. Follow the teal hammer mark down the steps. The second hammer in the floor points toward the barrel.
3. Take the brush and one sealed Rare study. Other explorers can follow the same clue to an emptied barrel. The station never promises a fresh cache. Several charts found together may point to the same site.
4. Place the study on a block to start excavating. Eroded Badlands can supply the spire challenge. Wooded Badlands use a plain banded study until the helper, fossil recipe and mob griefing are available together. The locked route needs a combined playtest of #96 and #97.

A blank chart searches at most four placement rings on deliberate use. A miss keeps the chart blank and applies a 30-second delay to both it and the player. Try farther away. Worlds without structures or a compatible biome get an unavailable message. Marked charts search only loaded sections nearby for the marker. No automatic tick search runs. The manual signal fills the last leg for now. The Survey Stand in #85 still reads specimens.

**Pacing.** On [the station branch](https://github.com/Stonewizzard/mod/pull/96), run `python3 tools/test_survey_pacing.py --trials 250000`. With all four chest positions eligible at Y 53, 41.33% of modeled pyramids had a chart and 7.77% had at least two. The median was two eligible pyramid visits, with 90% finding a chart by five. The unchanged independent direct-study reference reaches 90% by six. These are visits to a first clue or study. Biome availability, station occupancy, travel, excavation success and crafting time are separate.

**Alternative for restricted worlds.** With the optional `extraDigStudies` setting enabled on the server, each successful Sniffer dig on exposed ancient debris has a 1 in 20 chance of adding an Uncommon desert study. The setting defaults off. Ordinary seeds, buried debris, the guaranteed scrap and artifact, the 1 in 15 Cruncher Egg chance and trial-vault geodes keep their existing rules.

## Recorded terrain

![Approach to the collapsed survey station](../visuals/sites/station-side.png)

The teal stripe crosses the landing and reappears underground. The first trial left a steep drop beside the hammer stamp. A two-wide flight now climbs to the landing from the side.

| World seed | Carved marker at X, Y, Z | Study in the barrel |
| --- | --- | --- |
| [20261213](../visuals/sites/station-13.png) | 356, 75, 3725 | Banded Badlands |
| [20261217](../visuals/sites/station-17.png) | −3363, 103, −2404 | Eroded Badlands |
| [20261219](../visuals/sites/station-19.png) | −2563, 77, −2340 | Banded Badlands |

| Near the entrance | At the marker |
| --- | --- |
| ![Directional hint and the teal band](../visuals/sites/station-approach.png) | ![Teal pathway through the stairs](../visuals/sites/station-stairs.png) |
| ![The hammer points to a barrel](../visuals/sites/station-cache.png) | ![One brush and one sealed find](../visuals/sites/station-reward.png) |

![A recovered spire study placed in its original chamber](../visuals/sites/station-study.png)

For each test, the native client created a default Overworld, rolled the loaded pyramid loot table until a chart dropped and used it near X 0, Z 0. The harness teleported between camera positions. It turned off flight and walked up the side staircase on each seed. Each of the 30 main path positions had two blocks of headroom and ground below the foundation. Terrain, station, chart destination and barrel contents came from the game. A player opened the barrel, moved the study into the hotbar, reopened the barrel and placed the find at full condition. This exercises the search and claim. An uninterrupted hike from a naturally looted pyramid is still a playtest.

The dedicated station placement uses three Badlands biomes and random spread with 56-chunk spacing and 28-chunk separation. It checks surface height. A nearby ravine is optional in this prototype. Existing worlds need fresh terrain for generation. Try `/place template examplemod:survey_station` for a manual preview. A template placed by hand has no natural structure start for a blank chart to locate.

## Three regional finds

![Ripple sand, a pale lane between clay spires and the root mat](../visuals/sites/regional-intact.png)

[Regional deposits #95](https://github.com/Stonewizzard/mod/pull/95) extends [physical tips #84](https://github.com/Stonewizzard/mod/pull/84). The existing Badlands sample plus three additions bring the catalog to four playable designs. Each carries the same kind of sealed left pickaxe tip. Its original pose travels with it. The plain Resonant Core and ordinary reconstruction stay available.

The following strokes use the north face. Try them in Creative with the same tools, or place the samples and switch to Survival. The counts describe these specific targets.

| Deposit | First move in the client test | What changes |
| --- | --- | --- |
| Desert | [Brush across the front ripple](../visuals/sites/regional-desert-open.png) | 49 loose pixels come away, exposing rock. |
| Eroded Badlands | Compare [a spire](../visuals/sites/regional-spire.png) with [the pale lane](../visuals/sites/regional-eroded-aim.png) | The drill clears 9 pixels in the spire and 59 in the lane. Save the hammer for broad faces. |
| Wooded Badlands | [Brush the mat](../visuals/sites/regional-wooded-open.png) | The first 35 pixels expose a tight braid. A tool refusal costs nothing. Use the Rootsnout to open it. |

## Pulling the braid

### Grow a Rootsnout

[The planted fossil trial](https://github.com/Stonewizzard/mod/pull/103) revises [the first grazer](https://github.com/Stonewizzard/mod/pull/97). Craft a fossil with Ancient Scrap in the center, bone blocks to either side and moss blocks above and below. Hanging roots still work in the moss slots. Use the fossil on top of a moss block. The first shoots become the grazer’s fern crown. Watch the green ridge grow across the top, then the hide spread down the sides. The block becomes its torso. The head and tail unfold as its legs lift the body off the rooted dirt.

Growth takes five minutes while the area is ticking. The animal stands up in the final nine seconds. If the grazer cannot stand, clear the space above it and step away. It retries once a second. Breaking the planted moss before birth returns a fossil paid for in Survival. A name applied to the fossil carries over to the animal.

### Get help with a Mossy Ancient Geode

1. Lead the Rootsnout with a moss block. Place the Wooded find on the ground or one block up. Leave a level path to any of its four sides. Mob griefing must be enabled.
2. Brush a visible root, including a runner across the top. Use an empty hand or a brush on any visible face of the find. You can switch items once the grazer starts moving. Sneaking with empty hands still packs the study.
3. At contact the root web pulls free along with the crown and a wedge of clay. Look for exposed pale sand before swinging the hammer. The original cuts, condition and sealed part survive the pull. It costs no items.

### Minecraft captures

[Watch the crop spread, stand up and walk to the find](../visuals/sites/sprouting.mp4) · [Full Minecraft run](https://github.com/Stonewizzard/mod/actions/runs/49144641859) · [73 server tests](https://github.com/Stonewizzard/mod/actions/runs/49144641832)

| Sprouts | Spreading hide | Torso | Standing up |
| --- | --- | --- | --- |
| ![Sprouts at one minute](../visuals/sites/growth-emerging.png) | ![Growth down the side](../visuals/sites/growth-spreading.png) | ![Ferns on the torso](../visuals/sites/growth-torso.png) | ![Standing up](../visuals/sites/growth-standing.png) |

The Survival client on `491153d` measured **299.7 seconds** from the planting check to the live animal. The silent video speeds up the crop phase by 28×. Planting, standing up, walking and pulling play at normal speed. The same grazer walked from the moss for the first pull and was positioned by the second sample for the pedestal test. Each brush cleared 35 pixels and each pull cleared another 1,103. Both samples kept 100% condition, their original pose, protective sand and buried part. The footage uses the names from before the separate [geode item changes](https://github.com/Stonewizzard/mod/pull/104).

These daylight close-ups from [the earlier approach test](https://github.com/Stonewizzard/mod/actions/runs/49143739564) show the same walk and pull before the crop timing changed.

| Walking | Contact | Release | Remaining clay |
| --- | --- | --- | --- |
| ![Walk to the geode](../visuals/sites/growth-ground-stride.png) | ![Muzzle on the braid](../visuals/sites/growth-ground-contact.png) | ![Clay and roots tear free](../visuals/sites/growth-ground-release.png) | ![Opening in the crust](../visuals/sites/growth-ground-unlocked.png) |

## Checks and integration

| Draft | Parent used at fork | Revision under test | Native verification |
| --- | --- | --- | --- |
| [#95 regional deposits](https://github.com/Stonewizzard/mod/pull/95) | #84 `e418000797cc4341305335fa6b419f909c8ac490` | `1c77eb2f805414e22ce3441ab572aab8378620f5` | [50 GameTests](https://github.com/Stonewizzard/mod/actions/runs/49112395741) · [three deposits](https://github.com/Stonewizzard/mod/actions/runs/49112395803) |
| [#96 survey station](https://github.com/Stonewizzard/mod/pull/96) | #95 `ecb38768f6162d9ea085742c3978d37d3022ff21` | `986d4986282d9edc6579905103ac02cfe841de9c` | [station tests](https://github.com/Stonewizzard/mod/actions/runs/49114228457) · [three Overworld seeds](https://github.com/Stonewizzard/mod/actions/runs/49114228423) |
| [#97 Rootsnout](https://github.com/Stonewizzard/mod/pull/97) | #95 `ecb38768f6162d9ea085742c3978d37d3022ff21` | `4e7f57dc92c17f06f3f8ea0fc10a2ed43fc192c1` | [53 GameTests](https://github.com/Stonewizzard/mod/actions/runs/49112716187) · [two pulls](https://github.com/Stonewizzard/mod/actions/runs/49112716108) |

The station images above come from [the three native runs at 6de6fcd](https://github.com/Stonewizzard/mod/actions/runs/49113763768). The eroded chamber capture shows the fully synced spires. Its initial report sampled the default block one frame early. The follow-up waits for the deposit and raises the side camera above steep terrain.

Both children include the later #95 Creative gate and QA changes through `1c77eb2`. Each PR targets its feature parent. No branch has been merged.

- All nine combinations of the three new deposits and three poses have a damage-free route. An independent local comparison against #84 found matching previews in 189,570 exposed tool actions across 80 older volumes.
- The station tests cover four rotations, an unopened save, removal and a spent save. The chart tests include a missing target, disabled world support, a malformed fix, cooldowns, facing, a missing marker and distant unloaded terrain.
- With the optional Sniffer reward off and on, the same 600 digs produced matching original artifact profiles and egg rolls, including 41 eggs both times. The bonus added 26 studies. The bonus uses a separate random stream derived from the sealed artifact.
- Local integration applied the drafts together with the earlier field, equipment, workshop and runic experiments in a temporary checkout. Asset generation checks, guardrails and six equipment pacing tests passed. Minecraft ran on each feature branch separately. A combined server, an upgraded old save, protection mods and two live clients remain unverified.
