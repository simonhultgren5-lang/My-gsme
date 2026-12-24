# How ARPGs scale damage across stacking systems, and what it means for Emberforge

Read 24 December 2026. No game file was changed. This builds on `/home/claude/research_notes/ARPG stats system for Emberforge/poe_stat_math.md` and `emberforge_fit.md`.

**Labels.** [CODE] = read in the game's source. [CALC] = arithmetic from the code. [SIM] = my small simulation, not the real engine. [PROPOSAL] and [ASSUMPTION] = mine, not decided by the owner. [OFFICIAL], [GUIDE], [PRESS], [PLAYER] = type of web source. Web pages were read through a summariser, so treat short quotes as near-verbatim.

**Code paths.** Models: `/home/claude/my-gsme/app/src/main/java/com/example/data/models/`. Engine: `/home/claude/my-gsme/app/src/main/java/com/example/ui/viewmodels/ArenaEngine.kt`. Plan: `/home/claude/my-gsme/docs/GAME_PLAN.md`.

## 1. What did other games learn about multiplicative stacking, and which fixes worked?

### Takeaway
Runaway damage comes from the number of separate multipliers more than from the size of any one. Four fixes recur: move bonuses into one additive bucket, cap the count and size of true multipliers, turn radius into area, and put a time limit on anything that triggers itself.

### Cited Findings

**Path of Exile**
- "Increased" bonuses add together; each "more" bonus multiplies by itself — [OFFICIAL, Mark_GGG 2014](https://www.pathofexile.com/forum/view-thread/892570)
- Patch 3.15 (2021) aimed to cut high-level damage, because bosses died in a fraction of a second. Low levels were deliberately touched less — [OFFICIAL, GGG manifesto](https://www.pathofexile.com/forum/view-thread/3147157)
- The same post set bands for support gems at gem level 20: under 25% more if the gem also does something useful, about 30-35% for pure damage, 38-48% if it has a drawback. A skill with six links, all damage, lost roughly 20-40% — [OFFICIAL](https://www.pathofexile.com/forum/view-thread/3147157)
- Free triggers got a price there: skills triggered by supports began to cost mana — [OFFICIAL](https://www.pathofexile.com/forum/view-thread/3147157)
- Patch 2.6.0 (2017) replaced increased *radius* with increased *area*. Growth had been geometric, and area felt mandatory. Afterwards each point gives less radius, and small investments became worthwhile — [OFFICIAL, GGG](https://www.pathofexile.com/forum/view-thread/1838713)
- PoE 2 director Jonathan Rogers (2024) expects never to need a number squish, since growth there is less exponential than in some other games — [PRESS, PC Gamer](https://pcgamer.com/games/rpg/we-dont-have-to-worry-about-trillions-of-damage-path-of-exile-2-is-trying-to-avoid-diablo-4s-game-breaking-damage-numbers-director-says)
- PoE 2 1.0 (December 2026) removed nearly all crit chance nodes from the tree so that 100% crit is harder to reach. The Impale limit fell from 60 stacks to 20 — [GUIDE, PoE Vault](https://www.poe-vault.com/poe2/news/path-of-exile-2-1-0-patch-notes-the-biggest-changes)

**Diablo 4**
- Season 1 (2023) cut Vulnerable damage on items by about 40%. Blizzard said crit and Vulnerable damage were treated as a hard requirement — [PRESS](https://sg.news.yahoo.com/diablo-4-season-1-patch-180027682.html)
- Patch 1.2.0 (2023) went further: item bonuses to crit, Vulnerable and Overpower damage became additive. Only fixed parts still multiply: 50% on a crit, 20% on a Vulnerable enemy — [GUIDE, Icy Veins](https://www.icy-veins.com/d4/news/simple-critical-vulnerable-and-overpower-damage-diablo-4-season-2-changes-explanation-and-example/), [GUIDE, Maxroll](https://maxroll.gg/d4/resources/in-depth-damage-guide)
- Why bucket count matters, from a player: 1,000% split over two buckets gives 36x, over five buckets 243x — [PLAYER, Blizzard forum](https://us.forums.blizzard.com/en/d4/t/damage-bucket-changes/128097)
- Attack speed has two caps of 100% each, 200% in total. It also has breakpoints: some ranges add nothing until the next step is reached (guide mentions Season 4) — [GUIDE, Maxroll](https://maxroll.gg/d4/resources/in-depth-damage-guide)
- Patch 2.0 (2024) squished displayed numbers because players found them out of control. Blizzard said character strength was unaffected. Tempering damage became multiplicative in the same patch, so the squish fixed readability, not growth — [OFFICIAL, Blizzard](https://news.blizzard.com/en-us/article/24130178/the-2-0-ptr-what-you-need-to-know)
- Patch 3.3.0 (1 December 2026) still fights the same faults. Barbarians had reached 100% damage reduction on the test server, so three sources were moved off additive stacking. War Cry got diminishing returns per rank with a 15% cap. A Warlock skill can no longer reach zero cooldown through free casts. Druid tag stacking was removed — [GUIDE, Icy Veins](https://www.icy-veins.com/d4/news/diablo-4-3-3-patch-notes-season-16-changes-war-plans-class-balance/)
- The same patch also turned many seal affixes into true multipliers — [GUIDE](https://www.icy-veins.com/d4/news/diablo-4-3-3-patch-notes-season-16-changes-war-plans-class-balance/)

**Diablo 3**
- Legacy of Nightmares was tested at 800% bonus damage, then cut to 100% on the test server. The team wanted one option among many, not a requirement. Each greater rift tier adds 17% monster life — [OFFICIAL copy, Wyatt Cheng 2015](https://diablo.somepage.com/blue/19891249066-ptr-upcoming-change-to-legacy-of-nightmares)
- Cheng argued for bonuses on specific items: raising a base skill moves every build that uses it. He also noted that even a build 10% ahead can pull players towards it — [OFFICIAL copy](https://www.icy-veins.com/forums/topic/14696-wyatt-cheng-addresses-changes-to-bonus-damage-affix-in-diablos-patch-24)
- Diablo 4's sets (2026) avoid Diablo 3's all-or-nothing six pieces. They sit outside armour slots and allow mixes such as 2/2/2 — [PRESS, Icy Veins, paraphrased Q&A](https://www.icy-veins.com/d4/news/diablo-4-devs-explain-how-sets-will-avoid-diablo-3s-biggest-mistake/)

**Last Epoch**
- Same structure as Path of Exile: added, then one additive "increased" sum, then separate "more" multipliers found mostly in skill trees. Resistance shred stops at 10 stacks (guide for 0.8.5, 2022) — [GUIDE, Maxroll](https://maxroll.gg/last-epoch/resources/damage-explained)
- In a survey of almost 70,000 players, over 74% wanted overperforming *bugs* fixed mid-season, while over 57% opposed mid-season nerfs that were not bugs. The studio adopted that line — [OFFICIAL, EHG](https://forum.lastepoch.com/t/mid-cycle-balance-survey-recap/68542)

### Inferences
- With k equal buckets sharing a total bonus T, the result is (1 + T/k)^k. At T = 2.0: one bucket 3.0x, two 4.0x, four 5.1x, eight 6.0x [CALC]. Limiting the count is worth more than trimming sizes.
- A number squish does not stop runaway growth.
- Whatever approaches 100% (damage reduction, cooldown, refunds) needs a different curve or a hard cap. Damage does not.

### Gaps
- The 2014 Mark_GGG post and the Maxroll PoE 2 page (section 2) come from the earlier `poe_stat_math.md`; I did not reopen them.
- I found no developer figure for how far ahead an optimal build was before or after any of these reworks.
- Icy Veins gave no developer reasoning for 1.2.0. The reason above belongs to the earlier Season 1 nerf.

## 2. How do designers budget power, and how do they keep a perfect build only moderately ahead?

### Takeaway
No studio I found publishes a full budget table per system. The usable method is: set the power curve first, tie every item to it, give each source a fixed band, and make the last points cheap in power (additive bucket plus hard caps).

### Cited Findings
- KingsIsle designer Sara Jensen Schubert's advice: keep time-to-kill steady, tie all itemisation to the core damage and life curves, and avoid too many stats because imbalance spreads as gear grows — [PRESS, GDC Online 2011](https://www.engadget.com/2011/10/12/gdc-austin-2011-kingsisles-sara-jensen-schubert-talks-rpg-math/)
- Path of Exile's gem bands (under 25 / 30-35 / 38-48%) are the clearest public example of a budget by role: utility pays with damage, a drawback buys damage — [OFFICIAL](https://www.pathofexile.com/forum/view-thread/3147157)
- "Increased" comes mostly from passives and gear, "more" mostly from support gems. Each system therefore has its own maths role — [GUIDE, Maxroll PoE 2](https://maxroll.gg/poe2/getting-started/damage-scaling)
- In Diablo 4, the fixed 50% crit and 20% Vulnerable multipliers cannot be raised — [GUIDE](https://maxroll.gg/d4/resources/in-depth-damage-guide)

**Emberforge's own targets** (`docs/GAME_PLAN.md`)
- Item strength, common = 100: uncommon 108, rare 118, epic 130, legendary 140, unique 125. Ability gems 100 / 106 / 112 / 120.
- Perfect gear should give about 10-15% more than ordinary good gear.

### Inferences
- **What the last points are worth today** [SIM], Mill of Blades build, level 30, on top of good gear:

| Added | Sustained damage |
|---|---|
| +20 Strength | +6% |
| +10 points attack speed | +5 to 6% |
| +5 points crit | +3% |
| +10 points heat gain | +4 to 5% |
| +20 points quench bonus | +6 to 7% |

  These are well balanced. No single stat dominates.
- **Perfect against good today** [SIM], same build, tier 3 lines: white Cleave 1,499 against 1,320 (+14%). Sustained +15 to 19%. This is already near the plan's 10-15%. The risk is what comes next: up to 12 passive gems, unique powers and scroll ranks.
- **Tools that hold the gap**, in order of strength: (1) one additive bucket, (2) hard caps on Strength and crit, so perfect rolls free a line for defence, (3) a unique changes a rule and is weaker in numbers than an epic, (4) one keystone, one form, one Living item.

### Gaps
- No GDC talk with an ARPG power budget per system was found. The table in section 4 is my own.

## 3. How can builds scale on something other than raw damage, and what limits do they need?

### Takeaway
Area, targets, uptime, heat and chain length all make builds feel different, but each multiplies total output just like damage. Give each its own cap, and price it as "damage across a pack".

### Cited Findings
- Area: see the Path of Exile change from radius to area in section 1 — [OFFICIAL](https://www.pathofexile.com/forum/view-thread/1838713)
- Stack limits as a brake: Impale 20 stacks — [GUIDE](https://www.poe-vault.com/poe2/news/path-of-exile-2-1-0-patch-notes-the-biggest-changes); Last Epoch resistance shred 10 stacks of 4 seconds — [GUIDE](https://maxroll.gg/last-epoch/resources/damage-explained)
- Per-target interval as a brake: Diablo 4's Cataclysm can hit each target only once per 0.5 s, introduced because it was too strong — [OFFICIAL](https://news.blizzard.com/en-us/article/24130178/the-2-0-ptr-what-you-need-to-know)
- Triggered skills that pay a resource: Path of Exile 3.15 — [OFFICIAL](https://www.pathofexile.com/forum/view-thread/3147157)

**Emberforge today** [CODE]
- `Widen` multiplies the *radius* by 1.35. The text says "35% larger area", but the true area grows 82%.
- A white Cleave with Widen and Bell Runner reaches 1.25 x 1.35 x 1.3 = 2.19 times as far, so it covers 4.8 times the area [CALC].
- Quench with three Wide Splash nodes, Empty Ladle (no folds) and Living Far Quench: 1.15 x 1.35 x 1.33 = 2.07 times as far, 4.3 times the area [CALC].
- Kill bursts deal 60% of the *fallen enemy's* life within 0.26. Hero damage does not enter (`HordeRules.chain`).
- Forked Bolt pieces carry no further tricks, a repeat cannot set off another repeat, and automatic bursts start no other burst. These guards are good.
- Bolt supports in a crowd: Split = 3 x 0.75 = 2.25x, Chain = 1 + 0.6 + 0.36 = 1.96x, Homeward up to 1.6x. Multiplied: up to 7.1x, if every shot finds a target [CALC, upper bound].
- Kindle looks like +60% but is small on fast skills. Burns do not stack, so at one hit per 0.35 s it adds about 7% [CALC].

### Inferences

| Axis | How it runs away | Limit to use [PROPOSAL] |
|---|---|---|
| Area | Grows with the square of radius | Radius = base x sqrt(1 + sum of area bonuses). Total radius at most 1.6x |
| Targets | Multiplies with area | Full damage to 8 enemies, then 50%. Bosses unaffected |
| Extra shots | Split, Chain and Homeward multiply | Same shot cast hits one enemy at most twice. At most 8 live shots per cast |
| Uptime (white, storm) | Bonus becomes permanent | Ramp the cost, or a fixed end |
| Heat gain | Refund reaches 100% | Refund at most 60% of the drain; a clear per-second cap |
| Chain length | Each kill causes at least one more | At most 3 generations, weaker each time |
| Kills in a row | Always on in a horde | Fixed bonus with one step, never per kill |

- **Useful property:** bursts based on enemy life never need rebalancing when damage grows. Keep that idea, and limit the generations.

### Gaps
- Target caps and shot limits above are untested on the phone.

## 4. Emberforge: which systems multiply today, how strong is the hero, and what budget fits 3x / 8x / 20x / 60x?

### Takeaway
Per hit, today's rules reach 3.3x at the end of Act 1 (Cleave), so Act 1 is already full. A level-30 keystone build reaches 15-29x with Cleave or Quench, while spells reach only 6-8x (14x with Running the Kiln). Uniques, linked gems and forms can therefore add only about 3x in all between Act 3 and endgame, unless old multipliers move into one additive bucket.

### Cited Findings

**The formulas today** [CODE]

```
Base     = weapon 20.5*(1+0.068(L-1))*(1+0.06q)  +  hero 17.5+4(L-1)
Cleave   = Base * (1+0.005 Str) * heat(1/1.05/1.15/1.35) * keystone * trait * supports * kiln * Back Teeth * crit
Quench   = Base * (1+0.005 Str) * (1+amulet+tree) * heat(0.8/4.2/9) * (1+0.2 folds) * keystone * kiln * crit
Spell    = (40+5.4(L-1)) * (1+0.004 Focus) * 1.4 (Bolt) or 1.6 (Wave) * supports * kiln * crit
Crit     = 1 + 0.8 * chance      (chance = 15% + lines + tree, cap 50%)
Rate     = cooldown / (1.144 + gloves + tree speed)
```

Which systems multiply each other:

| System | Cleave | Quench | Spells |
|---|---|---|---|
| Level and weapon number | base | base | **level only, no weapon number** |
| Strength / Focus (level + gear + tree) | one sum | one sum | one sum |
| Amulet and Cold Water nodes | - | **a second sum, multiplies with Strength** | - |
| Heat colour | up to 1.35 | 0.8 to 9 | changes shape, not damage |
| Folds | - | up to 2.0 | - |
| Crit | yes | yes, one roll for all | yes |
| Keystone (only one) | Mill 1.6, Kiln 2.0 | Nail 2.0, Trough 2.0 (orange), Kiln 2.0, Valve 2.2 | Kiln 2.0, Roast burn 3.0 |
| Big nodes | Back Teeth 1.5 | Crack Line 1.6 on shells | Copper Tips 1.35 on the first enemy hit |
| Trait | Sledge 2.1 at half speed | - | - |
| Attack speed | rate, heat and folds | indirectly | rate |

- Supports are switched by skill; Quench has no supports except through Afterglow.
- Missing caps: `StatRules.blows` has **no Strength cap**, though the plan says 120. `spells` has no damage cap for Focus. Attack speed has no cap, only the cooldown floors (Cleave 0.14 s, Bolt 0.35, Wave 0.5).
- At level 30 a tree with 40-50 Strength plus three good lines gives 112 to 122. The plan's cap of 120 is thus reached *before* endgame, and Strength gems would do nothing.

**Assumptions for the tables** [ASSUMPTION]
- Level 1: starter weapon with 3 Strength, no tree, no other gear. This is the "1x".
- Level 10: quality 2, 17 points of the main stat, 5% crit, 2% heat from lines, 15 tree points (9 levels + 6 favours), no keystone (they open at level 11).
- Level 20: quality 3, 25 main stat, 8% crit, 5% heat, 25 points. Level 30: quality 3, 43 main stat, 11% crit, 8% heat, 35 points. These use tier 3 lines, which cannot drop yet.
- Tree: the first 15, 25 or 35 nodes of the eight finished builds in `PassiveTree.kt`.
- Supports, traits (Sledge and so on) and legendary effects are **not** included.
- Running the Kiln is counted as always active, so its row is an upper bound.

**Combined multiplier per hit, same action compared with level 1, crit included** [CALC]

| Hero | Base alone | Cleave | White Cleave | Quench | Spells |
|---|---|---|---|---|---|
| Level 1 | 1.0 | 1.0 | 1.0 | 1.0 | 1.0 |
| Level 10, no tree | 2.35 | 2.7 | 2.7 | 3.5 | 2.4 |
| Level 10, best tree for it | 2.35 | 3.3 | 5.0 (Back Teeth) | 4.4 | 3.1 |
| Level 20, no tree | 3.86 | 4.9 | 4.9 | 6.9 | 4.1 |
| Level 20, Mill of Blades | 3.86 | 9.5 | 14.3 | 8.4 | 4.2 |
| Level 20, Running the Kiln | 3.86 | 12.3 | 12.3 | 17.3 | 8.4 |
| Level 30, no tree | 5.34 | 7.7 | 7.7 | 11.7 | 5.9 |
| Level 30, Mill of Blades | 5.34 | 15.2 | 22.8 | 14.3 | 6.2 |
| Level 30, One Good Nail | 5.34 | 9.2 | 9.2 | 27.8 (white, lone enemy) | 6.2 |
| Level 30, Running the Kiln | 5.34 | 19.0 | 28.5 | 28.7 | 13.6 |
| Level 30, Scatter Rivets / Slow Roast | 5.34 | 6.5 | 6.5 | 10-11 | 8.0 |
| Level 40, Running the Kiln | 6.79 | 24.9 | 37.4 | 40.1 | 17.9 |

Example, level-30 Mill Cleave: 5.34 x (1 + 0.005 x 122)/1.015 x (1 + 0.8 x 0.32)/1.12 x 1.6 = 5.34 x 1.586 x 1.12 x 1.6 = 15.2. Back Teeth makes it 22.8.

The quench column holds for every colour and fold count, since colour and folds are the same at level 1 and 30 (except One Good Nail).

**The colours, counted in cold level-1 Cleave blows** (44 damage) [CALC]

| Quench | Level 1 | Level 10, quench tree | Level 30, no tree | Level 30, Mill | Level 30, Kiln |
|---|---|---|---|---|---|
| Red, 0 folds | 0.8 | 3.5 | 9.3 | 11.5 | 23 |
| Orange, 0 folds | 4.2 | 18.6 | 49 | 60 | 120 |
| White, 0 folds | 9 | 40 | 105 | 129 | 258 |
| White, 5 folds | 18 | 80 | 210 | 258 | 516 |

(Level-1 number x the quench multiplier above. Folds come from white blows, so 5 folds on red or orange hardly happens.)

**Sustained damage against level 1, best rotation** [SIM]. One target, standing still, never missing, hit-stop included. The spell builds are played with Cleave and Quench here, so their figures understate spells.

| Hero | Sustained | Share from Quench |
|---|---|---|
| Level 10, no tree | 3.5x | 53% |
| Level 10, Blows arm | 5.0-5.4x | about 50% |
| Level 10, Quench arm | 4.4-4.6x | about 60% |
| Level 30, no tree | 12x | 58% |
| Level 30, Mill | 26x | about 45% |
| Level 30, One Good Nail | 28x on a lone boss, 12x on four | 75% |
| Level 30, Shut the Valve | 28x | about 65% |
| Level 30, Running the Kiln | 41x (upper bound) | about 55% |
| Level 40, Running the Kiln | 59x (upper bound) | about 55% |

- Quench is always worth holding to five folds: at level 30 five folds beat quenching at once by about 23% on one target and 10% on four (no tree).

**Enemy life must follow the same curve** [CALC]
- Needed life = hero power x target blows / blows at the start (3). Act 1: 3 x 2/3 = 2.0. Act 2: 8 x 1.7/3 = 4.5. Act 3: 20 x 1.3/3 = 8.7.
- Today's code: level 10 gives x1.71, level 20 x3.06, level 30 x5.48. With the last zone's 1.55 for non-imps: 2.7, 4.7, 8.5. **Acts 2 and 3 already fit 8x and 20x almost exactly.**
- **Conflict in the plan.** One table says endgame damage is 200x, the later one 60x and up. The maps rise 12% life per tier, 1.12^20 = 9.6x. Starting from 8.7, tier 20 needs 3 x 8.7 x 9.6 / 60 = **4.2 blows at 60x**, or 1.25 blows at 200x. The goal is about 1.
- So choose: life per tier **4.3%** with 60x per hit (8.7 -> 20), or **10.7%** with 200x (8.7 -> 67). A mix is possible, see below.

### Inferences

**[PROPOSAL] One formula, four buckets**

```
Hit = BASE x (1 + A) x C x R

BASE  level and weapon number (same growth for spells as for blows), x heat colour and folds
A     one additive sum: Strength or Focus, quench bonus, gem rarity, scroll ranks, small nodes, conditions.  Cap +130%
C     crit: 1 + 0.8 x chance.  Chance cap 50%
R     rule changers, the only true multipliers:
        keystone  at most 1.6   (one)
        links     at most 1.4   (all supports on one ability together, against one enemy)
        unique    at most 1.4   (one power counts, the strongest)
        product capped at 3.2
```

Heat colour and folds are a rhythm, not progress. They stay as today and are the same at level 1 and 40.

**[PROPOSAL] Budget per system, against level 1, for a good build's main skill**

| Bucket | End Act 1 | End Act 2 | End Act 3 | Endgame, good | Endgame, perfect |
|---|---|---|---|---|---|
| Level and weapon | 2.35 | 3.86 | 5.34 | 6.79 (level 40) | 6.79 |
| Strength or Focus | +33% | +42% | +56% | +70% | +80% (cap 160 points) |
| Gem rarity and ranks | - | - | +20% | +50% | +50% |
| **A as a factor** | 1.31 | 1.40 | 1.73 | 2.17 | 2.27 |
| Crit chance -> factor | 26% -> 1.08 | 29% -> 1.10 | 32% -> 1.12 | 40% -> 1.18 | 50% -> 1.25 |
| Keystone | - | 1.35 | 1.5 | 1.6 | 1.6 |
| Links | - | - | 1.3 | 1.4 | 1.4 |
| Unique | - | - | - | 1.4 | 1.4 |
| **Total** | **3.3** | **8.0** | **20.2** | **54** | **60** |
| Target | 3 | 8 | 20 | 60+ | 60+ |

- Sums: 2.35 x 1.31 x 1.08; 3.86 x 1.40 x 1.10 x 1.35; 5.34 x 1.73 x 1.12 x 1.5 x 1.3; 6.79 x 2.17 x 1.18 x 1.6 x 1.4 x 1.4; 6.79 x 2.27 x 1.25 x 1.6 x 1.4 x 1.4. A is divided by 1.015 and crit by 1.12, the level-1 values.
- **Perfect is 11% ahead of good**, inside the plan's 10-15%.
- Act 1 is about 10% over target even without anything new. So Act 1 can take no new damage source: new things there must change shape, reach or heat.
- **Without the caps:** the same hero with 250 Strength, 100% crit, keystone 2.0, Echo + Kindle on a slow skill (1.45 x 1.6) and unique 2.0 reaches **274x**, 4.5 times the target.
- **Even today's code would overshoot:** 59x sustained (level 40 Kiln) x epic gem 1.2 x Echo 1.45 x an assumed unique 1.5 = 153x.

**How 60x and 200x can both be true** [PROPOSAL]: let 60x mean one hit and 200x mean whole output. Tempo gives about 1.6x (attack speed 1.83 against 1.144), so 60 x 1.6 = 96. About twice as many enemies per attack gives roughly 200. If so, use 4-5% life per map tier and grow the number of enemies. The owner has to confirm this reading.

**[PROPOSAL] Changes to existing numbers**

| Rule | Today | Proposed | Why |
|---|---|---|---|
| Strength cap | none in code, 120 in plan | 160, in code | 120 is reached at level 30, so gems would be dead |
| Quench bonus | own factor, 28% amulet at level 10 | into A, amulet halved, nodes 7% -> 5% | Quench at level 10: 4.4x -> 3.6x |
| Running the Kiln | 2.0 / 0.7 | 1.6 / 0.8 | Strongest by far, and always on in hordes |
| One Good Nail | 2.0 | 1.6-1.7 | Same slot as the others; keeps the boss role |
| Mill of Blades | 1.6 | 1.5 in Act 3, 1.6 with its unique | Fits |
| Back Teeth, Copper Tips, Crack Line | multiply | into A | Three hidden extra buckets gone |
| Spell power | 40 + 5.4(L-1) | same base as blows x 1.04 | Spells reach 3.2x / 7.7x / 19x with the same buckets |
| Widen | radius x1.35 | area x1.35, radius x1.16. Or keep and correct the text | 82% area today |
| Attack speed | no cap | total 2.0 | Speed also drives heat and folds |
| Echo | +45% | keep, but it uses the whole link budget | Already above 1.4 alone |

- The spell sums: 2.35 x 1.30 x 1.06 = 3.2; 3.86 x 1.38 x 1.08 x 1.35 = 7.7; 5.34 x 1.69 x 1.10 x 1.5 x 1.3 = 19.3.

### Gaps
- The model has no walking, dodging or misses, and Cleave is given every target in reach.
- I did not simulate spell rotations, Slow Roast, Undertow Trough or shells. Their sustained numbers are unknown.
- Forms and Bladestorm as a form do not exist in the code yet.

## 5. Where are the infinite loops and runaway risks?

### Takeaway
Today's code has no true infinite loop; the 0.6 s guard and the "automatic bursts start nothing" rule hold. The planned Bladestorm that is fed by kills is the first real one: with +60% heat gain it refills faster than it drains.

### Cited Findings
Other games' causes and cures:
- A cooldown reachable at zero made a Diablo 4 Warlock skill endlessly castable; fixed in 3.3.0 — [GUIDE](https://www.icy-veins.com/d4/news/diablo-4-3-3-patch-notes-season-16-changes-war-plans-class-balance/)
- Tag inheritance let Druid bonuses apply several times; removed in 3.3.0 — [GUIDE](https://www.icy-veins.com/d4/news/diablo-4-3-3-patch-notes-season-16-changes-war-plans-class-balance/)

**Emberforge, risk by risk** ([CODE] rules, [CALC] or [SIM] numbers)

| Risk | What happens | Verdict |
|---|---|---|
| **Storm fed by kills** (planned) | Assume a drain of 20 heat/s and 5 heat a kill. Four kills a second with +60% heat gain = 32 heat/s. It never ends | **Infinite. Must be capped** |
| **White kill bursts** | Two neighbours dying kill any equal enemy at full life (2 x 60%). At 60% life left, one is enough. Independent of hero damage | **Runaway in dense packs** |
| **Heat in one blow** | Sledge x3 and Living Last Coal x3: 8 x 9 x 1.6 = 115 on one target, 202 on four. Cold to white in one swing | High below half life |
| **Running the Kiln** | A row lasts 3.5 s after each kill, so 2x is nearly permanent in a horde | High: the strongest keystone |
| **Held Breath** | White never ends until the hero is hit. Kill bursts are then always on. Damage is lower than quenching: 22x against 26x with Mill | Low for damage, high for hordes with bursts |
| **Shut the Valve + Sledge + Last Coal** | 5,990 -> 8,770 damage a second on one target (+46%), at most 17 bursts a minute | Medium, limited by the 3 s |
| **Boil Over** | Free full-power burst every 7-8 s; Living keeps 30 heat. No more damage than a quench by hand | Low |
| **Quick Dip + Shallow Bucket** | 10 heat left + one blow on four enemies (14 x 1.36 = 19) = red again. 75-80 quenches a minute; the ceiling is 100 | Low while the 0.6 s guard stands |
| **+ Three Strikes (Living)** | Every third quench is white: +30% on four targets, about +95% on one | Medium |
| **Red quench readies the dash** | A dash every 0.6 s is possible | Safety loop, not damage |
| **Swift on Cleave** | Ready 0.16 s after a kill: about 1.5x the blows if every blow kills | Medium in hordes |
| **Leech** | At most 1.2% of life a second, not based on damage or targets | Safe. Keep it so |
| **Focus** | F/(F+300) reaches the 25% cap at 100 Focus. Bolt meets its 0.35 s floor first at level 30 | Safe, but later Focus gives only damage |

**Burst chains** [SIM]: 200 equal enemies, first blow kills all within 0.44. Share of the rest that dies:

| Neighbours within reach | 2 | 4 | 6 | 8 |
|---|---|---|---|---|
| 60% share, full life | 1% | 4% | 27% | **72%** |
| 60% share, 60% life left | 3% | 38% | **92%** | 98% |
| 60% share, at most 3 generations, full life | 0% | 3% | 10% | 21% |
| 60% share, at most 3 generations, 60% life left | 2% | 12% | 26% | 44% |
| 40% share, 60% life left | 0% | 5% | 23% | 67% |

- There is a tipping point between 4 and 6 neighbours. Adding more imps, or pulling them together, matters more than any damage stat.
- A burst from a brute (about 1,030 damage in the last zone) is worth 7% of the Warden's 15,250 life. `chain` makes no exception for bosses.

### Inferences

**[PROPOSAL] Seven rules that stop every loop**
1. **Refund cap.** Heat returned during a storm is at most 60% of what it drains. Then 100 heat at 20 a second lasts at most 5 s / (1 - 0.6) = 12.5 s. In general, a refund r below 1 multiplies by 1/(1-r): 60% = 2.5x, 80% = 5x, 100% = forever.
2. **Rising drain.** +10% a second as well, so even a bug cannot make it endless.
3. **Kill heat has a source tag.** Only kills by the storm's own blades give heat. Bursts, burns, pools and echoes give none.
4. **Chain limit.** Three generations at 60 / 45 / 30%. In Act 1 only one generation. Bosses take 25% of burst damage.
5. **Heat cap per blow.** At most 45 heat from one blow after all multipliers, so cold to white takes at least two.
6. **Kiln as a window.** Ten kills light it for 6 s; it must be lit again. Or lower it to 1.6.
7. **The 0.6 s guard is a constant.** No stat, gem, node or unique may touch it. Quench is never cast by a trigger more than once per hand-made quench.

**Tests to write** [PROPOSAL]
- No legal build passes 3.5x, 9x, 22x or 70x per hit at levels 10, 20, 30 and 40.
- 60 s of storm in an endless crowd ends within 13 s of each start.
- 200 packed imps: at most three generations, and the frame time holds on the phone.
- Perfect gear is at most 15% ahead of good gear for all eight builds.
- Every new unique or gem states which bucket it uses. A new multiplier outside R fails the test.

### Gaps
- Storm drain, heat per kill and kills per second are my assumptions, since no numbers are decided.
- Real pack density in the maps was not measured. That number decides whether bursts already run away, so measure it first.
- Nothing here has run in the real engine. The simulation compares builds; do not use its absolute damage.
