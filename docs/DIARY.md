# Diary, newest first
## 26 December, 07:30: two more side quests in Act 2
- Grok wrote four, from an old note that said Act 2 had none. **Clear Reflection** (Signe, The Mirror Pans, pays Focus): stand still 2 seconds with an enemy within 0.6, then quench, three times. **Steady Line** (Knut, The Rope Mile, pays Stamina): step into the mire three times at most.
- Left out: Salt Apples (there are no apples in the game) and Last Drain (the same as Nell's High-Water Strike). His text: `docs/from_grok/favours`. The old note in `SYSTEMS.md` is mended.
- Upright, two side quests at once are written as short lines on the left. They lay over the hero.
- **Not checked:** a person. Whether three steps is fair is a guess. To go back: 1798264728-bf31.

## 26 December, morning: Helmets and rings
- **Two new places on the body**, from Act 3 on. The first helmet and the first ring come as ordinary finds as soon as he lacks one. The helmet's own number is Resistance, the ring's is all damage, 3 to 6 % each before grade.
- **Six traits and four uniques** (`TraitRules.kt`, `HeadHandTest.kt`, effects in `web/headhand.js`). Pictures and first ideas by Grok (`docs/from_grok/head_and_hand`, cut out with `tools/check/cut_head_hand.py`).
- **Changed from Grok's text:** Steady Lid was the same as Gatekeeper, now the next blow after an orange or white quench does nothing. Crowd Strike struck twice at full strength, now 25 and 40 %. Red Chain needed collisions the game does not have, now it gives back heat for each enemy reached, always below red. White Hold loses only what was saved. Quench-Bell reaches 50 % further or 30 % less instead of double or half. His effects were simple sparks and were not used. His quest about the ring was too close to Toby's and was left out.
- Side quest: First Lid (Edric, The Bell Foundry, pays Resistance).
- The four uniques are in no way to play yet. The hero is not seen wearing the helmet.
- **Measured** with the test player, level 17, The Chain Walk, two runs each: without 3 and 3 falls; each new thing 0 to 3 falls, Next Temper 3 and 8 because he does not know how to use it. No errors.
- **Not checked:** a person, a phone. To go back: 1798262229-a7d3 (a helmet or ring found since then is lost if he does).

## 26 December, 06:40: a wider view and filters in the bag
From Grok's list (his handoff of 05:00), only what does not change strength.
- **View:** everything is drawn 15 to 16 % smaller (`S` in `size()`: 115 instead of 138 upright, 110 instead of 130 sideways), so more of the room is seen. The dark edge starts further out.
- **Bag, upright:** All, Items, Better, Unique (with legendary), Gems. The Melt button stands at the end of Items. Sideways has no such filters yet.
- Already there before: the ring of heat round the blade button, green arrows, Melt spare.
- `pages_upright.js` opens every filter. It was needed: Better broke the page at first.
- **Measured** without a graphics card, one crowd: upright 38 to 52 ms a picture, sideways 41 to 38. **Not checked:** a phone. If it stutters, the view is the first suspect. To go back: 1798258356-2105.

## 26 December, 05:15: the boots stand on the board
- Upright, the gear page had places for four items. With four abilities Dash lost its seat, and the boots he wore lay loose in the bag. Now the boots stand below the others, with Dash and its two gem places (`MOULDS`, `FEET` in `web/cast.js`). Dash always lies there, and the cuirass keeps the fourth ability.
- On a short phone the frame of the page is lower, so that the bag still shows more than a row.
- **Not checked:** dragging boots with a real finger. To go back: 1798256343-ff59.

## 26 December, 04:40, live `1798256343-ff59`: The great forge keeps up with him
- **Finds** (`FiringRules.far`): by the step as before, but never below the act he has reached. In Act 3: act 3 from step 1, the best from step 9. When Act 3 is done: the best from step 5.
- **Enemies** (`FiringRules.level`): follow the hero up to level 14 in Act 3 and 17 after it at step 1, and the lift fades to level 10 at step 12, so the last step is as hard as it always was. Each step is still hotter than the one before (test).
- Hilda shows the traits of the act he is in, not only those of the steps he has burned.
- The page says which finds, which level and when it gets better. Upright the first card can be seen at once. Sideways the names of the cards could not be scrolled to: mended.
- **Measured**, one run each. Level 16, Act 2 done, Old Mine: step 1, 4, 8, 12 without a fall, 74 to 90 s. Level 18, all done: The Black Belfry step 1, 5, 9: 1, 1, 5 falls. Step 12: 8 falls, 269 s. With the full lift on every step, step 12 could not be won (31 falls), so the lift fades.
- New: `tools/check/forge_page.js`, `forge_strength.js`. **Not checked:** a person, a phone. To go back: 1798250973-6cd8.

## 26 December, 03:10, live `1798250973-6cd8`: The Black Belfry and the Bellmother
- **Third zone of Act 3 and its boss**, level 16 to 20 (`Mother.kt`, `MotherTest.kt`, `web/mother.js`). Every other room has one channel of bronze, every other has cranes, her room has two channels and cranes.
- **She:** Gemini's figure with the chest covered, modelled as `bellmother` and `bellmother_bare` in `tools/sprites/bells.py` (sheets `mother`, `mother_bare`, packed at .846 so that a phone can hold them). The bell is her shell: an orange or white quench cracks it (down 1.9 s), and so does a mould that falls on her (2 % of her life). It closes after 8 s.
- **Rings of sound:** she strikes herself (1.5 s warning), then three rings roll out 0.65 s apart. Each has one gap, 0.42 of an angle to each side, and two gaps after each other always overlap. A pale lane shows the way through the next one. Her bell also starts the bronze and shakes one mould loose. At 68 % the cranes wake and two Bell Ringers come. At 35 % the bell breaks for good and she runs.
- **Joined to:** quest (Nell, The Last Bell), side quest (Toby, Ring Her Bell, pays Life leech), her own epic the first time (`bellGiven`, old saves have it waiting), great forge, road, loading picture and boss card (`tools/sprites/mother_scenes.py`), seven sounds, Old Hinge's song, tips, Nell's words.
- **Measured**, level 17, four runs each: The Black Belfry 175, 192, 142, 116 s and 3, 3, 2, 0 falls; The Chain Walk 122, 104, 115, 130 s and 2, 0, 1, 1. She herself takes 35 to 80 s. Old Hinge takes 54 to 70 s at level 16. The first numbers were too hard on the way (8, 2, 4 falls) and she was too short (31 to 45 s at level 18), so the way got lighter and she got more life (x2.4) and hits 15 % harder.
- With a boss awake and the phone upright the counter of a side quest is one short line under the bar. It lay over the fight.
- New: `tools/check/mother_photos.js`. The test player walks to the gap in a ring.
- **Not checked:** a person, a phone, the sounds by ear. To go back: 1798247317-4795.

## 26 December, 03:00: The Chain Walk
- **Second zone of Act 3**, level 15 to 19 (`ChainRules.kt`, `ChainTest.kt`). Iron walks in chains, no walls (`tools/world/chains.py`, floor `plate` in `ground.py`).
- **New:** in a fight a crane drops a mould where he stands, every 4.4 s, 3.4 s in the last room, not in the first. 1.2 s warning. It takes 14 % of his life, never the last of it, and 40 % of an enemy's (leaders 5 %). It then stands 5 s and glows. A blow bursts it over everybody within 0.42: 8 % of their life for each step of force (cold 1, red and orange 2, white 4; a quench from orange 4), leaders a tenth, and the blade gains 8 heat, not past 80. A bell calls three at once.
- Shieldbearers walk with the four of the foundry. Quest from Hilda (What Holds It Up), side quest from Knut (Heavy Help, pays Crit chance).
- **Measured**, level 16, three runs each: 96, 122, 113 s and 0, 4, 1 falls. The Bell Foundry: 93, 96, 111 s and 1, 0, 3. The test player now steps out of shadows and channels.
- **A black screen no test saw:** a missing pillar picture stopped the drawing. `tools/check/every_zone.js` now goes into every zone on every build and looks at the page.
- The level test used an old curve (steep after level 10, the game has been gentler since 23 December). It now asks the game. He enters The Bell Foundry at 15 and The Chain Walk at 16.
- The build now says TESTS FAILED instead of TESTED when a rule test fails.
- Loading picture: ChatGPT's bell foundry. One with hanging walks would fit better.

## 26 December, 01:20: The Bell Foundry is live
- He left the choice to Claude ("you're the professional coder"). Live with the numbers below, version 1798244369-c4fc. To go back: 1798226522-1fca.

## 25 December, 21:30: The Bell Foundry can be played (not live yet)
- **Rules** (`FoundryRules.kt`, `FoundryTest.kt`): channels from wall to wall. 6.5 s rest, 1.1 s warning, 0.5 s pour, 4 s hot. He loses 10 % when it is poured over him, 5 % each 0.6 s that he stands in it, never his last life. Enemies burn 11 % of their life each second, leaders 1.2 %. Within 0.24 the blade warms 14 a second, up to 80 (white is his own work). A quench that reaches hot bronze bursts the whole channel (75 % of the quench) and hardens it.
- **Four enemies**: Slag Hound, Bellows Brute and Ash Choir over the old minds, and the Bell Ringer with a move of his own (`TOLL`): the nearest channel starts and those who hear it are wild for 2.5 s. Any blow stops his arm, also right after another blow. A leader is only stopped by a quench.
- **Joined to**: levels 14 to 18, quest (Nell, The Bell Below), side quest (Signe, Quiet Hours, pays Focus), great forge, road, loading picture, tips, own sounds (`tools/check/foundry_sounds.py`), song (the depths, slower), clay moulds instead of salt lumps, names of leaders, `LootRules.campaign` = 3 once the Salt Stair is cleared, so Bram sells goods of act 3.
- **Measured** with the test player, level 14, three runs each: The Bell Foundry 106 to 122 s and 1, 2, 1 falls; The Empty Sluice 150 to 173 s and 3, 2, 1 falls. At level 13 it is clearly too hard (0, 7, 8 falls). The test player does not know that it can stand beside bronze.
- **Upright at 320 points**: tips stand above the buttons instead of behind them, a road card grows with its text, and the counter of a side quest no longer lies on its name.
- **Not checked**: a person, a phone, the sounds by ear.

## 25 December, 20:35: empty boxes in the vault
- Upright, no item box was drawn anywhere: vault, bag, shop, Hilda, beams. The crash guard from 18:40 added a function called `frame`, and the menus already had one. The later one won. Renamed to `oneStep`.
- Two new checks on every build: `tools/check/names.js` (nothing on the page may have the same name twice) and `tools/check/pages_upright.js` (every menu page at 320 x 549, each box must show its picture). Photos land in `UP_*.png`.

## 25 December, 19:35: the owner's own screen, and the first four of Act 3
- His phone shows the page **320 points wide** upright (549 high), not 390. The boss bar lay over the hero, the zone name ran in under the map, the hammer lay on the stick, long banners ran off the screen. All mended. `tools/check/narrow.js` measures it at 320, 360, 390 and sideways on every build.
- The dead sink into the floor. Their arms-out pose looked like a crowd that still stood.
- The Warden's card shows his face sideways.
- Act 3, The Bell Foundry: Slag Hound, Bell Ringer, Ash Choir and Bellows Brute are modelled and drawn (`tools/sprites/bells.py`, `bells.sh`, sheets `hound ringer choir bellows`). No rules yet, so nobody meets them. Next: the zone itself. Plan: channels in the floor where bronze pours (warning, 0.5 s pour, 4 s hot; warms a blade beside it, a quench on it bursts the whole lane), and a Bell Ringer whose toll starts a pour at once and can be stopped by any blow.

A few lines for each step: what, what was measured, what no person has tried. Older days: `archive/GAME_MASTER_to_25_december.md`.

**25 December 2026**
- **18:58, live `1798221511-03e4`** **The crash is mended.** `flameOn` asked for a picture with a number below zero when something burned left of the screen, and one error in a frame stopped the loop for good. It came in at 08:30 with the painted flames. Now: the number is right, no error in a frame can stop the game (`loop` and `frame`), and `LOGBOOK` writes down errors and a page that was shut in a fight, and starts lighter after that. `tools/check/flames.js` draws every enemy and flame in and far outside the picture, and runs on every build.
  Pictures of a place he has left are let go (`tidySheets`): seven steps of the great forge stay near 590 MB. Before, it had climbed to 745 MB after two steps, and then the crash stopped the measuring. **Never clear the source of an image while its bitmap is in use:** the browser then unpacks it for every frame (17 ms became 140).
  New: the round map shows enemies, chests and the way, a tap opens the big one (`web/map.js`); the road and the vault have the new look sideways. No person has tried them.
- **18:30** Grok's six jobs were read, tested and joined into `claude/first-build`. **Live 18:21 as `1798219276-b403`, Simon said go.** Mended: an offer from Hilda's Mark on an item that was sold or put away locked both stones for good; who had cleared the Old Mine and the Burned Village before gets the same two gifts; the page says when a stone comes, and lights the better of the two lines. The build script said BUILT even when the web build failed, it stops now. 321 rule tests. A gold ring shows when Anvil-Heel is ready.
- **16:45** An agent can play the game: `tools/check/play.sh` and `FOR_TESTER.md`. Tried on one whole zone, a new hero, the menus and the phone turned. Nothing in the game itself was changed.
- **Whetstone and Hilda's Mark.** A whetstone gives a common item one more stat. A mark rolls one line again, never the highest, and the hero keeps the old line or takes the new. 1000 melts left 71 whetstones and 34 marks. Four commons: life 323 to 334, Strength 15 to 18, Focus 10 to 16 (`balance/smith_stones_25dec.txt`). 319 rule tests. Page audit ok. No person has used them. Not kept until Simon says yes. The great forge with Act 2 was kept when the work went on.
- **Great forge and Act 2.** A cleared zone of Act 2 can be a card. Its salt, pools, mire and wheels come with it, and the Empty Sluice brings Old Hinge. A bot on step 4 of the White Ford stays clean. On the Empty Sluice the clumsy bot falls (`balance/forge_act2_25dec.txt`). 314 rule tests. Page audit ok. No person has taken such a card. Kept when the work went on.
- **Best stat lines and Bram.** Steps 9 to 12 of the great forge drop tier 3. Earlier steps and Act 2 stay tier 2. Bram sells tier 1 in Act 1 and tier 2 after Act 1. A middle rare set goes from life 571 and weapon 58 to life 601 and weapon 61 (`balance/stat_lines_25dec.txt`). 314 rule tests. Page audit ok. No person has taken those drops. Not kept until Simon says yes. Old Hinge's epic was kept when the work went on.
- **Old Hinge, one epic.** The first time he falls he gives one epic and one rare, Act 2 traits, stat lines of tier 2. Later falls give two rares. His gift is his own, so the Warden's epic does not spend it. An old save still has the gift waiting (`balance/hinge_epic_25dec.txt`). 313 rule tests. Page audit ok. No person has chosen that epic. Kept when the work went on. Anvil-Heel and Backdraft still wait for yes.
- **Backdraft Sabatons.** Dash aims, he leaps the other way, and one Shockwave leaves the spot he stood. This Dash cannot pass through enemies. Wave 68 on a brute, orange quench 336. The bot dashes away from danger, so the reverse throw hurts some clumsy boss fights (`balance/backdraft_25dec.txt`). 312 rule tests. Page audit ok. No person has played it. Not in the game until Simon says yes. Anvil-Heel still waits for yes.
- **Anvil-Heel Greaves.** Stand still one second: the next Dash slams on the spot and breaks shells. After a Dash he must stop before the next. Slam 124 on a brute, orange quench 348. The bot rarely stands still, so survival is close to plain boots (`balance/anvil_heel_25dec.txt`). 309 rule tests. Page audit ok. No person has played it. Not in the game until Simon says yes. Backdraft Sabatons wait.
- **10:25** `GAME_MASTER.md` is now two pages. The old one with all its notes lies in `archive/`.
- **10:19, live `1798190335-64fb`** Four side quests for Act 2 (Grok's words) that pay with a rare passive gem, fire on the floor follows the tree, Bram's prices and other faults of items mended, and the check that nothing stands alone. 305 rule tests. No person has played the quests to the end.
- **10:12** Nine uniques from Grok saved and sorted (`from_grok/uniques/NOTES.md`).
- **09:45** Dash lives in the boots, ten ways to play. `balance/dash_25dec.txt`.
