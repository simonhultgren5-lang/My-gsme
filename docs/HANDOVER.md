# Handover: how to lead Emberforge without Claude

Written 25 December 2026 for whoever leads next (Grok, Gemini or a person). Read this first, then `docs/GAME_MASTER.md` (the newest dates are right) and `docs/GAME_PLAN.md`.

## Who decides
Simon owns the game and has the last word. He plays on a Samsung phone in the browser, held sideways. He writes short messages in Swedish or English: answer in his language, short and plain. Never ask for his password or a token. Never change balance numbers before he has seen them and said yes. Say honestly what has not been tested.

## Where things are
- Repo `simonhultgren5-lang/My-gsme`, branch `claude/first-build`. `main` is his own.
- Rules in Kotlin: `app/src/main/java/com/example/data/models/` and `ui/viewmodels/ArenaEngine.kt`. They know nothing about the screen.
- The page: `web/`. `index.html` (loop, fight, drawing), `menus.js`, `cast.js` (upright bag), `wide.js` (all sideways pages), `tree.js`, `hud.js`, `world.js`, `figures.js`, effects in `fx.js` and its neighbours, `ui.css`. `WebGame.kt` hands the rules to the page.
- All `web/*.js` share one scope. Two things with the same name break the whole page.
- Pictures `web/art`, `web/icons`, `web/sprites`, `web/world`. Sounds `web/sounds`, `web/music`. Tools that make them `tools/sprites`, `tools/world`.
- What others have made and is not in the game yet: `docs/from_grok`, `docs/from_gemini`, `docs/from_chatgpt`.

## Build
Needs Java, Python 3 and the Kotlin compiler 2.4.21 (`kotlin-compiler-2.4.21.zip` from the JetBrains/kotlin releases on GitHub).

    web/build.sh <folder of kotlinc> out/index.html

Result: `out/index.html` and `out/pics/`. Both are needed. Open through a web server, for example `cd out && python3 -m http.server 8140`.

**Without the Kotlin compiler** you can still change how things look: the rules are already compiled inside the page. Change the files in `web/`, and make the same change in the built `index.html` on the branch `claude/play`. Anything in the rules needs the compiler.

## Test before Simon gets it
- Rules: `KOTLINC=<folder> JUNIT=<junit4.jar> HAMCREST=<hamcrest-core.jar> tools/check/rules.sh` (280 tests, about 90 seconds).
- Touch: `npm install playwright`, start the server, then `node tools/check/touch_sideways.js` and `node tools/check/touch_upright.js`. Every line must say ok, and `errors []`. Pictures land in `/tmp` or `$SHOTS`: look at them.
- Who survives a fight: `tools/check/survive.sh 13 -Dsurvival.zones=EMPTY_SLUICE -Dsurvival.runs=12`.
- A bot that wins says nothing about fun. Only Simon can say that.

## Give it to Simon
The link he plays on now belongs to Claude, and only Claude can change what is there. The built game also lies on the branch `claude/play`. To get a link of his own: GitHub, the repo, Settings, Pages, Deploy from a branch, `claude/play`, folder `/ (root)`. The page is then open to everybody who has the link. After that a new version is one commit on that branch.

**His hero does not follow to a new link.** In the old game: pause menu, Your save, Save to file. In the new one: Your save (or I have a save file on the first screen), Open file.

**The version for its own link** is an app: icon, full screen, sideways, works without internet. Make it from a normal build with `web/launch/pack.sh <built folder> <out folder>`, put the result on `claude/play`, and test with `PAGE=<address> node tools/check/launch_test.js` first. The version inside Claude cannot do these things.

## Never break
- Old saves must open. Names in the save (`TraitId`, `ItemKind`, `EquipmentSlot`, gem and zone names) are never renamed.
- Act 1 gives nothing above rare. Red on the floor means danger and nothing else. Bright orange is for the button to press now.
- Own names and own art. Path of Exile, Diablo and Torchlight show the level, never what to copy.
- When something new comes in, old things are changed so that everything fits.

## Next, in order
1. **Boots** (Simon said yes). A fifth place on the body, found from The White Ford on. Number: walking speed. Three traits: Wet Soles (water and mud do not slow you), Coal Walker (your dash leaves fire), Last Step (a dash just before a blow lands heats the blade). Icons are in `web/icons` (`boots_1..3`, `wet_soles`, `coal_walker`, `last_step`), effects in `docs/from_grok/boots` with three small things to repair. Places that must change: `EquipmentSlot`, `ItemRules`, `StatRules.pools`, `TraitRules`, `LootRules.steel` (not in Act 1), `ShopRules.stock` (skip a place with nothing to sell), `ItemArt.kt`, `WSLOTS` in `wide.js`, `MOULDS` in `cast.js`. Measure strength before and after and show him.
2. **New look for the UI.** Gemini draws the style first; the prompt asks for the fight, then gear, then abilities. `docs/from_gemini/icons_84.jpg` shows the item style, Grok remakes the items big.
3. **Act 3, The Bell Foundry**, boss The Bellmother: floor, walls, pieces, effects, loading picture and four enemies are ready in `docs/from_grok/act3` and `docs/from_chatgpt/act3`. Missing: her final pictures, rules, zone.
4. Later: helmet, ring, sets, more kinds of currency, real maps, lava wings, legendary gems.

## How to work well
One small thing at a time, finished and tested, then to Simon. Commit after every step with a plain sentence. Write what is done, what was measured and what is untested at the end of `docs/GAME_MASTER.md`. The helpers remember nothing between chats, so each prompt must hold everything.

## A prompt that works
The helpers do better work when every job has these parts. (The order comes from the open collection aj-geddes/useful-ai-prompts, the content is ours.)

    You are [who, for this job] for Emberforge, a dark fantasy action RPG on a phone held sideways.
    Read first: [link to docs/FOR_GROK.md]
    JOB: [one thing, one sentence]
    YOU GET: [files, pictures, exact names of functions]
    MAKE: [exact files, sizes, names, calls]
    GOOD LOOKS LIKE: [2-4 things that can be seen or measured]
    AVOID: [what went wrong last time]
    CHECK YOURSELF: [run it, look at pictures at 800x350, fix the three weakest things]
    DELIVER: [files + NOTES.md: works, not tested, chosen]

For a fault: what happens, what should happen, when it happens, the error text. Ask for the three likeliest causes and one quick test for each, before anything is changed.
