# Redstone Tutor — v1 spec

## Goal

Learn redstone by building things we actually use in our survival world. The mod shows each build as ghost blocks, explains each piece as you place it, and checks at the end that the build works. The concepts (gates, pulses, clocks, memory) are learned along the way and collected in a handbook you can reopen.

## Constraints

- **Client-only** (`"environment": "client"`). Works in singleplayer and on Kenadie's LAN world without her installing anything.
- **Survival-first.** Ghost blocks are a visual guide only: no auto-placing, no inventory changes, no custom packets.
- **Overworld materials only in v1.** Nether-tier builds (lamps, observers, comparators) come later.
- Installable with Prism Launcher (Linux) and the official launcher (macOS).

The client already receives block states, so it can check both placement (block + facing) and behavior (`powered`, `open`, `extended`, wire `power`) without a server component. It can't see container contents, so checks never depend on what's inside chests or hoppers.

## v1 builds

| # | Build | Teaches | Key materials |
|---|-------|---------|---------------|
| 1 | Plate & button door: iron door in a wall, plate outside, button on the wall inside | Inputs/outputs, power sources, powering through blocks, OR | Iron door, stone bricks, plate, button |
| 2 | Combination lock door: opens only for lever A on, B off | Dust, NOT (torch), AND (De Morgan) | Levers, torches, redstone |
| 3 | Hidden piston door: hidden lever slides a 1x2 wall open | Sticky pistons, NOT | Sticky pistons (slime balls), torch, lever |
| 4 | Sugar cane farm with a clock: torch + repeater clock fires a piston | Repeaters, clocks | Repeaters, redstone, piston, water bucket |

Stretch (after v1): a "one button toggles the door" upgrade to #3, which teaches memory (T flip-flop), and hoppers to collect #4's sugar cane.

## Player flow

1. Press the menu key → pick a build → see its materials list.
2. Look at a block and press the place key → ghost build appears at that spot, rotated to the way you're facing. Move/rotate/cancel with keys.
3. Steps: only the current step's ghost blocks show. A HUD line says what to place; when you place it correctly the step completes and a short **concept card** pops up the first time a concept appears ("This torch is a NOT gate…").
4. **"Does it work?"** check: the HUD asks you to do something (step on the plate) and watches for the expected result (door opens). Pass/fail with a hint on fail.
5. **Handbook** screen: every concept seen so far, with the full explanation and an "expand it" note (e.g. 3-input AND). Diagrams are a later idea.

Progress (finished builds, seen concepts) is saved in the client config folder, shared across worlds.

## Content format (data, not code)

Builds and concepts are JSON in `assets/redstonetutor/builds/` and `assets/redstonetutor/concepts/`. Adding a build means writing JSON, not Java.

```json
{
  "id": "button_plate_door",
  "title": "Iron door with button and plate",
  "tier": "overworld",
  "steps": [
    {
      "text": "Place the iron door",
      "concept": "power_sources",
      "blocks": [
        { "pos": [0, 0, 0], "block": "minecraft:iron_door", "props": { "facing": "south", "half": "lower" } }
      ]
    }
  ],
  "checks": [
    {
      "text": "Step on the pressure plate",
      "hint": "The plate has to be right in front of the door.",
      "trigger": [ { "pos": [0, 0, -1], "props": { "powered": "true" } } ],
      "expect": [ { "pos": [0, 0, 0], "props": { "open": "true" } } ],
      "timeout_ticks": 20
    }
  ]
}
```

- Positions are relative to the anchor, authored facing south, rotated with `BlockState.rotate`.
- Placement matches block id + the props listed (so transient props like `powered` don't matter). An optional `"match": [...]` narrows that further, e.g. a door only needs `half` to match.
- `"accept": [...]` lists blocks that work just as well: a block id, a `#tag` (e.g. `#minecraft:buttons`), or `"solid"` for any block that carries redstone power. `"label"` names the group in steps and the materials list ("any button" is generated if omitted). An accepted block without a matched prop (a plank has no `facing`) still counts.
- Materials list is derived from the blocks.

## Architecture (client source set)

- `content/` — JSON loading (resource reload listener), records for Build/Step/Check/Concept.
- `session/` — the active build: anchor, rotation, current step, placement verification on client tick, check runner.
- `render/` — ghost block rendering in the world.
- `ui/` — build picker, HUD line, concept card toast, handbook screen.

## Build order

1. **Spike: ghost blocks** ✅ Done. `LevelRenderEvents.COLLECT_SUBMITS` + the real block model (`BlockModelResolver` → `BlockModelRenderState.submit`) + a tinted `debugFilledBox` and outline. Works with and without improved transparency; outlines must use an OIT-capable render type (`linesDepthBias`, not `lines`, which crashes under OIT). Known gap: unpowered dust is hard to see, so it relies on the tinted box.
2. Content loader + anchor/rotation + step progression. ✅ Done. Builds load from JSON with a resource reload listener (F3+T reloads them). G places the selected build facing your way; only the current step's ghosts show (plus any earlier blocks that got broken), and wrong blocks get a red box. `/redstonetutor list | pick <build> | stop` stands in for the picker until milestone 3. First build: `button_plate_door`.
3. HUD line, concept cards, handbook. ✅ Done (0.2.0). R opens the build picker; concept cards show the first time a step uses a concept; the handbook lists every concept met so far. Learned concepts and finished builds are saved in `config/redstonetutor/progress.json` (per install, not per world: what you've learned carries across worlds). `/redstonetutor reset` clears it.
4. "Does it work?" checks. ✅ Done (0.3.0). When every block is placed the steps freeze (working redstone moves blocks around) and the checks start. A check with a `trigger` waits for it to switch on (e.g. button powered), then expects the result (door open) within `timeout_ticks`; a miss shows the `hint` and you can try again. Checks without a trigger just wait for the result. Passing them all marks the build finished.
5. Materials list. ✅ Done (0.4.0). The picker lists each item with have/need (green when you have enough); while building in survival the HUD lists what you're still missing. Creative skips the counts.
6. Author the 4 builds; a game test builds each one in a test world and runs its checks. ✅ Done (0.5.0). The game test places every block straight from each build's JSON, then pulls levers, presses buttons and stands on plates as the checks ask, so a broken circuit in the JSON fails CI.
7. Stable release: v1.0.0. Ready to test: `gradle.properties` is at `1.0.0-dev` (never released). After testing in a real world (Prism and the official launcher, singleplayer and LAN), set it to `1.0.0` and push to release.

## Versioning

A minor release after each milestone or batch of issue fixes (0.2.0, 0.3.0, …), patch releases only for fixes, and v1.0.0 once it's stable. Bumping `version=` in `gradle.properties` on `main` publishes the release; `-dev` versions are never released. (v0.1.0 is an empty early release and v0.1.1 has milestones 1–2; both stay.)

## Later ideas

- **Handbook diagrams**: a small picture per concept (top-down block grid or a mini 3D render of the parts) next to the text.
- Hand the materials list to Craft Tracker's sidebar when both mods are installed.
- Nether tier: auto lamps, observer sugar cane farm, item sorter.
- T flip-flop upgrade: one button toggles the piston door.

## Out of scope for v1

Nether-tier parts, schematic import, analyzing free-form circuits, auto-building, multiplayer sync, quizzes.
