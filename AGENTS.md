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
