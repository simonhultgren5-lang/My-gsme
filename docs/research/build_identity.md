# Build identity: what makes ARPG builds play differently and stay viable, applied to Emberforge

**How to read this**
- **[DEV]** developer or studio text. **[DATA]** counted usage. **[PRESS]** journalist or guide site. **[PLAYER]** opinion. **[CODE]** read in Emberforge's Kotlin on 24 Dec 2026. **[PLAN]** Emberforge design document. **[PROPOSAL]** and **[INFERENCE]** are the researcher's own and untested.
- Web pages were read on 24 Dec 2026 through a tool that summarises stored copies. Figures are as extracted.
- Not repeated here: the 12 iconic Diablo/PoE builds and scaling patterns A–I (`diablo_poe_builds.md`), stacking curves (`other_games_stacking.md`), GGG's keystone and support rules (`builds_and_skills.md`).
- No game was run. Emberforge numbers are arithmetic on constants in the code, not playtests.

## 1. What makes two builds feel different in the hands?

### Takeaway
The clearest differences are in **when you may act, where you must stand, what you spend and what breaks the pattern**. Damage type or bigger numbers alone do not do it. Hades 2 is the best-documented example: one weapon with one changed rule gets a new rhythm.

### Cited Findings

**Hades 2 weapon aspects** ([Maxroll overview](https://maxroll.gg/hades-2/guides/hades-2-weapon-and-aspect-overview), [PRESS], written for Early Access Patch 3, so numbers are old)

| Axis | Example | What the hands do |
|---|---|---|
| Rhythm: count, then spend | Staff, Circe: 12 hits charge the next Omega move | Hit, hit, then cash in |
| Rhythm: one-two | Axe, Charon: the Cast lasts longer and erupts when hit by the Omega Special | Place, then detonate |
| Rhythm: set and leave | Flames, Moros: attacks linger 6 s and explode when a Special hits them | Lay out, then trigger |
| Position | Blades, Melinoë: more damage from behind | Circle the target |
| Resource | Skull: three shots, then fetch them | Shoot, walk to the ammo |
| Risk | Axe, Thanatos: each hit adds crit until you are hurt | Greedy, but never touched |
| Defence | Blades, Artemis: parry and riposte while channelling | Stay in and answer |

**Other games**
- D3 Whirlwind holds one button while a belt makes the spin apply the real damage. — [Maxroll](https://maxroll.gg/d3/guides/waste-set-ww-rend-barbarian-guide)
- D3 Strafe demon hunter runs constantly and loses stacks by stopping. — [Maxroll](https://maxroll.gg/d3/guides/god-ha-demon-hunter-guide)
- D3 Invoker drags a pull together, stands still and lets blocks feed damage. — [Icy Veins](https://www.icy-veins.com/d3/invoker-thorns-crusader-skills-and-runes)
- PoE1 Righteous Fire is a burning body with about three buttons. It has a low boss ceiling. — [PoE Vault](https://www.poe-vault.com/guides/righteous-fire-chieftain-build-guide)
- [DEV, Jun 2025] Last Epoch gives a new skill a job its class lacks, then a property of its own (Heartseeker: arrows that curve back). Breadth sits early in the tree, niche nodes further out, and no node should be so strong that it forces one version. — [EHG](https://forum.lastepoch.com/t/making-last-epoch-skill-design/78179)
- [DEV, Sep 2024] Halls of Torment's 11 characters each have their own starting weapon, stat scaling and level-up choices. — [FullCleared](https://fullcleared.com/?p=16901)
- [DEV] A PoE keystone should give something, take something and noticeably change how the character is played or built. — [GGG](https://pathofexile.com/forum/view-thread/2549575)

**Emberforge's own test** (bot, level 10, older rules)
- No Water, Cold Forge and Three Strikes changed the rhythm: 0, 21 and 37 quenches a minute against 13 for the base. The fire tree and life tree played almost like the damage tree (13–15 a minute). — `/home/claude/my-gsme/docs/research/systems_together.md`

### Inferences
- **Six questions define a build in the hands:** (1) What is the beat? (2) Where do I stand? (3) What do I spend? (4) What ruins it? (5) What is my answer to danger? (6) What does the last second of a pack look like? Two builds that share four or more answers are one build with two paint jobs.
- Emberforge can measure this. **Build fingerprint:** quenches per minute, share of red/orange/white, mean distance to nearest enemy, share of time still, dashes per minute, share of damage per button. The bot in `tools/bot-rules.js` could log it. Suggested rule: two builds must differ clearly on at least three of the six.
- With five buttons, variety must come from *timing, colour and place*, not from more buttons. Heat already gives three spending habits (red often, orange often, white seldom), which few games have. The Quench form adds the shape.

### Gaps
- No study was found that measures "feel" between ARPG builds. The axes are drawn from guides and design texts.
- No Supergiant text was found that explains how aspects were designed to differ.
- Grim Dawn evidence here covers balance and respec, not feel.

## 2. Why do a few builds dominate, what does usage data show, and what do developers do?

### Takeaway
Concentration is normal: the top five of PoE2's ascendancies held about 60% of characters in both datasets below. Causes are outlier multipliers, "tax" pieces every build needs, and players copying what works. Studios trim outliers, lift weak options, remove mandatory pieces and avoid mid-season nerfs of non-bugs.

### Cited Findings

**Usage data**

| Game and time | Result | Source |
|---|---|---|
| PoE2 1.0, first week (Dec 2026) | Master at Arms 21%, Acolyte of Chayula 12%, Infiltrator 11%, Deadeye 7%, Infernalist 7%; tenth place 3%. Sample size not stated | [PoE Vault, from poe.ninja](https://www.poe-vault.com/poe2/news/the-most-played-classes-and-ascendancies-in-path-of-exile-2-1-0-after-the-first-week) [DATA] |
| PoE2 0.2, first three weeks (May 2025) | Amazon 23.78%, Lich 12.27%, Deadeye 10.12%, Smith of Kitava 8.15%, Invoker 7.87%. Lowest: Acolyte of Chayula 0.74% | [GGG](https://www.pathofexile.com/forum/view-thread/3777214) [DEV, DATA] |
| Last Epoch Season 4 (Jul 2026) | Sentinel 30%, Primalist 11% (five classes, so an even split is 20%) | [Massively OP, from EHG](https://massivelyop.com/2026/07/13/multiplayer-oarpg-last-epoch-runs-down-some-numbers-from-season-4/) |
| Diablo 4 launch (Jun 2023), about 2,500 top characters | Whirlwind main skill for 84% of Barbarians. Over 99% of Sorcerers had Teleport, about 97% at least three defensive skills. Nearly 70% of Necromancers used Bone Spear | [Destructoid, from a player's d4armory sheet](https://www.destructoid.com/?p=386317) |
| Diablo 4 after Lord of Hatred (Jun 2026) | 2.1 million Warlocks made against 1.4 million Paladins (1.5 to 1, although the headline says almost 2 to 1) | [GamesRadar, from Blizzard](https://www.gamesradar.com/games/diablo/after-392-billion-monsters-slain-in-diablo-4-lord-of-hatred-blizzard-stats-reveal-arpg-players-prefer-warlocks-to-paladins-by-almost-2-to-1/) |

- One press article links Amazon's lead partly to the class being new and to one strong lightning-spear build. — [Mein-MMO](https://mein-mmo.de/en/a-class-is-currently-dominating-path-of-exile-2-and-the-developers-are-now-revealing-how-bad-it-is,1299753)
- D4 Season 10: Spiritborn held all of the top 100 Pit places, with little variety among them. The article warns that this need not mirror overall balance. — [Icy Veins](https://www.icy-veins.com/d4/news/best-diablo-4-class-this-season/)

**What developers do**
- **Shrink the gap between supports.** In 3.15 (Jul 2021) GGG cut the strongest damage supports because utility gems were rarely worth a socket. — [GGG manifesto](https://www.pathofexile.com/forum/view-thread/3147157)
- **Remove taxes.** In Aug 2022 GGG reduced Defiance Banner (near-mandatory in hardcore) and Crystallised Omniscience (adopted by many builds and said to reduce item diversity). — [GGG manifesto](https://pathofexile.com/forum/view-thread/3292308)
- **Pull outliers to the middle.** Grim Dawn's Zantai says builds will never perform exactly the same, that lifting everything to the best build causes massive power creep, and that every balance patch has more buffs than nerfs. — [Crate forum compilation, 2020](https://forums.crateentertainment.com/t/grim-dawn-faq-compilation-of-dev-feedback/99268/4)
- **Fix bugs, leave the rest until the season ends.** Last Epoch's Mar 2024 survey: over 74% wanted overperforming bugs fixed, over 57% did not want non-bug balance changed mid-cycle. EHG adopted that policy. — [EHG](https://forum.lastepoch.com/t/mid-cycle-balance-survey-recap/68542)
- **Move a strong idea instead of killing it.** Hades 2 found new homes for ideas that did not work where they were. — [PC Gamer, Dec 2025](https://www.pcgamer.com/games/roguelike/hades-2-lead-says-they-didnt-nerf-the-games-most-popular-boons-but-rather-found-new-homes-for-them-during-early-access-development)
- **Welcome wild builds when nobody is harmed.** The Halls of Torment team secretly hoped players would find overpowered builds. — [FullCleared](https://fullcleared.com/?p=16901)

### Inferences
- Shares measure popularity, not strength. Newness, guides and looks count too.
- Emberforge has no economy or ladder, so **an overpowered build is only harmful if it makes the others feel pointless**. Aim for a band: each build within about 25% of the median clear time, and none best at packs *and* bosses. (ChatGPT's own target in `socketcraft.json` is to look at any build that wins both median times by over 15%.)
- Emberforge already has taxes. Counts over the eight presets in `PassiveTree.kt`:

| Piece | In how many of 8 presets |
|---|---|
| Market Feet | 7 |
| Bare Anvil, Hot Crossing (nodes) | 6 each |
| Flint Step, Boil Over (traits) | 6 each |
| Far Quench (trait) | 5 |

  In a combat game with one fixed set of buttons this makes builds look alike on paper before keystones speak.

### Gaps
- PoE1 3.30 skill shares were not found in a readable source. poe.ninja itself was not read.
- D4 build shares for 2026 were not found, only class counts and leaderboards.
- No usage data was found for phone ARPGs, Halls of Torment, Hades or Grim Dawn.

## 3. How should a build grow from the first hour to endgame, and what about enabling items, chase items, bad luck and respec?

### Takeaway
A good path gives a small working version early, one rule change per chapter, then items that remove the build's own problem. Chasing works when the player can aim at a target. The recent trend is towards named sources and cheaper changes. For short phone sessions, free changes outside a fight fit best.

### Cited Findings

**Enabling and completing items**
- A single item can turn an idea into a build. PoE2's ring Polcirkeln lets merely chilled enemies shatter, which starts the Herald chain. — [PoE2DB](https://poe2db.tw/us/Polcirkeln)
- D3 sets show the danger: a six-piece bonus of +10,000%. — [Icy Veins](https://www.icy-veins.com/d3/sets/wrath-of-the-wastes)
- [DEV, Nov 2026] PoE2's Jonathan Rogers wants a one-button build to be an achievement from hard content, not something that clears the campaign. — [Inven Global](https://www.invenglobal.com/articles/28823/jonathan-rogers-poe2s-official-launch-goal-is-1-million-players)
- [DEV] GGG warns against keystones that require one very specific partner item. — [mirror of the design series](https://devtrackers.gg/pathofexile/p/8c009d84-designing-the-legion-jewels)

**Chase and bad luck**
- D4 Season 16 (news of 24 Nov 2026) makes several activities *always* drop uniques from a named boss's table, so players can leave the "Boss Lair jail". — [Icy Veins](https://www.icy-veins.com/d4/news/diablo-4-season-16-overhauls-lair-boss-war-plans-to-improve-unique-target-farming/)
- D4 Season 15 (Sep 2026) raised Mythic rates after months of complaints about hours without the wanted reward, and tied sources to their own reward pools. — [GamesRadar](https://www.gamesradar.com/games/diablo/diablo-4-season-15-is-trying-to-squash-the-mythic-problem-once-and-for-all-by-increasing-their-drop-rate-again-and-adding-more-loot-drops-besides/)
- D4, Jul 2026: crafting a Mythic Unique went from five fragments to four, while drop rates stayed very low. — [GamesRadar](https://www.gamesradar.com/games/diablo/blizzard-responds-to-diablo-4-season-14-mythic-complaints-by-making-them-easier-to-craft-and-fixing-a-bug-that-stopped-bosses-from-dropping-them/)

**Respec: developers disagree**

| Game | Rule | Reason |
|---|---|---|
| Grim Dawn | Costs, never meant to be prohibitive; masteries locked | Gives weight to decisions — [Zantai](https://forums.crateentertainment.com/t/grim-dawn-faq-compilation-of-dev-feedback/99268/4) |
| Last Epoch | Mastery was permanent until Season 2 (Apr 2025). Now 100 gold at level 1 and 100 million at level 100 | Among the most requested features — [Dexerto](https://www.dexerto.com/gaming/how-to-change-mastery-in-last-epoch-3182065) |
| Last Epoch skills (2020) | A new skill starts at a minimum level that follows the character | Less punishing, but no hot-swapping — [EHG](https://forum.lastepoch.com/t/refining-skill-respecs-in-patch-0-7-10/24335) |
| Torchlight Infinite (also on phones) | Skills and energy free; talents free to level 80, then one item per point | [Maxroll](https://maxroll.gg/torchlight-infinite/getting-started/mistakes-to-avoid), undated |

**Guidance**
- PoE2's Build Planner (0.5, 29 May 2026) lets a guide highlight items, gems and nodes and add notes inside the game. Rogers said builds are hard to follow in their game. — [FRVR](https://frvr.com/blog/path-of-exile-2s-build-planner-was-designed-for-new-and-old-players-alike-as-ggg-simply-admits-builds-are-hard-to-follow-in-our-game/)
- GGG refuses to ship official builds: "It's not on us to decide what's good." — [FRVR](https://frvr.com/blog/news/path-of-exile-2-build-planner-will-never-include-official-ggg-builds/)
- Halls of Torment uses unlock quests that make players plan a build. — [FullCleared](https://fullcleared.com/?p=16901)

**Emberforge today**
- [CODE] Tree: 88 paid nodes, 35 points, one keystone at a time, keystones from level 11. Every keystone is exactly 11 points from the start. Single nodes can be given back, and `treeClear()` in `web/WebGame.kt` resets everything in the village without cost.
- [PLAN] Forms swap for free in The Casting, never in a fight. A unique falls at the latest after twice the expected time.

### Inferences
- **The point curve fits the acts well.** Level 10 with all six favours gives 9 + 6 = **15 points**, so a player can stand one node from a keystone (10 points) with 5 spare. Level 11 opens it at once. Level 20 gives 25 and level 30 gives exactly 35.
- **Suggested layers. One question per stage [PROPOSAL]:**

| Stage | The question | What answers it |
|---|---|---|
| Act 1, first half | Do I let go often or hold on? | Red, orange, white. First two traits |
| Act 1, second half | What does my hand rest on? | One main attack, 2 supports, one tree arm |
| Act 2 | What do I give up? | Keystone, first form (Bladestorm), epic gear |
| Act 3 | What closes the circle? | Second arm, second form (iron ring), one legendary from the last boss |
| Endgame | How far does it go? | Endgame form, uniques, unique gem, 4 holes, perfect rolls |

- **An enabler and a chase item are different jobs.** The *enabler* must be reliable (a keystone, a form, a sure epic from a boss). The *chase item* makes a working build glorious. No build should need a rare drop to function.
- **Bad luck, two rules:** the player marks one unique, and the marked one arrives by fighting time at the latest. A build page could mark its item for you.
- **Respec: keep everything free outside fights.** With one hero and five-minute sessions, a fee mostly stops trying things. Weight can come from finding the pieces.
- **Guidance: take GGG's tool but not its refusal.** Emberforge has no community sites, so in-game builds are the only guide. A "smith's plan" could highlight the next node, gem and item for one chosen build, three lines at most, always possible to ignore.

### Gaps
- No controlled evidence was found that free respec raises or lowers retention.
- No phone-specific source was found on build depth versus session length. The advice here is inference.

## 4. How do monsters and maps create reasons for different builds without shutting one out?

### Takeaway
Reward an answer rather than forbid one. Failures in PoE and D4 came from modifiers that were always on, stacked with a similar one, or hit one build type only. Fixes gave them gaps, a way to cancel them, or lower values.

### Cited Findings
- [DEV, Aug 2022] GGG: two similar defensive modifiers together make a monster incredibly slow to kill, with no answer except a long fight or running. They were too punishing for builds with one damage type, so resistances were lowered. — [Chris, GGG](https://www.pathofexile.com/forum/view-thread/3299347/filter-account-type/staff)
- D4's Suppressor blocked ranged damage from outside its bubble. Patch 1.3.1 (early 2024) gave the bubble a 6 s duration with 50–75% uptime and let stun, freeze, knockdown or daze cancel it. — [Wowhead](https://www.wowhead.com/news=337450/major-changes-to-suppressor-and-vampiric-affixes-in-patch-1-3-1-diablo-4)
- [DEV] Grim Dawn's Zantai still defends varied enemy resistances: they separate damage types and teach resistance reduction. — [Crate forum](https://forums.crateentertainment.com/t/grim-dawn-faq-compilation-of-dev-feedback/99268/4)
- [PLAYER, Sep 2025] A redesign proposal for PoE maps aims to weaken single modifiers that "shut down a character's entire build by themselves". Its author first defended reflect, then called it unnecessary. — [PoE forum](https://www.pathofexile.com/forum/view-thread/3858182)

**Emberforge today** [CODE]
- `MobRules.forbidden` already bans unfair pairs, such as Cold Iron with Slag Skin ("Without heat there is no answer to these"). `FiringRules.fair` bans Cold Draught with Slag Crust.
- Shells let through 45% of normal damage until an orange or white quench breaks them. Shieldbearers let through 20% from the front. White Hunger is cracked open by *any* quench and then takes 1.6 times damage for 4 s.
- Six enemy types, 12 powers and six forge flaws exist. The player picks one of three cards.

### Inferences
- **The two-answer rule [PROPOSAL]:** every power and flaw has one *fast* answer that suits some builds and one *slow* answer open to all. Slag Skin already does this.
- **Who shines where (judgement):**

| Situation | Shines | Struggles, but has an answer |
|---|---|---|
| Swarm, Horde, Full Kiln | Bladestorm, chain spark, The Fifth Body | The Last Nail: kill the horde with Cleave first |
| Slag Crust, Brutes | The Shell Yard, crack form | Three Quick Dips: red breaks no shell, every fourth quench does |
| Two Crowns, Warden | The Last Nail, anvil form | Chain spark: nothing to jump to |
| Warlocks, scattered archers | Five Hot Nails, The Fifth Body | The Long Bake: ring first, then the archers |
| Shieldbearer Guard | Bladestorm, any quench | Bolt from the front: walk around |
| Hungry Dark | Three Quick Dips | Inside the Wheel: spend at orange first |
| Brittle Steel | Three Quick Dips (holds no folds) | The Last Nail, The Walking Kiln: let go at 2 folds |
| Cold Draught | Inside the Wheel, always hitting | The Long Bake: walks between casts |

- **The card choice is the best tool against hard counters.** Show on each card "Good for: orange" or "Hard for: standing still". Then a bad match is a choice.
- **Act 2 risk [PLAN]:** each Salt Stair enemy has a Quench colour as its answer. *Panback* wants orange, *Tugmussel* red, *Underwing* white. Two keystones break this: Shut the Valve cannot quench by hand, and Undertow Trough makes white deal nothing. Forms add more cases. Let the *colour* give the answer whatever the form, and keep a Cleave or Dash answer for all.
- Bosses should reward patterns, not form. The crab's crust broken by orange is good. "Immune to jumps" would not be.

### Gaps
- Blizzard's stated reason for the Suppressor change was not found. The page gives none.
- The "shines/struggles" table is judgement. It needs bot runs per build and flaw.

## 5. Emberforge: ten build proposals

### Takeaway
The eight existing tree builds can carry every Quench form, with two new builds for the Shockwave and counter-blow fantasies. Three things block this today: Quench scales only with Strength although two builds live on Focus, several presets contain pieces that switch each other off, and supports on a form have no defined holes.

### Cited Findings: rules the proposals stand on
All [CODE] in `/home/claude/my-gsme/app/src/main/java/com/example/data/models/` or `ui/viewmodels/ArenaEngine.kt`, or [PLAN] in `docs/GAME_PLAN.md`.

- Quench power is 0.8 / 4.2 / 9 weapon hits at red / orange / white (heat 25 / 60 / 90). Each fold adds 20%, up to 5. Heat per Cleave is 8 + 2 per extra enemy, at most 14. `HeatRules.kt`
- Form schedule: plain in Act 1, Bladestorm in Act 2, iron ring in Act 3, then crack, anvil and spark in endgame. One at a time. Until later acts exist, forms unlock in the great forge. `GAME_PLAN.md`
- Strength feeds Cleave and Quench. Focus feeds Bolt and Flame Wave. `StatRules.kt`
- Each item has at most one trait, and only one Living item may be worn. `ItemRules.kt`
- The plan gives a unique three stats and its own power and mentions no trait. **Assumed here: a unique replaces the trait on that slot.**
- Unique texts: `docs/from_chatgpt/plan/socketcraft.json` (24), `items.json` (22) and `gems/gems.json` (8 unique gems, 8 legendary gems). Forms: `docs/from_gemini/form_gems.md`.

**Arithmetic on those constants** (one Cleave at a time, no heat bonus)

| | Red | Orange | White | White, 5 folds |
|---|---|---|---|---|
| Swings from cold, one enemy | 4 | 8 | 12 | +5 |
| Swings from cold, four or more enemies | 2 | 5 | 7 | +5 |
| Power per point of heat | 0.032 | 0.07 | 0.10 | 0.20 |

- Red is weak as damage, as it should be. Its pay is the push, the ready dash, and the pieces that count red quenches.
- Three Strikes: three reds and one promoted white give 11.4 hits for 100 heat, equal to plain white. The Living amulet gives 10.6 for 75.
- Shallow Bucket leaves 10 heat. One Cleave in a pack then reaches 24, and red starts at 25. **About 8% Heat makes it one swing instead of two.** One Warm Grip node (7%) misses by 0.02.
- Undertow Trough at orange gives 8.4 hits for 60 heat, 13.4 on shells with Crack Line.
- Scatter Rivets with Spark Toll: every one of the five shots pays 8 heat on its first enemy, so a full volley can give 40 + 8 = 48 heat. White is about two volleys away.
- Slow Roast: with Kindle, one wave burns for 2.7 hits instead of 1.9. **Without Kindle it is 0.9 instead of 1.3, so the keystone makes the wave weaker.** Burns do not stack, so repeating on the same pack is also worse.

### Inferences: the ten builds [PROPOSAL throughout]

Order in "Grows": what works in Act 1 → Act 2 → Act 3 → endgame. **Uniques are placed in endgame**, because the power table lists them only there. Another part of the plan starts them in Act 2 (see "Texts that disagree"). If the owner picks that, the "Completed by" item can move earlier; every build must work without it. Support and trait names are existing unless marked **missing**.

#### 1. Three Quick Dips — plain form, red
- **Hands:** two swings, tap, dash, two swings, tap. The fourth tap is the big one. Never still, never white.
- **Stats:** Heat first (to 8%), Strength, Crit.
- **Supports:** Cleave with Swift, Force, Widen. Bolt with Chill.
- **Tree:** Quench + Speed, keystone Shallow Bucket. Empty Ladle always works, because folds are always zero.
- **Traits:** Cold Bite, Last Coal, free cuirass, Three Strikes.
- **Completed by:** *The Green Witness* (amulet): red heals 1% per foe, up to 5%. It competes with Three Strikes for the slot, which is a real choice: safer or stronger. *Rimehook* (axe, red pulls in five foes) is the aggressive version.
- **Weakness:** shells, and long bosses between promoted whites.
- **Grows:** Quick Dip, Cold Bite and Three Strikes already make the rhythm → Shallow Bucket → second arm, legendary gem Inward Tide → perfect Heat and Crit.

#### 2. The Walking Kiln — plain form, white, by itself
- **Hands:** keep swinging, steer your body into the next pack before the 3 seconds are up. No Quench button. The thumb rests on Dash.
- **Stats:** Strength, Stamina, Resistance.
- **Supports:** Cleave with Swift, Widen, Force.
- **Tree:** Endurance + Blows, keystone Shut the Valve, with Steam Jacket healing 8% each time.
- **Traits:** Sledge Rhythm, Flint Step, **Living** Boil Over (ordinary does nothing here), Far Quench.
- **Completed by:** *Gatekeeper* (plate): keep one fold when hit, dash 15% shorter. It takes Boil Over's slot, which costs little.
- **Weakness:** no panic button, and it bursts in empty rooms.
- **Grows:** ordinary Boil Over teaches "let it burst" → Shut the Valve → Twice Turned and Last Crease for folds → can wear any form, if the form fires by itself.
- **Missing:** a rule for what each form does when the Valve releases it.

#### 3. Inside the Wheel — Bladestorm
- **Hands:** dash through a warning into the middle, release, then steer the storm with the left thumb. No Dash until it ends. The question is always: is there enough heat to reach the next pack?
- **Stats:** Strength, Heat, Life leech (it pays only while hits land, and this build always lands them).
- **Supports:** Cleave with Widen, Swift, Kindle. On the form: Widen, Kindle or Chill.
- **Tree:** Blows + Speed, keystone Mill of Blades. **Drop Steam Jacket if Held Breath is worn.**
- **Traits:** Slag Edge or the unique, Flint Step, Held Breath, Running Fire.
- **Completed by:** *Weatherwheel* (weapon). The model and art exist, but no rule text was found. Suggested: hold to keep spinning while heat lasts, no folds during the spin. Then a glove where kills give heat (**missing**).
- **Weakness:** no dash while spinning, slow against a lone boss.
- **Grows:** white Cleave already goes all round, Hooked Heel drags foes in → Bladestorm as a short release, Mill of Blades → Bell Runner, bigger storm → Weatherwheel and heat gloves, held storm. A *held* storm belongs to endgame by the owner's rule.

#### 4. The Long Bake — iron ring
- **Hands:** run a half circle, close the ring round the pack, sweep it once with Flame Wave, walk away. Do not repeat for three seconds: light the next group.
- **Stats:** Focus, Stamina, Heat.
- **Supports:** Flame Wave with **Kindle (essential)**, Widen, Force. Bolt with Chill. Not Swift on the wave: the burn kills, not the hit, so Swift never pays.
- **Tree:** Fire + Endurance, keystone Slow Roast.
- **Traits:** Flint Step, Boil Over or Held Breath, Far Quench so the ring lands on them and not on you.
- **Completed by:** *The Ditch Saint* (weapon): Flame Wave rolls back and hits those it missed, at half speed. Legendary gem *Bread Oven* pays you for waiting.
- **Weakness:** archers outside the ring. Slow start.
- **Grows:** Flame Wave and Kindle, circling → Slow Roast → iron ring, the build's real answer → Ditch Saint with perfect Focus.
- **Missing:** the ring must scale with Focus, or its white blast is weak here.

#### 5. The Shell Yard — lava crack
- **Hands:** stop at orange on purpose. Line them up, tap, everything slides onto the line and the shells open. Flame Wave through the pile.
- **Stats:** Strength, Heat, Focus.
- **Supports:** Cleave with Force, Widen. Flame Wave with Echo. On the form: Split (three cracks) or Backdraft (one behind).
- **Tree:** Quench + Fire, keystone Undertow Trough, with Heat Rebate and Crack Line.
- **Traits:** Sledge Rhythm (triple heat makes orange quick), Last Coal, Bellows Plate, Far Quench. **Not Boil Over:** white deals nothing here.
- **Completed by:** *Seamfinder* (pickaxe): a broken shell throws 80% weapon damage at the nearest other foe. For the endgame line, *Blackglass Knuckles* add a second shell-breaking patch.
- **Weakness:** overshooting to white. Sides and back are open.
- **Grows:** Good Stone already teaches five orange shells → Undertow Trough → Crack Line, Wide Flue → crack form.
- **Missing:** say if the crack at white also deals nothing under Undertow Trough. Suggested: yes, and draw it cold.

#### 6. The Last Nail — anvil drop
- **Hands:** clear the small ones, circle the big one, earn folds with lone hits, wait for its rest, drop. A miss costs everything.
- **Stats:** Strength, Crit, Stamina.
- **Supports:** Cleave with Swift, Force, Chill. On the form: Echo or Force.
- **Tree:** Blows + Endurance, keystone One Good Nail, with Twice Turned and Last Crease.
- **Traits:** Cold Bite, Flint Step, Boil Over, Far Quench.
- **Completed by:** *Night Ledger* (amulet): a white Quench that hits exactly one foe repeats at 35%. *The Fifth Coffin* (weapon, endgame) plants the blow for 0.8 s later.
- **Weakness:** crowds. 75% less when it hits more than one.
- **Grows:** Bare Anvil, Twice Turned → One Good Nail with the plain Quench → Last Crease, folds that survive → Night Ledger and the anvil, whose small area makes "exactly one" easy.
- **Brake needed:** nail ×2, five folds ×2 and anvil on one point stack. The game's own constants already give 36 weapon hits before the form. Let the anvil change *shape*, not add another multiplier, and cap all repeats together at 40%.

#### 7. Five Hot Nails — chain spark
- **Hands:** walk sideways and fan. Step close to a big one so all five land, step out, send the spark into the crowd.
- **Stats:** Focus, Crit, Heat.
- **Supports:** Bolt with Split, Force, Swift. Flame Wave with Chill, Widen. On the form: Chain (more jumps) or Split (two chains).
- **Tree:** Fire + Speed, keystone Scatter Rivets, with Spark Toll and Copper Tips.
- **Traits:** Flint Step, Boil Over, Far Quench or Running Fire.
- **Completed by:** *Brass Orchard* (weapon, art exists): Bolt plants a seed that throws two thorns sideways, at half range. It fits "step close". *Three Debts* (trident) fires Bolts on a Quench with three folds.
- **Weakness:** a lone boss, a Shieldbearer's front.
- **Grows:** Split and Spark Toll → Scatter Rivets → Open Road, Quick Dip → Brass Orchard and the spark.
- **Not usable with this keystone:** Chain and Homeward on Bolt, Stormstitch, Yew Whisper. The code turns jumps, piercing, forking and return off.
- **Missing:** the spark must scale with Focus.

#### 8. The Fifth Body — the dash build, plain form then chain spark
- **Hands:** never finish a pack. Kill ten, dash to the next, keep the row alive (3.5 s). Red Quench readies the dash.
- **Stats:** Strength, Heat, Stamina.
- **Supports:** Flame Wave with Widen, Kindle. Cleave with Swift, Echo.
- **Tree:** Speed + Blows, keystone Running the Kiln (twice the damage in a row, 30% less otherwise, so it pays from about 23% uptime).
- **Traits:** Tongs Grip or Flint Step, Held Breath, Running Fire.
- **Completed by:** *Briar Tooth* (dagger): dash through a foe at white for a fold. Legendary gem *Cinder Print* burns a footprint. A glove where a kill returns the dash is planned but **missing**.
- **Weakness:** bosses break the row: 30% less damage exactly when it is hardest.
- **Grows:** Toby's Bet (40 in a row), Hot Crossing → Running the Kiln → Open Road, Bell Runner → spark jumps ahead of you.
- **Suggestion:** a blow on a boss keeps the row alive but never raises it.

#### 9. Hammerfall — Shockwave, plain form (new build)
- **Hands:** gather, stamp, watch rings run through the crowd. Slow and heavy. Orange Quench is a second drum beat.
- **Stats:** Strength, Stamina, Resistance.
- **Supports:** Shockwave with Widen, Force, Echo.
- **Tree:** Quench + Speed, keystone Undertow Trough (pull, then stamp), with Bell Runner.
- **Traits:** Sledge Rhythm, Tongs Grip, Bellows Plate, Running Fire.
- **Completed by:** a weapon where the fallen send rings of their own, at most three in a row. **Missing.** *The Shift Bell* fits the mood, but its rule is another orange lane.
- **Weakness:** single targets, walls stop rings, slow wind-up.
- **Grows:** Sledge Rhythm with Hooked Heel already feels like a hammer → Undertow Trough → Shockwave as fourth ability → ring weapon and amulet.
- **Differs from the Shell Yard** in shape (circle, not line) and in finisher. If a test shows the same fingerprint, change the keystone.

#### 10. Debt Collector — counter-blow, plain form, endgame (new, from `gems.json`)
- **Hands:** face the slow attacker, hold your ground, tap just before the hit. The only build that wants to be attacked.
- **Stats:** Life leech, Resistance, Stamina. It gives Life leech, which no preset is built around, a job.
- **Supports:** Knell Plate with Echo, Force. Cleave with Widen.
- **Tree:** Endurance + Blows, **no keystone fits**. Last Crease and Braced Boots carry it.
- **Traits:** Last Coal, Bellows Plate (lost folds burst out), Cold Bite.
- **Completed by:** unique gem *Knell Plate*, with legendary gem *Split Tithe*.
- **Weakness:** floor fire, hits from behind, swarms of small hits.
- **Grows:** Held Breath (burst when hit) and Last Coal give the taste → Last Crease → Bellows Plate → Knell Plate.
- **Risk:** a 0.35 s window on a phone may be too tight. Test 0.45–0.5 s before building the rest.

#### Do the ten differ?

| Build | Lets go at | Stands | Beat | Best at | Asked in Act |
|---|---|---|---|---|---|
| Three Quick Dips | Red | In and out | Quick, 4-count | Mixed packs | 1 |
| The Walking Kiln | White, automatic | Middle, moving | Every 3 s | Tough packs | 2 |
| Inside the Wheel | Storm | Middle | Held | Hordes | 2 |
| The Long Bake | White | Outside | Light and leave | Large packs | 3 |
| The Shell Yard | Orange | In front | Line up, tap | Shells | 2 |
| The Last Nail | White, 5 folds | Beside one | Long wait, one blow | Bosses | 2 |
| Five Hot Nails | Orange or white | Middle distance | Steady fire | Spread groups | 2 |
| The Fifth Body | Red | Always moving | Never stops | Speed | 2 |
| Hammerfall | Orange | Edge of the pack | Heavy, slow | Dense crowds | 3 |
| Debt Collector | Any | Face to face | Answers the enemy | Elites | Endgame |

### Inferences: what must be decided or built

1. **Which stat a form reads.** Plain, Bladestorm and anvil read Strength. Crack, ring and spark read *the higher of Strength and Focus*. No new stat is needed. Without this, builds 4 and 7 have a weak Quench for the whole game.
2. **Where supports for forms sit.** The plan says supports change the form, but the hole tables cover only the four items. Suggestion: the form has its own short chain, 1 link in Act 2, 2 in Act 3, 3 in endgame.
3. **Keystone against form.** One line each:

| Keystone | Rule for every form |
|---|---|
| Shut the Valve | The form fires by itself at white |
| Undertow Trough | Orange pulls towards the form's middle or line. White deals nothing |
| Shallow Bucket | The form never grows with folds |
| One Good Nail | Counts enemies hit by the whole form, not per tick or jump |
| Mill of Blades | Also applies to Bladestorm: closer and harder |
| Scatter Rivets, Slow Roast, Running the Kiln | No special case |

4. **Fifth build slot on screen.** Two saved loadouts, swapped in The Casting, would let people try the ten without rebuilding.
5. **First to build:** numbers 1, 3 and 6. They span often/held/once and need only one new form (Bladestorm), because The Last Nail works with the plain Quench.

### Dead and lonely pieces found today

**Switch each other off** (checked in the code)

| Pair | What happens | Where it shows |
|---|---|---|
| Held Breath + Steam Jacket | White never runs out by itself, so the heal never comes | Preset *Inside the Wheel* has both |
| Ordinary Boil Over + Shut the Valve | The Valve's burst is used first. Only the Living version adds anything (30 heat) | Preset *The Walking Kiln* |
| Boil Over + Undertow Trough | The white burst deals 0 | Preset *The Shell Yard* |
| Boil Over + red dips | The blade should never get white | Preset *Three Quick Dips* |
| Shut the Valve + Three Strikes, Quick Dip, Heat Rebate, Crack Line, Afterglow | All need a Quench by hand or at another colour | No warning in the game text read here |
| Scatter Rivets + Chain, Homeward | Both turned off on Bolt | Same |
| Shallow Bucket + Twice Turned, Last Crease, Bellows Plate, gem Short Stack | No folds, ever | Same |
| Mill of Blades + Backdraft on Cleave | Cleave is already a full circle | Same |
| Slow Roast + Swift on Flame Wave | The wave kills nobody by itself | Same |

A cheap fix: a grey line on the item or node, "Does nothing with Shut the Valve".

**In no preset build**
- Supports: **Chain, Homeward, Backdraft, Afterglow, Cold Core** (5 of 12). Homes: Chain and Backdraft on forms, Homeward with The Ditch Saint, Afterglow in Three Quick Dips (Quench repeats the last skill). Cold Core never goes white, so it only suits red or orange builds: try it on Bolt in the Shell Yard.
- Traits: **Slag Edge, Tongs Grip, Bellows Plate, Running Fire** (all from the great forge). All four have a home above.
- Stats: **Life leech** has no tree node and no build. **Crit** has only three small nodes and no rule node.
- Tree: **Low Apron** only stops theft of heat (Heat Thief, enemy spells), and only below half life. It looks like the narrowest big node.

**No home yet**
- Six of the 24 uniques need abilities that do not exist: Latchjaw Pike, Raincatch Mitts, Cobbler's Debt, The Bailiff's Awl, Hearthwire Grips, Thumb of the Tollkeeper. Do not draw or drop them first.
- The five old legendaries (Magma Reaver, Frostbound Heart, Voidcaller, Stormkeeper, Bloodforged Crown) still have engine code, but nothing was found that ever equips one. Remove them, or reuse Magma Reaver's spin for Bladestorm.
- The fourth ability slot opens at level 12, and there are only three abilities.

**Same idea several times**
- Red pulls instead of pushes: The Beggar's Bell, Rimehook, Inward Tide.
- Orange in a long lane: The Crooked Spout, Iron Wake, and soon the crack form. The form makes the other two close to useless.
- Concentrate white on one: One Good Nail, Chapel of One, the anvil form.
- Cleave in a full circle: Orvar's Last Hoop, Mill of Blades. Worn together, reach falls to about 45% for no new effect.
- Keep one of each as an item, or let the item *improve* the form: The Crooked Spout could make the crack turn once.

**Texts that disagree**
- Backdraft, Afterglow, Cold Core and Swift mean one thing in `GemModels.kt` and another in `gems.json`. The builds above follow the code.
- **When do uniques start?** The power table lists them only in endgame. The journey table and the uniques section start them in Act 2. The uniques section even gives a sure one from the Forge Warden in Act 1, which the power table forbids. The power table goes first, so the Warden should give an epic. The Act 2 question is the owner's.
- The plan still calls Bladestorm the fourth ability in an older section. The form section overrides it, so the fourth ability is open: Shockwave is the natural choice.

### Gaps
- None of the builds has been simulated or played. Balance statements are arithmetic on single rules, without attack speed, gear or enemy movement.
- Weatherwheel has a model and picture but no written rule in the files searched.
- The shape rules of the forms (length, ticks, duration) exist only as Gemini's sketch, so no build with a new form could be calculated.
- Whether a unique may also carry a trait is not written down. If it may, several "competes for the slot" choices disappear.
