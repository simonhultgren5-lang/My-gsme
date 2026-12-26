# What we know about making this game
Every agent reads this before starting. It turns the research into rules. Last updated 22 Dec 2026.
[S] has a source at the bottom. [O] is our own rule or number: test it, change it, and write down what happened.

## What players complain about most in small action RPGs [S1]
In 4,490 Steam reviews of 12 games: slow progression and grind, too few builds that work, uneven difficulty, combat feel, weak enemies and bosses. The largest single complaint was combat that feels clunky and does not respond.
So we fix in this order: response, fights, builds, rewards, looks.

## 1. Response comes first
- Damage starts right after the press. Weight comes from pose, sound and the enemy's reaction, never from a slow start [S2].
- Dash cancels everything [S3]. A press during a cooldown is remembered for 0.25 s [O].
- Aim helps the player: prefer the enemy in the direction the thumb points, then the nearest [O].
- Medium juice beats none and beats extreme [S4]. A short freeze on hit, shake in the direction of the blow, particles that follow the blow.
- Kills are the reward. How a monster dies matters more than how it lives [S5].

## 2. Fights are fair and readable
- Enemies take turns. Only a few close ones attack, the rest wait or circle [S6]. Ours: 2 at once below level 5, 3 below level 10, 4 below 20, then 5; an elite may always be one more [O].
- Every attack has a warning. The drawn shape is exactly what hits [S7].
- After an attack the enemy gives the player a moment [S8].
- One job per monster. Depth comes from mixing them [S5].
- Three layers of contrast: dim floor, clearer characters, strongest effects and warnings [S9]. Red on the ground always means danger, nothing else is red there.
- If players get stuck, lower monster life first [S8].

## 3. Places, not waves
- The player moves forward through rooms and meets packs. No more waves in one room in the acts (removed 22 Dec 2026).
- Maps are hand-made rules plus chance, and are tested by building a thousand of them [S10].
- Small rooms first, larger later [S11]. A direction hint is always visible. A side room is always worth the detour.
- A death costs a little time, never the whole zone.
- End with something: a chest, a rescue, a boss.

## 4. Growth
- Every level gives something you can feel [S12]. No empty levels.
- Increased bonuses add up, each more bonus multiplies. Ordinary gear gives only increased.
- "More" on a support: under 25% if it also does something useful, 30-35% for damage alone, 38-48% with a real drawback [S13].
- A support changes what a skill does before it changes a number.
- Defense has diminishing returns or a cap. Every "per point" bonus has a cap.
- Triggered effects have a cooldown and never start another trigger.
- Fewer items, better items. No trading means the game itself must be generous [S14].

## 4b. Loot
- Bots cannot tell traits apart by time: with good play every trait lands within a few seconds of no trait [O, bots 23 Dec]. A trait only shows when the player plays for it. Ask the owner whether a find changed how he fights.
- A burst that a trait sets off must never set off another. There is a test with all 16 mixes [O].
- A new enum value or slot in a save must never throw. What cannot be read becomes shards [O].
- A drop must lie on the floor for a moment (0.3 s) before it is picked up, or nobody sees it [O].

## 4c. Shards and the village shops
Rules: ShopRules.kt. Prices are our own guesses [O] and have only been tested by bots.
- **What a zone pays** (bot, 5 runs of Act 1, 23 Dec 2026, chest and quest included): Fields 175, Mine 219, Burned Village 319, Depths 373. Playing a cleared zone again holds about 150, 185, 200 and 220 (calculated from the loot rules, 40 maps each).
- **Prices:** Hilda's steps cost 70, 105, 140, 175, 210 (700 for all five). Changing a trait costs 180. Bram's goods cost 130 to 170, and the special one 250. So a zone pays for about one thing. `ShopTest` fails if loot and prices drift apart.
- Finds have strength 0 to 3, and only Hilda reaches 5. A step is 6% weapon damage, 10% health, 2 attack speed or 3 quench power, so she cannot become too strong the way Temper was.
- Each slot has two traits, so changing one is no gamble: the player sees both and picks. When a slot gets a third trait, every other one is shown.
- A whetstone and Hilda's Mark lie in their own pocket. Melting still pays the same shards, and can leave a stone. Numbers wait for the owner (`balance/smith_stones_25dec.txt`).
- Bram pays exactly the melt value, so nobody has to carry things home. He never sells Living items: those come from the Warden, and from Old Hinge the first time he falls. His stat lines follow the act: tier 1 in Act 1, tier 2 after that.
- The page must ignore taps for about half a second after a deal. The second half of a double tap hit the Back button under Buy [own test, 23 Dec 2026].
- Menu files share one scope with index.html. A name used twice stops the whole page, and the Kotlin tests do not see it. Open the page before pushing [own test, 23 Dec 2026].

## 5. Teaching
- Do, do not read. At most about eight words at a time [S15].
- One new thing at a time, in a place where it is safe to fail.
- Show a tip only to someone who needs it.

## 6. Making it
- Playable at every moment. Try big ideas in an evening before planning them [S16].
- Drawing: paint still things once, avoid blur and text, cap particles, enemies and warnings degrade last [S17].
- Reuse a place: darker, burning, or as a rift.
- Icons are judged at 40 px in grey. A slash that crosses the blade reads as a pickaxe, so the trail must follow the blade [O].
- Glowing 3D materials need a black base colour, or orange turns yellow-green [O].
- Model licences: the netforge package is MIT, but its NOTICE lists the models as CC0 (Quaternius, Kenney). The three KayKit packs each have a CC0 LICENSE.txt [O: read in the files, 23 Dec 2026].
- World pictures: a ground picture of 4 x 2.24 map units repeats both ways under our camera, so one 1000x560 render covers any room. Light is multiplied over the picture from a quarter-size canvas: cold and faint everywhere, warm at the lamps. All four zones cost 1.2 MB [own test, 23 Dec 2026].
- A wall fades when somebody stands behind it, and the hero is drawn a second time as light, so he is never lost [own test, 23 Dec 2026].
- Molten cracks in the forge floor are thin, orange and near the walls. Red circles on the ground still only mean danger.
- Enemies are read by mass and colour, not by detail: thin glowing cracks on a black body vanish at phone size, one solid colour and one big shape do not. One colour each: imp orange, brute pale stone and yellow, warlock violet, shieldbearer green bronze, mender green light, Warden dark iron and copper [own test, 23 Dec 2026].
- A two-handed weapon is placed first and the arms follow it (foes.py), so each blow gets a silhouette of its own. Poses set by hand must be reset before every frame [own test, 23 Dec 2026].
- WebP transparency costs as much as colour in large sheets: alpha quality 40 made the Warden and brute sheets about 40% smaller, with no edge damage seen in the phone-size pictures [own test, 23 Dec 2026].
- Nothing is sacred. Remove what does not make the game better.

## 7. Mobs
All numbers are our own guesses [O], tested only by bots. Rules: MobRules.kt, EnemyMoves.kt, MobMinds.kt (where to stand), MobFeet.kt (walking), MobAttacks.kt, Warden.kt, MobBrain.kt (runs it all). For drawing: BRIDGE_COMBAT.md.
- **Ranks:** normal; empowered (a pack shares one power, life x1.35); elite (named, 1-3 powers, life x5-7, guards); boss. Nothing special in the first room of a zone. About one empowered pack in three rooms, one elite in Ashford Fields, two in later zones. An elite also calls the packs beside it.
- **Fair powers:** every power has an answer. Never two powers that need stepping away on one enemy, and never one that takes heat together with one that needs heat.
- **Packs:** swarm, guard and shooters, ambush, horde with a brute. The imps in swarms and hordes are weak on purpose: clearing should be fast.
- **Each kind moves its own way.** Imps rush in two groups, spread into the widest gap, dare more against a hot blade and scatter from a white quench. Brutes walk straight and charge a hero who stands still or runs straight. Warlocks hide behind others, move after each shot and flee once, then stand. Shieldbearers stand between you and their leader or shooter and turn slowly. Menders run to the most hurt and panic alone.
- **Guards react to their leader:** at 40% life they rage. When it falls, imps, warlocks and Menders run and the big ones rage.
- **Packs live before the fight:** they wander or stand guard, look up for a moment (0.3-0.9 s), chase for a while, then walk home.
- **A place to stand is not a way to walk.** Enemies stuck at walls came from aiming at a spot beside the hero that lay behind the wall. With a wall between, walk towards the hero first.
- **Cheap:** thinking 3-5 times a second for each enemy, steering every step, separation sorted along one axis.
- **Leaders keep 60% of their wounds when the hero dies.** Before this, a bot that never dodges could get stuck for ever on one elite brute.
- **Warden:** warnings 0.8-1.2 s. The slam leaves the hammer stuck for 1.8 s. A charge into a pillar stuns him for 2.4 s. He heals while the hero is outside his room.
- **Tune here:** zone length with `LIFE`, `IMP_LIFE`, `WEAK_LIFE` in MobRules and the wave lists in ActOneModels; the boss with `BOSS_HP_MULT`. Check again when the hero's damage changes.

## What we do not know
- Nobody has yet played this for longer than a few minutes. The owner's own impression beats every rule here.
- We found no developer numbers for freeze time, warning time, drop rates or pack size. Ours are guesses.
- S1 was sorted by an AI, from 12 games only. S6 is one designer's article about melee games.

## Sources
- S1 https://www.steampageanalyzer.com/blog/indie-action-rpg-mistakes-steam-reviews
- S2 https://www.pathofexile.com/forum/view-thread/1657701
- S3 https://www.shacknews.com/article/136923/path-of-exile-2-interview-closed-beta-pc-ps5-xbox-series-x-s
- S4 https://arxiv.org/pdf/2011.09201
- S5 https://gamespot.com/6282909/ and https://www.tentonhammer.com/articles/blizzcon-how-to-make-a-monster-in-diablo-iii-and-open-q-a
- S6 https://gamedeveloper.com/design/enemy-design-and-enemy-ai-for-melee-combat-systems
- S7 https://www.pathofexile.com/forum/view-thread/3695606
- S8 https://pathofexile.com/forum/view-thread/3753015 and https://www.pathofexile.com/forum/view-thread/3743395
- S9 https://game.watch.impress.co.jp/docs/news/518124.html
- S10 https://pathofexile.com/forum/view-thread/1654235
- S11 https://kotaku.com/hades-level-design-is-less-random-than-it-seems-1845254545
- S12 https://us.forums.blizzard.com/en/d3/t/wyatt-cheng-qa-about-diablo-iii-development/51384
- S13 https://www.pathofexile.com/forum/view-thread/3147157
- S14 see the report "Endgame builds som skalar och stackar"
- S15 https://gamedeveloper.com/design/gdc-2012-10-tutorial-tips-from-i-plants-vs-zombies-i-creator-george-fan
- S16 https://gamedeveloper.com/design/7-design-lessons-from-the-history-of-diablo
- S17 https://developer.mozilla.org/en-US/docs/Web/API/Canvas_API/Tutorial/Optimizing_canvas
