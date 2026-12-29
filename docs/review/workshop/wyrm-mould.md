# Basalt Wyrm · sparks at the mould

[Phone frames](wyrm-mould.jpg) · [Decisions 44–47](https://github.com/Stonewizzard/mod/pull/198)

**Proposal only, covering the pour in 44.** Wait until the metal reaches the mould floor before showing impact sparks. The first frame shows 6.2.1. The next three show the proposed pour leaving the spout, falling and landing. These are crops from two separate Minecraft casts at chain setting 1, with the game slowed to 5 TPS. The camera is fixed above the mould.

On main, the cube to the right of the spout looks detached while the mould is still empty. The proposal makes that end of the pour easier to follow. The metal still reads as a solid column. The effect is brief, particularly on the fast chain.

## What happens during a pause

An early stop can hold the mechanism above the mould while the metal in flight continues to fall. On a fast restart the recipe may still show the original position. The last observed stop tells the renderer whether that metal already landed. In that case the sparks finish at the mould, using the existing particle ages. A stop before the stream began cannot create an earlier impact.

The distinction matters at 68 quench ticks remaining. In a local check, holding for one client tick landed the column and left four sparks alive. Checking only the recipe position hid all four on release and showed them again a fraction of a tick later. The proposed check kept all four visible at their original landing positions.

## Verification

The fixture supplied the yard, nearly finished frame, inventory and camera aim. Survival inputs finished the build, loaded the cast, operated both chains and collected the result and buckets. The fixed cameras used a setup freeze before each uninterrupted cast.

| Chain | Diagnostic speed | Quench frames | Frames showing metal above the floor | Sparks in those frames |
| --- | ---: | ---: | ---: | ---: |
| 1 | 5 TPS | 100 | 3 | 0 |
| 3 | 3 TPS | 72 | 1 | 0 |

Both casts showed all five impact sparks in the first sampled frame that reached the floor. Both kept the server countdown, materials and sound cues. Slow footage cannot establish normal sound sync.

At 20 TPS a second camera showed the whole machine. Both casts passed gameplay and server checks. The normal chain showed the leading edge in the air and then at the mould. On the fast chain the first captured stream was already down. Its extra visual check failed because the software renderer skipped from 51.14 to 27.44 quench ticks remaining and missed every droplet. The slow captures establish the sequence at both settings.

Three more Survival casts used the standing step at 2 TPS. A server log timed real crouch-clicks on the chain. The first two casts stopped at 69 and 68 remaining for 18 and 19 ticks, then reopened to setting 1. The third stopped at 69 for 16 ticks and reopened to 3. Across ten captured falling frames during the stops, none showed impact sparks. All three first grounded frames showed four. The stream and sparks cleared during each hold. The player collected three connectors and recovered the buckets. These long holds cover settling. The short restart case above uses a separate check.

A separate local comparison ran the original and proposed Java stream methods at 215,966 sampled poses. All 65,682 metal columns matched. All 1,196 sparks still alive at release across 506 sampled holds that had reached the floor kept their positions. The sweep covered a single stop and two packet orderings. The machinery, opening and closing clocks, sounds, splash, steam and return history are unchanged.
