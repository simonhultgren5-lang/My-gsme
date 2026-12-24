# Path of Exile 1 and 2: stat math

Research date 2026-12-24. PoE 2 left early access with patch 1.0 in December 2026, so 0.x numbers are labelled as such.

**Reliability labels**
- [OFFICIAL] = Grinding Gear Games (GGG) post or staff statement, read through a page summariser, so treat short quotes as near-verbatim.
- [DATA] = game-data site (poedb, poe2db, wikily).
- [GUIDE] = third-party guide or a reprint of patch notes.
- [PLAYER] = forum post by a player.
- [CALC] = my arithmetic from a cited number or formula.

**Source limits**
- poewiki.net and poe2wiki.net returned "Access Denied" to automated readers. Nothing here comes directly from them.
- The official PoE 2 1.0 notes (pathofexile2.com/community/post/683) need JavaScript. 1.0 facts come from third-party reprints, which were long and only partly read.

## Resistances: caps, campaign penalties, item values and the gate/tax debate (owner priority)

### Takeaway
Both games cap resistance at 75%, allow at most 90%, and subtract 60 points by endgame. The player therefore needs 135% per element to stay capped. That makes a clear early/endgame gate, but players complain it is a mandatory tax rather than a feeling of power.

### Cited Findings
**Caps**

| | PoE 1 | PoE 2 (1.0) |
|---|---|---|
| Default cap | 75% | 75% (fire, cold, lightning, chaos) |
| Hard cap with "maximum resistance" bonuses | 90%, since 3.6.0 | 90% |
| Floor | no minimum found; can go negative | no floor stated; negative means extra damage taken |

- PoE 1 default — [poedb](https://poedb.tw/us/Character_class) [DATA]; PoE 1 hard cap, 3.6.0 date and no floor — [Fandom wiki](https://pathofexile.fandom.com/wiki/Resistance)
- PoE 2 caps — [ConquestCapped, 13 Dec 2026](https://conquestcapped.com/guides/path-of-exile-2/resistances/) [GUIDE]; negative example: -17% fire = 17% more fire damage — [Mobalytics](https://mobalytics.gg/poe-2/guides/resistances) [GUIDE]

**Campaign penalty**

| Game | Step | Running total | Affects |
|---|---|---|---|
| PoE 1 (since 3.0.0) | finish Act 5 | -30% | all resistances |
| PoE 1 | finish Act 10 | -60% | all resistances |
| PoE 2 1.0 | area level 16 | -10% | elemental only |
| PoE 2 1.0 | area level 33 | -20% | elemental only |
| PoE 2 1.0 | area level 45 | -30% | elemental only |
| PoE 2 1.0 | area level 54 | -40% | elemental only |
| PoE 2 1.0 | area level 60 | -50% | elemental only |
| PoE 2 1.0 | area level 65 (endgame maps) | -60% | elemental only |

- PoE 1 — [Fandom wiki](https://pathofexile.fandom.com/wiki/Resistance)
- PoE 2 — [ConquestCapped resistances](https://conquestcapped.com/guides/path-of-exile-2/resistances/). Its [gearing guide](https://conquestcapped.com/guides/path-of-exile-2/poe-2-gearing-guide/) lists the same ladder by act: Act 1 0%, Act 2 -10%, up to Act 6 -50%, maps -60% [GUIDE]
- PoE 2 campaign rewards give some back: +10% cold (Act 1), +10% lightning (Act 2), +10% fire (Act 3), plus three Act 4 choices of +5%. Maps then need about 120% per element from gear and passives — [ConquestCapped](https://conquestcapped.com/guides/path-of-exile-2/resistances/) [GUIDE]. (120% assumes +15% to that element [CALC].)
- Suggested PoE 2 pacing: keep elemental resistances above 30-40% while levelling, cap them for the first maps, then hold a 20-30% buffer above the cap — [ConquestCapped gearing](https://conquestcapped.com/guides/path-of-exile-2/poe-2-gearing-guide/) [GUIDE]

**How much one item line gives, by item level**

Fire resistance suffix. Cold and lightning use the same PoE 2 values, unlocked 0-2 item levels apart.

| Item level (PoE 1) | PoE 1 roll | Item level (PoE 2) | PoE 2 roll |
|---|---|---|---|
| 1 | 6-11% | 1 | 6-10% |
| 12 | 12-17% | 12 | 11-15% |
| 24 | 18-23% | 24 | 16-20% |
| 36 | 24-29% | 36 | 21-25% |
| 48 | 30-35% | 48 | 26-30% |
| 60 | 36-41% | 60 | 31-35% |
| 72 | 42-45% | 71 | 36-40% |
| 84 | 46-48% | 82 | 41-45% |

- PoE 1 — [poedb](https://poedb.tw/us/Resistance) [DATA]; PoE 2 (belt list) — [wikily](https://wikily.gg/path-of-exile-2/modifiers/belts) [DATA]; the PoE 2 top tier matches [outof.games](https://outof.games/realms/poe2/mods/fireresist8/)

PoE 2 chaos resistance suffix is weaker and starts later — [wikily](https://wikily.gg/path-of-exile-2/modifiers/belts) [DATA]:

| Item level | 16 | 30 | 44 | 56 | 68 | 81 |
|---|---|---|---|---|---|---|
| Roll | 4-7% | 8-11% | 12-15% | 16-19% | 20-23% | 24-27% |

- PoE 2 ring bases carry resistance outside the suffix budget: ruby/sapphire/topaz 20-30% to one element (levels 8/12/16), amethyst 7-13% chaos (level 20), prismatic 7-10% to all elements (level 35) — [poe2db](https://poe2db.tw/us/Rings) [DATA]
- Maximum resistance is rare. PoE 1 shields: +1% (item level 68), +2% (75), +3% (81) maximum fire — [poedb](https://poedb.tw/us/Resistance) [DATA]
- Other PoE 2 sources: runes in armour sockets, passives, auras — [ConquestCapped](https://conquestcapped.com/guides/path-of-exile-2/resistances/) [GUIDE]

**Attacks on resistance (PoE 2 1.0)**
- Exposure lowers a monster's elemental resistances by 30% for 4 s and can push below 0%. It is 15% weaker on magic, 30% on rare and 50% on unique monsters — [ConquestCapped](https://conquestcapped.com/guides/path-of-exile-2/resistances/) [GUIDE]. It was 20% before 1.0 — [Kami-Labs](https://kami-labs.fr/en/path-of-exile-2/patch-notes-path-of-exile-2-1-0/) [GUIDE]
- Penetration affects only hits and stops at 0%. Endgame map modifiers give monsters 6-16% elemental penetration, and some lower the player's maximum by 3-10% — [ConquestCapped](https://conquestcapped.com/guides/path-of-exile-2/resistances/) [GUIDE]
- Resistance above the cap is useful because it absorbs curses, exposure and map penalties — [ConquestCapped](https://conquestcapped.com/guides/path-of-exile-2/resistances/) [GUIDE]

**What the developers say**
- Zizaran Q&A, Apr 2025: resistances were designed to balance around 0% during the campaign. What matters is player power relative to monster power, so weakening monsters may be a better fix than strengthening players. Resistance runes may be revisited — [Maxroll summary, paraphrase not transcript](https://maxroll.gg/poe2/news/zizarans-developer-qa-writeup)
- 3.16.0: GGG strengthened some elemental defences because characters relying only on armour are not protected against elemental damage — [GGG 3.16.0 notes](https://pathofexile.com/forum/view-thread/3186390) [OFFICIAL]

**What players say [all PLAYER; a few vocal posters, not a survey]**

Against:
- "Increasing your resistance never really felt like powering up your character" (MantisCore) — [thread, Dec 2024](https://www.pathofexile.com/forum/view-thread/3629096)
- Resistances should not be part of power progression "because everyone has to get it" (diarmuidtherat) — [same thread](https://www.pathofexile.com/forum/view-thread/3629096)
- The curve is backwards: the first point should be the most valuable (LVSviral). The poster's complaint is the scaling, not having resistances at all — [same thread](https://www.pathofexile.com/forum/view-thread/3629096)
- Swapping one item can lose a +35 resistance suffix, which punishes upgrades (LVSviral) — [page 5](https://www.pathofexile.com/forum/view-thread/3629096/page/5)
- The penalty "just breaks character progression"; suggested alternative is to raise monster elemental damage by act instead (LaGueuze) — [thread, Dec 2024](https://www.pathofexile.com/forum/view-thread/3629841)
- Negative resistance "restricts what you can do with items" — [PoE 1 thread, Sep 2022](https://pathofexile.com/forum/view-thread/3313911)

For:
- "thats literally what the game is designed around, its a loot game" (Snorkle_uk) — [thread](https://www.pathofexile.com/forum/view-thread/3629096)
- "It's a gear check" that serves a purpose, though it "could be fulfilled in more fun and exciting ways" (crazyfingers619) — [thread](https://www.pathofexile.com/forum/view-thread/3629841)
- It forces balanced builds instead of all-in damage (Rakushi) — [thread](https://pathofexile.com/forum/view-thread/3313911)
- Runes ease the problem because they are not tied to prefixes and suffixes (JabbatheHoff) — [page 5](https://www.pathofexile.com/forum/view-thread/3629096/page/5)

### Inferences
Damage taken = `hit * (1 - resistance)`. All [CALC]:

| Resistance | Damage taken | Survivable hit vs 0% |
|---|---|---|
| -60% | 160% | 0.63x |
| 0% | 100% | 1x |
| 40% | 60% | 1.67x |
| 75% | 25% | 4x |
| 80% | 20% | 5x |
| 90% | 10% | 10x |

- An endgame player with no resistance takes 6.4x the elemental damage of a capped one (160% / 25%). That is the size of the gate.
- Each point is worth more near the cap: 0 to 10% cuts damage taken by 10%, 65 to 75% cuts it by 29%. This is the "backwards curve" complaint, and it is why max-resistance bonuses must be rare.
- The tax: PoE 2 needs about 3 x 120 = 360 points. At about 40 per suffix that is 9 suffixes. Eight armour and jewellery slots have 24 suffixes, so about 38% are spent on staying even, before chaos resistance. Resistance ring bases lower this.
- The gate works because three things move together: the penalty steps up, better tiers unlock with item level, and fixed-damage content assumes a capped player.
- Ways to keep the gate but cut the tax (design suggestions):
  1. Use a smaller penalty (e.g. -10 per region, -30 total) so 4-5 lines are enough.
  2. Offer resistance outside normal lines: sockets, item bases, campaign rewards.
  3. Add an "all elements" line, weaker per element.
  4. Or use a rating with diminishing returns, `R / (R + k * enemy_level)`, so old gear fades gradually with no visible penalty.
  5. Warn the player before each penalty step and show the capped and uncapped value.

### Gaps
- No direct GGG quote found saying resistance is an intentional early/endgame gate, or answering the "tax" criticism.
- All-elements suffix tiers and PoE 1 chaos tiers not retrieved.
- PoE 2 values come from belt lists; whether every slot shares the same tiers was not checked.

## Attributes: what each point gives, and why it changed

### Takeaway
PoE 1 attributes give a flat stat plus a percentage scaler. PoE 2 cut the scaler and kept one flat stat, so attributes are now mainly a gate for gear and skills. I found no GGG statement explaining why.

### Cited Findings
| Attribute | PoE 1 (guide dated Aug 2022, patch not named) | PoE 2 (1.0) |
|---|---|---|
| Strength | per 10: +5 max life, 2% increased melee physical damage | per 1: +2 max life |
| Dexterity | per 10: +20 accuracy, 2% increased evasion | per 1: +6 accuracy (sources conflict, below) |
| Intelligence | per 10: +5 max mana, 2% increased max energy shield | per 1: +2 max mana |

- PoE 1 column — [Maxroll](https://maxroll.gg/poe/getting-started/attributes-for-beginners) [GUIDE]
- PoE 2 column — [ConquestCapped, 13 Dec 2026](https://conquestcapped.com/guides/path-of-exile-2/leech-culling/) and [Mobalytics, Sep 2026](https://mobalytics.gg/poe-2/guides/attributes) [GUIDE]
- Conflict on Dexterity: patch 0.3.0 raised it to +6 accuracy (previously +5) — [GGG 0.3.0 notes](https://de.pathofexile.com/forum/view-thread/3826682) [OFFICIAL]. A database copy from Nov 2026 says +8 — [poe2db](https://poe2db.tw/us/Attributes) [DATA]. Unresolved.
- PoE 2 attributes do not come from levelling. They come from class start, passive nodes, gear, runes and some quests; gem and gear requirements are the main reason to invest — [ConquestCapped](https://conquestcapped.com/guides/path-of-exile-2/leech-culling/) [GUIDE]
- PoE 2 travel nodes give +5 to an attribute the player picks — [Mobalytics](https://mobalytics.gg/poe-2/guides/attributes) [GUIDE]
- PoE 2 0.3.0 lowered attribute requirements on gear and gems, averaging about 20-25% less in endgame. Lacking attributes for a support now disables only that support, not the whole skill — [GGG 0.3.0 notes](https://de.pathofexile.com/forum/view-thread/3826682) [OFFICIAL]
- Item numbers stay small: about 9 intelligence on an item, against about 200 in Diablo 4 — [PC Gamer, Nov 2024](https://pcgamer.com/games/rpg/we-dont-have-to-worry-about-trillions-of-damage-path-of-exile-2-is-trying-to-avoid-diablo-4s-game-breaking-damage-numbers-director-says)

### Inferences
- Per point, PoE 2 gives 4x the life and 4x the mana of PoE 1 (2 vs 0.5), but no damage, evasion or energy shield scaling [CALC].
- Principle: attribute = small safe flat bonus + equip gate. Put build-defining scaling elsewhere.

### Gaps
- No developer statement found on why the percentage bonuses were dropped. Do not attribute a reason to GGG.

## Life leech: rates, caps, PoE 1 vs PoE 2, and what went wrong

### Takeaway
PoE 1 stacks many slow leeches under three limits: size per hit, rate per leech, and total rate. PoE 2 (since 0.5.0) runs only the single strongest leech, over 1 second, and ignores hit damage above 40,000.

### Cited Findings
**PoE 1**
- Gear rolls are tiny, e.g. (0.2-0.4)% of physical attack damage leeched as life — [poedb](https://poedb.tw/us/Leech) [DATA]
- One instance recovers at 2% of the maximum resource per second. Total rate cap is 20%/s for life and mana, 10%/s for energy shield. One instance restores at most 10% of the maximum — [Mark_GGG, 2019, on patch 3.6.0](https://devtrackers.gg/pathofexile/p/4ffde9ef-could-it-be-just-poor-wording-when-it-comes-to-leech-length-nerf) [OFFICIAL]
- Game data agrees: 1200% per minute (20%/s) for life and mana, 600% per minute (10%/s) for energy shield — [poedb](https://poedb.tw/us/Character_class) [DATA]
- The 3.6.0 notes give the 10%-per-instance cap with an example: 4,000 life allows at most 400 leeched per hit — [poedb copy](https://poedb.tw/Version_3.6.0)
- A maximum-size instance lasts 5 s, and about 10 instances reach the total cap — [forum, Jan 2022](https://www.pathofexile.com/forum/view-thread/3228235) [PLAYER]

PoE 1 formulas [CALC from the above]:
```
instance_total = min(hit_damage * leech%, 10% * max_life)
instance_rate  = 2% * max_life per second
duration       = instance_total / instance_rate        (max 5 s)
total_rate     = min(instances * 2%, 20%) * max_life per second
```

**PoE 2**
- Each leech pays out over 1 second. Only the highest-rate leech per resource applies; they do not add up — [Mobalytics 0.5 notes](https://mobalytics.gg/poe-2/guides/0-5-patch-notes); still true in [the 1.0 guide](https://conquestcapped.com/guides/path-of-exile-2/leech-culling/) [GUIDE]
- Earlier there was no limit on simultaneous instances — [Mobalytics, Sep 2025](https://mobalytics.gg/poe-2/guides/leech) [GUIDE, superseded]
- Since 0.5.0, a hit above 40,000 total damage counts as 40,000 for leech — [Mobalytics 0.5 notes](https://mobalytics.gg/poe-2/guides/0-5-patch-notes) [GUIDE]
- Percentages look far bigger than in PoE 1. Item suffix tiers run from 6-6.9% (item level 21) to 9-9.9% (item level 65) of physical attack damage as life; mana 5-5.9% to 8-8.9% — [poe2db](https://poe2db.tw/Leech) [DATA]
- Leech supports give 12% / 16% / 16% life (tiers I/II/III) and 8% mana — [ConquestCapped, 1.0](https://conquestcapped.com/guides/path-of-exile-2/leech-culling/) [GUIDE]
- Monsters have a hidden leech resistance that rises with level. Example: 85 physical damage, 20% resistance, 6.8 life over 1 s (fits a 10% leech); leech stops when the resource is full unless a modifier says otherwise — [Mobalytics](https://mobalytics.gg/poe-2/guides/leech) [GUIDE]

PoE 2 formula, 0.5.0 onward [CALC from the above]:
```
leech_total = min(hit_damage, 40000) * physical_share * leech% * (1 + increased) * more * (1 - monster_leech_resist)
paid over 1 s; only the strongest instance per resource is active
```

**What went wrong (evidence trail)**
- 3.0.0 narrowed instant leech: the instant-leech keystone was limited to life, and instant energy shield leech was removed from some uniques. No reason given — [poedb copy](https://poedb.tw/us/Version_3.0.0)
- 3.7.0: GGG had hoped to simplify and rework leech, but called it "such an extreme change that it would disorient too many players". The goal included "much more reward for investment" — [GGG, Balance in Legion](https://pathofexile.com/forum/view-thread/2512662) [OFFICIAL]
- 3.16.0: base energy shield recharge rose from 20% to 33% per second because the shield was mostly used with leech and regeneration, leaving recharge underused — [GGG](https://pathofexile.com/forum/view-thread/3186390) [OFFICIAL]
- Zizaran Q&A, Apr 2025: tanky characters without immortal builds are hard to allow, mainly because high life recovery makes attrition combat impractical — [Maxroll summary](https://maxroll.gg/poe2/news/zizarans-developer-qa-writeup). This is the closest developer reasoning found; it is about recovery in general.
- One overview says 0.5.0 removed all instant leech — [Vulkk](https://vulkk.com/2026/05/22/path-of-exile-2-patch-0-5-0-changes-overview/) [GUIDE]. poe2db still lists "(8-15)% of Leech is Instant" on jewels — [poe2db](https://poe2db.tw/Leech) [DATA]. Unresolved.
- Opposite failure: a player with 6% life leech said it did nothing noticeable; others guessed at hidden monster resistance — [forum, Apr 2025](https://pathofexile.com/forum/view-thread/3764295) [PLAYER]

### Inferences
- Leech scales with damage, and damage grows faster than life, so uncapped leech tends towards a full heal on every hit. Each fix caps a different variable: rate, size per hit, number of instances, counted damage.
- Instant leech is the riskiest form because it skips every per-second cap.
- A cap in % of max life per second survives number growth. A flat cap such as 40,000 needs retuning.
- Hidden leech resistance makes the tooltip misleading. A visible cap is easier to understand.

### Gaps
- No GGG quote found that says outright "leech was too strong", and no stated reason for the 0.5.0 rework.
- No total %-of-life-per-second leech cap was found for PoE 2.
- The monster leech resistance curve was not found.

## Armour, evasion and block

### Takeaway
Armour is strong against small hits and weak against big ones. Evasion has diminishing returns against accuracy. Block is a capped chance. Every layer has a ceiling below 100%.

### Cited Findings
**Armour**
- PoE 1 since 3.16.0: `reduction = A / (A + 5 * hit)` [CALC: reproduces both GGG examples]. 10,000 armour against a 2,000 hit went from 33% to 50%; 25,000 armour against a 5,000 hit gives 50%, where 50,000 was needed before. The old values fit a constant of 10. Reason: armour did not give enough defence with low to medium investment — [GGG 3.16.0 notes](https://pathofexile.com/forum/view-thread/3186390) [OFFICIAL for the examples]
- PoE 2: `reduction = A / (A + 10 * hit)`; physical reduction from all sources is hard-capped at 90% — [Mobalytics, Sep 2025](https://mobalytics.gg/poe-2/guides/armour) [GUIDE, 0.3 era]
- Error in that guide: it says armour can stop at most about a fifth of its value (20,000 armour stops 4,000). With a constant of 10 the limit is one tenth, 2,000 [CALC]. One fifth matches the PoE 1 constant.
- PoE 2 modifiers can apply a share of armour to elemental hits, calculated before resistances. Access was widened in 0.3 so armour was less one-dimensional — [Mobalytics 0.3 armour](https://mobalytics.gg/poe-2/guides/0-3-armour-buffs) [GUIDE]
- PoE 2 0.5.0 raised armour and evasion from gear by about 33% at level 65, tapering to 15% at level 80+ — [Mobalytics 0.5 notes](https://mobalytics.gg/poe-2/guides/0-5-patch-notes) [GUIDE]. [Vulkk](https://vulkk.com/2026/05/22/path-of-exile-2-patch-0-5-0-changes-overview/) thought the increase had not made it into the patch.

| Armour / hit size | PoE 1 (x5) | PoE 2 (x10) |
|---|---|---|
| 1 | 16.7% | 9.1% |
| 5 | 50% | 33.3% |
| 10 | 66.7% | 50% |
| 20 | 80% | 66.7% |

[CALC]

**Evasion**
- PoE 1: evade chance is limited to 0-95%. A worked example uses `hit = Acc / (Acc + (Eva/4)^0.8)` — [Fandom wiki](https://pathofexile.fandom.com/wiki/Evasion). The page says it has been out of date since 3.7.0, so these constants are NOT current.
- PoE 1 3.16.0: evasion needed for 75% evade against a tier 16 map monster fell from 49,000 to 24,200; for 50% against a tier 1 map monster, from 6,650 to 4,275 — [GGG 3.16.0 notes](https://pathofexile.com/forum/view-thread/3186390) [OFFICIAL]
- PoE 2: `evade = 1 - (1.25 * Acc) / (Acc + 0.3 * Eva)`, capped at 95% — [Mobalytics, Sep 2025](https://mobalytics.gg/poe-2/guides/evasion) [GUIDE]. 0.3.0 lowered the share of hits evaded and let evasion work on all hits except red-flash boss skills — [GGG](https://www.pathofexile.com/forum/view-thread/3826682) [OFFICIAL]
- [CALC] PoE 2 evade by evasion/accuracy ratio: 1x = 3.8%, 5x = 50%, 10x = 68.8%, 80x = 95%.
- Evasion is not pure luck. A counter starts at 0-99, each attack adds its hit chance, and at 100 the attack lands and 100 is subtracted. It re-rolls after 100 server ticks (about 3.33 s) — [PoE 2](https://mobalytics.gg/poe-2/guides/evasion), [PoE 1](https://pathofexile.fandom.com/wiki/Evasion)
- PoE 2 deflection (partial evade): `chance = 150% * (1 - Acc / (Acc + 0.12 * Deflect))`, capped at 95%; a deflected hit deals 40% less by default — [Mobalytics, Dec 2026](https://mobalytics.gg/poe-2/guides/deflection) [GUIDE]
- PoE 1 spell suppression (added 3.16.0): chance, stackable to 100%, to halve spell damage, because "Evasion provides no defence against Spells" — [GGG](https://pathofexile.com/forum/view-thread/3186390) [OFFICIAL; later changes not checked]

**Block**
- PoE 1: 75% maximum for attack block and for spell block — [poedb](https://poedb.tw/us/Character_class) [DATA]
- PoE 2: base maximum cut from 75% to 50% in 0.3.0 for players, minions and monsters — [GGG](https://www.pathofexile.com/forum/view-thread/3826682) [OFFICIAL]
- PoE 2 hard cap is 90%. Shield value is base x (1 + increased): 26% base with 50% increased = 39%. A raised shield blocks non-boss hits from the front but fills a stun bar; when full, the player is stunned for 3 s — [Mobalytics, Dec 2025](https://mobalytics.gg/poe-2/guides/block) [GUIDE]

### Inferences
- The ratio form A/(A + k*hit) can never reach 100% and is tuned with one constant.

### Gaps
- Current PoE 1 evasion constants not verified. PoE 1's 90% physical reduction cap not sourced.
- PoE 2 armour and evasion constants are from Sep 2025 guides. No later change was seen, but the 0.5 and 1.0 texts were only partly read.

## Cooldown recovery, attack speed, crit chance and crit damage

### Takeaway
Bonuses add up first, then scale the base. Cooldown divides rather than subtracts, so it can never reach zero. Crit needed the biggest correction: PoE 2 1.0 removed nearly all increased crit chance from the passive tree.

### Cited Findings
- Cooldown: `cooldown = base / (1 + increased recovery)`. 100% increased halves it. No cap is mentioned — [Mobalytics, Dec 2026](https://mobalytics.gg/poe-2/guides/cooldown) [GUIDE, PoE 2]
- PoE 1: a server tick is 33 ms and cooldowns round up to multiples of 33 ms — [wiki text pasted in forum, Aug 2023](https://www.pathofexile.com/forum/view-thread/3419792) [PLAYER relaying wiki]
- PoE 2 1.0: most cooldown skills start their cooldown when the effect begins, so an interrupted cast is not wasted — [Kami-Labs](https://kami-labs.fr/en/path-of-exile-2/patch-notes-path-of-exile-2-1-0/) [GUIDE]
- Attack speed is often tuned per skill as a share of base attack speed. PoE 1 3.7.0 did this for most melee skills — [GGG](https://pathofexile.com/forum/view-thread/2512662). PoE 2 example: one slam went from 65% to 35% (0.3.0) — [GGG](https://de.pathofexile.com/forum/view-thread/3826682) — then to 40% (0.4.0) — [GGG](https://www.pathofexile.com/forum/view-thread/3883495) [OFFICIAL]
- PoE 1 3.7.0 cut one support gem to just over half its attack speed multiplier because it was "far too large an attack speed multiplier for a single gem" — [GGG](https://pathofexile.com/forum/view-thread/2512662) [OFFICIAL]
- Too much attack or cast speed can cause mana problems, a natural brake — [Maxroll, PoE 2, Dec 2024](https://maxroll.gg/poe2/getting-started/damage-scaling) [GUIDE]
- Crit chance: `(base + added) * (1 + increased)`. PoE 1: 5% base, +1% added, 50% increased = 9% — [Fandom wiki](https://pathofexile.fandom.com/wiki/Critical_strike). PoE 2: 7% base with 75% increased = 12.25% — [Mobalytics, Dec 2026](https://mobalytics.gg/poe-2/guides/critical-hits) [GUIDE]
- Base crit comes from the weapon for attacks and from the skill gem for spells — [Mobalytics](https://mobalytics.gg/poe-2/guides/critical-hits) [GUIDE]
- Base crit damage: PoE 1 = 150% of normal — [poedb](https://poedb.tw/us/Character_class) [DATA]. PoE 2 = +100% bonus (200% of normal) for players and minions, +60% for monsters. "100% increased" doubles the bonus to +200% (300% of normal) — [Mobalytics](https://mobalytics.gg/poe-2/guides/critical-hits) [GUIDE]
- PoE 2 0.3.0 cut the top weapon crit damage roll from +39% to +25% — [GGG](https://de.pathofexile.com/forum/view-thread/3826682) [OFFICIAL]
- PoE 2 1.0 removed almost all increased crit chance from the tree, to align crit with other damage options and stop 100% crit being easy to reach. Most removed nodes became conditional damage — [PoE Vault](https://www.poe-vault.com/poe2/news/path-of-exile-2-1-0-patch-notes-the-biggest-changes) [GUIDE]. Crit chance can no longer roll on jewels — [Notebookcheck](https://www.notebookcheck.net/Path-of-Exile-2-1-0-patch-notes-reveal-sweeping-balance-changes-and-major-nerfs-to-critical-strike-builds.1471383.0.html)

### Inferences
- Average crit factor = 1 + chance x bonus. At 100% crit, PoE 2's base doubles damage; with +300% bonus it is 4x [CALC]. Chance and bonus multiply each other, so at least one must be scarce.
- Cooldown recovery adds uses linearly: +10% recovery always adds 10% of the base use rate [CALC].

### Gaps
- No source found stating a numeric cap for attack speed, cooldown recovery or crit chance (100% is the logical ceiling for crit). Unverified.

## "Increased" versus "more"

### Takeaway
All "increased" bonuses add into one bucket, so each new one is worth less. Each "more" bonus multiplies on its own, and most come from support gems.

### Cited Findings
- "Increased" modifiers to the same value stack additively; "more" is multiplicative — [Mark_GGG, Apr 2014](https://www.pathofexile.com/forum/view-thread/892570) [OFFICIAL, PoE 1]
- PoE 2 works the same. Two 20% increased = 1.4x, so the second adds only 16.67%. Two 20% more = 1.44x. Two 80% increased = 2.6x, against 3.24x if they multiplied — [Maxroll](https://maxroll.gg/poe2/getting-started/damage-scaling) [GUIDE]
- "More" comes mostly from support gems; "increased" from passives and gear. "Gain X% as extra" damage adds with itself and multiplies with the rest — [Maxroll](https://maxroll.gg/poe2/getting-started/damage-scaling) [GUIDE]
- Game director Jonathan Rogers: "Our numbers don't scale as fast as some games' do and they don't go quite as exponential"; he does not expect to need a number squish — [PC Gamer, Nov 2024](https://pcgamer.com/games/rpg/we-dont-have-to-worry-about-trillions-of-damage-path-of-exile-2-is-trying-to-avoid-diablo-4s-game-breaking-damage-numbers-director-says)

Assembled formula [CALC from cited parts; order simplified]:
```
hit = (base + added) * (1 + sum(increased) - sum(reduced)) * product(1 + more) * product(1 - less)
dps = hit * hits_per_second * (1 + crit_chance * crit_bonus)
```

### Inferences
- Value of +50% increased by what you already have: at 0% = +50% damage; at 100% = +25%; at 300% = +12.5% [CALC]. This rewards spreading into speed, crit and added damage.
- Five 30% "more" sources = 3.71x; the same five as "increased" = 2.5x [CALC]. Limit the number of "more" slots, not only their size.

### Gaps
- No official full order of operations was retrieved.

## Item affixes

### Takeaway
Rarity sets the number of lines, item level sets the best tier, base type and slot set which lines can appear, and modifier groups stop duplicates.

### Cited Findings
| Rarity | Prefixes | Suffixes | Total |
|---|---|---|---|
| Normal | 0 | 0 | 0 |
| Magic | 1 | 1 | 2 |
| Rare | 3 | 3 | 6 |
| Rare jewel (PoE 2) | 2 | 2 | 4 |
| Unique | fixed, sometimes more than 6 | | |

- Table — [Mobalytics](https://mobalytics.gg/poe-2/guides/item-modifiers) and [RankedBoost, patch 1.0](https://rankedboost.com/path-of-exile-2/crafting/mod-tiers/) [GUIDE, PoE 2]. PoE 1 matches on totals: magic one or two, rares up to six — [poedb](https://poedb.tw/us/Items) [DATA]
- In PoE 2 most gear can roll every tier at item level 82; wands and staves at 80; flasks at 83; jewels have no gate. Two modifiers of the same group cannot share an item — [RankedBoost](https://rankedboost.com/path-of-exile-2/crafting/mod-tiers/) [GUIDE]
- Tier ladder example, PoE 2 1.0, flat life (prefix) on Strength body armour, 13 tiers — [RankedBoost](https://rankedboost.com/path-of-exile-2/crafting/mod-tiers/) [GUIDE]:

| Tier | Life | Item level |
|---|---|---|
| 13 | 10-19 | 1 |
| 12 | 20-29 | 6 |
| 11 | 30-39 | 16 |
| 10 | 40-59 | 24 |
| 9 | 60-79 | 33 |
| 8 | 80-99 | 38 |
| 7 | 100-119 | 46 |
| 6 | 120-139 | 54 |
| 5 | 140-159 | 60 |
| 4 | 160-179 | 65 |
| 3 | 180-199 | 70 |
| 2 | 200-224 | 75 |
| 1 | 225-250 | 80 |

**Which slot rolls what (PoE 2, partial)** — [Mobalytics, Nov 2024](https://mobalytics.gg/poe-2/guides/equipment-guide) and [IGGM, patch 0.5](https://www.iggm.com/news/poe-2-patch-0-5-0-best-gear-affixes-guide-top-mods-for-every-equipment-slot) [GUIDE; IGGM is an item seller]

| Slot | Named modifiers |
|---|---|
| Weapon | damage lines; caster weapons: skill levels, cast speed, crit chance |
| Helmet | life, resistances, defences, crit chance, minion levels |
| Body | life, resistances, defences, attributes, Spirit |
| Gloves | defences, life, resistances, attack speed, melee or projectile levels |
| Boots | movement speed (35% is the sought-after roll), life, resistances, attributes |
| Ring | flat damage to attacks (prefix), resistances (suffix), attributes, life, mana, accuracy, attack and cast speed |
| Amulet | attributes, resistances, life, crit chance, crit damage, Spirit, skill levels |
| Belt | life, resistances, charm slots |

- Defence type follows the armour base: Strength body armour rolls armour, not evasion or energy shield — [Mobalytics](https://mobalytics.gg/poe-2/guides/equipment-guide) [GUIDE]

### Inferences
- The prefix/suffix split means life (prefix) competes with other prefixes, not with resistances (suffixes).
- Keeping a must-have stat on one slot (movement speed on boots) gives that slot an identity, but makes other rolls there feel dead.

### Gaps
- No full slot-by-modifier table with weights was retrieved for either game. Get one before copying slot rules exactly.
- PoE 1's 3/3 prefix/suffix split was not directly sourced here (only the six total).

## How items, passive tree and skills/supports divide the work

### Takeaway
Items give flat base values, the tree gives additive scaling and rule changes, and support gems give most of the multipliers.

### Cited Findings
- PoE 2 1.0 tree by one guide's count: about 305 attribute nodes, 3,000 small, 1,050 notables, 38 keystones, 63 jewel sockets. Points: 123 at level 100 (99 from levels, 24 from quests), plus 8 ascendancy points in a separate pool and 24 campaign weapon-set points. Most characters stop around level 90-95 — [ConquestCapped](https://conquestcapped.com/guides/path-of-exile-2/passive-tree/) [GUIDE]
- Node size example: small = +10% increased spell damage; notable = 20% increased spell damage, 5% cast speed and +20 intelligence; one keystone includes 40% more attack damage — [Mobalytics, Oct 2024](https://mobalytics.gg/poe-2/guides/passive-skill-tree) [GUIDE, pre-release values]
- A keystone trades a strength for a cost, e.g. 50% more leech for 67% slower payout — [Mobalytics 0.5](https://mobalytics.gg/poe-2/guides/0-5-patch-notes) [GUIDE]
- PoE 2 1.0 removed jewel sockets from the main attribute highways, to reward investment and improve connectivity — [PoE Vault](https://www.poe-vault.com/poe2/news/path-of-exile-2-1-0-patch-notes-the-biggest-changes) [GUIDE]
- PoE 2 used to allow one copy of each support per character. 0.3.0 removed that limit because builds were converging on the same five strongest supports — [GGG 0.3.0 notes](https://de.pathofexile.com/forum/view-thread/3826682) [OFFICIAL]
- Rogers on item lines that add skill levels: intentional, "exactly the same as having increased physical damage on weapons" — [Wccftech, 0.2.0 Q&A](https://wccftech.com/path-of-exile-2-dawn-of-the-hunt-qa-throw-everything-you-knew-in-the-bin/)

### Inferences
| Layer | Job | Math type |
|---|---|---|
| Item | base damage, flat added, life, resistances | mostly flat |
| Small node | steady small steps | increased |
| Notable | a reason to walk somewhere, 2-3 lines | increased plus a twist |
| Keystone | changes a rule, with a cost | more/less, conversion |
| Skill | base values and share of attack speed | base |
| Support | changes behaviour or damage | more/less |

Copyable principles (synthesis, not sourced claims):
1. Add within a bucket, multiply between buckets, and keep the number of multipliers small.
2. Cap leech as % of max life per second and per hit. Avoid instant leech.
3. Use A/(A + k*hit) for armour and 1/(1 + x) for cooldown: neither can reach 100% or zero.
4. Cap resistances, make raising the cap rare, and step the penalty with progress, but keep the line cost low.
5. Split item lines into two families, gate tiers by item level, and forbid duplicates in a group.
6. Do not let crit chance and crit damage both be cheap.
7. Show caps and hidden resistances to the player.

### Gaps
- Pre-1.0 node examples may not match current values.
- No GGG design statement was found describing this division; the table is synthesis.
