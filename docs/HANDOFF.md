# Gold Grabber: handoff

Read this first in a new session. It covers what the project is, where it stands, how it's built and
checked, how levels are designed, and the lessons that cost time to learn. The README documents the
game itself (controls, items, level format).

## The project and the person

- **Zac (ZacMods)** makes Fabric mods for **Minecraft Java 26.4**. He publishes them on CurseForge
  and plays through the CurseForge app.
- **Gold Grabber** is a placeholder name. The game is a Lode Runner-style puzzle board that floats
  in a space dimension:
  - the runner is a half-size copy of the player's skin, and the guards are mannequins;
  - you reach it from an arcade cabinet block, which has level select and saved progress.
- The repo is `github.com/zacmods/gold-grabber` (public).
- **Commits** end with the attribution lines the session's system prompt gives; the session link
  changes with each session.

### What Zac wants (standing guidance)

- **The boards and puzzles matter most.**
- Stay as faithful to Lode Runner's mechanics as possible.
- Each world brings a new tool:
  - teach it in a short instruction level or two, without holding the player's hand;
  - then give harder "regular" levels. Early levels were "very very easy", so later ones should be
    properly difficult.
- **Nothing moves until the player presses a key** (a frozen start).
- Use **vanilla Minecraft** for everything. The tool mapping he approved, all of which is now built:

  | Lode Runner      | In game                    | Map letter | World |
  | ---------------- | -------------------------- | ---------- | ----- |
  | Jackhammer       | Pickaxe                    | `P`        | 2     |
  | Bombs            | TNT                        | `T`        | 2     |
  | Rock pile        | Cobblestone                | `C`        | 2     |
  | Teleports        | Nether portal pairs        | `1`–`9`    | 3     |
  | Snare            | Cobweb                     | `W`        | 3     |
  | Big bomb         | TNT + redstone ("big TNT") | `B`        | 4     |
  | Gas              | Splash potion of slowness  | `G`        | 4     |
  | Goo              | Honey                      | `Y` / `~`  | 5     |

- **Not approved yet:** a list of new ideas Zac is still thinking about. Don't build any of them
  without asking:
  - a ladder item, ice, snowballs, redstone, piglins, baby zombies, trapdoors.

## Status (v0.16.0+26.4)

| World | Theme             | Levels                                    | Tool(s)                       |
| ----- | ----------------- | ----------------------------------------- | ----------------------------- |
| 1     | Topsoil           | w1-01..03 teaching, w1-04..10             | digging, ladders, bars        |
| 2     | The Mineshaft     | w2-01..02 teaching, w2-03..10             | pickaxe, TNT, cobblestone     |
| 3     | The Stronghold    | w3-01..02 teaching, w3-03..08             | portals, cobweb               |
| 4     | The Ancient City  | w4-01 teaching, w4-02..06                 | big TNT, slowness potion      |
| 5     | The Hive          | w5-01 teaching, w5-02..04                 | honey                         |
| 6     | The Trial Chambers | w6-01..10                                | none new: combinations        |
| 7     | The Woodland Mansion | w7-01..06                              | none new: the exit as a puzzle |

- **Zac's feedback so far:**
  - Worlds 1–4 were approved as he played them.
  - On World 5: "Excellent."
  - For World 6 he chose no new mechanic: "Just focus on good boards using the existing mechanics."
  - After World 6 he asked for "another set of boards", still with no new mechanic. World 7 is
    that set. He hasn't given feedback on either world yet.
  - After World 7 he asked for work on the look (0.11.0): backgrounds that change per world like
    Lode Runner: The Legend Returns, but Minecraft; hollowed-out stone so the background shows;
    more block variety without confusing anyone; and the hint text no longer running off screen.
    He chose: a block scene per world, one dig/solid palette per world, and a one-block rim.
  - Then a mark for the exit (0.12.0). Of four mock-ups (a door, an archway with a glow, an End
    portal frame arch, a beacon beam) he picked "just the glow", with no change to the camera:
    "Any amount of glow that is visible at the top of the ladder is enough." He added that future
    exits may not be at the top at all, so `BoardLook.exits` finds the top of each escape climb
    wherever it is.
  - After playing 0.12 he found the board hard to see against the scene in some worlds (Topsoil
    and the Mineshaft blended; the Ancient City was dark on dark; the Mansion's bookshelves worked).
    Of two mock-ups (A: light the board, leave the scene in shadow; B: fade the scene into a haze
    per world) he chose A for every world (0.13.0): "Really makes the board pop out".
  - Then the early worlds (0.14.0): too many one-idea teaching boards, some "way too basic. This
    isn't meant for a 5 year old." Topsoil went from 18 boards to 10 (three new teaching boards
    replace twelve; Chain Dig and The Gauntlet cut) and the Mineshaft from 15 to 10 (two new
    teaching boards replace seven). Kept boards are unchanged apart from their numbers; Bait and
    Gold Thief's hints now teach what Stepping Stone and the guard boards did. He said fewer boards
    is fine for now; more can come later.
  - 0.15.0: he found Dig Site "extremely easy": the hint promised trench planning, but every
    pocket was one dig away. Rebuilt: three layers of dirt between stone columns, three places
    wide enough for a three-wide trench and only one that doesn't strand gold, then two-wide and
    three-wide trenches inside the chambers. He asked me to carry on with the next worlds:
    Stronghold 10 -> 8 (one Portals board replaces Portals, Send Him Away and Hall of Mirrors;
    Cobweb kept as it was), Ancient City 7 -> 6 (Freeze, Then Blast replaces Big TNT and
    Slowness), Hive 6 -> 4 (one Honey board replaces Honey, Pour It In and Wading). The Hive is
    now the smallest world and most in need of new boards.
  - Tried and dropped for the Stronghold: a two-guard cobweb board (one dug, one webbed). Guards
    run about four ticks a tile, so any spacing that made both needed was a timing gamble.
  - 0.16.0: Web Weaver was luck (he couldn't beat it in a dozen tries; my own best route won
    7-15% of replays), and Deep Mine was "a comfortable walk". Both rebuilt, each with a route
    that wins 99-100% of replays up to 4 ticks late, and tests that skipping any trick fails.
    Also fixed: stone shown around a pickaxe hole in a hollowed area stayed after the hole
    filled (`BoardWorld.rehide`).
- **Lessons from rebuilding boards (0.16):** guards carry gold they walk over, and wander
  between floors by ladders and drops, so a board with shared ladders and loose gold turns into
  luck. What made boards deterministic: one-way drops between floors (guards below can't
  climb up), a dirt cap on a shaft so a guard can't fall down it early, gold where guards don't
  walk, and a cage with room for every guard who can be buried. Measure every route with
  `Steps`; anything under about 95% at late=4 is luck, not skill.
- **Tests:** 191 core tests, plus the server smoke test in CI.
- **Jar naming for delivery:** `gold-grabber-0.16.0-mc26.4.jar`, taken from the `builds` branch
  (the file there is `gold-grabber-0.16.0+26.4.jar`; not the `-sources` jar).

**Next:** his feedback on Worlds 6 and 7. After that, ask him: a new mechanic for World 7 (the list above is
still not approved), or the other ideas in the README's Next section (3D boards, a level editor,
multiplayer).

## Layout

- `gold-grabber-core`: pure Java rules, no Minecraft. Unit tested.
  - `BoardState`: the tick simulation.
  - `ClassicBrain`: the guard AI.
  - `Level`: the parser.
  - `BuiltInLevels`: level names and world titles.
  - `Route`: a scripted-route helper used by the tests and tools.
  - `Rules`, `Item`, `BoardEvent`.
  - The look: `Theme` (each world's dig and solid blocks), `BoardLook` (which stone is left out),
    `Backdrop` (the scene behind the board, as `Deco` blocks), `TextWrap` (HUD lines).
  - Level files: `src/main/resources/goldgrabber/levels/*.txt`.
- `gold-grabber-playtest`: a Swing window for playing boards without Minecraft.
  - `Playtest.render` also draws the board sheets.
- `gold-grabber-fabric`: the mod.
  - `BoardWorld` builds and syncs the board as blocks and display entities, and plays sounds and
    particles for `BoardEvent`s.
  - `BoardSession`: one player's game (input, the frozen start, the held-item label).
  - `Scenery` puts up and takes down the backdrop (kept while a level restarts); `Looks` maps each
    `Deco` to a block state (leaves persistent, copper waxed).
  - `Arena`, `Progress`, `ArcadeBlock`, `GoldGrabberCommands`.
  - `SmokeTest` runs on a real server in CI.
  - Client code is in `src/client`.
- `tools/`: the level-design tools (see below).
- `docs/HANDOFF.md`: this file.

## Rules worth knowing (see `Rules.classic()` and `BoardState`)

### Timing

- A tile is 5 subpixels. The runner moves 1 subpixel per tick, so a tile takes 5 ticks.
- Guards share a pace pool: a lone guard moves ½ a subpixel per tick (10 ticks per tile); n guards
  together get (n+1)/3.
- Holes: digging takes 8 ticks, a hole stays OPEN for 150, then takes 20 to fill.
  - A trapped guard sits for 70 ticks, then climbs out (about 10 more).
  - A hole that fills in on a guard kills him. So **a plain hole dug early kills a guard who falls
    in late**, which is an old Lode Runner trick that several levels rely on.

### Guards

- A killed guard respawns on the **highest row with a free EMPTY cell**, at a random column. The
  game's seed changes each attempt, so levels put **cages** on row 0 (single open cells walled in)
  to make respawns predictable. That makes a kill a permanent removal.
- The AI (`ClassicBrain`):
  - chases along the same row if the path is walkable; otherwise scans its floor for a ladder or
    drop that leads to the runner's row;
  - doesn't see holes;
  - when it can't reach the runner, drifts toward the runner's column or waits.
  - Guards on another floor **come up the ladder to you**. Design around that, or pen them in.

### The map

- Hidden exit-ladder cells (`S`) are open air until all the gold is taken. Keep exit shafts away
  from walkable rows, and include the walk-row cell in the `S` column.
- **Win** = reach row 0 holding all the gold.

### Items

- You carry one item at a time. Walking over an item with empty hands picks it up, which matters
  for item order. Space or F uses it toward the way you face.
- **Honey** (World 5):
  - It drops to the ground in front of you.
  - Anyone in a honey cell spends 2 of every 3 move chances stuck (`HONEY_SLOW = 3`).
  - It sinks into any hole opened under it.
  - A guard trapped in a honeyed hole never climbs out.
  - A refill buries it, and a blast clears it.
- **Portals:** in a corridor a portal acts as a door you can't walk past; in mid-air it's one-way.
  A guard waits if the far portal is occupied.
  Known quirk: a cobblestone can be dropped into a portal cell, and the portal still sends people
  into it. No board relies on this.
- **Frozen guard** (potion): solid. Nobody passes him, and anyone can stand on him.
- **Snared guard** (cobweb): harmless and passable for the runner, drops his gold, and blocks other
  guards.
- **Big TNT:** radius 2. Destroys brick, stone and rock for good, leaving a two-deep crater that
  can't be climbed out of. Keep row 0–1 cages out of blast range.

## Build, test, deliver

- **There is no Minecraft toolchain locally.** The Fabric module is compiled only by GitHub
  Actions. Core and playtest compile locally with `javac`.
- **Core tests:** `tools/runtests.sh` (all of them) or `tools/runtests.sh World5SolutionsTest`.
  It uses a small JUnit shim in `tools/junit-shim`; if a test uses an assertion the shim lacks, add
  it there.
- **CI** (`.github/workflows/build.yml`, on every push to main):
  - runs the Gradle build and tests;
  - runs a **server smoke test** (`GOLDGRABBER_SMOKE_TEST=1`, `SmokeTest.java`);
  - saves to the **`builds` branch**: `status.txt`, `build-log.txt`, `smoke-summary.txt`,
    `server-log.txt` and the jar.
- **Push and check:**

  ```bash
  git -c push.negotiate=true push -q origin main
  gh api repos/zacmods/gold-grabber/actions/runs --jq '.workflow_runs[0] | "\(.head_sha[0:7]) \(.status) \(.conclusion)"'
  git fetch -q origin +builds:refs/remotes/origin/builds
  git show origin/builds:status.txt
  git show origin/builds:smoke-summary.txt
  git show origin/builds:build-log.txt | grep error:
  git show "origin/builds:gold-grabber-0.10.1+26.4.jar" > gold-grabber-0.10.1-mc26.4.jar
  ```

  A run takes about 5–6 minutes.
- **Minecraft 26.4 API names differ** from older versions. For example, there's no
  `SoundEvents.HONEY_BLOCK_PLACE` and no `BlockState.getSoundType()`.
  - To look a name up, list classes in `.github/inspect.txt` and push: CI writes `javap` output to
    `api-dump.txt` on the builds branch. Entries are lines like `net.minecraft.sounds.SoundEvents`,
    `code:<class>`, `files:<regex>` or `cat:<regex>`.
  - Delete the file again afterward.
  - Names known to compile include `SoundEvents.ITEM_PICKUP`, `TNT_PRIMED`, `GENERIC_EXPLODE`,
    `SPIDER_AMBIENT`, `ENDERMAN_TELEPORT`, `SPLASH_POTION_BREAK` and `NOTE_BLOCK_*` (via
    `.value()`; wrap them in `soundOf(...)`), plus `ParticleTypes.DRIPPING_HONEY` and
    `EXPLOSION_EMITTER`.
- **Version:** `mod_version` in `gradle.properties`. Bump the minor version for each world.
- **Delivery:** for each world Zac gets the jar and a board sheet PNG from
  `tools/previews.sh w5 out.png`, plus a short summary of the tools and levels.

### Checklist for a new item or mechanic

1. **Core:**
   - `Item` enum (with its map letter); `Level` parsing;
   - the `BoardState` rule;
   - a `BoardEvent` type, if needed;
   - `Route.use()`'s list of accepted events;
   - `toAscii`.
2. **Tests:** unit tests for the mechanic.
3. **Fabric** (exhaustive switches won't compile if you miss one):
   - `BoardWorld.itemFor` and `spawnItem`;
   - event effects in `apply`;
   - a `sync...` method for state shown as display entities;
   - `BoardSession`'s held-item label.
4. **Playtest:** drawing in `Playtest`.
5. **Smoke test:** a `SmokeTest` check, using its own `*_SLOT` added to the slots array.
6. **README:** the world section and the letter table.

## Designing levels (tools/)

### Generators

- `tools/levels/world1.py` … `world7.py` and `regular.py` generate **every** level file
  byte-for-byte (verified).
  - Edit the generator, then run `python3 tools/levels/world5.py gold-grabber-core/src/main/resources/goldgrabber/levels [names…]`.
  - Each uses a small grid helper `G` (`put`, `row`, `col`, `box`) and writes
    `; title:` / `; hint:` headers.
- **Draw rows before columns:**
  - `g.row(...)` after `g.col(...)` overwrites ladder cells;
  - draw `S` last.
- **Register** new levels in `BuiltInLevels.NAMES`, and new worlds in `WORLD_TITLES`.

### Solver and routes

`tools/solve.sh`:

- `Try <level> "<route>" [x]` replays a route.
- `Solve <level> <beam> <depth> [nouse]` is a beam search over route steps.
- `Watch` and `GuardChoice` are for debugging guards.
- **`Search <level> [key=value …]` is the one to reach for first.** It plays every tile-sized move from
  every position reached, in time order, on copies of the real board (`BoardState.copy()`).
  - It prints the quickest win, which is often not the one you had in mind.
  - `ban=G` never uses the potion (any item letters; `D` = never dig). Use it to check that a board
    needs its tools.
  - **`EXHAUSTED: no win` means the beam never overflowed**, so there's no win at that grain of
    timing (5-tick waits). `no win found` only means it ran out of beam or time.
  - Others: `beam=40000`, `secs=60`, `max=3000`, `wins=5`, `seed=1`, `from="<route>"` to start partway.
  - Boards with one or two guards usually finish in seconds. With three or more in the open, use
    `beam=4000` to `10000` and `from=`.
- `Steps <level> "<route>" [late=4]` plays a route 400 times with random delays before each step and
  says how often it still wins. Write the route with waits for what a player would see (`F`, `t`,
  `n`), not blind `wN` waits; then under about 70% means the timing is too tight for a person.
- **Route steps:**

  | Step      | Meaning                                    |
  | --------- | ------------------------------------------ |
  | `gX`      | go to column X                             |
  | `cY`      | climb to row Y                             |
  | `l`       | land                                       |
  | `d±1`     | dig left or right                          |
  | `u±1`     | use the item, facing left or right         |
  | `wN`      | wait N ticks                               |
  | `tI`      | wait until guard I is trapped              |
  | `k`       | drop                                       |
  | `eX`      | walk into the portal at column X           |
  | `b`       | wait for the blast                         |
  | `Fid:x:y` | wait until that guard is at that cell      |
  | `nid:T`   | wait until that guard is within T tiles on your row |

- **`Solve` settings** (environment variables):
  - `ALLCOLS=1`: every column plus `t` steps. Needed for tight boards.
  - `HONEYBONUS=1`: rewards stuck or caged guards. Without it the solver misses honey wins.
  - `PREFIX="…"`: start from a partial route.
- **`Solve`'s limits:**
  - It's good on boards up to about 24 wide with 2–3 guards.
  - On big boards, solve part of the route by hand and let it finish with `PREFIX`.
  - "No win" from the solver is **not proof**. World 5's Bee Line had a plain-hole win the solver
    missed; a hand-written test caught it.

### Checking a board needs its tool

`tools/variant.sh <level> <name> '<python on rows r>'` makes a copy (honey or a jar removed, say)
for the solver to try.

### What makes a good board here

1. Give each board one clear idea.
2. Confirm a winning route with `Try`.
3. Try to break it with the tempting shortcut and with tool-less variants.
4. Encode both in `WorldNSolutionsTest`: `wins(level, route)` and
   `fails(why, level, wrongRoute)`.

### Guards as tools (World 6)

- A guard in a gap with no ladder stays there for good. He fills one cell of it, and a rock on his
  head fills the next. Guards walk into gaps by themselves when nothing better leads to you, even
  while you're on another floor.
- **The respawn cell is a design tool.** One open cell in row 0 is a seat that holds the first to
  die; a shaft starting in row 1 takes everyone after him. A seat only counts while he's still in
  it: a shaft empties as he falls, so a "third seat" lower down never gets used.
- A guard falling past your floor holds you up for an instant, so a one-wide shaft can be crossed
  once behind him. If a board mustn't allow that, make the player come back as well (`w6-05`).
- A guard standing on another guard's head beside more gap stays put, so a wide trench doesn't fill.
- A guard goes for the nearest column that ends on your row. Big TNT can open a nearer one.

### The exit as a puzzle (World 7)

- An `S` column is open air until the last gold, so where it crosses a floor there's a gap. Guards
  drift into it like any gap, and two of them fill a two-deep shaft.
- **A cobblestone can't go into an `S` cell** (a rock only fills plain air), so guards are the only
  filler for a shaft.
- When the ladder appears, a guard in the shaft is on a ladder and climbs straight out. A potion
  thrown from beside the shaft splashes down and freezes the top one (`w7-05`).
- The column climbs back through any floor it crosses, so guards on that floor wait at the top for
  you (`w7-04`).
- A trench n wide digs n layers down (`w7-03`). `LevelCheck` knows this now; it used to stop at two.
- Gold right beside a shaft gets carried in by the first guard who falls past it.
- Ideas that didn't work, so nobody retries them blind: trap blocks as lures (guards see them as
  gaps and plan around them); a potion "cork" on a ladder, or on a top floor you dig on (the
  chasers fall into your holes, which protects you anyway); a cobweb on a guard you're using as a
  bridge (a snared guard still holds you up).

### Other mods

- **TACZ breaks every mannequin.** Through Player Animation Library it hooks the creation of every
  player-shaped entity and casts it to a player, so building a board threw a ClassCastException.
  That happened inside the "play" packet's handler, so the client was dropped with "Network Protocol
  Error". Zac hit this in December 2026 with TACZ 0.8.7+fabric26.4.fix2.
  - Since 0.10.1 a failed build is caught (`BoardBuildFailed`): the board is cleaned up, the player
    sent home and told which mod crashed (the first non-Minecraft, non-Fabric frame in the trace).
    The smoke test fakes such a failure.
  - Gold Grabber still can't run alongside TACZ. A real fix would hook TACZ or Player Animation
    Library and hasn't been tried; Zac chose the message for now.

### The look (0.11.0)

- **Lighting (0.13.0).** No night vision on a board, and `has_skylight` is false in the board
  dimension, so only block light counts. `Backdrop.boardLights` puts invisible light blocks
  (level 15) in the layer in front of the board (z = 1, one cell past each edge); each scene has
  its own lamps plus a faint fill of invisible light (level 2 to 6 by world). `tools/look.sh` now
  simulates Minecraft's block light (`-Dmode=current` for the old full-bright look). Keep scene
  lamps sparse: a wall full of copper bulbs lit itself up as bright as the board.
- **Light reaching the player (0.14.1).** In 0.13 Zac saw lit block faces but black guards, gold
  and runner: the server's light was right (the smoke test checks block light 14 in the runner's
  cell), but the player was sent the area before the server had worked the light out, and
  Minecraft only sends later light changes to players at the edge of their view distance. A light
  block's face looks lit anyway (it glows), which hid the problem. `BoardSession.syncLight` now
  sends the board's and scene's chunks' light (`ClientboundLightUpdatePacket`) 3, 10, 30 and 80
  ticks after each build.
- **Readability first.** The board must stand out from the scene behind it. What worked: a scene
  that differs in colour from that world's board (brown library behind grey stone bricks, copper
  behind tuff, a mostly empty deep dark behind deepslate), set well back (`Backdrop.BACK` = -20)
  with an empty layer at z = -1. Scenes in the board's own materials were unreadable.
- **Never in a scene:** anything that means something on a board (ladders, sideways chains,
  cobblestone, cobwebs, TNT, honey, gold, ice, portals), and nothing that changes by itself
  (falling blocks, fluids, unwaxed copper, decaying leaves, double plants).
- The exit glow is an item display (any stack with `item_model` = `goldgrabber:exit_glow`, a flat
  quad with a soft gold texture), billboarded and full bright, breathing in scale. Item displays
  render semi-transparent textures blended, which a block display can't.
- Hidden stone comes back when a neighbour opens (`BoardWorld.reveal`): holes, big TNT, rocks.
- `tools/look.sh` renders a rough picture of a board in its world, from the game camera. It needs
  face textures made by `tools/look/faces.py` from the npm package `minecraft-textures`; see the
  script's header.
- Fabric-side visuals can't be seen locally; CI only proves the scene goes up and comes down.

### Pitfalls that recurred

- Guards drift toward your column and won't walk into gaps to reach you, so designs that rely on a
  guard "waiting" fail. Use pens, ledges over shafts, or guards following you.
- A guard can carry gold into a pen or shaft, making the level unwinnable. Move the gold.
- Big blasts can reach the cages and the cage floors. Keep the top walk row low enough.
- Exits only in the middle are often unreachable past the guards. Put exits over side ladders.
- A test that a wrong route fails can pass for the wrong reason (caught on the way, say). Replay it
  with `Try` and look at how it ends.
- Unused items are red herrings. Remove any item the winning route doesn't need.

### Not in the repo

The one-off debugging programs from earlier worlds weren't worth keeping.
