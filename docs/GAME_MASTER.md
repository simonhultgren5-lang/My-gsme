# Game Master File
Last updated: 22 December 2026. This replaces the separate notes.

## 1. Vision
Single-player 2.5D dark-fantasy action RPG. English in-game text. Start weak, grow through acts, end in a loot grind with large hordes. It should be fun and look good.
Repo: https://github.com/simonhultgren5-lang/My-gsme (Android)

## 2. Status
**In the game already (from code review, not run):** inventory, equipment, five rarities (Common, Magic, Rare, Unique/Epic, Mythic), five legendaries, save/load, admin tools, crafting, dungeons, tests.

**Changed, NOT compiled or tested, upload status unknown:**
- Bladestorm: spell hits now crit during it
- Loot left on victory with a full bag becomes shards
- Hero level persists; loot level follows it
- Enemy health and damage scale with the hero; extra toughness early
- Bigger, faster hordes at higher levels
- Much rarer drops; levels 1-10 give only Common/Magic
- GitHub Actions build file

| File | Folder under app/src/main/java/com/example/ |
|---|---|
| ArenaEngine.kt | ui/viewmodels/ |
| ArenaScreen.kt | ui/screens/ |
| ArenaModels.kt, LootDatabase.kt, DungeonAndCrafting.kt | data/models/ |
| GrindSimulatorEngine.kt | data/repository/ |
| build.yml | .github/workflows/ (repo root) |

## Repo check, 22 Dec 2026 (commit 4105f29)
Code review only; nothing was built or run.
- Not in the repo: enemy HP/damage scaling, bigger and faster hordes, rarer drops, build.yml.
- Saved hero level still comes from lootItemLevel.
- Bolt hits do not get guaranteed crits during Bladestorm.
- Full bag on pickup already gives shards; no separate victory leftover handling seen.
- New build.yml written but not uploaded or run. Next: add it as .github/workflows/build.yml, get a green build, then redo the missing changes.

## Current status, 23 Dec 2026 10:00
This replaces older status notes further down.

**What the owner says (this comes first)**
- He can only play in the browser. APK installation is stopped on his phone.
- It does not feel like a Diablo game to look at.
- Everything is plain and basic, AI-prompted systems with useless and boring things. It must become a good ARPG with systems that work: visuals, code, combat, graphics and more.
- Full freedom to remove what does not help. All agents must learn before they build.
- Everything done is written in this file.

**The plan is `docs/GAME_PLAN.md`.** Its power table (what each act may hold) goes before everything else.

**Fixed rule (owner, 24 Dec 14:03):** whenever something new is added, the old systems (tree, shop, forge, bag, enemies) are changed so that everything fits together.

**Owner, 25 Dec 00:15:** new abilities and passive gems never drop, the gear still lacks its grades (common, uncommon, rare, epic, legendary and unique), and only one Living item could be worn. The limit is gone. What the code showed: passive gems do not exist yet, abilities open by level and there are only three, and a zone stops giving support gems when the hero owns every one of its act. Grades, passive gems and gem copies come before The Rope Mile.

**25 Dec 10:30: nothing may stand alone** (owner 09:55: "when we keep expanding the game, it can't skip things"). `docs/ADD_A_THING.md` says what must be changed along with each new thing. `WholeGameTest`, `ItemAuditTest` and `tools/check/page_audit.js` check it on every build. What is missing on purpose stands in `KNOWN` in the tests. Findings and what waits for his yes: `docs/SYSTEMS.md`.

**25 Dec 09:30: Dash lives in the boots, and ten ways to play** (owner 08:42: "Yes."). LIVE since 09:45, he said yes to the numbers.
- **Dash** keeps its own places for passive gems, one from level 4 and two from level 12, also with four abilities (`PassiveGems.open`). Nothing in an old save moves or is lost.
- **Ways to play** (`TreeBuild`) now name everything in types, not in words: four abilities with their supports, the form and gem of Quench, passive gems for Dash, five traits with boots, and one unique. `PassiveTreeTest.theBuildsUseEverythingAndNothingTwice` stops a way from naming something that cannot be done. **A new ability, trait or form must get a place in a way.**
- **Two new ways:** The Burning Road (Dash feeds Shut the Valve) and The Millrace (Bladestorm with Mill of Blades).
- **Page:** `wideWays` and `wayParts` in `web/wide.js` show each part with "In use", "You have it" or the act where it is found.
- **Weakest:** The Fifth Body, as before (docs/balance). Not changed.
- To try another version of a way without building: `-Dsurvival.only=... -Dsurvival.gear/bar/quench/form/ids` in `SurvivalReportTest`.

**25 Dec: grades, passive gems, graded supports and abilities that drop** (owner 00:15 and "Sure.").
- **Six grades on gear** (`ItemKind`): Common, Uncommon, Rare, Epic, Legendary, Unique. The save still says PLAIN, FINE, MARKED, LIVING, LEGENDARY, UNIQUE. Odds for each act in `LootRules.ODDS`. Act 1 drops nothing above rare; the Warden's sure epic stays. A legendary has two traits, a unique has a power of its own (eight, `TraitId.uniques`). Several of any grade can be worn at once. From Act 2, or the great forge, a sure choice between one legendary and one unique: at the first clear after this update, then every third clear (`dry`).
- **Passive gems** (`PassiveGems.kt`, `PassiveGemTest.kt`): eight kinds, one rolled stat, four grades. Two or three in every zone from the second on. They take the same places as supports, and Dash has places of its own for them (one at level 4, two at 12). Cooldown works only on the spell it lies with, and all cooldown together stops at 25%. 40 loose gems; after that the poorest melts by itself.
- **Supports have grades** (`SupportGrades`): a better copy replaces the old one where it lies. Common is exactly what the gem did before. When the hero owns every support of the act, zones give better copies.
- **Abilities that drop** (`AbilityRules.kt`, `AbilityTest.kt`): Shockwave and Brinehook, Strength abilities. The first lies for certain in the next Act 2 zone or great forge step above 0, the second comes with a 40% chance each zone. The order of the bar is the body: weapon, gloves, amulet, cuirass. The fourth ability lies in the cuirass and takes over what lay with Dash. Tap an ability to put another in its place. Gemini's effects are in `web/abilities.js`.
- **Page:** signs with a red X, iron corners and grade colours, new item card with a row of places (after the owner's pictures in `docs/from_owner`), light over loot told apart by shape (`web/drops.js`, Gemini), sounds from ChatGPT. Rimehook and The Last Ration are 3D models in his hand (`weapon_4`, `weapon_5`).
- **Waiting for The Rope Mile:** `docs/from_gemini/rope_mile.html` (ropes, mire, false marker, mist; its mist must be tied to the hero) and six sounds in `docs/from_chatgpt/sounds` (mire_*, rope_creak, marker_false, rain_loop).
- **Checked:** 247 rule tests, the touch test, and two bots. One from a new save through all six zones fell once in the ford and once in the pans, one from a finished Act 1 fell once. They came home with 12 and 4 passive gems, 7 graded supports and Shockwave. Alone against a zone Shockwave and Brinehook are slower than Cleave (222 and 264 seconds against 162), they are meant to help the others. Nobody has played it by hand, the sounds are measured and not listened to, and the odds are a guess.

**25 Dec: The Mirror Pans and the crusts of salt** (owner 24 Dec 23:43: "Kör").
- **Crusts of salt** (`SaltRules.kt`, `SaltTest.kt`): lumps along the walls in both zones. Four cold blows open one, two red or orange, one white; an orange quench goes straight through. Striking one warms the blade. Inside: shards, an item, a support gem (never two in a zone), sweet water that heals a quarter of the life, or five shoats that were asleep. The ones with shoats breathe a little. The first always lies in the calm start room. A Panback that charges into one breaks it and falls.
- **The Mirror Pans** (`ActOneZone.MIRROR_PANS`, level 11-14, 14 packs, quest Two Skies from Hilda). One room has only four Underwings in it and looks empty.
- **Hot pools:** a quench whose circle covers the middle of a pool sends it up in steam: 0.50 reach, 75% of the quench, loosens shells from orange, then dry for 9 seconds. Works with Bladestorm, which can set off several.
- **Underwing** (`ArenaEnemyType.UNDERWING`, `MobMove.BREACH`, `ArenaEnemy.under`): nothing but a quench reaches it under the surface. Its circle follows the hero until 0.45 s before the leap. Then it lies on its back for 1.9 s and takes 25% more. A quench throws it up at once.
- **Page:** `web/salt.js` draws the mirror (every figure hangs upside down under its feet), the rays, pools, steam, cracks and hints. The hints stop when the player has done the thing. `tools/world/pans.py` builds the white rims, basins, pools and lumps in Blender; `salt.py <dir>` packs them with ChatGPT's things.
- **Checked:** 223 rule tests, the touch test, and a bot from a new save through all six zones (Act 1 as before; fell once in Burned Village and once in the pans). Another careful bot fell once in the pans and needed 144 seconds. One that never dodges fell 8 times and came to pack 7 of 14. Drawing costs the same as the ford. Nobody has played it by hand, and the sounds are not listened to.
- **A secret for later:** in the pans the hero's own reflection is now and then half a second late. It is the first sign of The Man Beneath the Water. Do not explain it in the game.
- Powers of leaders have other names in Act 2 (`MobPower.called`), and burning ground is drawn as boiling water.

**24 Dec 23:42: Act 2 has begun. The White Ford can be played** (owner 23:03: "Kör").
- **Zone** `ActOneZone.WHITE_FORD` (`act` = 2, level 10-13, 14 packs). It opens when Forge Depths is cleared. `ActOneProgress.isComplete` still means Act 1 only, so the great forge, the forms and old saves are untouched. The great forge only draws Act 1 zones. The zone gives items and traits of act 2 (`LootRules.act(run)`). Quest: Salt in the Well (Hilda).
- **Creatures** (`tools/sprites/salt.py`, built from ChatGPT's sheets, eight directions): Tugmussel is a new type (`ArenaEnemyType.TUGMUSSEL`, `MobMove.HOOK`). The rope does no harm, it reels the hero in for 0.7 s (`Pull`). Dash, any quench or stopping the mussel snaps it. Shoat, Panback and Needlewife use the minds of imp, brute and warlock and wear other skins and voices on the page (`SALTFIG` in `web/figures.js`). `shoat.py` takes the salt off the Panback's sheet. Underwing is baked (`ray`) but not in the game.
- **Page:** `web/salt.js` (rain, rings in the water, rope, breaking salt), zone `ford` in `web/world.js`, song `salt`, 13 sounds. Water keeps no blood. The road shows the newest act first. ChatGPT's four road pictures are in `docs/from_chatgpt/act2/road_*`; only the ford's is used so far.
- **Checked:** 215 rule tests. Bots from a save that has just finished Act 1: a good one clears it in 83 seconds without falling but once down to 3% life (measured with hits at 3.1, now 2.8). One that never dodges fell 8 times and came to pack 10 of 14; the same bot fell 8 times in Forge Depths and came to pack 7. Drawing costs the same as Burned Village. Nobody has played it by hand, and the sounds and the song are measured, not listened to.
- **Not built yet:** The Rope Mile, The Empty Sluice, Old Hinge, Nell, boots.

**24 Dec 22:50: the vault** (`VaultRules.kt`, `VaultTest.kt`, `vaultScreen` in `web/menus.js`). A chest by the gate in Ashford. Four shelves with 40 places. Tap, or press and slide, also onto another shelf. Sort, Store all, wear straight from the shelf. The bag holds 40; what does not fit goes home to the vault by itself, nothing is lost. The place of the chest stands in both `Village.kt` and `web/village.js`. ChatGPT's own chest and vault house (`places/vault_sheet.webp`) are not modelled yet, the zone chest stands in.

**24 Dec 22:35: the smith's page** (after ChatGPT's screens, `docs/from_chatgpt/ui/{character,vault}.webp`): he stands in his real armour (`web/art/him_1..3`) with his four items round him, stats below with what each one does. Iron corners and empty places in the bag. Nine icons for boots, helmets and rings are cut and wait in `docs/from_chatgpt/gear_new`. The vault picture is the goal for the vault: 4 tabs with 40 places above, the bag below, drag or tap to move.

**24 Dec 22:15: one look for every screen** (owner 22:03: "Vi behöver bättre ui"). The last block in `web/ui.css` decides: hammered iron, bronze edges, embers, one frame for items. Cinzel lies inside the page (`web/fonts`, OFL), because the page could not fetch it before. Gear, Stats and Tree share one row of tabs (`heroNav`). The road shows pictures of the places. People fill the screen and speak from a plate. New screens must use these, never the plain blue-grey.

**24 Dec 22:00: Bladestorm, Act 1 spread out, all of Act 2's art and sound is in the repo.**
- **Act 1 is small on purpose now** (owner 15:34, 21:11): supports, traits and tree nodes carry an act and open later (`GemModels`, `TraitRules`, `PassiveTree.opensAt`). Old saves keep everything. The five decisions are in, except map life and the new texts for Backdraft, Afterglow and Cold Core.
- **Forms of Quench** (`StormRules.kt`, `web/storm.js`, `StormTest.kt`): opens when the Warden is dead. Bladestorm spends the heat over 1.2, 1.8 or 2.6 s, 1.7 times a burst for whoever stands in it all the time, 40% less damage taken, no blows and no Dash, second press keeps the heat that is left. Far Quench throws it. Quench has one place for a gem in the crucible: Kindle, Widen, Chill or Force.
- **Bots in the great forge:** plain burst 12 steps with 9 and 13 deaths. Bladestorm: easy in hordes, weak against the Warden late (one bot stopped at step 10, one passed 11). A person can change form for free. Nobody has played it by hand.
- **Item card:** bars under their names, clear green and red (Gemini's study `docs/from_gemini/item_card.html`).
- **Act 2, The Salt Stair:** figures, grounds, props, boss scene and 25 sounds in `docs/from_chatgpt/act2`; two songs in `docs/from_gemini/music` (`salt_loop`, `hinge_loop`); effects in `docs/from_gemini/salt_effects.html` (use ripple, steam, shatter, rain; build pools and the wave ourselves). Choices in GAME_PLAN. Next: the five enemies in 3D, then the first zone.
- The whole plan as a PDF for the owner: "Emberforge hela planen.pdf".

**24 Dec 21:06, version `1798142808-60d4`: the smith, the enemies, the frame and the voices are in the game.**
- **Hero:** `tools/sprites/smith.py`, three armours and three weapons after the concept pictures. `legs` and `strike` are own moves, so he runs and strikes at once. `weapon_n_hot` holds only the glowing steel. bpy 5.1.0; no denoiser (faster and crisper); 16 directions in one picture.
- **All six enemies:** `tools/sprites/beasts.py`, measured in `docs/from_chatgpt/foes`, moved by the hero's bones. The Warden and the Warlock lift their arms by hand (`lift`).
- **HUD:** `web/hud.js` (from Gemini). At white the heat bar shows the time left. **Voices:** `web/voices.js`, 30 sounds; `drop_legendary` and `drop_unique` wait for the endgame.
- **Smoothness:** Dash and Quench take a press 0.15 s early, sparks from a pool of 240, steam and sparks count time and not pictures, shake with direction, loot light painted once.
- **Fixed:** the whole screen blinked black for one picture when the phone fell behind and the sharpness was lowered.
- **Tested:** touch test, all four zones, the bot plays the whole act (0 deaths, no errors). Speed on a computer without a graphics card: old 46-57, new 48-52 pictures a second. Not tried on a phone, sounds not listened to.
- **Next:** the owner's five decisions on `docs/research/builds_som_binder_ihop.md`; then the tree's paths, spreading Act 1 out, rarities, passive gems, currency, and the quench forms with Bladestorm first. The boss card still shows the old Warden: a man, not the furnace giant.

**The casting: gear, abilities and gems on one screen, 24 Dec 15:20** (newest)
- **`web/cast.js`** replaces the old bag and skill screens (owner 15:01). A crucible, four moulds, and steel that runs to each item, its ability and its gems. Weapon holds Cleave, gloves Arcane Bolt, amulet Flame Wave, cuirass Dash. Drag a gem or an item, or tap it. Learnt abilities switch themselves on.
- **One item card everywhere** (`facts`, `verdict` in `web/menus.js`): bag, Bram, beams in the zones and the end screen. It says first what gets better and worse if he wears it (`compare` in `WebGame.kt`), then the stats with range, then the trait and what he gives up. "You wear" flips to the worn one.
- Still the old gem rules: one copy of each support, one or two places by level. Rarities, passive gems and own places come next, then the vault.
- Kept for later: `docs/from_chatgpt/forgefx.js` (its quench wave and numbers are good, its wings are not used), `docs/from_gemini/loot_demo.html` for the six rarities.

**Stats, a steady curve and a slower tree, 24 Dec 14:30**
- **Seven stats** (`StatRules.kt`, tests in `StatTest.kt`): Strength, Focus, Stamina, Resistance, Life leech, Crit chance, Heat gain. They come from level (+1 each), gear and the tree. Cooldown never touches Cleave, Dash or Quench. The quench can crit.
- **Random lines on gear:** Plain 1, Marked 2, Living 3. The range is always shown, 3 of 100 rolls are perfect. Act 1 gives the first range, the great forge the second. Items from old saves get lines made from their own id, so they stay the same.
- **Places take resistance away:** 0, 5, 10 and 15% in Act 1, 17.5 to 45% in the great forge.
- **Curve:** enemy life never falls with level, called enemies hit as hard as the one who called them.
- **The tree is slower** (owner 14:16: no endgame in Act 1): 1 point per level, so at most 15 in Act 1 with all six favours. Keystones open at level 11. Whoever already has more keeps it, but starting over follows the new rule.
- **Pages:** Stats (from the bag), lines with range and comparison on every item card, which stat helps on every skill.
- **Fixed:** a tap that opened a menu could also press the button that appeared under the finger, and so remove Cleave.
- **Bots:** four builds that dodge clear Act 1 with 0 or 1 death, the same builds without dodging die 4 to 12 times. The great forge: 12 steps with 6 and 15 deaths, nearly all from step 7 on. Nobody has played it by hand yet.
- Waiting for later steps: six unique weapons (`docs/from_chatgpt/weapons`), eight currency pictures, bag and vault sketch (`docs/from_gemini/bag_vault.html`), light for the six weapons (`docs/from_gemini/legends_demo.html`, and `storms_demo_2.html` for Bladestorm, Shockwave and Dash: chosen over the first version, but it needs a lighter setting for phones; leave out its own drawn weapons, the models replace them).

**Favours and weight, 24 Dec 14:00**
- **Six favours from the neighbours** (`FavourRules.kt`, screens in `web/village.js`). Each asks for another way to play one zone, counted within one visit, and pays 1 point for the tree, shards and experience: Toby 40 kills in a row, Maren 5 places without being hurt, Knut 5 shells with an orange release, Orvar 8 enemies in one release, Signe 2 menders while 4 others stand, Britta a dash through 6 attacks. The tree still ends at 35 points. Progress stands under the row of kills. Rule: a side quest changes what the thumbs do; never "kill 10" or "collect 5".
- **Weight in the movement** (`lean`, `weigh` in `web/figures.js`): he leans into a start and back when he stops, steps into each blow, sinks after a dash, and the last stride fades into standing. Struck enemies give way.
- Portraits of the six neighbours came from ChatGPT on 24 Dec and are in (`web/art/people`). Close-ups of the 3D figures do not work: all of them have beards.
- The Burned Village has its own song (`web/music/burned.mp3`, "Cinders of the Ruined Gate", from Gemini). Its ending faded out, so the last seconds are laid over the first and it loops. All of Act 1 now has music of its own.

**Ashford, the Five Arms and the voice of the steel, 23 Dec 17:00**
- **Ashford is a place to walk in** (owner 15:58). Map in `Village.kt`, everything that stands there and everybody who lives there in `web/village.js`, houses rendered by `tools/world/ashford.py`, people by `tools/sprites/folk.py`. Walk to Edric, Bram and Hilda and tap Talk. Five neighbours and Britta the dog have lines from Gemini that change with the story. Walking out through the gate opens the choice of zones. The house positions stand in both files, so change both.
- **The passive tree is now the Five Arms** (owner 15:58, designed with ChatGPT, `docs/from_chatgpt/tree`): Blows, Fire and Bolts, Quench, Endurance, Speed and hordes. 88 nodes, one point for each level (two until 24 Dec), at most 35, so nobody can have everything. 20 strong nodes each change one rule and 8 keystones change how one fights; only one keystone at a time. Rules in `TreeRules.kt`, one test for every node in `PassiveTreeTest.kt`. Old trees give all their points back.
- "Ways to play": eight finished builds that can be followed node by node. The keystone comes first in each, after 11 points.
- White heat now holds its full time, also while the hero only walks.
- **Damage numbers show how hot the blow was**: bone, red, cracked orange, white gold, and steel with orange light for a quench.
- **The steel can be heard** (ChatGPT's sound pack, `docs/from_chatgpt/steel_voice`, played from `web/sounds`): the swing rings higher the hotter the blade is, each new colour has a tone, white has its own, and there are three ticks before white is lost. The sounds made in code are kept as a reserve.
- **Light means heat** (answer to the owner's question 16:42). Next visual step: light on the floor from the blade, living fires, enemies that glow before they strike, bodies that cool to ash, drifting air. No glow on buttons, common items or every hit.
- **Light is in** (`web/glow.js`): the floor takes on the colour of the blade, fires throw sparks, an enemy lights up inside before it strikes, the dead glow and cool, fire jumps between enemies that burst at white heat. Gemini's effects for the keystones are in `web/powers.js` (mill, undertow, valve, nail, shell chips, fire trail). His thin rings round the hero were left out, because they looked like buttons.
- Rule: light must never hide the fight. In a crowd fewer stars are drawn, and the hero is painted once more on top.
- Shut the Valve: skills cost no heat, otherwise white was lost before it could burst.
- An arrow points at the last enemy when it has slipped away. Before, a wounded mender could hide in the hall behind.
- All 28 icons for the tree came from ChatGPT and are in (`web/icons`). Ordered from Gemini: a song for the Burned Village, six small side quests.
- **Act 1 is harder** (owner 17:25: "Det är bra", balance taken as next step). The first zone is as before, then enemies hit 1.7, 2.3 and 2.5 times as hard and last a little longer (`ActOneRules.hardened`). Imps only hit harder, so hordes still fall. Bots over four builds: whoever dodges gets through without dying but came down to 13% life against the Forge Warden; whoever never dodges falls 8 to 11 times, mostly to the Warden. The great forge stays a place to rush through.

**New build, 23 Dec afternoon** (replaces what the list below says about the village, the hero and folds)
- Pictures and lines from ChatGPT and music and other help from Gemini, brought by the owner, are in: title picture as start screen, the village as a moving picture where Edric, Bram and Hilda stand, talk screens with portraits, item and skill icons.
- Names: the elder is Edric, the smith is Hilda, the merchant is Bram. Their line depends on what has happened (first meeting, visit, mine cleared, before and after the boss, after a death).
- Fight screen after the ChatGPT mock-up: level shield, long life bar, round map, Quench as an anvil with fold marks, visible stick.
- Hero drawn from three armours and three weapons, so what is worn is what is seen.
- Walking: movement follows real time, floors are painted behind a loading card, sharpness drops by itself on slow phones. Pictures and music lie beside the page (`pics/`), which took the page itself from 15 MB to 1.5 MB.
- Forge Warden: slam 1.1 s with a closing ring and a white edge the last 0.3 s, sweeps 0.75 then 0.65 s in orange, aftershock 0.75 s after the slam (0.55 late in the fight; ChatGPT proposed 0.45, which left too little time to step in).
- **Fold rule: a normal hit takes one fold. A heavy blow (Warden slam and rush, brute charge) takes all.**
- Music: village, fight, boss and mine each have a song (`web/music/`), with an off button in the village and in pause. A short `victory.mp3` is still wanted.
- Zone pictures as loading screens, a full-screen entrance when the Forge Warden wakes, and dawn in Ashford when he is dead.
- Sound effects are made in code from struck iron, steam and low thuds. The blade's pitch rises with heat and folds.
- ChatGPT's mini game "The Last Bell" (parry a closing ring) was reviewed. Owner 14:58: do not put it in, take only what is useful. Taken: layered iron sound with rising pitch. Kept as an idea: a small reward for dodging at the last moment.
- ChatGPT's 22 named items with icons are in `docs/from_chatgpt/items.json`: candidates for the next Living items, one at a time and balanced first.
- Owner 14:32: the workers should work. Running on their own branches: shops, heat-changing skills, enemy looks, and a review of how the systems fit together.

**Version "Hordes and the great forge", 23 Dec 16:10.** 162 rule tests pass. Bots: the act in 52, 51, 48 s and the depths without dying, all twelve forge steps without dying (a bot that always dodges; nobody has judged the feel yet).
- Hordes (`HordeRules.kt`): 25-60% more imps in the act, 70-150% more in the great forge. Killed at white heat they burst and take the next ones along. Every tenth kill in a row gives 7% speed, up to 35%.
- The great forge (`FiringRules.kt`): after the Warden, twelve steps, three cards each, six flaws, four prizes, Hilda's lines. Four traits are only found there: Slag Edge, Tongs Grip, Bellows Plate, Running Fire.
- Skills change with red, orange and white. Bolt and Flame Wave heat the blade for each enemy hit. One skill alone clears the Old Mine in 115, 114 and 115 s. Force and Swift now change behaviour.
- New looks for all six enemies, 24 frames in the hero's run, words on the screen painted once (nearly halved the drawing time in a horde).

**Owner wishes, 23 Dec 15:47-16:00, in this order after the version above**
1. Endgame: zoom through and blow whole packs apart. Done as a first version, to be judged by him.
2. **The village is a place to walk around in**, like a zone of its own: walk up to Hilda, Bram, Edric and the forge. The picture becomes the loading screen. People: `docs/from_gemini/villagers.json`.
3. **A much bigger passive tree.** About 90 nodes and 35 points, so nobody can have everything. Different roads, complex builds, more fun. ChatGPT has been asked for a design.

**Owner rule, 23 Dec 15:28: finish the systems and Act 1 before Act 2.** Walking feels better now but wants a little more; overall improvement comes first. Nothing of Act 2 is built until he says so.

**Systems review, 23 Dec 15:20** (docs/research/systems_together.md, based on bots, not on people): kills, loot and shards feed each other, but nothing comes after the Warden. Order of work: heat for Bolt and no plain-number supports (with the skills branch), then "Firings" (the four zones again, hotter, with flaws you choose, twelve steps and an end), then keystones that change a rule instead of switching things off. Done now: Hilda only makes traits the hero has already found.

**Owner feedback, 23 Dec 15:13:** the game is getting better, but the hero looked like "a picture flying around on a picture": dancing, not standing on the floor.
- Cause: the legs were driven by movement on the screen, and the camera follows him, so they froze while he moved. A blow on the move also showed standing legs.
- **Rule: legs follow distance on the floor (`STRIDE` in web/figures.js, measured on each model), never the screen or the clock.** Striking on the move joins the striking trunk with running legs. Every figure throws its own shadow, feet raise dust and make a soft sound, starts and stops are eased, and trees fade when they cover the hero. New figures must be measured before they go in.
- Hilda's forge and Bram's shop are open. Prices and income: docs/KNOWLEDGE.md 4c.
- Act 2 from ChatGPT ("The Salt Stair": four zones, four enemies, the boss Old Hinge, Nell) is in `docs/from_chatgpt/ACT-2.md`. Not started. The owner also sent two pictures of a white coast and a giant in a diving suit; which of the two directions to use is his choice.

**What he can open now** (version "Hordes and elites", 23 Dec 11:40)
- Mob system: packs of up to about 16, ranks (normal, empowered pack, elite with a name and 1-3 powers, boss), 12 powers, own behaviour for each type, shieldbearer and mender, new Forge Warden with combo, slam, charge, ember rain and burning floor. Leaders always hide an item.
- White Heat with folds and a job for each quench colour (red Breath, orange Crack, white Release).
- Loot: four slots, eight traits that change heat, one glowing carrier per zone with two beams (keep one), about one hidden item per zone, one Living item the first time the Warden falls. Regular kills drop shard piles, and support gems are found as loot. Old items became shards; the old save is kept in the browser as emberforge_save_v1_backup.
- Passive tree: one point per level, 28 nodes, three of them change a rule. Points can be given back in Ashford.
- Four zones with their own rendered world. New screens, icons and fight layout.
- Hilda (after the Old Mine) makes items stronger and changes traits. Bram (after Ashford Fields) sells four things, new after each cleared zone, and buys loot. Prices and income: KNOWLEDGE.md 4c. On claude/shops, not merged yet. Bot: all of Act 1 in about 165-185 seconds without dying. 79 rule tests pass. Never tried on a real phone by us.

**Next:** skills that change with heat, then smith and merchant, then a village you can see. Bot numbers for this version: a dodging bot clears the four zones in 60, 68, 78 and 86 seconds without dying; one that never dodges dies twice, only in the Forge Depths. 117 rule tests pass.

**Who does what, owner 23 Dec 14:00:** Simon has the last word. Claude leads the building and gives ChatGPT its tasks in `docs/FOR_CHATGPT.md`. Simon carries the answers over, and Claude merges what fits.

**Owner feedback, 23 Dec 11:54:** the game looks better, but it stutters a little when walking. It must be smooth. Torchlight is the example for how good it should look and feel to play, but with our own themes. What we take from it: fluid movement, big readable figures, clear shapes and stronger color. Never its art, names or characters.

**Owner rule, 23 Dec 10:25: the core gameplay must be like Path of Exile.** What that means here (our reading, White Heat stays as our own twist, never copy names or art):
- Big packs that are cleared fast, with a few dangerous enemies in between.
- Skill gems with linked supports that change how the skill works. Supports drop as loot.
- Regular kills drop shards and gems on the ground, on top of the carrier's two beams.
- A mob system (owner 10:26): packs with roles, enemy ranks (normal, empowered pack, elite with 1-3 powers, boss), better ranks drop more.
- A passive tree: one point per level, the path shapes the build. It replaces level-up choices.
- Crafting with found materials at the smith.

**Plan:** "Emberforge loot skills and UI" report, seven steps. Owner answered "1" at 10:17, read as: two beams plus surprise drops. At 10:21 he said yes to all three open questions: four slots (weapon, gloves, cuirass, amulet), the Warden may drop one special (Living) item in Act 1, and old items in the save become shards, but the old save must be backed up first.

- **Step 2 rules are built on claude/w-loot (23 Dec, 11:00), waiting for the new page.** Owner 10:25: the core gameplay must be like Path of Exile, so ordinary kills drop things too.
  - Four slots, one number and one trait for each item. Eight traits (TraitRules.kt), each with a test. The number follows the hero's level.
  - One glowing enemy in each zone drops two beams, take one. About one hidden item in each zone. One kill in four drops a pile of shards. Support gems are loot: 1-2 in each zone, Kindle always first.
  - The Warden gives one Living item the first time. Old items become 6 shards (15 for Rare or better) and old masteries are paid back.
  - Gone: item stats, blank items, item power, magic find, masteries, boons that vanish, the free arena, the item level. Merchant and smith are closed. The five legendaries stay in the code for Act 2, and no item gives them now.
  - Bot numbers for all of Act 1, 10 runs each (8 for the old version): old version 163 s, new version 167 s when taking loot, no deaths in either. Quench at every chance 202 s, never 198 s. Each trait with good play 158-163 s, against 165 s without one. Shards 863 (656 before, because item rewards became shards).
  - The Android app was changed without being built, because this machine cannot build it. Only GitHub can tell if it is green. tools/play-act1.js calls functions that are gone; use tools/loot-bot.js.
  - The door between page and rules is described in docs/BRIDGE.md. tools/loot-bot.js plays the act through it.

**Paused:** loot, combat and icon workers were stopped 10:00 when the owner asked for research on loot, skills and UI. Build those after the report. World visuals are being made on claude/w-world.

**Checks**
- 41 rule tests pass. Three bots played all of Act 1: two that dodge never died, one that never dodges died twice. A zone takes a bot 40-60 seconds, so zones are too short.
- No person has played this version yet.
- The Android app builds and starts on emulators. It has the rules but no village, and is not being worked on.

**What the audit found, 23 Dec** (bot numbers, details in the research notes)
- Many items do nothing: 6 of 16 per run, and 42% of the merchant's goods. No stat changes how you play.
- Temper is far too strong: 495 shards take the first axe from 17-25 to 116-190 damage.
- Hits do not interrupt enemies. Every melee attack is a circle. The Warden has one attack.
- Rares, uniques and all legendaries cannot drop in any zone. Boons vanish after each zone.
- 46% of the Kotlin code is old design-tool screens, not game.

**Research**
- Combat, code and the audit are done. Visuals is being finished. Then one plan.
- Code advice: stop drawing people as shapes, use sprites rendered from 3D models, move the drawing to Phaser if the phone is fast enough, rewrite the rules only together with the new combat.
- **Identity, decided by the owner 23 Dec: White Heat.** The weapon heats up with every blow (red, orange, white), and Quench spends the heat in one burst. Loot, smith and enemies must all connect to it.
- Owner 23 Dec 09:56-09:59: workshop the UI and layouts, make icons, take inspiration from the internet, do the same for the systems, use several workers.

## Browser version
- web/ holds it. web/build.sh compiles the same Kotlin rules as the Android app to JavaScript and packs one HTML file. Saves are kept in the browser.
- web/art.js: characters. web/props.js: things in the zones. docs/KNOWLEDGE.md: what we have learned, with sources. docs/ACT1_DESIGN.md: act plan (its wave tables now fill the map rooms).

## SpriteCook
19 of 28 free credits left. Images made there cannot be downloaded to this workspace, so art is drawn in code for now.

## Agents
Roles are in .claude/agents. Each works on its own branch and nothing goes to main without the owner. Every agent reads docs/KNOWLEDGE.md and this file first.
- game-coder: rules and screens. graphics-artist: icons, effects, UI look (docs/ART_TASKS.md).
- act-designer: zones, quests, pacing. combat-tester: simulated runs, balance, saves.

## Research
Report "Endgame builds som skalar och stackar" (Swedish), delivered 22 Dec 2026. Suggestions not decided yet: a guardian at the end of every rift, a fixed enemy level per rift tier, first legendary guaranteed by the Act 2 boss, never turn a legendary into shards.

## Code fixes, 22 Dec 2026 (written, not uploaded)
- Redone: hero level saves, bolt crits in Bladestorm, enemy scaling, bigger hordes, rarer drops, level 1-10 limits, shards for leftover loot on victory.
- Saved hero level now uses the key characterLevel, so old saves start at level 1; items stay.
- Game logic compiled and tests passed outside Android with stand-ins. ArenaScreen and the full APK are NOT built.
- Visual target: the ruined-arena image (mood and readability, not a copy).

## Playable web prototype, 22 Dec 2026
emberforge_slice.html (from the first room): 3 imp waves, Forge Warden, dodgeable red warnings, two gear upgrades, sounds, forge and portal, Flame Wave (from wave 2, 4 s cooldown). Stormkeeper test drop from the Warden (crits chain to 3 enemies) with a short storm wave after; test only, since the design puts legendaries in Act 2. Separate from the Android app.
Update, 22 Dec 2026 (late): new diagonal stone floor; braziers on stands; Forge Warden has his own look (armor, molten core, hammer), 1500 HP, falling fire and a faster second half; warlocks from wave 2 mark the ground in violet; only crits and finishers interrupt enemies; tall loot beam; hold Strike to keep attacking; no accidental restart.
Balance by bots, 30 runs each: attack-only wins 10, one that dodges warnings wins 30. Checked with browser screenshots, not yet played by a person. A run takes about 40 s for a bot.

## 3. Stats and combat
- Strength: attack power. Intelligence: spellpower. Dexterity: critical hits. Vitality: health. Haste: attack and cast speed.
- Weapons show a damage range.
- Damage: (base + flat) x (1 + all increased) x each more x crit, then enemy defenses.
- Cooldown: base / (1 + increased recovery rate).
- Defenses (planned): armor with diminishing returns, resistances capped at 75%.
- Ailments (planned): burn, poison, bleed, chill, freeze, shock.

## 4. Gems and builds (planned)
- No classes. Gems define the build.
- Proposed slot colors: red attack, blue support, green passive, gold trigger.
- Proposed: 2 skill slots growing to 4; up to 3 supports per skill; one gold slot late game.
- Copies of passives stack. Tags decide what a gem affects.
- Passive board: proposed 1 point per level.
- Triggers need cooldowns and a chain limit.

## 5. Acts
**Act 1 (levels 1-10), proposed layout:** Ashford village (1-3, clear imps), old mine (4-6, rescue blacksmith, Flame Wave), burned village (7-8, Dash and first support), forge depths (9-10, Forge Warden).
- Villages: merchant, blacksmith, quest giver.
- Later: Act 2 (11-20), Act 3 (21-30), endgame rift maps (30-50).
- Trading is with vendors. Upgrading at the blacksmith.
- Separate test room that does not touch the real save.

## 6. Legendaries (as written in the code)
| Item | Slot | Effect |
|---|---|---|
| Magma Reaver | Weapon (axe) | Bladestorm: on hit, 2 s spin, all crits (18% melee, about 12.6% spells) |
| Frostbound Heart | Amulet | Bolts chill; every 3rd cast makes a Frost Nova |
| Voidcaller | Weapon (staff) | 22% on hit: rift pulls and damages |
| Stormkeeper | Gloves | Crits chain lightning to 3 enemies |
| Bloodforged Crown | Helm | Heal on crit and kill; +25% attack power when low |

## Art direction (from inspiration images, 22 Dec 2026)
Take the ideas; do not copy the art. Keep our own dark-fantasy identity.
- Calm, dark floor. Bright color is for combat, loot and landmarks.
- Town landmarks have their own light (forge warm, portal cool).
- Enemy attacks show a ground warning before they land.
- Each enemy type has a distinct silhouette.
- Icons: one clear shape on dark. Icon color shows the effect; frame and beam show rarity.
- Crits are big; ordinary hits stay small. Keep the screen center free of HUD.

## Free resources (checked 22 Dec 2026)
Check the license of every download; public code without a license is not free to reuse.
- Sounds, CC0: https://kenney.nl/assets/rpg-audio
- Particle sprites, CC0: https://kenney.nl/assets/particle-pack

## Must-follow design rules
**How it should feel**
- The hero starts as a weakling: about 3 hits per basic enemy, small packs, plain gear.
- Power and hordes grow steadily. Endgame means speeding through dungeons with damage everywhere and enemies that keep coming.
- Nothing endgame early. Gear is rare, and equipping a find should feel useful and unique.
- It must look good: readable effects, rarity beams, clear item comparison.

**Builds**
- No classes. Skill gems, supports, passives, triggers and gear combine freely, for very strong late-game combos.
- Gems and passives can raise damage, tick rate, cooldown recovery, area and projectiles. Copies stack.
- "Increased" bonuses add together; each "more" bonus multiplies. One shared damage calculation for every skill.
- A keystone passive is big and has a drawback. Strong enemies should require defenses, not only damage.

**Town and endgame**
- Merchant sells basic gear and buys loot. Blacksmith upgrades +1 to +10; failure costs materials, never the item. (Built 23 Dec: five steps and no failure, because Temper was far too strong. The owner may change this.)
- Later: enchanter rerolls one stat at a rising price; gambler sells unidentified items; shared stash.
- Legendaries begin in Act 2, rarely.
- Rift maps tiers 1-20 with modifiers that raise difficulty and rewards, a boss every fifth tier, and bad-luck protection for legendaries.

**For the agent**
- Build one playable step at a time and keep the build passing. Act 1 must be fun before Act 2.
- Keep combat, art and sound where possible. Replace the arena wave mode and old item progression as acts are built (this overrides older "preserve everything" notes).
- Borrow ideas from Path of Exile and Diablo; do not copy their art, names or code.

## 7. Roadmap
1. Get a green build and test on the phone.
2. Gem slots, three skills, three supports.
3. Act 1 villages, zones, quests, boss.
4. Vendors, blacksmith, stash.
5. Looks: rarity beams, item comparison, effects.
6. Acts 2-3, then endgame.

## 8. Working rules
- **Owner rule:** stay updated all the time. After every piece of work, record it in this file, including new rules the owner gives. Check the repo before reporting its status.
- Inspect code before changing it. Keep systems modular.
- The first major goal: find gear, see rarity, pick up, equip, see stats change, use legendary effects.
- Old roadmap milestones: inspection, loot, inventory, legendaries, ground visuals, admin and save, testing, polish.

## 9. Running locally (from README)
Open in Android Studio, add `.env` with GEMINI_API_KEY (never share it), remove the debugConfig signing line in app/build.gradle.kts if it causes trouble, run on device. Note: the GitHub build keeps that line.

## 10. Open questions
- Should legendaries stay on the ground when the bag is full?
- Should spell Bladestorm chance be 18% too?

## Change log
- 22 Dec 2026: merged all notes; recorded the code changes and design decisions above.
- 22 Dec 2026: added agent handoff section.

- 22-23 Dec 2026: first green build, gems, Act 1, browser version, maps, knowledge file, new look, four agent roles, report on builds and endgame. Research on the whole game started.

- 23 Dec 2026: mob system on claude/w-combat. Ranks, 12 powers, packs with roles, own moves and habits for each kind, Shieldbearer and Mender, new Forge Warden. Bot numbers (16 runs each, all of Act 1): folds and good timing 246 s, quench at white 254, never 321, at once 338; no deaths for a bot that dodges. Details: KNOWLEDGE.md part 7, BRIDGE_COMBAT.md. No person has played it.

## Handoff for a new agent
The owner works from a phone and wants this file updated after every piece of work. First check whether the changes below are in the repo, then get a green build (`assembleDebug`, then `testDebugUnitTest`) before adding features. Older files LootCore.kt and Legendary_Items.md are obsolete.

1. Bolt crits: `isCrit` is true while `player.bladestormTimer > 0f` (ArenaEngine).
2. Victory with full bag: leftover loot adds `(rarity.ordinal + 1) * 6` shards.
3. Hero level: `toLoadout()` saves `player.level`; `initial()` uses `loadout.heroLevel` for stats and level, with XP needed 75 x 1.32^(level-1). ArenaScreen starts runs at the saved level, replay keeps it, autosave watches it. Level-up sets `lootItemLevel`.
4. Enemy HP multiplier (`enemyHpScale`, LootDatabase): expected hero hit at level / at level 1 (Magic weapon average 20.48 x weapon scale, plus Str x 1.6, with Dex crit), times 1 + 1.8 x clamp(1 - (L-1)/29, 0, 1).
5. Enemy damage (`enemyDamageScale`): (166 + 16 x (L-1)) / 166.
6. Extra enemies per wave: (L-1)/2, max 30. Spawn delay: max(0.15, 0.72 - L x 0.012) s.
7. Drops: normal 3%, brute 10% then the 3% roll, boss 2 items. Boss signature legendary 8%, only above level 10.
8. Level 10 and below: rolls above Magic become Magic (25%) or Common; crafting gives Magic.
9. build.yml: JDK 21, Gradle 9.3.1, copies .env.example, creates debug.keystore if missing, uploads the APK.

## Change log addition
- 22 Dec 2026: attached all original notes below.
- 22 Dec 2026: added must-follow design rules.

# Appendix: original notes
Unchanged. Where they differ from the sections above, the sections above are newer.

---

## Original file: Project_Overview_33b1cc13.md

````markdown
---
tags:
  - arpg
  - project
---

# Project Overview

## Vision

Develop the existing single-player 2.5D ARPG into a cohesive dark-fantasy action RPG with satisfying combat and exciting loot.

## Scope

- **Project type:** Continue and improve the existing game.
- **Mode:** Single-player.
- **Primary development focus:** Loot and equipment.
- **Visual direction:** Dark fantasy, readable combat effects, distinctive item drops.
- **Language:** All in-game text should be English.

## Design principles

- Preserve working systems unless a change is agreed upon.
- Build on the existing project rather than starting over.
- Keep systems modular and documented.
- Make loot exciting, understandable, and rewarding.
- Coordinate graphics and code so visuals match actual game behavior.

## Definition of the first major release

The first major milestone is complete when players can find randomized equipment, identify its rarity, pick it up, equip it, see their character stats update, and use legendary effects in combat.

````

---

## Original file: Shared_Gameplay_Requirements_3fe6b3fc.md

````markdown
---
tags:
  - gameplay
  - requirements
---

# Shared Gameplay Requirements

These requirements apply to both graphics and coding work.

## Character attributes

| Attribute | Intended effect |
|---|---|
| Strength | Provides Attack Power |
| Intelligence | Provides Spellpower |
| Dexterity | Supports critical specialization |
| Vitality | Provides health |
| Haste | Increases attack and cast speed |

The exact formulas should be documented and balanced during implementation.

## Weapons

- Weapons should display a damage range, for example `46–82`.
- Weapon damage is the weapon's core offensive stat.
- Avoid adding unrelated primary stats directly to the weapon damage display.

## Combat

- Haste should make attacks happen faster.
- Faster attacks should produce appropriately frequent damage numbers and combat feedback.
- Spellcasting should use Spellpower.
- Combat feedback must remain readable and performant.

## Items

- Equipment should support randomized stat rolls.
- Item power should scale with level.
- Legendary items should have distinctive unique effects.
- All in-game text must be English.

## Compatibility

Before replacing an existing system, inspect it and document the impact. Preserve existing functionality wherever possible.

````

---

## Original file: Development_Roadmap_f8292874.md

````markdown
---
tags:
  - roadmap
  - milestones
---

# Development Roadmap

## M1 — Project inspection and planning

- [ ] Inspect existing code, assets, and project structure.
- [ ] Document current gameplay and item systems.
- [ ] Agree on shared architecture and naming.
- [ ] List required art assets and implementation dependencies.

**Completion criteria:** both agents understand the existing project and agree on how to extend it safely.

## M2 — Loot foundation

- [ ] Create or extend the item database.
- [ ] Implement five rarity tiers.
- [ ] Generate randomized equipment stats.
- [ ] Scale item power with item/player level as designed.
- [ ] Add basic rarity presentation.

**Completion criteria:** enemies or loot sources can produce valid items with appropriate rarity and randomized stats.

## M3 — Inventory and equipment

- [ ] Implement inventory slots and item storage.
- [ ] Implement equip and unequip behavior.
- [ ] Show item comparisons.
- [ ] Recalculate character stats when equipment changes.
- [ ] Build or update inventory and equipment UI.

**Completion criteria:** items can be collected, managed, equipped, and correctly affect the character.

## M4 — Legendary equipment

- [ ] Add all five legendary items.
- [ ] Implement unique effects.
- [ ] Add level scaling and randomized stat rolls.
- [ ] Test legendary effects in combat.

**Completion criteria:** all five legendary items work and their effects are visible and testable.

See [[Legendary Items]].

## M5 — Ground loot and visual effects

- [ ] Add distinct ground visuals by rarity.
- [ ] Add legendary glow, beams, or other standout effects.
- [ ] Add floating item names.
- [ ] Add pickup feedback.
- [ ] Add combat animations and particles where needed.

**Completion criteria:** players can quickly recognize valuable drops and understand combat feedback.

## M6 — Admin tools and save/load

- [ ] Add an admin item browser.
- [ ] Add tools to generate or grant items.
- [ ] Add stat and item testing controls.
- [ ] Support legendary testing.
- [ ] Save and load inventory/equipment reliably.

**Completion criteria:** developers can inspect and test items without relying on random drops, and player progress persists.

## M7 — Integration and testing

- [ ] Integrate graphics and code.
- [ ] Test equipment and randomized stats.
- [ ] Test every legendary ability.
- [ ] Test save/load and edge cases.
- [ ] Fix bugs and optimize performance.

**Completion criteria:** systems work together without breaking existing functionality.

## M8 — Polish and expansion

- [ ] Polish UI and combat feedback.
- [ ] Balance loot frequency and item power.
- [ ] Prepare architecture for crafting.
- [ ] Plan dungeon-specific rewards.
- [ ] Write release and maintenance documentation.

**Completion criteria:** the core loot experience is polished and ready for the next content phase.

````

---

## Original file: Legendary_Items_bce33805.md

````markdown
---
tags:
  - items
  - legendary
---

# Legendary Items

## Shared rules

- Add five unique legendary items total.
- Legendary items scale with the player's current level.
- Their stats have randomized rolls, so copies can differ.
- Each legendary has a recognizable identity and unique effect.
- Effects must be implemented, tested, and documented—not just represented visually.

## Planned items

| Item | Theme / role | Unique effect |
|---|---|---|
| Magma Reaver | Two-handed magma axe | **Bladestorm:** spins for 2 seconds with guaranteed critical hits |
| Frostbound Heart | Frost-themed legendary | To be designed |
| Voidcaller | Void-themed legendary | To be designed |
| Stormkeeper | Storm-themed legendary | To be designed |
| Bloodforged Crown | Blood-themed legendary | To be designed |

## Magma Reaver — required behavior

- Two-handed axe.
- Magma/fire visual identity.
- Chance-on-hit effect named **Bladestorm**.
- When triggered, the character spins for 2 seconds.
- Hits during the effect are guaranteed critical hits.
- The effect needs clear animation, visual effects, and combat feedback.

## Design the remaining four

For each item, document:

- Equipment slot and weapon/armor type.
- Visual theme.
- Unique effect and trigger condition.
- Gameplay role.
- Level-scaling rules.
- Randomized stat pool and roll ranges.
- Visual/audio feedback requirements.
- Testing cases.

````

---

## Original file: Coding_Agent_Brief_d00ca0a7.md

````markdown
---
tags:
  - team
  - coding
  - brief
---

# Coding Agent Brief

## Mission

Extend the existing game with a robust loot-first foundation while preserving current functionality.

## Responsibilities

- Inspect the existing project before modifying it.
- Implement the item database and loot generation.
- Support five rarity tiers.
- Generate randomized equipment attributes.
- Scale item power with level.
- Implement inventory and equipment management.
- Integrate equipment with character stats and combat.
- Implement legendary abilities.
- Add the admin menu and item tools.
- Implement reliable save/load for inventory and equipment.

## Required gameplay rules

- Strength provides Attack Power.
- Intelligence provides Spellpower.
- Dexterity supports critical specialization.
- Vitality provides health.
- Haste increases attack and cast speed.
- Weapons display a min–max damage range.
- All game text is English.

## Legendary requirement

Implement all five items in [[Legendary Items]]. Magma Reaver must have a chance-on-hit Bladestorm effect that lasts 2 seconds and guarantees critical hits during the effect.

## Deliverables

- [ ] Existing-system inspection notes
- [ ] Item/loot data model
- [ ] Loot generation
- [ ] Inventory and equipment
- [ ] Stat integration
- [ ] Legendary effects
- [ ] Admin item browser/tools
- [ ] Save/load support
- [ ] Test notes and known issues

````

---

## Original file: Task_891cbb78.md

````markdown
---
created: {{date}}
status: todo
priority: normal
tags:
  - task
---

# Task

## Goal

## Context

## Steps

- [ ]

## Acceptance criteria

## Notes

````

---

## Original file: Meeting_Note_eacedab8.md

````markdown
---
date: {{date}}
tags:
  - meeting
---

# Meeting Note — {{date}}

## Attendees

## Decisions

## Tasks

- [ ]

## Blockers

## Next check-in

````

---

## Original file: README.md

````markdown
<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/2a07e987-310e-45d3-b220-9896e4cbc034

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.

````

## 25 December, 02:30: balance comes first
- The owner sent a checklist (`docs/balance/checklist.md`, with targets, viability and measuring rules beside it). Order: P0 core combat, P1 eight builds, P2 tree, P3, P4. **No balance is changed before he has said yes.**
- His living checklist: https://claude.ai/artifact/HiD4BukSG7AHHviNhKB1CK (Swedish, a doc). Update it whenever something is done, started or waits for him.
- `BalanceReportTest.kt` measures (`-Dbalance.report=5`; `-Dbalance.builds=35` for the builds only). Results: `docs/balance/measured_25dec.txt`. The hero in it is never hit, never misses and never dodges.
- Five proposals wait for his yes, tried together on a copy (`trial_five_changes_25dec.txt`): Bladestorm rests 1.5 times its own length, Undertow Trough 2 to 1.25, Shut the Valve 2.2 to 1.3, Sledge Rhythm triple heat to double, heat per extra enemy 2 to 1.
- The Rope Mile, the Salt Leech and the roomier maps are built on `claude/rope-mile`, 256 tests OK, not live. Not done: draw cost, touch test.

## 25 December, 02:40: his yes, first balance round and The Rope Mile are live
- He said yes to the five proposals and to The Rope Mile. Live version `1798162821-d679`. Branch `claude/first-build` holds it.
- In the rules: `StormRules.REST` 1.5 (own field `stormRest`; `quenchCd` stays 0.6 because others read it as "just quenched"), `TROUGH_POWER` 1.25, `VALVE_POWER` 1.3, `SLEDGE_HEAT` 2, `PER_EXTRA_TARGET` 1. Texts changed with them. The Quench button shows REST and the seconds.
- Checked: 258 tests, touch test of every button, bot from a fresh save through all seven zones (deaths 0, 0, 3, 1, 0, 1, 4), three more bots through The Rope Mile (2 deaths each, 270-325 s; it was 1 death and 193 s in one run before the round). Drawing on the roomier maps costs the same as before (Burned Village 31 and 33 ms here, without a graphics card).
- Not checked: his phone, how it feels, the sounds by ear.
- Next, in order: bots that take damage (survival and red quench), Inside the Wheel, the two fire builds, The Last Nail against groups, then life of groups and bosses in Act 2. Every new number goes to him first.
- The live rules were measured again after the round (`docs/balance/after_round_one_25dec.txt`): Bladestorm at most 39 % of the time; moving damage against the middle at 35 points: Shell Yard +29, Kiln +35, Wheel +30, Last Nail +10, Dips -10, Fifth Body -11, Five Hot Nails -11, Long Bake -30.

## 25 December: enemy AI as its own module (tools/enemy_ai)
- Asked for by the owner as a separate JavaScript module with a demo: `enemy_ai.js`, `demo_src.html` (the page), `enemy_ai_demo.html` (both in one file), `test.js` (`node test.js 1` also breaks the rules on purpose, to see that the tests notice).
- The module itself is not in the game. The game's enemies are run by the Kotlin rules (`MobBrain` and its neighbours), which the tests, bots and saves lean on.
- He said yes to moving the best of it into the game (03:00). `MobBrain.giveTurn`: everybody who wants to strike says so, the one who has waited longest and stands closest gets the turn, and only if his blow would not land within `MobRules.LANDING_GAP` (0.38 s booked, so that it is at least 340 ms in practice) of another. A heavy one first in line holds the queue. Who is striking is counted anew in each step, so a turn cannot leak. The Forge Warden is outside the line; his blow is respected by the others.
- Measured (`TurnTest`, `docs/balance/turns_before.txt` and `turns_after.txt`): blows closer than 340 ms went from 32-76 % to 0-2 %. Imps strike less often in a mixed pack, warlocks no longer go without a turn at low levels.
- Bots from a fresh save through all seven zones: 3 runs before, 7.3 deaths on average; 4 runs after, 7.3. Act 1 a little easier, the end of Act 2 perhaps a little harder; too few runs to say. 263 tests, touch test OK.

## 25 December, 03:55: who survives, and the second balance round (live `1798167164-c9ae`)
- `SurvivalReportTest.kt` (`-Dsurvival=12 -Dsurvival.zones=ROPE_MILE -Dbalance.fill=1`): a player who can be hurt. He sees a warning after 0.35 s (clumsy: 0.5 s), overlooks 20 % (clumsy: 45 %), walks or dashes out. [zones] walks a whole real zone.
- Found: the cards named from three to six gems, so half of the difference between builds was the card and not the build. With every place filled The Long Bake and The Last Nail are not weak.
- Found: red quench for ever was too safe against leaders (100 % won, a third of the damage of white).
- The owner said yes ("Ja", 03:48) after being told that the last test was running, before he had seen the list. In the rules now: `MILL_POWER` 1.35 (was 1.6), `VALVE_POWER` 0.8 (1.3), `KILN_STILL` 0.85 (0.7), red staggers an elite only when his guard is down, and every card names eight or nine gems. Texts follow.
- Measured on the live rules at 35 points, all places filled, moving: Last Nail +11, Wheel +22, Five Hot Nails -28, Long Bake -11, Dips -16, Shell Yard +7, Kiln +14, Fifth Body -7. Five of eight within 15 %.
- 267 tests, touch test, two bots through all seven zones (8 and 2 deaths).
- Pictures now come from Gemini and Grok; ChatGPT is on pause. New: `docs/from_chatgpt/act2/{nell_portrait,old_hinge_bare,props_3}.webp`, `docs/from_chatgpt/act3/*.webp`, `docs/from_gemini/villagers/*.webp`, `docs/from_gemini/old_hinge.html` (two faults repaired by me: a hidden variable in bake, a clock that did not exist).

## 25 December, 04:40: villagers, light, fight screen and the workshop (live `1798169581-b81c`)
- **Eight villagers built after their own turnaround sheets** (`tools/sprites/people.py`, sheets in `docs/from_gemini/villagers`, made ready with `people_prep.py`). Hilda, Bram, Edric from Gemini, the others from Grok. All share one scale (`TALLNESS` 82), so Toby is small by himself. Britta's sheet is saved, but she is still the old model.
- **Light after his five pictures** (`docs/from_grok/light`): `Zn.sky` in `world.js` gives each zone cold moonlight that falls in as a pool and a beam with dust; Act 1 has a deeper dark; fires glow more.
- **Fight screen after his own description** (`hud.js`, `heatCurve` in `figures.js`): blackened iron with cold edges, heat as a curve round Cleave, square pause and bag, a faint stick, no names on the buttons from level 5, an ember flare when an ability is ready.
- Saved for later: rings, helmets, boots (`docs/from_grok/gear`), Bell Foundry picture and Bellows Brute (`docs/from_chatgpt/act3`).
- **Workshop** (`tools/workshop/PROMPT.md`): the prompt for Grok to build an editor and test bench. `worker.js` runs the real rules (`game.js` of the build) without the page; the same seed gives the same run. Give him a new engine file when rules change.
- Checked: 267 rule tests, touch test, photos of the village and four zones. Not checked: his phone, speed there.

## 25 December, 05:10: The Empty Sluice and Nell
- **Zone 8, `EMPTY_SLUICE`, levels 13-17.** Rules in `FloodRules.kt` (tests in `FloodTest`), looks in `web/flood.js`, walls in `tools/world/sluice.py`, packed by `sluice_sheet.py`.
- Water rises in 20 s while he fights in a room. From 55% it is deep: he walks at 78%, a resting blade cools 5 per second, but a quench reaches 25% further.
- A wheel in every room: 4 quarter turns by blows, or one orange or white quench. It drains the room for 12 s and drags light enemies to it. Never on the way between two doors.
- Stone faces: 0.95 s warning in red, then a jet that throws everybody. The hero loses 7% life and 20 heat.
- Harder than The Rope Mile by the same step as before: blows 3.1, life 2.6, pressure 0.27.
- **Nell** comes to Ashford after The Rope Mile and gives the quest The Missing Gate.
- The boss Old Hinge waits at the top (see below).

- **Workshop (25 Dec):** Grok built it, checked and fixed by Claude: `tools/workshop/app`. Tests run the real rules; edits in Bygg reach only the sketch arena until built in here.

- **Your save (25 Dec):** pause menu, and the title screen for a new hero: save to a file, open a file, copy or paste as text. The hero played now is laid aside first (`emberforge_save_before_file`) and can be brought back. Code in `web/menus.js`.

- **Old Hinge, the boss of Act 2 (25 Dec)** (`Hinge.kt`, `HingeTest.kt`, `web/hinge.js`, `tools/sprites/salt.py`): waits in the last room of The Empty Sluice. The sluice gate is his shell: orange or white cracks it and he is down 1.9 s, after 7 s he lifts it again. Pinch, salt press (heavy), chain that reels the hero in. At 70% the water climbs twice as fast, two Tugmussels come and three walls of brine roll, each with a gap; whoever knocks him down while he winches stops them. At 35% the gate breaks for good: faster, a rush, and every hit bites 25% deeper. Life 1.5 times the Warden's at the same level. First clear 140 shards.
- Measured at 13 points with test players: five of eight builds measured with the final life. An ordinary player wins 83-100% of the fights in 27-51 seconds and loses 27-46% of his life, a clumsy one wins 75-100%. Not played by a person.
- **Act 3 material:** Bell Foundry effects from Grok, version 2 approved (`docs/from_grok/act3`). The boss is The Bellmother, first picture from Gemini (`docs/from_gemini/act3`); her chest must be covered. What Grok reads before each job: `docs/FOR_GROK.md`.

- **Held sideways (25 Dec, 07:20, live `1798179631-7df4`)**: the owner wants to play with the phone turned. `WD` is true when the screen is wider than tall. Fight: life bends round the left thumb, heat round the right, boss bar at the top. Gear, abilities (with sockets) and stats are in `web/wide.js`; the other pages are laid out in `ui.css`. Upright still works as before. Turning the phone in the middle of a zone repaints the floors (`turned`).
- Checked: 280 rule tests, 23 touch checks sideways, the old upright test, three more screen sizes. Not checked: his phone.
- **Handover**: `docs/HANDOVER.md`, test tools in `tools/check`, the built game on `claude/play`.
- **Launchable (25 Dec, 07:35)**: `web/launch` makes an installable version (icon, full screen, sideways, offline). It lies on `claude/play` and waits for the owner to switch on GitHub Pages. Tested in a browser at phone size with the internet cut off, not on his phone.
- **48 item icons from Grok** in `docs/from_grok/items/cut`: more looks for weapons, gloves, boots, chests, amulets; helmets and rings for later. Not in the game yet.
- **Full screen** (25 Dec, 07:45): at the first button on a phone, and in the pause menu, also in the version inside Claude. GitHub Pages could not be switched on from here; the owner does it.
- **Boots (25 Dec, 08:17, he said yes, live `1798183062-edee`)**: fifth place, from The White Ford on; the first steel of Act 2 is boots. Walking speed 4% + 1% for each step. Wet Soles (water, mud and own blows do not slow; Living: deep water does not cool), Coal Walker (dash leaves fire, 60% of the hero's damage a second for 2.5 s), Last Step (dash within 0.35 s before a blow lands: next color, rest 5 s; Living: dash ready). Rules in `TraitRules.kt`, tests in `BootsTest.kt`, effects in `web/boots.js`.
- Measured at 13 points against no boots (`docs/balance/boots_25dec.txt`): fights take 6% shorter to 9% longer, Old Hinge takes 5-8 points less of his life. The test player only dashes when he must, so a good player gets more out of Coal Walker and Last Step than this shows.
- **More item looks**: 9 weapons, 7 gloves, 7 chests, 9 amulets, 8 boots. The glowing one of each is only for legendary items (`ItemRules.glows`). New looks come last, the number is in every save.
- **Fixes (25 Dec)**: sideways, the same item card is used in the shop, the vault, at a beam and for the choice after a zone; win, death and boss screens fit; the hero stands lower (`MID`), so bosses are not under the bars; he shines through a boss, a brute or a pillar in front of him (`heroThrough`); everything that burns has painted flames instead of flat triangles.
- Still weak: the small map shows little, the vault and the road have the older look, life is shown twice in a fight (bar and curve).
