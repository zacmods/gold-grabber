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
- The repo is `github.com/zacmods/gold-grabber` (private).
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

## Status (v0.8.0+26.4, commit after 8d5ab9a)

| World | Theme             | Levels                                    | Tool(s)                       |
| ----- | ----------------- | ----------------------------------------- | ----------------------------- |
| 1     | Topsoil           | w1-01..13 instruction, w1-14..18 regular  | digging, ladders, bars        |
| 2     | The Mineshaft     | w2-01..10, w2-11..15 regular              | pickaxe, TNT, cobblestone     |
| 3     | The Stronghold    | w3-01..10                                 | portals, cobweb               |
| 4     | The Ancient City  | w4-01..07                                 | big TNT, slowness potion      |
| 5     | The Hive          | w5-01..06                                 | honey                         |

- **Zac's feedback so far:**
  - Worlds 1–4 were approved as he played them.
  - On World 5: "Excellent."
- **Last build:** CI green; 166 core tests pass; the server smoke test passes, including its honey
  check.
- **Jar naming for delivery:** `gold-grabber-0.8.0-mc26.4.jar`, taken from the `builds` branch
  (the file there is `gold-grabber-0.8.0+26.4.jar`; not the `-sources` jar).

**The obvious next step** is World 6. It needs a new mechanic, so **ask Zac which one**: every
approved tool is used. Other ideas from the README's Next section: 3D boards, a level editor,
multiplayer.

## Layout

- `gold-grabber-core`: pure Java rules, no Minecraft. Unit tested.
  - `BoardState`: the tick simulation.
  - `ClassicBrain`: the guard AI.
  - `Level`: the parser.
  - `BuiltInLevels`: level names and world titles.
  - `Route`: a scripted-route helper used by the tests and tools.
  - `Rules`, `Item`, `BoardEvent`.
  - Level files: `src/main/resources/goldgrabber/levels/*.txt`.
- `gold-grabber-playtest`: a Swing window for playing boards without Minecraft.
  - `Playtest.render` also draws the board sheets.
- `gold-grabber-fabric`: the mod.
  - `BoardWorld` builds and syncs the board as blocks and display entities, and plays sounds and
    particles for `BoardEvent`s.
  - `BoardSession`: one player's game (input, the frozen start, the held-item label).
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
  git show "origin/builds:gold-grabber-0.8.0+26.4.jar" > gold-grabber-0.8.0-mc26.4.jar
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

- `tools/levels/world1.py` … `world5.py` and `regular.py` generate **every** level file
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
  | `F id:x:y`| wait until that guard is at that cell      |

- **Solver settings** (environment variables):
  - `ALLCOLS=1`: every column plus `t` steps. Needed for tight boards.
  - `HONEYBONUS=1`: rewards stuck or caged guards. Without it the solver misses honey wins.
  - `PREFIX="…"`: start from a partial route.
- **Its limits:**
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

### Pitfalls that recurred

- Guards drift toward your column and won't walk into gaps to reach you, so designs that rely on a
  guard "waiting" fail. Use pens, ledges over shafts, or guards following you.
- A guard can carry gold into a pen or shaft, making the level unwinnable. Move the gold.
- Big blasts can reach the cages and the cage floors. Keep the top walk row low enough.
- Exits only in the middle are often unreachable past the guards. Put exits over side ladders.
- Unused items are red herrings. Remove any item the winning route doesn't need.

### Not in the repo

The one-off debugging programs from earlier worlds weren't worth keeping.
