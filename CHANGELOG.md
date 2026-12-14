# Changelog

All notable changes to NaughtyList are documented here. The plugin version is set in `gradle.properties`.

## 1.1.0

- Blizzard frost damage: half a heart every few seconds when fully frosted outdoors. It stops at 1 heart. Roofs, campfires, lava, fire, or leather warm the player.
- New night events: snowball ambush; ice crack (river ice turns to water for 60 seconds, then refreezes, is saved across restarts, and never replaces blocks that changed); and coal storm (falling coal, a little damage without a helmet, and a few Coal Bugs).
- New Gingerbread Golem near XmasWorld gingerbread houses. It drops cookies, sugar, and a Gumdrop Button.
- The Abominable Snowman spots players from 35 blocks, cross-aggros with zombies (including husks, drowned, and goblins), and deflects arrows, spectral arrows, crossbow bolts, and fireworks. Melee and everything else still hurt.
- New commands: `/naughty event`, `/naughty frost`, `/naughty ice`, and `/naughty spawn golem`.
- Existing configs keep working. New keys use their defaults; copy the new sections from the updated `config.yml` to change them.
- Per-world blizzard state and the safe-zone cache are now keyed by world name.

## 1.0.3

- Coal presents generated before XmasWorld 1.3.0 are recognised even when a Christmas tree's leaves, ornaments or lights replace a couple of the gift box's wool or concrete blocks (some presents under trees in older worlds were missed).
- Surface presents under trees are no longer mistaken for cave presents.
- In creative or spectator mode, a trapped present now opens normally (with an action-bar note that it is armed) instead of silently refusing to open; it stays armed for survival players.
- New `/naughty present` (look at a present) explains whether it is a trap and why, and `/naughty present scan [radius]` counts presents and traps nearby.

## 1.0.2

- `/naughty spawn snowman` and `/naughty spawn abominable` no longer melt straight away in daytime. Command-spawned snowmen stay day and night (even in creative) and melt only in a safe zone or when no player at all is within 96 blocks. Natural snowmen still melt at sunrise.
- The Abominable's giant size is re-applied after it spawns and every half second.
- A refused spawn now says why (world not enabled, safe zone, or WorldGuard mob-spawning deny).

## 1.0.1

- `/naughty blizzard start` no longer changes the world time (1.0.0 set it to night). A blizzard started in the daytime runs until the next sunrise (at least one minute).
- `/naughty status` shows the real plugin version.

## 1.0.0

- First release: evil snowmen, the Abominable Snowman, blizzards, Grinch goblins, coal presents, nutcracker soldiers, and safe zones.
