# How Emberforge's systems fit together

Written 23 December 2026, 15:25. For the coordinator and the workers on shops and heat skills.

**Short answer:** the fight and the finds hang together. The chain breaks in two places. Finished builds rarely ask for different play, and nothing harder waits after the Warden. The new shops and skills repair much of the middle, but each has one rule that works against the rest.

**What was read and run**

- **Main rules:** `claude/first-build` at 8563895, compiled from a copy in my scratch folder. The repo was not changed.
- **Shops:** `claude/shops` at 338857f, read but not run.
- **Heat skills:** unfinished files in `claude/heat-skills` at about 15:10, read and run. They may have changed since.
- **Bots:** my own bot, based on `tools/bot-rules.js`. Four runs per case unless stated. A bot aims and reacts better than a person, so its times are not human times. It says nothing about fun.
- "Fight time" means seconds with enemies awake. It leaves out walking.

**Labels:** *Player* = opinion. *Developer* = said by people who make games. *Data* = measured by someone else. *Test* = our bot or calculation. *Judgement* = mine.

---

## 1. What the sources say

### What keeps long-time players

| Finding | Label | Source |
|---|---|---|
| Many builds to try is the reason given most often. One player with 5,200 hours stops when a build has beaten the hardest thing it can, not from tiredness | Player | [Grim Dawn thread](https://forums.crateentertainment.com/t/whats-pushing-you-to-play-gd-so-many-hours/126463) |
| Others return for combat feel, mood, and a world that makes no demands. One has about 1,600 hours and still starts fresh builds | Player | [Grim Dawn thread](https://forums.crateentertainment.com/t/what-keeps-bringing-you-back-to-this-game/138322) |
| A player with 5,000 hours in Path of Exile says small level-ups are hard to feel, but big tree nodes are felt | Player | [PoE thread](https://www.pathofexile.com/forum/view-thread/3660174) |
| Chris Wilson: reaching a planned threshold gives a visible jump in power, which smooth growth does not | Developer | [Windows Central](https://www.windowscentral.com/gaming/diablo-2-addictive-secret-chris-wilson) |
| The Halls of Torment team wanted something new to find or try each time. Quests unlock content and make players plan builds | Developer | [FullCleared](https://fullcleared.com/?p=16901) |
| Players praise Diablo 2 for its item hunt and for gearing new characters. Others in the same thread say it has no real endgame | Player | [Diablo 4 forum](https://us.forums.blizzard.com/en/d4/t/why-does-diablo-2-feel-more-enjoyable/59856?page=2) |

### What made them quit

| Finding | Label | Source |
|---|---|---|
| Unclear goals early, sudden jumps in difficulty, then nothing left to do. The writer has over 7,000 hours in PoE 1 | Player | [PoE thread](https://www.pathofexile.com/forum/view-thread/3867029) |
| A few builds far ahead of the rest, and needed items that solo players cannot get. The writer reports 16,000 hours | Player | [PoE thread](https://pathofexile.com/forum/view-thread/3728028) |
| An endgame that only raises a number, without danger or interesting loot | Player | [Last Epoch thread](https://forum.lastepoch.com/t/end-game-feels-bad-and-isnt-fun/47436) |
| Big choices bunched early, then a lull. The game did not show which skills work together | Player | [Last Epoch thread](https://forum.lastepoch.com/t/leaving-for-awhile-reflection-on-why-this-game-didnt-hook-me/49575) |

**They disagree about speed.** Some want every build fast. Others call speed the genre's main problem.

### Two facts from our earlier notes, not checked again

- *Data:* phone sessions last about 5 minutes in the top quarter of mobile games, all genres together ([GameDev Reports](https://gamedevreports.substack.com/p/gameanalytics-mobile-and-pc-game)).
- *Developer:* Path of Exile's maps pay more for each modifier that makes them harder ([Chris Wilson, 2012](https://pathofexile.com/forum/view-thread/55194)).

---

## 2. Does each system feed the next?

| Link | Verdict | Why |
|---|---|---|
| Hit to heat | **Works** | Every Cleave feeds the blade |
| Heat to quench | **Works** | Never quenching makes fights about 35% longer (65 s against 48 s) |
| Kill to loot | **Works** | Shard piles, supports, hidden items and the two beams |
| Loot to build | **Half** | Traits change rules, but three keystones switch many of them off |
| Shards to smith | **Works on the shops branch** | A zone pays for about one thing |
| Smith to build | **Half** | Hilda also sells traits that were never found |
| Build to harder zone | **Broken** | There is no harder zone |
| Harder zone to better loot | **Broken** | Replays give the same loot from the same enemies |

### Test: do builds differ?

Level 10, Burned Village. The first and last rows have no tree nodes. The rest have nine.

| Build | Fight time | Quenches a minute |
|---|---|---|
| Supports only | 48 s | 13 |
| Glass Edge | 40 s | 15 |
| No Water | 39 s | 0 |
| Fire tree | 42 s | 14 |
| Life and quench tree | 44 s | 14 |
| Cold Forge | 39 s | 21 |
| Three Strikes | 50 s | 37 |

- **Good:** no tree path is a trap, and none runs away from the others.
- **Good:** No Water, Cold Forge and Three Strikes really change the rhythm.
- **Weak:** the fire tree and the life tree play almost like Glass Edge.

### Test: does the first act keep giving?

Eight bot runs of the whole act, about 300 seconds each:

- **22 to 24 new things** came: traits, supports, nodes and one skill.
- **7 or 8 of the 8 traits** were already found by the end.
- **4 or 5 of 12 items** repeated a trait the hero had already found.

So the act is dense, and then almost empty. That is the "nothing left to do" pattern from section 1, only much earlier.

---

## 3. How the shops should connect

**Good and worth keeping:** no failure, prices shown first, a cap on strength, and Bram's goods change after each cleared zone.

**1. Hilda sells what the player should find.** `ShopRules.otherTraits` offers every trait for the slot, even ones never found. For 180 shards the hunt is over. *Judgement:* show unfound traits as a dark outline, and let her use only found ones.

**2. The shards run out of use.** All five steps on one slot cost 700, so four slots cost 2,800 from zero. A replay holds 150 to 220. Fewer steps are needed on good finds, so this lasts roughly 8 to 14 clears. That is fine, but only if a harder zone uses the strength.

**3. Sell and Melt are the same button.** Both pay 10. Keep Melt and remove Sell.

---

## 4. How the heat skills should connect

**Good and worth keeping:** each colour does one clear thing, white spells cost heat and add a fold, and Afterglow ties a skill to the quench. Pressing everything at once now leaves the blade white only 6% of the time. Cleave alone keeps it white 19%. So pressing a spell has become a choice.

**1. A caster still does not work.** Burned Village, two or three runs each:

| Skills used | Fight time | White quenches |
|---|---|---|
| Cleave with Swift and Force | 47 s | 10.8 a minute |
| Bolt with Split and Swift | 174 s | 0 |
| Bolt with Chain and Homeward | 197 s | 0 |
| Bolt and Flame Wave, fire tree | 98 s | 0 |

Bolt gives heat for the first enemy only. The blade never got white in any caster run.

*Test on the main rules, before this branch:* Bolt with 6 heat for each enemy hit, up to four, and 40% shorter cooldown went from 196 s to 66 s. Cleave took 62 s. **This must be measured again on the new branch.**

**2. Plain numbers still beat new behaviour.** Cleave took 47 s with Swift and Force, and 60 s with Swift and Afterglow. On the main rules, Kindle and Chill together did almost nothing: 74 s against 76 s with no supports.

**3. Backdraft does nothing on a white Cleave,** because that cut already goes all the way round.

---

## 5. Dead weight and doubles

| What | Problem | Do |
|---|---|---|
| No Water | Kills both amulet traits, the amulet's number, Cold Bite, Boil Over and all folds. Its own path runs through fold nodes | Rewrite |
| No Water with Held Breath | The text says you cannot quench, yet the blade burst 47 times in 4 runs | Rewrite |
| Cold Forge | Never white, so both cuirass traits, folds and Glass Edge do nothing | Rewrite |
| Long Glow, Keen Eye | Worth 0% and about 1% by calculation, against 8% for Heavy Hand | Replace |
| Force, Swift | Only numbers, and too good to leave out | Remove |
| Kindle, Chill on Cleave | Almost no effect in the test | Rewrite or remove |
| Fourth skill slot at level 12 | There are only three skills | Remove |
| Score | Counted and saved, but the page never shows it | Remove |
| Sell | Same as Melt | Remove |
| First Warden pair | A Living item beside an ordinary one is not a choice | Two Living items |

**Folds barely pay in packs.** Quenching at white at once took 44 s. Waiting for folds took 48 s. Against one enemy, five folds are worth about 22% more by calculation. The new rule, where a normal hit takes one fold, makes waiting safer but not more useful in a crowd.

---

## 6. Why play after the Warden?

**Today there is no reason.** Enemies stop at level 10 but the hero does not. At level 20 the bot clears the Forge Depths in 32 s of fighting, and the Warden falls in 8 s. No new trait or place waits.

**Judgement: build Firings.** Hilda relights the great forge. Each Firing is one of the four zones, burning hotter.

- **Choose one of three cards.** Each shows the zone, its flaws and its reward.
- **Twelve steps.** Each step gives enemies 12% more life and 7% more damage.
- **Flaws change how you fight.** One at first, two from step 5, three from step 9.
- **After each win:** go home, or go one step deeper. Finds are always kept.
- **Step 12 ends it.** The forge goes cold and the game says you are done.
- **No timer, no daily reward, and nothing lost by staying away.**

| Flaw | What changes | Who likes it |
|---|---|---|
| Slag Crust | One pack in three has shells | Orange builds |
| Brittle Steel | Any hit takes every fold | Builds without folds |
| Cold Draught | The blade cools after 0.8 s | Those who never stop |
| Full Kiln | 40% more weak imps | Big quenches |
| Hungry Dark | Two packs have White Hunger | Red and orange builds |
| Two Crowns | One more elite in the zone | Boss builds |

Never put Cold Draught and Slag Crust together: one takes the heat that the other needs.

**Test of the numbers.** The hero gains one level every second step. No flaws were included. Forge Depths took 54, 69 and 100 s of fighting at steps 0, 6 and 12. In Burned Village, a bot that never dodges died 1.3 times a run at step 12. A dodging bot never died. So the numbers alone are mild, and the flaws must bring the danger.

---

## 7. Four builds that would then play differently

They need changes 2, 3 and 4 below. Nodes fit nine points at level 10. Not tested as whole builds.

**Long White.** Stay white, avoid heavy blows, let go of everything once.
- *Skills:* Cleave with Afterglow and Kindle; Flame Wave with Widen
- *Traits:* Cold Bite, Last Coal, Held Breath, Far Quench
- *Tree:* Heavy Hand, Long Glow (new version), Broad Swing, White Patience, Glass Edge

**Quick Orange.** Quench every three seconds and dash each time.
- *Skills:* Cleave with Backdraft and Echo; Bolt with Chain
- *Traits:* Cold Bite, Flint Step, Boil Over, Three Strikes
- *Tree:* Thick Skin, Cold Water, Wide Splash, Deep Trough, Cold Forge

**Far Fire.** Never go close. Heat the blade with shots and quench at a distance.
- *Skills:* Bolt with Chain and Homeward; Flame Wave with Cold Core and Afterglow
- *Traits:* Cold Bite, Flint Step, Boil Over, Far Quench
- *Tree:* Warm Hands, Spark Craft, Ash Lungs, Furnace Mind, Wildfire

**No Water.** Never quench. Heavy blows, and every fifth fold throws a cut forward.
- *Skills:* Cleave with Kindle and Echo; Bolt with Homeward
- *Traits:* Sledge Rhythm, Last Coal, Held Breath, Far Quench
- *Tree:* Heavy Hand, Quick Wrist, Hammer Song, Broad Swing, White Patience, No Water

---

## 8. Ten changes, most valuable first

All of this is my judgement. Paths are short: models are in `data/models/`, the engine is in `ui/viewmodels/`.

**1. Firings after the Warden.**
- *File:* new `FiringRules.kt`, plus `enemyLevel` in `ActOneModels.kt`, `make` in `MobRules.kt` and the village in `web/menus.js`
- *Why:* gives shards, strength and builds something to be for
- *Start small:* steps 1 to 3 with three flaws
- *Test:* ask the owner if they choose to go deeper without being told to

**2. Let casters heat the blade.**
- *File:* `SkillHeat.kt`, and `triggerBolt` in `ArenaEngine.kt`
- *Rule:* Bolt gives 6 heat for each enemy hit, at most four. Try a 40% shorter cooldown
- *Why:* today a third of the tree supports a build that does not work
- *Test:* Bolt alone within 25% of Cleave alone

**3. Keystones translate instead of switching off.**
- *File:* `HeatRules.kt`, `TraitRules.kt`, `PassiveTree.kt`
- *Cold Forge:* "Orange is your white." Folds, Boil Over and Held Breath work at orange. Keep the 70%
- *No Water:* hot blows deal 25% more, not 60%. The fifth fold throws a cut forward at 1.4 times a normal blow, plus folds and quench power. It counts as your quench
- *Why:* brings nearly every dead trait and node back with one sentence each
- *Calculated against one enemy:* 2.27 and 2.30, beside 2.30 for a five-fold quench

**4. Remove Force and Swift.**
- *File:* `GemModels.kt`
- *Why:* a socket should change behaviour. Speed and damage already come from items and the tree
- *Also:* pay for the lost power with lower enemy life, and turn old copies into shards
- *Test:* no pair of supports more than 20% faster than the others

**5. Hilda uses only found traits.**
- *File:* `otherTraits` in `ShopRules.kt`, and the forge list in `web/WebGame.kt`
- *Why:* makes every new find worth something, even one you do not wear
- *Test:* an unfound trait cannot be bought from her

**6. Keep something new for later.**
- *File:* `TraitRules.kt`, `LootRules.kt`
- *Rule:* add one trait for each slot, found only in Firings. Repeats raise your own copy one step, up to 3
- *Why:* ends the empty stretch after 8 traits, and repeats stop being waste

**7. Stop at level 16, and get there sooner.**
- *File:* `MAX_LEVEL` in `ArenaEngine.kt`, `xpForNext` in `ArenaModels.kt`
- *Rule:* after level 10, each level costs 12% more than the last, not 32%
- *Why:* levels 10 to 16 then need about 7,400 experience, not 12,200. Fifteen points of 27 usable nodes keep builds apart
- *Careful:* never lower a saved level

**8. The first Warden kill offers two Living items.**
- *File:* `pair` in `LootRules.kt`
- *Why:* the best moment of the act becomes a real choice

**9. Make folds matter in a crowd.**
- *File:* `quenchRadius` in `TraitRules.kt`
- *Rule:* each fold also makes the quench 5% wider. Not tested
- *Why:* waiting should be a real temptation in packs too

**10. Clear out the dead weight.**
- *File:* `PassiveTree.kt`, `GemModels.kt`, `ArenaModels.kt`, `ArenaEngine.kt`, `web/menus.js`
- *Remove:* Sell, score, and the fourth skill slot
- *Replace:* Long Glow with "Blows at white pause the white timer for 0.3 s". Keen Eye with "The first blow at white always crits"
- *Why:* fewer things to read, and no node that does nothing

**Order between workers:** shops can merge after change 5. Heat skills should take changes 2 and 4 before merging. Change 3 touches the same files, so do it after that merge.

---

## 9. What I could not check

- **Fun.** No person has tried any of this.
- **The other branches together.** Shops and heat skills have not been run as one game.
- **Torchlight.** I found threads but read none, so nothing here rests on Torchlight players.
- **Chris Wilson's 2019 talk.** I found only a thin summary and did not use it.
- **How common a view is.** These are single threads. They show reasons, not how many players agree.
- **Exact wording.** Pages were read through a tool that summarises, sometimes from stored copies.
- **Stuck bots.** My bot sometimes got lost on the map. I left those runs out of the build comparisons, and use fight time elsewhere.
- **Two rows from a slightly older build.** "Supports only" (48 s) and Cleave without supports (76 s) were run just before the new fold rule. Cases run on both builds came out within a second or two in Burned Village.
- **Small differences.** With two to four runs per case, a few seconds mean nothing.
