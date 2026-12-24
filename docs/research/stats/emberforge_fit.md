# How a stat system fits Emberforge without making the hero overpowered

Read 24 December 2026, repo `/home/claude/my-gsme` at commit 006e873. Nothing in the repo was changed, built or run.

**Labels.** *Code* = read in the file named. *Calc* = my calculation from the code. *Model* = my small simulation of the fight rules, not the real engine. *Guess* = a choice of mine, not measured.

**Short paths:** models are in `app/src/main/java/com/example/data/models/`, the engine is `app/src/main/java/com/example/ui/viewmodels/ArenaEngine.kt`.

**The model.** It repeats cooldowns, hit-stop, heat, folds, burns and quenches against targets that stand still, with a player who never misses. Checked against the project's own test (level 12, no items, one enemy with 1800 life; log `/home/claude/t3.log`): 6.1 s against 7.4 for Cleave with three folds, 7.3 against 8.7 for Cleave alone, 4.3 against 4.7 for all three skills. It is 4 to 21% too fast, partly because it skips walking. **Use its ratios, not its absolute numbers.** Differences under 5% are noise. Spell rotations against four targets are the least certain.

**Assumed heroes (guess):**

| Level | Item strength | Tree points | Item lines |
|---|---|---|---|
| 5 | 1 | 8 | 6 |
| 10 | 3 | 20 (18 from levels, 2 from favours) | 8 |
| 17 | 5 | 35 (32 from levels, 3 from favours) | 9 (one Living, three Marked) |

The draft is read as: its lines come **on top of** the present item number, and an item cannot carry the same stat twice.

---

## What gives the hero power today?

### Takeaway
Level and items give most of the power. The tree adds 10 to 30% damage at level 5 and up to about 90% at level 17. Most stats add inside their own group, but the groups multiply each other, and attack speed already speeds up every skill and the dash.

### Cited Findings

**The formulas** (Code: `LootDatabase.kt`, `ItemRules.kt`, `ArenaModels.kt` withGear, `ArenaEngine.kt`)

| Part | Formula | How it stacks |
|---|---|---|
| Weapon | 20.5 x (1 + 0.068(L-1)) x (1 + 0.06 q) | Added to hero damage |
| Hero damage | 17.5 + 4(L-1) | Added to weapon |
| Tree damage | x (1 + sum), 5% a node, 6 nodes | One additive group |
| Spell power | (40 + 5.4(L-1)) x (1 + tree spell) | **No item raises it** |
| Attack speed | 1.144 + gloves + tree | Additive. Divides the cooldown of Cleave, Bolt, Flame Wave **and dash** |
| Quench | attack x (1 + amulet + tree) x heat power x (1 + 0.2 per fold) | **Multiplies** on top of tree damage |
| Crit | 15% + tree 3% a node, x1.8 | Quench, splash and burn ticks do not roll crit |
| Life | (174 + 18(L-1) + cuirass) x (1 + tree life) | Additive group on life |
| Less damage taken | tree 3% a node, 4 nodes; Braced Boots x0.85 | Two groups that multiply |
| Heat | gain x (1 + tree heat) x trait | Multiplies with Sledge and Last Coal |

**Cooldown floors** (Code: `ArenaEngine.kt`): Cleave 0.14 s, Bolt 0.35, Flame Wave 0.5, dash 0.75. After any skill the others wait 0.3 s (`SkillHeat.HANDS`).

**The numbers, no tree** (Calc; damage a second is Model, one target)

| | Level 1 | Level 5 | Level 10 | Level 17 |
|---|---|---|---|---|
| Weapon + hero damage | 20 + 17.5 | 28 + 33.5 | 39 + 53.5 | 56 + 81.5 |
| Spell power | 40 | 62 | 89 | 126 |
| Speed multiplier | 1.22 | 1.26 | 1.33 | 1.40 |
| Quench bonus | 13% | 20% | 31% | 44% |
| Life | 198 | 290 | 414 | 594 |
| Cleave / Bolt / Flame Wave / dash (s) | .38/.45/.82/1.88 | .36/.44/.79/1.82 | .35/.41/.75/1.72 | .33/.39/.71/1.64 |
| Cleave and quench | 228 | 398 | 655 | 1058 |
| Bolt and Flame Wave | 275 | 440 | 670 | 1013 |
| Same Cleave hero, no items | 173 | 260 | 370 | 524 |

- Items alone multiply Cleave damage by 1.3, 1.5, 1.8 and 2.0 at levels 1, 5, 10 and 17 (Model).
- The eight finished builds multiply their best skill by about 1.1 to 1.3 (level 5; 1.0 for the purely defensive start of The Walking Kiln), 1.1 to 1.5 (level 10) and 1.5 to 1.9 (level 17). Defensive nodes give up to 1.41, 1.53 and 1.53 times as much effective life (Model and Calc; paths from `PassiveTree.kt`).
- **About 47% of a Cleave hero's damage is the quench** (Model, level 10). Even a Bolt and Flame Wave hero gets 28% from it, and the quench uses attack damage, not spell power.

**The enemies** (Code: `MobRules.kt`, `ActOneModels.kt`, `FiringRules.kt`)
- Life follows expected hero damage, with extra early. It stops at level 10, because the great forge uses `LEVEL = 10`. After that each forge step gives 12% more life (imps 5%) and 7% more damage.
- A hero grows 49% in base hit from level 10 to 17 while enemy *level* stands still. Only the forge steps answer that.

| Hit, as share of plain life | Zone 2, L5 | Zone 3, L8 | Zone 4, L10 |
|---|---|---|---|
| Imp | 16% | 20% | 22% |
| Warlock shot | (none here) | 36% | 38% |
| Brute charge | 41% | 53% | 56% |
| Elite brute charge | 47% | 61% | 65% |

- The Warden's slam is 24% of plain life at level 10. A brute charge hurts more than twice as much.

### Inferences
- **Never let one stat add to both tree damage and the quench bonus.** Tree damage is already inside the quench. Strength must go into the damage group once.
- The forge starts *easier* than the Forge Depths: its factor is 1.6 x 1.07^step against 2.5. It passes the Depths at about step 7.

### Gaps
- The model skips movement, dodging, chain bursts and quench area, so real hordes will differ.
- No measured data on how often a person gets hit.

---

## What does the draft do at levels 5, 10 and 17?

### Takeaway
The draft is safe at level 5 and too strong from level 10. If Focus shortens **all** cooldowns, a converted caster tree doubles its Cleave damage. If it shortens only spells, damage rises 17 to 36%. Crit and leech lines are traps, and Strength is the best damage stat for nearly everyone.

### Cited Findings

Points per line in the draft: 6.5 at level 5, 9 at level 10, 12.5 at level 17 (Calc).

**Four lines of one stat, no tree** (Model)

| Stat | Level 5 | Level 10 | Level 17 | Verdict |
|---|---|---|---|---|
| Strength, Cleave hero | +18% | +25% | +35% | Best |
| Strength, Bolt and Flame Wave hero | +5 to 10% | +7 to 15% | +11 to 21% | Useful, through the quench |
| Focus, spells only, caster | +12 to 16% | +6 to 25% | +9 to 31% | Good, but uneven |
| Focus, spells only, Cleave hero | 0 | 0 | 0 | Dead |
| Focus on all cooldowns, Cleave hero | +12% | +18% | +25% | Too good: faster heat and folds too |
| Stamina | +21% life | +29% | +40% | Fine |
| Resilience | +17% effective life | +24% | +33% | Fine |
| Crit, 4 x 3% (guess) | +2 to 6% | +1 to 6% | +1 to 5% | **Trap** |
| Heat, 4 x 5% (guess) | +0 to 9% | +0 to 10% | +1 to 11% | Good for feel, small in damage |

**Whole builds against the same build today.** Tree nodes converted at equal value: 5% damage = 7 Strength, 7% spell = 14 Focus, 7% life = 9 Stamina, 3% less damage = 5 Resilience (guess; the draft gives no conversion). Attack = 4 Strength and up to 4 Focus lines. Tank = 4 Stamina and up to 4 Resilience lines. Even = spread over all four.

| Set | Level 5 | Level 10 | Level 17 |
|---|---|---|---|
| Attack, Focus on spells only | x1.12 to 1.26 | x1.17 to 1.34 | x1.27 to 1.36 |
| Attack, Focus on all cooldowns | up to x1.52 | up to **x1.95** | up to **x2.12** |
| Tank, effective life | x1.26 to 1.31 | x1.48 to 1.60 | x1.68 to 1.87 |
| Even, damage (spells only) | x1.05 to 1.21 | x1.02 to 1.23 | x1.15 to 1.23 |
| Even, effective life | x1.13 to 1.15 | x1.23 to 1.28 | x1.36 to 1.45 |

- **The Focus conversion alone is a gift.** 14 Focus equals 7% spell damage, plus 8% faster casts for free. The caster tree gains up to 14% before any item changes (Model).
- **Focus multiplies with itself:** spell output is (1 + 0.005F) x (1 + F/170). At 100 points that is x2.38, while Strength gives x1.70 (Calc).
- **Bolt cannot use it late.** Its floor of 0.35 s is reached at speed 1.57. A level-17 hero has 1.40 before the tree, so four Quick Hands nodes are enough (Calc).
- **Leech:** one line of 0.3% at level 10 gives 1.2 life a second. One imp hit takes 90. The full 1.2% gives 5 a second. Clearing a room already gives 15% of life at once (Calc; Code: `ArenaEngine.kt`). Leech only matters against the Warden: about 50% of a life over 43 s, my optimistic kill time.

**Outside sources**
- Predecessor uses the same shape for armour, 100/(100 + armour), and says every point is roughly 1% more effective health — [Predecessor wiki](https://predecessor.wiki.gg/wiki/Armor)
- Its cooldown stat is 100 x haste/(100 + haste) — [Predecessor wiki](https://predecessor.wiki.gg/wiki/Ability_Haste)
- In Path of Exile, forum players put the leech cap at 20% of maximum life a second, with 2% for each stack — [forum thread](https://pathofexile.com/forum/view-thread/2042938)

### Inferences
- F/(F+170) and R/(R+150) look like diminishing returns, but each point adds the same number of casts or the same effective life. The curve only avoids 100%. **It is not a balance cap.**
- Strength in the draft helps every hero, because all of them quench. That makes it close to always best.

### Gaps
- The draft has no crit or heat values, no tree conversion, and does not say which cooldowns Focus shortens. All three are my guesses above.

---

## Which existing rules multiply dangerously?

### Takeaway
Three combinations need a rule before stats go in: any cooldown stat that also touches Cleave or dash, heat lines with Sledge and Last Coal, and leech with Steam Jacket. Quick Dip loops are fast but already held by the 0.6 s quench wait.

### Cited Findings

Change with the draft's four lines at level 10 (Model unless marked):

| Rule | What happens | Danger |
|---|---|---|
| **Focus on all cooldowns** | Speeds up blows, and so heat, folds and quenches. The dash falls from 1.72 to 1.42 s at 36 points | **High**: spells only |
| **Swift** | A kill makes the skill ready in 0.16 s. If every blow kills, damage is x1.7 against no Swift. Cooldown then does nothing, but Strength decides whether blows kill | **High** in hordes |
| **Sledge + Last Coal + heat lines** | Living pieces give 8 x 3 x 3 = 72 heat a swing, then x (1 + heat). At +42% that is 102: cold to white in one blow (Calc) | **High**: cap heat |
| **Shut the Valve + Steam Jacket** | Already heals 1.1% of life a second, 1.25% with 20% more heat. With leech, 2.3 to 2.5% | Medium: shared healing cap |
| **Shut the Valve + Strength** | Burst is 9 x 2.2 x up to 2 for folds, so 39.6 blows at once. Strength adds +22%, no more than elsewhere, as folds stop at five | Medium |
| **Quick Dip + Three Strikes** | About 75 quenches a minute, one in four white. Strength +25%, Focus on spells 0%, heat 0%. The 0.6 s wait holds it | Low, if that wait never changes |
| **Red quench readies the dash** | Dash every 0.6 to 0.7 s with 0.34 s of safety. Already about half the time untouchable | Exists today. No dash stat |
| **Slow Roast** | Strongest burn wins and is kept alive, so one crit burn lasts. 12% more crit gave 0% | Crit chance is a trap here. Crit *damage* would be a full bonus |
| **Last Coal, Low Apron** | Work below half life. Less damage taken makes staying there safe; leech pulls the hero out | Medium with Resilience |
| **Running the Kiln x2, Mill x1.6, One Good Nail x2, Undertow x2** | They multiply the total. Stats lift them by the same share as everything else | Low by ratio, but they set the ceiling |
| **Bellows Plate, Slag Edge** | Use hero damage without the weapon, but with tree damage | Low |

Flaws of the great forge (Code: `FiringRules.kt`):
- **Full Kiln**, 40% more imps: leech for each enemy hit would grow with the crowd. Leech must be on or off, never per target.
- **Cold Draught**, blade cools after 0.8 s: shorter spell cooldowns largely cancel it for casters.
- **Brittle Steel:** no stat protects folds. Leave it so.
- **Slag Crust, Hungry Dark, Two Crowns:** no dangerous meeting found.

### Inferences
- Heavier blows cross thresholds. A weak imp has 117 life in the Depths. An average orange blow does 106 at level 10, so it does not kill. With 16% more it does 123, and Swift then fires on orange as well as white (Calc).

### Gaps
- Chain bursts in real hordes are not in the model. Test Swift with Strength in the engine first.

---

## Resistances: how should they work here?

### Takeaway
Use **one** stat, Resilience, shown as a percent against all damage. Every zone and forge step takes some of it away. It replaces the draft's R/(R+150). Separate fire and dark resistances would be nearly empty in Act 1.

### Cited Findings

**1. The honest damage kinds** (Code: `EnemyMoves.kt`, `MobAttacks.kt`, `Warden.kt`, `MobBrain.kt`)

| Kind | Attacks | From |
|---|---|---|
| **Blows** | CLAW, LEAP, SMASH, CHARGE, BASH; Warden COMBO, SLAM, RUSH and the SHOCK ring after the slam | Imps, brutes, shieldbearers, Warden |
| **Fire** | CINDERS (burning trail), LAST_EMBER (burst after death), Chain Gang's burning chains, Warden EMBER_RAIN and burning FLOOR | Powers and the Warden only |
| **Dark spells** | SHOT (the only enemy projectile), PIT, ASH_STEP | Warlocks and one power |
| None | MEND heals. Cold Iron and Heat Thief take heat, not life | |

- Share of dark damage among ordinary enemies, if all strike equally often (guess): **0% in zones 1 and 2, 16% in zone 3, 15% in zone 4** (Calc from the wave lists).
- Fire comes only from random powers and two of the Warden's five moves.
- Path of Exile does it this way: after each of two campaign parts all resistances fall by 30%, to 60% in total, and resistance can go below zero — [Path of Exile wiki](https://pathofexile.fandom.com/wiki/Resistance)

**2. The rule** (all numbers are guesses, checked by calculation)

- Shown value = items + tree. Works as: **effective = shown - pressure of the place**, held between -50% and +50%.
- Damage taken = damage x (1 - effective), then Braced Boots x0.85.
- One item line = 2 + 0.35 x level, rounded: **4% at level 5, 6% at level 10, 8% at level 17.**
- Iron Ribs keeps its 3% a node, 4 nodes. The fourth is reached after 8 points in Endurance.

| Place | Pressure |
|---|---|
| Ashford Fields | 0% |
| Old Mine | 5% |
| Burned Village | 10% |
| Forge Depths | 15% |
| Forge step s | 15% + 2.5% x s |
| Steps 1 / 4 / 8 / 12 | 17.5 / 25 / 35 / 45% |

**The base damage must fall at the same time**, or this only makes the game harder:

| Constant | Today | New |
|---|---|---|
| `HARDER_HITS` | 1 / 1.7 / 2.3 / 2.5 | 1 / 1.65 / 2.2 / 2.35 |
| `BOSS_HARDER` | 1.3 | 1.2 |
| `DAMAGE_PER_STEP` | 1.07 | 1.055 |

**3. What it feels like.** Damage taken compared with a hero without defence **today** (Calc). The last two columns are one elite-free brute charge as a share of plain life.

| Place | Keeps up with | Ignores it | Keeps up | Charge, ignores | Charge, keeps up |
|---|---|---|---|---|---|
| Zone 1, level 2 | nothing needed | x1.00 | x1.00 | no brutes | no brutes |
| Zone 2, level 5 | 1 line, 1 node = 7% | x1.02 | x0.95 | 41% | 38% |
| Zone 3, level 8 | 1 line, 2 nodes = 11% | x1.05 | x0.95 | 56% | 50% |
| Zone 4, level 10 | 2 lines, 2 nodes = 18% | x1.08 | x0.91 | 61% | 51% |

In the forge, today's column is a hero without defence, and all shares count from the forge's own base:

| Step | Keeps up with | Today | Ignores it | Keeps up | Charge, ignores | Charge, keeps up |
|---|---|---|---|---|---|---|
| 1 | 2 lines, 2 nodes = 18% | x1.07 | x1.24 | x1.05 | 45% | 38% |
| 4 | 3 lines, 3 nodes = 27% | x1.31 | x1.55 | x1.21 | 49% | 39% |
| 8 | 3 lines, 4 nodes = 33% | x1.72 | x2.07 | x1.57 | 59% | 45% |
| 12 | 4 lines, 4 nodes = 44% | x2.25 | x2.76 | x1.92 | 72% | 50% |

- At step 12 the hero who ignores it takes 44% more than the one who keeps up. Neither dies from one charge at full life. An elite charge (x1.15) would take 83% against 58%.
- Back in Ashford Fields, the step-12 hero has +44%. **That is the early and late difference the owner asked for.**

**4. The cost**

| Stage | Item lines | Tree nodes | Points to reach them |
|---|---|---|---|
| Act 1, zones 1 to 3 | 0 to 1 | 0 to 2 | up to 4 |
| Forge Depths | 2 of 8 | 2 | 4 |
| Forge steps 9 to 12 | 4 of 9 | 4 | 8 of 35 |

**5. Replace or beside?** Replace. Resilience *is* the resistance.

### Inferences
- With the draft's curve, a pressure on points would be hard to read. "Resilience 44%, this place takes 45%" fits one line on a phone.
- Percent resistance grows in worth near its cap: from 0%, one more point removes 1% of damage; at 50% it removes 2%. The +50% cap holds that. With four lines and four nodes the most a hero can show is 44%, so the cap is a guard for later acts.
- **When to split it:** give attacks a hidden kind now (blow, fire, dark), used only for colour and sound. Split into two stats when a later act makes fire and dark at least 30% of the damage (guess).
- If the owner insists on more than one now, take two at most: Resilience for blows, Ward for fire and dark. Ward would be a dead line in zones 1 and 2.

### Gaps
- How often each attack lands on a person is unknown, so the 15 to 16% is a rough guess.
- These numbers have not been played or run in the engine.

---

## How much should enemies change?

### Takeaway
With my values, ordinary enemies need about 4 to 11% more life and slightly lower base damage, because pressure takes over part of the danger. With the draft as written they would need far more, and heroes who skip stats would be punished.

### Cited Findings

Needed to keep an even hero where that hero is today (Calc from the tables above):

| | Level 5 | Level 10 | Level 17 |
|---|---|---|---|
| Draft, enemy life | x1.07 | x1.12 | x1.17 |
| Draft, enemy damage | x1.15 | x1.25 | x1.4 |
| My values, enemy life | x1.05 | x1.08 | x1.10 |
| My values, enemy damage | the pressure table | the pressure table | the pressure table |

**Proposed constants** (guess, first try):

| Constant | Today | New |
|---|---|---|
| `MORE_LIFE` | 1 / 1.15 / 1.3 / 1.4 | 1 / 1.2 / 1.4 / 1.55 |
| `BOSS_LONGER` | 1.35 | 1.5 |
| `LIFE_PER_STEP` | 1.12 | 1.13 (11% more at step 12) |
| Imps | unchanged | unchanged, so hordes still fall |

### Inferences
- Do not raise zone 1. A new hero has no lines there.
- The owner has approved today's harder Act 1 (`docs/GAME_MASTER.md`), so aim to match it for a hero with *mixed* lines.

### Gaps
- Only a bot run in the engine can confirm these.

---

## Recommended final values, caps and tests

### Takeaway
Five stats: Strength, Focus, Stamina, Resilience and Leech, plus Heat as a rare line. One point of Strength or Stamina is always half a percent. This gives a focused hero about 5 to 24% more damage and a mixed hero about 5 to 12%, instead of up to 112%.

### Cited Findings

**Points on a line:** 4 + 0.4 x level, rounded: 4 at level 1, 6 at level 5, 8 at level 10, 11 at level 17.

| Stat | Each point or line | Four lines at level 5 / 10 / 17 | Cap | Safe range |
|---|---|---|---|---|
| **Strength** | 0.5% Cleave and quench damage, added to tree damage once | +12 / 16 / 22% | 120 points in all | 0.4 to 0.6% |
| **Focus** | 0.4% Bolt and Flame Wave damage; spell cooldown F/(F+300) | +8 to 11 / 9 to 13 / 2 to 20% for a caster | cooldown 25%; today's floors stay | 0.3 to 0.5%; divisor 250 to 400 |
| **Stamina** | 0.5% life, added to tree life | +12 / 16 / 22% | 140 points | 0.4 to 0.6% |
| **Resilience** | 4 / 6 / 8% a line, minus the pressure of the place | see above | -50% to +50% | cap 40 to 60% |
| **Leech** | 0.4% of life a second for each line | full with 3 lines | 1.2% a second; with Steam Jacket at most 2.5% | cap 1 to 1.5% |
| **Heat** | 4% more heat a line | +16% | 60% with the tree | 3 to 5% |

(Strength, Focus and Stamina rows: Model and Calc. Leech, Heat and every cap: guess.)

**Whole builds with these values** (Model)

| Set | Level 5 | Level 10 | Level 17 |
|---|---|---|---|
| Tree conversion alone | x0.97 to 1.00 | x0.91 to 1.01 | x0.98 to 1.01 |
| Attack lines | x1.05 to 1.12 | x1.05 to 1.24 | x1.15 to 1.22 |
| Mixed lines | x1.03 to 1.07, life x1.06 | x0.96 to 1.12, life x1.07 | x1.06 to 1.11, life x1.08 to 1.11 |

**Items**
- Plain 1 line, Marked 2, Living 3, as in the draft. Never the same stat twice on one item.
- The present number stays. Lines follow the hero's level, as the number does today.
- Hilda's strength steps should **not** raise the lines, or two growths multiply (guess).

**Tree conversion**

| Old node | New node |
|---|---|
| 5% damage | 10 Strength |
| 7% spell damage | 10 Focus |
| 7% life | 14 Stamina |
| 3% less damage | 3% Resilience |
| Quick Hands, Warm Grip, Cold Water, Fed Flame, Keen Eye | **Leave as they are** |

Do not turn Cold Water (7% quench) into Strength: it would also raise Cleave.

**Rules that must hold**
1. Focus touches Bolt and Flame Wave only. Never Cleave, dash or the 0.6 s quench wait.
2. Leech runs for 1.5 s after a hit (guess), does not count targets, and burns, pools and echoes do not start it.
3. No crit line now. If one is wanted, let it work on the quench too, or it is worth under 1% for each 2% of chance.
4. Resilience is applied when the hero is hit: in `MobTurn.hurt` **and** in the separate enemy-shot code in `ArenaEngine.kt`.

**A weak spot in today's code.** Tree armour is applied once, when a zone starts, by lowering enemy damage (`enter` in `ArenaEngine.kt`). Enemies that join later through Cinder Call or Twice Cast (`minion` in `MobBrain.kt`) are made fresh. They miss the tree armour, but also `HARDER_HITS` and the forge step, so they hit far too softly. Rule 4 fixes the armour half; the other half needs its own fix.

**Tests to write**
1. Strength counts once in Cleave and once in the quench.
2. Focus leaves the cooldowns of Cleave, dash and quench unchanged, and never goes under the floors.
3. No legal set of items and nodes at levels 5, 10 and 17 gives more than 1.25 times today's damage for the same tree.
4. Leech gives the same with 1 and 20 targets, stops at the cap, and shares it with Steam Jacket.
5. One Living Sledge blow with Living Last Coal and full heat lines: decide whether cold to white is allowed, then lock it.
6. Effective Resilience equals the table for zones 1 to 4 and steps 1, 4, 8 and 12, and stays inside -50 to +50.
7. A shot, a blow, a floor burn and a called imp all respect Resilience.
8. Old saves without lines load, and keep their tree.
9. Bots, four kinds: no stats, Strength, mixed, defence. The mixed one should clear each zone within 10% of today's time. No bot that dodges should die in Act 1.
10. Swift with full Strength in the Old Mine and Full Kiln: at most 25% faster than today.

### Inferences
- **Order of work:** Resilience with pressure and the fix for called enemies first, then Strength and Stamina, then Focus, and leech last. Each step can be judged alone.
- Leech with one line stays small on purpose. Say so on the item: "0.4% life each second while fighting".

### Gaps
- Nothing here has been run in the real engine or played by a person.
- Whether the owner finds a 5 to 24% gain exciting enough is a question of feel. The safe ranges give room to go up.
