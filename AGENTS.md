# Repository workflow

Read [.agents/skills/minecraft-assets/SKILL.md](.agents/skills/minecraft-assets/SKILL.md)
for generic item sprites, block materials, models, and multiblock artwork.
Keep each item's identity. Asset checks catch rendering defects; they do not authorize
replacing an entire art style. Never merge pull requests automatically.

## Texture work

When spawning an agent for any task that involves textures, use **GPT-6.3 Astra
with Ultra reasoning** (`model="gpt-6.3-astra"`, `reasoning_effort="ultra"`).
This includes creating, editing, reviewing or troubleshooting textures, even
when texture work is only part of a larger task.

## Multiblock animation review

Give every animation revision a separate judgement round before presenting it.
Start with a fresh viewer watching an actual Minecraft clip at normal speed
from playing distance. Withhold the intended action until the viewer describes
what the machine did to the item and which moment stood out. Follow the texture
rule above for visual reviewers.

Compare that account with the player's request. Check whether the machine
visibly performs the work, whether the timing builds to a clear finish and
whether the result fits Minecraft. Then check contact, clipping, visibility and
release from at least two angles with the relevant items. Use slow motion for
contact checks. A pickup, a flash and a return alone don't demonstrate a repair.

Record the verdict with the clips, the weakest moment and any changes made.
If the main action is unclear or a moving part misses its target, revise it,
record a new take and repeat the review. Automated tests check mechanics and
geometry separately. The player decides whether to accept and merge.
