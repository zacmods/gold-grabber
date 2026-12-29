# Gold Grabber (working title)

A dig-and-trap puzzle game mode for Minecraft Java Edition, as a Fabric mod: grab every piece of
gold on a board floating in space, dig holes to trap the guards, then climb out the escape ladder.
A tribute to the classic 8-bit puzzle-platformers and their 3D N64 follow-up.

Target: Minecraft Java Edition 26.4, Fabric Loader 0.20.1, Fabric API 0.169.2+26.4, Loom 1.19, Gradle 9.8.2.

## What's here

| Module | What it is |
| --- | --- |
| `gold-grabber-core` | The whole game with no Minecraft code: tiles, digging and refilling holes, falling, ladders, bars, guards, gold, hidden ladders, speed. Unit-tested. |
| `gold-grabber-playtest` | A desktop window that plays the core, for trying rules and timings without Minecraft. |
| `gold-grabber-fabric` | The mod: a space dimension, boards built from real blocks, you as a half-size runner with your own skin, half-size zombie-skinned guards in iron helmets, and an orbiting camera. Packs the core inside its jar. |

## Playing

Craft a **Gold Grabber Arcade** (gold ingots over glass pane, redstone, glass pane, over planks, an
iron shovel and planks; it's also in the Functional Blocks creative tab) and place it. Use it to open
the level select: level 1 is open, and clearing a level opens the next one. Cleared levels are ticked
and saved with your player. Creative players can pick any level. Clearing the last level, or Esc
twice, puts you back at the cabinet.

`/goldgrabber play` (or `/goldgrabber play 2` for level 2) is a shortcut that skips the lock; it sends you to the space arena. Your view
becomes a camera around the board; your character on the board wears your skin. `/goldgrabber leave`,
or Esc twice, puts you back exactly where you were, in the game mode you had.

| Control | Key |
| --- | --- |
| Run, climb, drop from a bar | Arrows or WASD |
| Dig left / right | Z or Q / X or E |
| Use the item you're carrying | Space or F |
| Look around the board | Drag with the mouse |
| Zoom | Scroll |
| Reset the view | C |
| Restart / next / previous level | R / N / B |
| Speed (50% to 150%) | + / - |
| Motion style: smooth, quarter steps, half steps, full tiles | M |
| Leave | Esc twice |

Clearing a level loads the next one; getting caught restarts the level.

## Building

Picking up the project? Start with [docs/HANDOFF.md](docs/HANDOFF.md). The level generators, the
route solver and the no-Gradle test runner are in `tools/`.

You need **JDK 25**. The first run downloads Gradle, Minecraft and Fabric, so it takes a few minutes.

```
./gradlew test                              # rule tests
./gradlew :gold-grabber-playtest:run        # the desktop playtest window
./gradlew :gold-grabber-fabric:runClient    # Minecraft with the mod
./gradlew build                             # the mod jar
```

The jar ends up in `gold-grabber-fabric/build/libs/`. Every push to `main` also builds on GitHub,
runs the tests and a smoke test on a real dedicated server, and saves the jar and logs to the
`builds` branch (same setup as Blockfall).

## Levels

Levels are text files in `gold-grabber-core/src/main/resources/goldgrabber/levels/`, listed in
`BuiltInLevels.java`. World 1 (`w1-*`) teaches the classic game in three boards (Ground Rules, Heads
Up, Below the Surface) and then plays it; every World 1 level has a scripted solution in
`World1SolutionsTest` that must win against the real guards on every build.

Each world teaches its new ideas in a few short boards, several ideas to a board, then moves on to
regular levels (World 1: `w1-06` to `w1-10`, World 2: `w2-06` to `w2-10`) that use everything the
world has taught, and are harder. `RegularLevelsTest` wins each of them against the real guards; the action-heavy ones use routes
found by a search, the logic ones also check that the tempting wrong move fails.

Like the original, a board stays frozen until you press a key, and again after every restart.

World 2 (`w2-*`, the Mineshaft) brings in items: walk over one with empty hands to carry it, one
at a time, and Space uses it toward the way you face.

- **Pickaxe**: the dig keys break one stone block with it, diagonally down like the shovel. The
  hole fills back in.
- **TNT**: tossed into the cell in front of you (or dropped at your feet against a wall), it falls,
  and goes off about two seconds later. It opens every dirt block around it (they fill back in), destroys
  cobblestone, and catches anyone next to it, you included. Stone shrugs it off.
- **Cobblestone**: dropped in front of you, it falls and stays: a wall guards can't pass, or a
  block to walk on. Dropped into an open hole, it plugs it. Dropped onto a trapped guard, it
  buries him. Only TNT (or a pickaxe) gets rid of it.

World 3 (`w3-*`, the Stronghold) adds:

- **Portals**: a pair of cells with the same digit (`1` to `9` in a level file). Reach the middle of
  one and you come out of the other, still moving. You can't go straight back in: step off first. A
  portal in a corridor is a door you can't walk past, and one hanging in the air only works one way.
  Guards go through them too, though they never plan to.
- **Cobweb** (`W`): Space lays it in front of you, where it drops to the ground and waits. The first
  guard to reach it hangs there for about ten seconds: harmless, and you can walk straight through
  him, but other guards can't get by. If he was carrying gold, it drops.

World 4 (`w4-*`, the Ancient City) adds:

- **Big TNT** (`B`, TNT with redstone): a longer fuse and a blast five cells across that breaks dirt,
  stone and cobblestone for good. Its crater is two deep: you can't climb out of it, so where you
  put it matters.
- **Splash potion of slowness** (`G`): thrown along your row (or just below it, into a gap), it
  freezes the first guard within four cells. A frozen guard is harmless and solid: nobody gets past
  him, but you can stand on him. Freeze one falling down a shaft and his head is a bridge.

World 5 (`w5-*`, the Hive) adds:

- **Honey** (`Y`, a honey block): laid in the cell in front, it drops to the ground and stays.
  Everyone moving through honey, you included, goes at a third of their speed. A hole dug under
  honey takes the honey with it, and a guard in a honeyed hole can't climb out: he's still in it
  when it fills in, and he's gone (back to his cage). You can lay honey first and dig under it,
  or pour it into a hole that already has a guard in it. Some boards start with honey on the
  ground (`~`).

World 6 (`w6-*`, the Trial Chambers) adds nothing. Every board takes tools from different worlds and
makes them depend on each other, and the guards count as tools too:

- **A guard fills a gap.** One standing in a gap is as good as a rock, and you can walk over his
  head, or drop a rock on it to fill the rest.
- **A dead guard comes back at the top**, in the highest open cell. Where that cell leads is part of
  the puzzle: back along a ledge with gold on it, or down a shaft into a gap you need filled.
- **Guards take the nearest way to you**, so blowing a new way down changes where they go.

World 7 (`w7-*`, the Woodland Mansion) adds nothing either. The hidden exit ladder becomes part of
the puzzle:

- **The way out is open air until the last gold.** Where its column crosses a floor, that floor
  has a gap, and anyone who walks into it falls to the bottom of the shaft.
- **When the ladder appears, whoever is in the shaft can climb it**, guards included. Freeze one,
  or don't leave him there.
- **Trench digging:** you can't dig straight down, but you can dig a trench and then dig down
  from inside it, one cell narrower each layer.

`World2SolutionsTest` wins every World 2 level and also checks the tempting wrong idea fails.

A level file can start with settings: `; title: ...`, `; hint: ...` (shown for the first ten
seconds) and `; needs-guards: yes` (the level can only be won with a guard's help, so the
guard-free completability check skips it; its scripted solution proves it instead). Tiles:

```
' ' or '.'  empty         '#'  brick         '@'  solid (undiggable)
'H'         ladder        '-'  bar           'X'  trap brick (fall-through)
'S'         hidden ladder (appears when all gold is collected)
'$'         gold          '0'  guard         '&'  runner (exactly one)
'%'         a guard standing on gold (he picks it up at once)
'P'         pickaxe       'T'  TNT           'C'  cobblestone    'W'  cobweb
'B'         big TNT       'G'  slowness potion     'Y'  honey
'~'         honey already on the ground
'1'..'9'    portals (each digit exactly twice: a linked pair)
```

## In the world

| Board | Minecraft |
| --- | --- |
| Diggable ground (`#`), trap block (`X`) | The world's soft block (see below); the runner digs it with an iron shovel. A trap looks exactly like it |
| Solid (`@`) | The world's hard block: the shovel can't touch it, only a pickaxe item. Stone buried on all eight sides is left out, so the scene behind shows through; it comes back if a neighbour is dug or blasted open |
| Ladder, escape ladder | Ladder. When the escape ladder appears, a soft golden glow breathes at the top of it to mark the way out |
| Bar | Chain, sideways |
| Gold | A small gold bar |
| Digging | The runner swings the shovel, the block cracks, then pops out |
| Refilling | Dirt growing up from the bottom of the hole |
| Runner | A half-size mannequin wearing your skin. The server sends the characters' exact positions every tick and your client draws them in the motion style you pick (M) |
| Guard | Thinks like the original's guards (see `ClassicBrain`), at the original's pace: half your speed alone, slower in a crowd. A half-size figure in the zombie skin and an iron helmet (a mannequin, so Peaceful worlds don't delete it); holds a gold ingot while carrying gold |

### Each world's look

Every world has one block you can dig and one you can't, and a scene built behind its boards (a
slice of Minecraft, like a diorama; each level gets its own variation). Cobblestone only ever means
a dropped rock.

The board is lit by invisible light blocks just in front of it, and the scene behind gets only its
own lamps and a faint glow, so it sits in shadow and the board stands out. (There's no night vision
on a board, and the board dimension has no sky light.)

| World | Dig | Solid | Behind the board |
| --- | --- | --- | --- |
| 1 Topsoil | Dirt (grass on top) | Stone | Grass hills, trees, a snowy ridge |
| 2 The Mineshaft | Coarse dirt | Andesite | A deepslate face with ore, timbered tunnels with rails |
| 3 The Stronghold | Packed mud | Stone bricks | A library: bookcases, an oak gallery, chandeliers, an end portal frame |
| 4 The Ancient City | Soul soil | Deepslate bricks | The deep dark: a reinforced deepslate gateway, pillars with soul lanterns, sculk |
| 5 The Hive | Rooted dirt (grass on top) | Mossy stone bricks | A flower meadow, birch and oak trees with bee nests |
| 6 The Trial Chambers | Packed mud | Tuff bricks | Copper panels in every stage of weathering, lit copper bulbs |
| 7 The Woodland Mansion | Dirt (podzol on top) | Dark oak planks | Birch panelling, dark oak posts, tall windows, bookcases, chandeliers |

Your own levels use Topsoil. `tools/look.sh <level> out.png [yaw pitch zoom]` draws a rough
picture of a board with its look, from the game's camera.

## Next

- 3D boards (puzzles on several faces), a level editor, multiplayer
