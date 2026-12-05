# Kingdom of Light — Knight Hero

A Java 21 / Swing implementation of the lead knight, integrated into a playable
three-wave training encounter. The campaign described in the team's design
document remains separate; this scene demonstrates the hero and shared combat.

## Run

Double-click **run.cmd**, or run from PowerShell:

```powershell
.\scripts\run.ps1
```

Requires Java 21 or newer. The launcher discovers `JAVA_HOME`, Java on `PATH`,
and common IDE-bundled JDKs. Pass a JDK explicitly if needed:

```powershell
.\scripts\build.ps1 -JavaHome 'C:\path\to\jdk-21' -Test
.\scripts\run.ps1 -JavaHome 'C:\path\to\jdk-21'
```

Build and run all acceptance checks:

```powershell
.\scripts\build.ps1 -Test
```

The build compiles clean source with `--release 21`, copies classpath resources,
and writes `dist/KingdomOfLight.jar`. With Java installed, it also runs directly:

```powershell
java -jar .\dist\KingdomOfLight.jar
```

No Maven/Gradle, network access, or third-party Java libraries are needed.
The original committed `out/production` binaries are not used.

## Controls

| Input | Action |
| --- | --- |
| Right-click battlefield | Move the lead knight's center to the pointer |
| 1, then left-click a cell | Recruit a stationary Warrior for 4 gold |
| 2, then left-click a cell | Recruit a stationary Archer for 5 gold |
| Right-click while choosing a cell | Cancel placement; no movement command |
| U | Upgrade the lead knight: 6 gold, then 10 gold |
| Escape or Space | Pause / resume |
| R | Restart the training encounter |

The bottom buttons provide the same commands. Keyboard shortcuts activate on
key release, avoiding repeated toggles when a key is held down. Melee is automatic:
the lead attacks the nearest living enemy within its nearby attack box, facing
the target. Warriors and Archers attack forward in their own lane.

## Implemented behavior

- Smooth destination movement, bounded by the whole knight's hitbox.
- Three visual tiers matching the supplied green / red / gold knight reference.
- Cached transparent sprites with movement bob, attack lunge/swing, and hurt feedback.
  These are procedural effects on static art, not separate hand-drawn animation frames.
- Cooldown-gated melee and monster retaliation, single-hit arrows, HP bars and death.
- Validated placement, occupancy cleanup, kill gold, upgrades, pause, and restart.
- Three deterministic waves with ordinary enemies, runners, and a final giant.
- Defeat when the lead dies or an enemy crosses the left boundary; victory after
  all twelve training enemies are defeated.

## Hero design and integration

`base.Hero` shares health, combat state, tier changes, and drawing.
`entities.heroes.LeadKnight` adds movement; `Warrior` and `Archer` remain placed units.
`HeroStats` is the authoritative balance table. `HeroState` is a small action enum.

| Knight tier | Max HP | Damage | Attack interval | Speed (px/tick) | Reach (px) | Next upgrade |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 180 | 22 | 45 ticks / 0.75s | 3.00 | 72 | 6 gold |
| 2 | 250 | 33 | 41 ticks / 0.68s | 3.15 | 76 | 10 gold |
| 3 | 340 | 48 | 36 ticks / 0.60s | 3.30 | 82 | Maximum |

Values are initial playtest balance, not values supplied by the design document.
Upgrades preserve HP percentage, rounded to the nearest integer; they neither
fully heal nor revive a dead hero. Reset returns the encounter to tier 1 and 10 gold.
The lead can pass through allies and does not reserve a placement cell.

`EntityManager` owns entity lifecycle. `CollisionManager` selects targets and
resolves hits; each actor owns its cooldown gate. Ranged `Archer.fireAt()` creates
an arrow and consumes the cooldown; damage is dealt only when the arrow hits.
`GridManager` is the only board geometry: 5 rows, 9 columns, 80px cells at (40,120).

`GameWorld.update()` performs spawn → entity updates → collision → reward
accounting → occupancy cleanup → removal → win/loss evaluation, exactly once.
The explicit cleanup phase prevents duplicate kill rewards. `EntityManager.update()`
now advances entities only; callers must invoke `removeInactive()` after resolving
combat and rewards, as the world does.

The 60 Hz Swing timer runs input, updates, and rendering on the event dispatch
thread. Resources load once from the classpath and ship inside the JAR. When
merging, keep one update owner, one collision resolver, and one entity collection;
do not update the lead separately after updating all heroes.

The existing `LevelManager` remains available but is not used by the training
scene. Campaign unlocks, cutscenes, the Mage, mana, persistent progression, and the
final story boss belong to the separate campaign integration. The game document
lists six main stages plus an optional event, while the old level manager uses
five main stages plus a final event; the team should resolve that discrepancy.

## Verification

`tests.HeroAcceptanceTest` is a dependency-free headless harness. The build runs it
against both loose classes and the packaged JAR to check movement, pause, combat,
tiers, purchase failures, occupancy, projectiles, rewards, wave completion, death,
restart, input routing, sprite decoding, and offscreen Swing rendering.

## Art

`src/res/heroes/knight-tiers.png` is a transparent three-cell atlas generated with
the built-in image tool using the user's knight reference. `HeroRenderer` trims
transparent padding at load time without changing gameplay hitboxes. The original
Archer image is preserved. The exact generation prompt is in
`docs/knight-art-prompt.txt`.
