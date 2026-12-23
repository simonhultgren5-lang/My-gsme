# Act 1 design (levels 1-10)
**Out of date since 23 December 2026:** all item rewards below are shards now, supports drop as loot instead of coming with levels, there are no waves or boons, and merchant and smith are closed. See docs/BRIDGE.md and section 2 of GAME_MASTER.md.

First version, 22 December 2026. The data and rules are in `data/models/ActOneModels.kt`, the tests in `ActOneTest.kt`. **Nothing is connected to the game yet.**

## The path
1. Speak with Elder Maren in Ashford. She gives the first quest.
2. Clear the zone and open the chest at the end.
3. Go back and hand in the quest. Something new opens or you get a weapon.
4. Take the next quest and go to the next zone.

A zone opens when the one before it is cleared. A quest is not needed to enter, and it can be taken after the clear, so nobody gets stuck. Cleared zones can be played again, but the chest is given once.

| Zone | Levels | Look (ArenaDungeon) | Goal | New here | Chest, first clear | Quest reward |
|---|---|---|---|---|---|---|
| Ashford Fields | 1-3 | Molten Foundry | Clear the imps | Moving, striking, first gems | Magic gloves, 15 shards | 60 XP, 20 shards, **merchant opens** |
| Old Mine | 4-6 | Frostspire Sanctum | Rescue the blacksmith | Brutes: slow, tough, hit hard | Magic helm, 25 shards | 150 XP, 40 shards, **forge opens** |
| Burned Village | 7-8 | Abyssal Crypt | Silence the warlocks | Warlocks: shoot from far away | Magic chest armor, 35 shards | 320 XP, 40 shards, Magic weapon |
| Forge Depths | 9-10 | Molten Foundry | Slay the Forge Warden | Everything mixed, then the boss | Magic amulet, 60 shards | 250 XP, 100 shards |

The quests are Imps in the Fields, The Missing Smith, Ashes of Home and The Forge Warden. Elder Maren gives the first two, Brannoc the Smith the last two. No ring is given; the player finds or crafts it.

## Enemy mix per wave
**Out of date since 23 Dec:** the packs now have roles, two new kinds and about twice as many bodies. The real lists are in ActOneModels.kt.

I = imp, B = brute, W = warlock. The next wave comes when all enemies are dead.

| Wave | Ashford Fields | Old Mine | Burned Village | Forge Depths |
|---|---|---|---|---|
| 1 | 2I | 4I | 4I 1W | 6I 1B |
| 2 | 3I | 3I 1B | 6I | 5I 2W |
| 3 | 3I | 5I | 5I 1W | 5I 2B |
| 4 | 4I | 4I 1B | 4I 1B 1W | 9I |
| 5 | 4I | 6I | 8I | 5I 1B 1W |
| 6 | 5I | 2I 2B | 4I 2W | 6I 2W |
| 7 | 3I | 7I | 5I 2B | 5I 2B 1W |
| 8 | 5I | 5I 1B | 6I 2W | 10I |
| 9 | 5I | 3I 2B | 9I | 4I 1B 2W |
| 10 | 6I | 8I | 5I 1B 1W | 5I 2B 2W |
| 11 | 5I | 6I 1B | 7I 2W | 3I + **Forge Warden** |
| 12 | 7I | 4I 3B | 4I 1B 3W | |
| Total | 52 | 68 | 85 | 83 |

## Time
| Zone | Target for a person | Fast bot | Slow bot, deaths included |
|---|---|---|---|
| Ashford Fields | 4 min | 1.2 min | 1.4 min, 0 deaths |
| Old Mine | 5 min | 1.4 min | 3.0 min, 1.1 deaths |
| Burned Village | 5 min | 1.7 min | 4.5 min, 1.9 deaths |
| Forge Depths | 6 min | 2.2 min | 4.2 min, 3.1 deaths |

The bots used the real combat code without gems, 40 runs each. They never dash and do not avoid shots, and nobody has played this yet. Zones will probably be **shorter than the target** until there is ground to walk between packs. Measure with a person before adding enemies. If people get stuck, lower enemy health first.

The Warden needs 4 times the health of the arena version. The bots then needed about 30 seconds to kill him; with the old value it was about 9 seconds.

## Levels and gems
One time through, with quests handed in, gives the first level of each zone on arrival and level 10 at the end. A test checks this.

| Level | Gem | Where |
|---|---|---|
| 2 | Kindle | Ashford Fields |
| 3 | Flame Wave, Split | Ashford Fields |
| 4 | Echo | End of Ashford Fields or Old Mine |
| 5 | Third skill slot, Widen | Old Mine |

**Gap:** no new gem is planned for levels 7-10. Those levels need a gift later, for example a new support at 7 and a first passive at 9.
Section 5 of GAME_MASTER.md puts Flame Wave in the mine and Dash in the burned village. This plan uses the coder's levels, and Dash is already there from the start.

## The village screen must have
- Elder Maren, with a clear mark when she has a quest or a reward.
- Brannoc, seen only after the Old Mine is cleared. He gives quests at once; his forge opens when The Missing Smith is handed in.
- The merchant, closed until the first quest is handed in. **Buying and selling do not exist yet.**
- The way out: the four zones with level range, a lock on closed zones and a tick on cleared ones.
- One line with what to do next (`ActOneRules.nextStep(...).hint`).
- Bag and gems, shards and level.
- The quest box: name, two sentences, reward, Accept or Hand in.

## What must change in existing files later
**ArenaModels.kt**
- `ArenaState` needs `actRun: ActOneRun?` and the types left to spawn. Null means the old arena mode.
- `initial()` adds two free imps and extra enemies. A zone must start with none of them.
- `ArenaPlayer.xp` is lost when a run ends, because `toLoadout()` does not save it. Zones need it saved, or the levels will not fit.

**ArenaEngine.kt**
- Spawn from `wave.spawnOrder()` instead of random types, with no `extraEnemiesPerWave`.
- **Do not use the wave multipliers in zones.** They add 28% health and 14% damage per wave, so wave 12 would have 4 times the health.
- Call `recordKill` where dead enemies are handled, so burning and echo kills count too. Show victory when `run.isCleared`. Keep the 25% heal between waves; the bots had it.
- Use `KILL_XP_MULT`, `KILL_SHARD_MULT` and `BOSS_HP_MULT` from `ActOneRules`.
- A level-up sets `lootItemLevel` to the hero level. In a zone use `zone.enemyLevel(hero level)`. This also keeps legendaries out of Act 1 for high-level heroes.
- Crafting uses `lootItemLevel`. In the village it should use the hero level.
- Found while reading: the health bonus of a dungeon only reaches the two first imps, not later enemies. Fix it for the arena if wanted, but leave it out of zones, or the mine and the village get harder than tested.

**InventoryRepository.kt**
- Save the current XP and the four sets in `ActOneProgress` as enum names. Read them with `ActOneProgress.fromSaved(...)`.
- If the act field is missing, use `ActOneProgress.forOldSave()`: Act 1 starts from the beginning, items stay, and crafting stays open.
- Give a reward and save the new progress in the same write, so a crash cannot give it twice or lose it.

**ArenaScreen.kt and ArenaVisuals.kt**
- Start from the village, show the goal and "wave 3 of 12", and go back to the village after a clear.
- After a death, offer "Try again" with `ActOneRules.retry(run)`. At the Warden it restarts only the boss wave.
- Later: a cage with Brannoc in the last mine wave, a chest at the end, and own looks for fields and mine.

## Steps to connect it
1. Save and load XP and act progress. Test with an old save.
2. Let the engine play one zone from the data. Test it without a screen.
3. Open Ashford Fields from a simple button, with chest and "Zone cleared". **Play it on the phone and measure the time.**
4. Simple village: Elder Maren, zone list, next step line, quest box.
5. Old Mine and the rescue. The forge opens with the crafting that already exists.
6. Burned Village, then Forge Depths with the stronger Warden.
7. Merchant: sell loot and buy simple gear.
8. Play the whole act, adjust, then remove the old arena mode.
9. Art: zone looks, people, chest, cage.
