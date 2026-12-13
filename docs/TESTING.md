# Choosing Minecraft tests

For a small experiment run the group that owns the behavior. Combine related groups with a comma. For major updates or changes to shared state, saves, registration or progression, run the full suite.

```sh
ANCIENT_GAME_TESTS=field ./gradlew runGameTestServer
ANCIENT_GAME_TESTS=equipment,workshop ./gradlew runGameTestServer
./gradlew runGameTestServer
```

The last command assumes the variable is unset. Set it to `all` to override a value inherited from your shell. An unknown group fails the run.

| Group | Coverage |
| --- | --- |
| `field` | Archaeology, finds, excavation tools, surveys, Cruncher and Rootsnout |
| `workshop` | Anvil construction and smithing, forge, firebox, crystal and casting |
| `equipment` | Reconstruction, refitting, modifiers, progression, stations and vise |
| `runes` | Rune behavior, XP links, devices, portable items and orb accounting |
| `sculk` | Parasite and collar |
| `vault` | Cold Vault and Forgemaster |

[GameTestGroups](../src/main/java/com/example/examplemod/GameTestGroups.java) owns the registrations. Add each new test to one group. A test can still register related cases, as the specimen tests do for the hammer lesson.

## GitHub checks

The [selector](../tools/game_test_scope.py) looks at the whole branch compared with `main`. It narrows the server tests only for up to eight recognized Java files in one group, ignoring documentation when counting. For example, editing the Rootsnout model and its movement selects `field`. Editing the shared specimen format selects `all`. Unrecognized changes, multiple groups, missing comparisons, tags and pushes to `main` run all groups. The Actions summary records the selection.

For a major update, choose **Build → Run workflow** on the branch to run all server groups even if the change touches only one feature. Asset checks, the sculk rendering check and [native visual QA](../.github/workflows/client-visual-qa.yml) run separately. Use actual Minecraft captures to judge visual changes.
