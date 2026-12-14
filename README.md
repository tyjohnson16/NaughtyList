# NaughtyList 1.1.0: Christmas danger for XmasWorld servers

NaughtyList is a gameplay plugin for Paper that goes with **[XmasWorld 1.3.x](https://github.com/tyjohnson16/XmasWorld)** (1.3.1 is current). It makes Christmas nights more
dangerous on a Hard server, while keeping it right for kids: there's no gore, and **nothing a player owns is
ever lost for good**.

| Feature | What players see |
|---|---|
| Evil snowmen | Red-named snow golems at night that throw ice shards. A hit does a little damage, slows you and frosts your screen. They melt at sunrise. |
| The Abominable Snowman | A rare giant (2.5x size, 80 health) that appears only in blizzards. It sees players from 35 blocks (like zombies), teams up with zombies (when one of them goes after a player the other joins), and arrows and crossbow bolts bounce off it (melee still hurts). It has a boss bar, ice volleys and a ground slam, and drops snow, ice, XP and the "Abominable's Carrot Nose" trophy. |
| Blizzards | About 1 night in 5, plus thunderstorms, with a 30-second warning. Outdoors your screen frosts over and, after a while, freezes you a little (frost damage, see below), more monsters spawn, and shallow still water slowly freezes. Leather armor (25% per piece) or a roof keeps the frost away. |
| Grinch goblins | Small zombies in Santa suits. One grabs a stack from your backpack, never armor or your held item, and runs. Kill it and the item goes right back into your inventory. If it escapes, the item drops as glowing "Stolen Loot" that never despawns. Goblins can't steal inside your own GriefPrevention claim. |
| Coal presents | 10–15% of XmasWorld presents are traps. They fizz, then do one of four things: a small pop that breaks no blocks, coal in place of the loot (one real item kept), 3 "Coal Bug" silverfish, or 2 sword-less vex "sprites" that vanish after 15 s. Each present triggers only once. |
| Nutcracker soldiers | Skeleton archers in red coats guard the ice castle, pirate ship, toy mine, present maze, snowball fort and hidden sleigh. The ice castle also has a gold-helmet Captain. They don't burn in daylight, and the posts refill 60 minutes after they're cleared. |
| Blizzard frost damage | Out in a blizzard with a fully frosted screen you now take half a heart every few seconds (after 10 s). It never takes you below 1 heart by default. A roof, a lit campfire / soul campfire / lava / fire within 4 blocks, or a full set of leather stops it; each leather piece slows it. |
| Snowball ambush | At night, outdoors, 4–6 evil snowmen burst out of the snow around you. |
| Ice crack | Standing on a frozen river at night, the ice under and around you cracks into water for 60 s (slowness + frost) and 2–3 evil snowmen appear on the bank. The ice always comes back, even after a restart. Never in claims, WorldGuard regions or safe zones. |
| Coal storm | About a minute of coal lumps falling around you. A lump that hits a player without a helmet does ~half a heart (never below 1 heart). A few lumps hatch into Coal Bugs. The coal stays as a bonus (capped). |
| Gingerbread Golem | At night, near an XmasWorld gingerbread house, a big slow brown husk-like "Gingerbread Golem" wakes up and chases you. It punches hard, crumbles cookie bits when hit, and drops cookies, sugar and a "Gumdrop Button". It never damages the house, and a house only wakes one once an hour. |
| Safe zones | The North Pole, villages, cabins, cocoa stands, reindeer stables, hot springs and the area within 32 blocks of spawn. None of these threats work there and vanilla monsters don't spawn there. You can add WorldGuard regions too. |

Peaceful worlds and creative/spectator players are always left alone.

## Downloads

Jars are on the [GitHub Releases](https://github.com/tyjohnson16/NaughtyList/releases) page:

* `NaughtyList-1.1.0-mc26.1.2.jar` for Paper 26.1.2
* `NaughtyList-1.1.0-mc26.3.jar` for Paper 26.3

Full documentation is in [docs/NaughtyList-Documentation.md](docs/NaughtyList-Documentation.md). This plugin is meant to be used with [XmasWorld](https://github.com/tyjohnson16/XmasWorld) 1.3.x.

![Evil snowmen and the Abominable Snowman](docs/img/nl-snowmen.jpg)

## Install

1. Install [XmasWorld 1.3.1](https://github.com/tyjohnson16/XmasWorld/releases) first: replace the old XmasWorld jar with `XmasWorld-1.3.1-mc26.1.2.jar` (or the `-mc26.3` one).
   It changes nothing about world generation, so keep your world.
2. Download `NaughtyList-1.1.0-mc26.1.2.jar` (Paper 26.1.2) or `NaughtyList-1.1.0-mc26.3.jar` (Paper 26.3)
   from [Releases](https://github.com/tyjohnson16/NaughtyList/releases) and copy it into `plugins/`.
3. Make sure `difficulty=hard` is set (NaughtyList also works on Easy/Normal; damage values are exact on every difficulty).
4. Restart the server; `/reload` is not supported. The log should say
   `NaughtyList ready. XmasWorld API=true, WorldGuard=true, GriefPrevention=true`.
5. Optional: edit `plugins/NaughtyList/config.yml`, then run `/naughty reload`.

WorldGuard and GriefPrevention are optional. If either is missing, its features are simply off.

## Commands (permission `naughtylist.admin`, ops by default; alias `/nl`)

| Command | What it does |
|---|---|
| `/naughty status` | Shows the hooks, whether each world has a blizzard, how many threats and nutcracker posts are loaded, and the goblin escrow count |
| `/naughty reload` | Re-reads config.yml (any active blizzard ends safely) |
| `/naughty zone check` | Tells you whether you're standing in a safe zone or your own claim |
| `/naughty present [scan [radius]]` | Look at a present to see if it's a trap and why (doesn't set it off), or count presents and traps nearby |
| `/naughty blizzard start\|stop [world]` | Starts or stops a blizzard now. Starting one doesn't change the time; it lasts until the next sunrise (at least a minute). `/weather clear` or Essentials `/weather world sun` also ends one |
| `/naughty spawn snowman\|abominable\|goblin\|guard\|captain\|golem [world x y z]` | Spawns one for testing. Refused inside safe zones, with a message saying why. Spawned snowmen don't melt in daylight, so they work for daytime tests |
| `/naughty event ambush\|icecrack\|coalstorm\|golem [player]` | Starts an event now for you (or the named player). Ignores night, chance and cooldowns, never the safety rules (safe zones, creative/spectator, `naughtylist.ignore`, WorldGuard no-mob areas, Peaceful). `icecrack` needs you to stand on river ice; `golem` needs a gingerbread house within 96 blocks |
| `/naughty frost [player]` | Shows why someone is or isn't freezing: outdoors, warm, leather pieces, safe zone, freeze ticks, seconds frosted |
| `/naughty ice [restore]` | Shows how many cracked ice blocks wait to refreeze; `restore` refreezes them now (skips blocks that changed meanwhile, waits for swimmers) |

Permission `naughtylist.ignore` (default off) makes every threat ignore a player, e.g. a builder or a young child.

## Config (`plugins/NaughtyList/config.yml`)

Damage is in health points: 2 = 1 heart. The numbers are what the player takes before armor, on every difficulty.

* `worlds: [auto]` puts NaughtyList in every XmasWorld world, or list them by name, e.g. `[world]`. `max-mobs-per-world` caps NaughtyList mobs.
* **safe-zones**
  * `structures` lists the XmasWorld build types that are safe, with `padding` extra blocks around each.
  * `spawn-radius` sets the safe area around world spawn.
  * `worldguard-regions: [name, ...]` adds WorldGuard regions. Regions that deny mob spawning are respected anyway.
  * `griefprevention-claims: true` makes every claim fully safe. The default is false, because goblins already respect claims.
  * `block-vanilla-monster-spawns` stops vanilla monsters spawning in safe zones.
  * `clear-vanilla-targets` also stops vanilla monsters going after players in safe zones.
* **evil-snowmen**
  * `replace-chance` is how often a night surface monster spawn becomes a snowman (×`blizzard-multiplier` during blizzards).
  * `cap-per-player`, `health` and `shard` (damage, slowness, frost) tune the snowmen.
  * `abominable` sets the boss: `chance` per snowman spawn in a blizzard, `min-distance` between bosses, size, health, `volley` and `slam`. New in 1.1: `follow-range` (35), `cross-aggro: {enabled, radius}` (35) and `immune-to-bows` (true).
* **events** (night, outdoors, survival players only; `chance-per-minute` is the chance per player per minute): `enabled`, `player-gap-minutes` (3, minimum time between any two events for one player), and for `snowball-ambush`, `ice-crack` and `coal-storm`: `enabled`, `chance-per-minute`, `player-cooldown-minutes`, `global-cooldown-seconds`, plus
  * ambush: `min`, `max`, `radius`. Respects `max-mobs-per-world`.
  * ice-crack: `radius` (2), `restore-seconds` (60), `slowness-seconds`, `slowness-level`, `snowmen-min`, `snowmen-max`. Pending restores are saved in `plugins/NaughtyList/ice-restores.yml`.
  * coal-storm: `seconds` (60), `radius`, `items-per-second`, `max-items` (40 falling items per storm), `max-active` (3 storms at once), `hit-chance`, `damage`, `min-health`, `bugs`.
* **gingerbread-golem**: `enabled`, `chance-per-minute` (per player near a house), `trigger-distance` (24), `house-cooldown-minutes` (60), `health`, `scale`, `speed`, `damage`, `knockback`, `follow-range`, `xp`, `drops` (cookies/sugar min and max). Golems crumble at sunrise, in safe zones or when nobody is within 96 blocks (command-spawned ones stay at sunrise).
* **blizzards**
  * `chance-per-night`, `during-thunderstorms`, `warning-seconds` and `max-minutes` (0 = until sunrise) control when they happen.
  * `frost-overlay`, `leather-reduces-frost` and `monster-cap-multiplier` set the effects.
  * `frost-damage` (`enabled`, `delay-seconds` 10, `interval-seconds` 4, `amount` 1.0 = half a heart, `min-health` 2 = stops at 1 heart, 0 = can kill, `warm-radius` 4). Freeze damage ignores armor; leather only slows it (4 pieces = none).
  * `freeze-water` sets how fast still, 1-deep water freezes. It never freezes inside claims, regions or safe zones, next to farmland, or under entities.
* **grinch-goblins**
  * `replace-chance`, `cap-per-player` and `player-cooldown-minutes` (minimum time between thefts from one player) control how often they come.
  * `protect-own-claims` stops theft in your own claim.
  * `max-steal-amount` sets the biggest stack a goblin takes. `never-steal` lists materials (with `*` wildcards) it never takes, and `never-steal-named-items` protects renamed items.
  * `escape` sets when a goblin gives up: no player within `distance` for `seconds`, or `max-seconds` in total.
* **coal-presents**
  * `chance` is the share of presents that are traps, per present location.
  * `outcomes` are the weights of pop/coal/bugs/sprites, and each outcome has its own section.
  * `legacy-shape-detection` also finds presents generated before XmasWorld 1.3.0.
* **nutcrackers**
  * `posts` sets the guards per build type, and `captain-at` lists which posts get a Captain.
  * `guard` and `captain` set the colors, health and bow enchantments.
  * `leash` is how far guards chase.
  * `respawn-minutes` (60) is how long before a cleared post refills, but only while no player is within `respawn-player-distance`.
* **rewards** (also `golem-kill`): console commands run on the kill. `%player%` is replaced, e.g. `abominable-kill: ["eco give %player% 100"]`.
  These are handy for AdvancedAchievements or Vault.
* `debug: true` adds extra log lines.

## How stolen items stay safe

* When the goblin dies for any reason (killed by a player, lava, the void, `/kill`), the item goes straight back into its owner's inventory. If the inventory is full, it drops at the owner's feet.
* If it escapes, a glowing "Stolen Loot" item drops that never despawns, and the owner gets a chat message with its rough location.
* If the owner is offline, the item is kept in `plugins/NaughtyList/stolen.yml` and handed back when they next join.
* Goblins keep stolen items in their own saved data, so restarts and chunk unloads don't lose anything.

## Notes and limitations

* Needs XmasWorld 1.3.0 for posts, safe zones and the present tags. With an older XmasWorld, only snowmen, goblins and blizzards work.
* Presents in chunks generated before 1.3.0 are found by their gift-box shape (`legacy-shape-detection`), even when a tree covers a corner. Creative and spectator players never set traps off; trapped presents open normally for them.
* A cleared nutcracker post refills only while its chunks are loaded and nobody is within 32 blocks, so guards never pop in in front of players.
* Essentials `/killall` skips named mobs, so it won't remove goblins or nutcrackers; use `/minecraft:kill`.
* Paper only (it uses Paper's mob-goal API). Spigot is not supported.

## Changes

See also [CHANGELOG.md](CHANGELOG.md).

* **1.1.0:** Blizzard frost damage (half a heart every few seconds when fully frosted outdoors, stops at 1 heart; warmed by roofs, campfires, lava, fire or leather). New night events: snowball ambush, ice crack (river ice turns to water for 60 s and then refreezes, saved across restarts and never replaces changed blocks) and coal storm (falling coal, tiny damage without a helmet, a few Coal Bugs). New Gingerbread Golem near XmasWorld gingerbread houses (drops cookies, sugar and a Gumdrop Button). The Abominable Snowman now spots players from 35 blocks, cross-aggros with zombies (including husks, drowned and goblins) and is immune to arrows, spectral arrows, crossbow bolts and fireworks (it deflects them; melee and everything else still hurt). New commands `/naughty event`, `/naughty frost`, `/naughty ice` and `/naughty spawn golem`. Existing configs keep working: new keys use their defaults, so copy the new sections from the new config.yml if you want to tweak them. Per-world blizzard state and the safe-zone cache are now keyed by world name.
* **1.0.3:** Coal presents: presents generated before XmasWorld 1.3.0 are recognised even when a Christmas tree's leaves, ornaments or lights replace a couple of the gift box's wool/concrete blocks (some presents under trees in older worlds were missed). Surface presents under trees are no longer mistaken for cave presents. In creative/spectator a trapped present now opens normally (with an action-bar note that it's armed) instead of silently refusing to open; it stays armed for survival players. New `/naughty present` (look at a present) explains whether it's a trap and why, and `/naughty present scan [radius]` counts presents and traps nearby.
* **1.0.2:** `/naughty spawn snowman` and `/naughty spawn abominable` no longer melt straight away in daytime. Command-spawned snowmen stay day and night (even if you're in creative) and melt only in a safe zone or when no player at all is within 96 blocks. Natural snowmen still melt at sunrise. The Abominable's giant size is re-applied after it spawns and every half second. A refused spawn now says why (world not enabled, safe zone, or WorldGuard mob-spawning deny).
* **1.0.1:** `/naughty blizzard start` no longer changes the world time (1.0.0 set it to night); a blizzard started in the daytime runs until the next sunrise. `/naughty status` shows the real plugin version.
* **1.0.0:** first release.

## Building from source

Requires **JDK 25** and the Gradle wrapper in this repository (`gradle-9.9.1`).

```
./gradlew build                                                              # 26.3 jar -> dist/
./gradlew build -PmcVersion=26.1.2 -PpaperApiVersion=26.1.2.build.74-stable   # 26.1.2 jar -> dist/
```

`libs/XmasWorld-api.jar` is included (compile-only). WorldGuard, FastAsyncWorldEdit and GriefPrevention jars are optional; if they are not in `libs/`, the build uses compile-only stubs under `stubs/` (they are not packaged into the plugin jar). See [libs/README.md](libs/README.md).

A small Mineflayer test client lives in `bot/`.

## License

[MIT](LICENSE), copyright 2026 tyjohnson16.
