# One signature move, several forms: how supports, items and trees attach to it (for Emberforge)

Labels: **[FACT]** page, patch notes or guide. **[DEV]** said by developers. **[PLAYER]** opinion only. **[CODE]** read in our repo, 24 Dec 2026. **[CALC]** my arithmetic from code numbers. **[PROPOSAL]** my idea, untested, not sourced.
Method: web pages were read through a tool that summarises them. Check a quote on the page before printing it. Nothing in the game was run or changed.
Already covered in `ARPG stats system for Emberforge/sockets_and_links.md` and not repeated: socket colours, links, where sockets live, gear swaps.

## How do other games change a move's shape, and what worked or failed?

### Takeaway
The clean pattern is "pick one shape, then add modifiers that were checked against that shape". Hades does this best: a few upgrades are shut out by name, and one aspect gets an upgrade of its own. Known failures are one dominant variant, modifiers with nothing to work with, and tags that do not follow the new shape.

### Cited Findings

**Diablo 3 runes (2012, still the reference for "one active variant")**
- [FACT] Five runes per skill, one active, changed for free in a menu but not in the middle of a fight (three-second wait). — [Game Developer, 2012 analysis](https://gamedeveloper.com/design/diablo-3-s-ability-system)
- [DEV] Runes were first item drops in five types and five ranks, about 3,000 in all. In Feb 2012 they became level unlocks without ranks. Jay Wilson wanted one click and "an explosive benefit to that skill". — [PC Gamer, 20 Feb 2012](https://www.pcgamer.com/au/diablo-3-runestone-system-overhauled-in-latest-beta-patch)
- [PLAYER] July 2013: one poster said most skills were "hugely dominated by a single rune" and found only four skills where at least four runes had 5% use or more. Another said some runes were a "means to ends that don't exist", and complained of dull generic runes. — [PureDiablo](https://www.purediablo.com/diablo-3-forum-watch-96-the-promise-of-runes)
- [DEV] Wyatt Cheng, looking back: rune effects share a design space that legendary items fill better. "Designing to a number" is a trap: "Not every skill matches nicely to having 5 rune effects." — [Cheng Q&A](https://us.forums.blizzard.com/en/d3/t/wyatt-cheng-qa-about-diablo-iii-development/51384)
- [FACT] Patch 2.4.0 threw out and replaced several runes (Icebound Hammer, Barrels of Tar, Burst Fire and others) and redesigned more. No reason was given. — [Blizzard, 2.4.0 PTR notes](https://news.blizzard.com/en-gb/article/19941042/patch-2-4-0-ptr-patch-notes)
- [FACT] In the same notes, items *gave* rune effects: Vile Hive adds Pestilence to Locust Swarm, and a four-piece Raekor set gives Furious Charge every rune. — [same](https://news.blizzard.com/en-gb/article/19941042/patch-2-4-0-ptr-patch-notes)

**Diablo 4 (Lord of Hatred, patch 3.0, 28 April 2026)**
- [FACT] The trees now change active skills; passives left them. A Barbarian preview counted three main modifiers plus two pairs of extra ones, up to twelve combinations a skill. Before, there were two main modifiers. — [Icy Veins, before release](https://www.icy-veins.com/d4/news/diablo-4s-reworked-skill-trees-a-massive-upgrade/)
- [FACT] Rend, a close-range bleed, can become fire, send waves, or hit beyond melee range. — [Xbox Wire, 22 Apr 2026](https://news.xbox.com/en-us/2026/04/22/diablo-4-skill-tree-overhaul/)
- [FACT] Hydra can become a frost skill that works with other frost skills, or a close-range burning area. — [Icy Veins](https://www.icy-veins.com/d4/news/diablo-4-skill-tree-rework-deepens-buildcraft-like-never-before/)
- [DEV] Stated aim: veterans found the old branches "more of the same", and an upgrade should be felt at once. — [Xbox Wire](https://news.xbox.com/en-us/2026/04/22/diablo-4-skill-tree-overhaul/)
- [PLAYER] Fears before release: twelve could shrink to one correct choice, and a modifier that gear does not support gets dropped. The writer said only play would tell. — [Icy Veins](https://www.icy-veins.com/d4/news/diablo-4s-reworked-skill-trees-a-massive-upgrade/)
- [PLAYER, summarised by the site without quotes] After release opinion was split: choices mean more, but lost passive strength must come from gear and luck. — [DiabloBytes, 30 Apr 2026](https://www.diablobytes.com/diablo-iv/news/2026-04-30-diablo-4-lord-of-hatreds-allnew-class-skill-trees-divided/)
- [FACT] A month later the 3.1.0 test notes already adjusted single variants, such as Fire Bolt's Firefly and Frenzy's Raging. — [Icy Veins, 28 May 2026](https://www.icy-veins.com/d4/news/diablo-4-ptr-patch-notes-reveal-major-nerfs-coming-for-top-builds/)

**Hades 1 (aspects and Daedalus Hammer)**
- [FACT] An aspect is chosen before the run. The sword's Zagreus aspect gives only speed; Nemesis links the special to the attack; Arthur swaps the whole move set and adds an aura. — [Hades wiki, Stygian Blade](https://hades.fandom.com/wiki/Stygian_Blade)
- [FACT] Hammer upgrades that change the shape exclude each other. World Splitter, Flurry Slash and Cruel Thrust cannot be combined, and all three are "Incompatible with Aspect of Arthur". — [same](https://hades.fandom.com/wiki/Stygian_Blade)
- [FACT] Arthur has an upgrade no other sword aspect gets, Greater Consecration, which grows his aura. — [same](https://hades.fandom.com/wiki/Stygian_Blade)
- [FACT] Partial cases are written on the upgrade. Piercing Wave gets no healing from Cursed Slash, and Super Nova does not enlarge Arthur's aura. — [same](https://hades.fandom.com/wiki/Stygian_Blade)
- [FACT] Two hammers a run is normal and a third can be bought. — [Hades wiki, Daedalus Hammer](https://hades.fandom.com/wiki/Daedalus_Hammer)
- [FACT] In Hades II each hammer upgrade carries conditions (`HasAll`, `HasNone`, `IsAny`) on the aspect in use, so one that does not fit is never offered. — [Hades II modding wiki](https://sgg-modding.github.io/Hades2ModWiki/docs/creating-mods/Weapon_Aspect/Hammers)
- [DEV] A Hades II idea that did not work as a boon was moved to a weapon aspect instead of being deleted (sprint for a blast, now on Aspect of Nyx). — [PC Gamer](https://www.pcgamer.com/games/roguelike/hades-2-lead-says-they-didnt-nerf-the-games-most-popular-boons-but-rather-found-new-homes-for-them-during-early-access-development)

**Path of Exile 1 transfigured gems (3.23, Dec 2023, still in the game)**
- [DEV] Three older systems that only nudged skills (alternate-quality gems, helmet enchants, threshold jewels) were merged into full alternate versions "with different functionality and balance". — [3.23.0 patch notes](https://www.pathofexile.com/forum/view-thread/3451455)
- [FACT] Examples of shape: Ball Lightning can stand still and zap, or circle the hero, instead of flying away. — [Maxroll](https://maxroll.gg/poe/news/all-transfigured-gems-revealed-so-far)
- [PLAYER] Skills that got no alternate version were called "massively nerfed", since their old bonus vanished. Others disagreed. — [PoE forum, Dec 2023](https://www.pathofexile.com/forum/view-thread/3452820/page/4)
- [PLAYER] Getting the wanted version alone took one player over 8 hours, because the font gives random ones. "It took the fun out of the league entirely." — [PoE forum, Oct 2025](https://www.pathofexile.com/forum/view-thread/3869683)

**Last Epoch (skill trees that convert a skill)**
- [DEV] Wide choice near the start, wanted nodes easy to reach, odd ones deeper, and no node so strong that it dictates the build. The recurring-hit chance is multiplied by 0.8 each time, a limit players can understand. Some nodes needed several rounds "to avoid degenerate gameplay". — [Making Last Epoch: Skill Design](https://forum.lastepoch.com/t/making-last-epoch-skill-design/78179)
- [PLAYER] Points before a conversion can be dead weight for the very build that wants it. Others like that price. — [Last Epoch forum, Nov 2021](https://forum.lastepoch.com/t/pre-existing-conversion-nodes-should-be-easier-to-access-as-they-enable-builds/45712)
- [FACT] A node turned Smite into a Void spell but its tags stayed Fire, so it missed the Void bonuses. The developer said only the tag was wrong and later fixed it (0.7.8b). — [Last Epoch forum](https://forum.lastepoch.com/t/temporal-corruption-does-not-change-smites-skill-tags/20402)

### Inferences
- **Few, clearly different shapes beat many.** Diablo 3 needed five everywhere and filled up with dull ones. Six Quenches (plain plus five) is enough. Do not add "red ring" and "blue ring".
- **A variant loses when the rest of the kit has nothing for it.** So each form needs at least one trait, one tree node and three supports that are clearly at home on it.
- **Form is chosen, never rolled.** The Path of Exile complaint is about chance on the piece that makes the build. Luck belongs on the numbers.
- **Later layers may break the rule** (Raekor: all runes at once). In Emberforge that is a job for an endgame unique, not for the form.

### Gaps
- No official usage figures for Diablo 3 runes or Diablo 4 variants. The 2013 claim is one player's count.
- Exact texts and tags of individual transfigured gems could not be fetched, so "do tags follow the new shape there?" is open.
- No GDC talk on this exact topic was found. Whether Diablo 4's variants settled into one best choice by December 2026 was not confirmed.

## How are forms unlocked over a campaign without the first becoming useless or always best?

### Takeaway
Keep the first form as the all-round baseline, give every later form a different job at about equal strength, and make swapping free outside a fight. Growth should come from items, supports and tree, never from the form's place in the story.

### Cited Findings
- [FACT] Diablo 3: runes start at level 6 and arrive with skills as you level. Each is about as strong as an old rank 4 or 5, so new ones are not upgrades by rank. — [PC Gamer, 2012](https://www.pcgamer.com/au/diablo-3-runestone-system-overhauled-in-latest-beta-patch)
- [FACT] Hades: aspects need all six weapons first, then Titan Blood. Each has five levels, and a fourth, hidden aspect comes much later. The first aspect of every weapon only gives better numbers. — [RPG Site](https://www.rpgsite.net/feature/10254-hades-infernal-arms-weapon-aspects-guide-every-weapon-aspect-and-upgrade-unlock)
- [FACT] Path of Exile: alternate gems come from a device at the end of the Labyrinth, and the changed gem keeps level and quality. — [Maxroll](https://maxroll.gg/poe/news/transfigured-gems-from-the-reveal)
- [PLAYER] Advice to those who struggled: level with an ordinary build, since most builds need the special gem only later. — [PoE forum, Oct 2025](https://www.pathofexile.com/forum/view-thread/3869683)
- [FACT] Free changes have a price for keen players: they may re-spec for each encounter. Diablo 3 answered with a bonus that was lost on a change. — [Game Developer, 2012](https://gamedeveloper.com/design/diablo-3-s-ability-system)

### Inferences
All [PROPOSAL]:
- **The plain Quench is a form with a name and a slot of its own**, not "nothing chosen". It has no drawback: it hits all round, at once, and it needs no aim. Everything else pays for its strength with reach, time or safety.
- **The colours keep their jobs in every form:** red is the way out (push, dash ready), orange breaks shells, white clears the room. The form changes only the shape. The player learns one thing per act, not three.
- **Folds keep their rule in every form:** +20% power each ([CODE] `FOLD_POWER`). If a form turned folds into something else, fold nodes would be worth different amounts on different forms. The plan says folds make the form larger; do that mostly in the picture, with at most 3% more reach a fold.
- **Budget first, then feel** (first numbers to test, as damage compared with the plain Quench of the same colour):

| Form | Where it wins | Per enemy hit | Covers | Pays with |
|---|---|---|---|---|
| Plain | Never wrong | 1.0 | Circle 0.46 / 0.54 / 0.72 [CODE] | Nothing |
| Bladestorm | Walking through a crowd | 1.2 if they stay the whole storm | Circle 0.52 that moves | Time, no Dash |
| Iron ring | Tough groups, safety from melee | 1.2, most of it late | Circle about 0.55 | Late damage, shooters |
| Lava crack | Corridors, shells in a row | 1.25 | Line 1.6 x 0.32 | Nothing beside or behind |
| Anvil drop | Boss, elite | 1.5 | Circle 0.24 | A miss wastes everything |
| Chain spark | Spread-out crowds | 0.9 for each of 3 / 5 / 8 | Jumps up to 0.75 | One hit only on a lone boss |

- [CALC] Share of the plain white circle: storm 52% at any moment, crack 31%, anvil 11%. That is why those three may hit harder.
- [CALC] Let the storm burn 33 heat a second. Red then lasts 0.8-1.8 s, orange 1.8-2.7 s, white 2.7-3.0 s. Colour gives length by itself. At the old tick of 0.22 s that is up to 13 ticks at white, so about 0.8 of a blow each.
- **Settle a contradiction in the plan.** It says the Act 2 storm lasts "as long as the heat does" and also that a *held* Bladestorm belongs to endgame. Suggested reading: in Act 2 the storm uses the heat you had when you pressed and cannot be refilled. The endgame unique lets kills refill it.
- **Unlock moments:** hand over each form in a room built for it (storm: crowd; ring: brutes with a shooter; crack: a row of shells). Swap free in The Casting, as decided.
- **Test goal:** in the bot, no form more than 15% faster than plain over a whole zone, and each form best in at least one kind of room.

### Gaps
- No source measures how often players return to the first form. The balance goals are my own.

## How do tag systems keep supports meaningful on every form, and what happens to combinations that make no sense?

### Takeaway
Tags decide what may be fitted, but someone must still check each pair by hand. Good games then hide or refuse the bad pair and print partial cases on the card. The worst result is a stone that fits and silently does nothing.

### Cited Findings
- [PLAYER] Path of Exile 2 at launch: support gems could be put into skills they did not work with, and the skill menu gave no warning. — [PoE forum, 7 Dec 2024](https://www.pathofexile.com/forum/view-thread/3598003)
- [FACT] April 2025: a report shows the game refusing with "support gem does not work with this skill" for heralds granted by an armour. The player had not expected it. — [PoE forum](https://www.pathofexile.com/forum/view-thread/3770394)
- [FACT] Path of Exile 2 patch 0.3 dropped the limit of one copy of each support per character and gave many supports tiers. — [Mobalytics](https://mobalytics.gg/poe-2/guides/0-3-support-changes)
- [PLAYER] Last Epoch: rival conversion nodes shut each other off, and the losing node often says so. If two conversions do apply, the base damage is split evenly between the tags. — [Last Epoch forum, Mar 2024](https://forum.lastepoch.com/t/more-than-1-damage-conversion-node-on-a-skill-which-one-is-counted/70028)
- [FACT] Hades: excluded by name, never offered, plus one upgrade made for the odd aspect (see above). — [Hades wiki](https://hades.fandom.com/wiki/Stygian_Blade)

**What Emberforge has** (all [CODE])
- Five tags. Each support asks for at most one: Split, Chain, Homeward need Projectile; Widen, Backdraft need Area; Cold Core needs Spell; Kindle, Echo, Afterglow go anywhere (`GemModels.kt`).
- **Quench is not a skill gem.** It has no tags, no place for supports, and `modsFor` never runs for it.
- There are 12 supports, not 9. Force, Swift and Chill are missing in Gemini's table.
- **Two sets of support texts exist.** In `GemModels.kt` Backdraft also strikes behind, Afterglow lets a quench repeat the last skill, and Cold Core makes a spell act cold. In `docs/from_chatgpt/gems/gems.json` Backdraft *pulls* enemies to the first impact, Afterglow makes an area last longer, and Cold Core lowers damage taken for the first 0.4 s. Kindle is 60% in code but capped at 35% there.

### Inferences
All [PROPOSAL]:
1. **One verb for each stone, one line for each form.** Kindle burns, Split makes more pieces, Echo does it again, Widen makes it bigger, Chain jumps on, Backdraft draws in, Homeward comes back, Afterglow stays longer, Cold Core protects.
2. **Tags come from the active form, not from the Quench button.** The Smite bug shows the harm if they lag. Storm: Attack, Area. Ring: Area, Fire. Crack: Area, Projectile, Fire. Anvil: Attack, Area. Spark: Projectile.
3. **Tags are the first gate, a small hand-made list the second.** Tags alone would allow Backdraft on the storm, which already hits all round.
4. **Never fit silently.** A stone with no use is dimmed and says why in three words ("Hits all round"). If a form swap makes a fitted stone useless, it stays in place, is marked asleep, and wakes when you swap back. Never throw it out.
5. **Say the change before the tap:** "Echo on the crack: it opens again at 45%."
6. **Do not use Gemini's tag-to-stat list.** It relies on stats the owner refused, on Quench cooldown, and on a second stat for each tag. Quench follows Strength in every form (`GAME_PLAN.md`, Stats).

### Gaps
- No study was found that compares "hide", "dim" and "refuse" for bad pairs. The dimming advice is reasoning.
- A developer source for Last Epoch's splitting rule was not found; it comes from forum users.

## For Emberforge: 5 forms x 9 supports, and conflicts with traits and keystones

### Takeaway
**Everything in this section is a proposal unless marked [CODE] or [CALC].** With today's support texts, 18 of 45 pairs work as written, 9 need a line of their own and 18 have no use. Using the gems.json meaning for Backdraft, Afterglow and Cold Core brings that down to 4 dead pairs. The heaviest conflicts are reach that multiplies too far, bursts that fire by themselves, and rules that only live 0.6 s after a quench.

### Cited Findings

**Code facts the rules must respect** (all [CODE], `/home/claude/my-gsme/app/src/main/java/com/example/`)
- White is worth 9 blows, orange 4.2, red 0.8. Five folds double it (`HeatRules.kt`).
- `burst()` in `ArenaEngine.kt` is one instant circle with **one crit roll**. It empties heat and folds and starts the 0.6 s wait. Bursts by hand and bursts set off by a trait use the same code.
- **The 0.6 s window.** A kill counts as "at white" after a quench only while `quenchCd > 0` (`HordeRules.bursts`). In a 3 s storm or ring, kills after 0.6 s would not explode, because heat is already 0.
- **Imps flee** for 0.9 s right after any white quench (`MobBrain.scattered`). That works against the storm and the ring.
- **Two favours** (shells cracked, and most killed by one quench) count only in the step where the quench is released (`FavourRules.kt`). Later cracks and kills from a storm or ring would not count.
- `bladestormTimer` already exists for the old Magma Reaver legendary, and **every hit crits while it runs**. Reusing it would kill the crit stat.
- Held Breath stops white from cooling at all (`HeatRules.cooled`). A storm fed from the live heat bar would then **never end**.
- A pool of fire is always a circle (`HeroPool`).

**A. Base rules that solve most conflicts**
1. At the press, colour, heat and folds are read and locked. Heat goes to 0 at once, as today. The form then runs on its own clock.
2. A form's own hits give no heat, no folds, and set off no second form.
3. While a form lives, its colour counts for kills, bursts and Running Fire. Needs its own timer; do not stretch `quenchCd`, or imps would flee the whole time.
4. One crit roll for the whole form, as today.
5. One form at a time on the floor. A new ring replaces the old one without the final blast.
6. **What bursts by itself is always the round blast. What you release yourself has your form.** One exception: Shut the Valve.
7. "Reach" means one thing for each form: storm and ring radius, crack length, anvil radius, distance of the spark's jump. **All reach bonuses together stop at x1.75.**
8. Added damage from supports stops at 100% of the hit for each enemy (already a rule in `gems.json`).

- [CALC] Why rule 7: Widen 1.35 x Empty Ladle 1.35 x Living Far Quench 1.33 x three Wide Splash 1.15 = **x2.8**. The white circle would go from 0.72 to 2.0, nearly eight times the area.

**B. The table.** F = works as written, O = needs its own line, **N** = no use with today's text, with a replacement.

| Support | Bladestorm | Iron ring | Lava crack | Anvil drop | Chain spark |
|---|---|---|---|---|---|
| **Kindle** | F. Those it touches burn. Renewed, never stacked by each tick | F. Touching a stake sets fire; so does the final blast | F. All along the line burn | F. One heavy burn. Good on a boss | F. Each one struck burns |
| **Split** | O. Two sparks fly out each second, storm hits 25% less | **N.** A wall cannot be split. Dim it | F. Three cracks in a fan, 25% less each. An enemy is hit by one only | **N.** One blow is the whole idea. Dim it | F. Two sparks, 25% less each, never on the same enemy |
| **Echo** | O. When you stop, the storm spins on where you stood for 0.8 s at 45%. You can Dash | F. The final strike comes twice, second at 45%. At red and orange it adds one closing strike | F. The same crack opens again at 45% | F. A second blow on the same spot at 45% while they are stunned. Best home | F. The spark runs the same way again at 45% |
| **Widen** | F. Bigger circle | F. Bigger pen: holds more | F. Wider, not longer | F. Easier to hit. Weak but honest | O. Jumps 35% further |
| **Chain** | O. Once a second a spark jumps to one enemy outside | O. The final blast jumps to 2 outside. Answers the shooters | O. From its end it jumps to 2 not yet hit | O. The blow leaps to 2 nearby, 40% less each time | F. 2 more jumps. Best home |
| **Backdraft** | **N.** Already hits all round. Replace: pulls light enemies in once at the start | **N.** Has no behind. Replace: pulls light enemies inside before it shuts | F. A shorter crack behind you at 60%. Best home | **N.** Has no behind. Replace: pulls light enemies under the anvil | **N.** Has no direction. Replace: drags each one struck toward the next |
| **Homeward** | **N.** Nothing flies. Dim it | O. At the end the stakes fly home to you, 60% to those in the way | F. The crack runs back to you, 60%. Best home | **N.** Nothing flies. Dim it | O. The last jump turns and strikes the last enemy once more, 60%. Helps on a lone boss |
| **Afterglow** | **N.** A quench cannot repeat itself. Replace: storm lasts 0.4 s longer | **N.** Replace: ring stands 1 s longer | **N.** Replace: the crack glows and burns for 2 s | **N.** Replace: a hot mark stays 2 s | **N.** Replace: those struck glow; the next one who touches them catches fire once |
| **Cold Core** | **N.** Would make the form cold, and a cold blade cannot quench. Replace: less damage taken while you spin | **N.** Replace: less damage taken inside the ring for 1 s | **N.** Replace: less damage taken for 0.4 s | **N.** Replace: less damage taken from jump to landing | **N.** Replace: less damage taken for 0.4 s |

- Count: 18 F, 9 O, 18 N. After the replacements 41 of 45 do something, and 4 are dimmed (Split on ring and anvil, Homeward on storm and anvil).
- **Decide one text per support.** Recommended: Backdraft pulls, Afterglow lasts longer, Cold Core protects, everywhere. If Backdraft keeps "strikes behind" on the four abilities, the same stone would have two meanings. The crack may keep its extra crack behind as the one named exception.
- Backdraft as a pull comes close to Undertow Trough and the legendary Inward Tide. It should move light enemies only, and once.
- The three left out by Gemini: **Force** is at home on ring and storm (stops blows), weak on the others since orange and white already stagger. **Chill** works on all five. **Swift** as written (a kill makes the skill ready) must stay off Quench, which has no cooldown to shorten. Its gems.json text (shorter wind-up) suits only the anvil.

**C. Conflicts with traits and keystones**

| Name and rule today [CODE] | What goes wrong | Proposed rule |
|---|---|---|
| **Far Quench**: lands where you aim, up to 1.1 away | Storm: who spins? Crack is aimed already. The target picker looks for the best circle, not the best line | Storm stands at the target, 20% weaker, and Dash stays locked. Ring lands there but stands 2 s, not 3. Crack starts at the target and runs on. Anvil: you leap there. Spark: starts on that enemy. Needs one picker per form |
| **Boil Over**: white that runs out bursts at full power | A storm or a leap nobody asked for, with Dash locked | Round blast (rule 6). Same for all forms |
| **Held Breath**: white lasts until you are hit, then bursts at half | Endless storm if fed by live heat; losing control just when hit | Rule 1 ends the endless storm. Burst is the round blast. Note: this trait makes white with 5 folds normal, so test all forms with it |
| **Three Strikes**: after three reds the next counts as white | A "white" storm on 25 heat would last 0.8 s | A promoted quench counts as 90 heat. A red form counts once, when released |
| **Slag Edge**: orange or white leaves a pool | Storm moves, crack is a line, pools are circles | Storm: one pool where it ends. Ring: one in the middle. Crack: three pools of 0.20 along it. Anvil: one under it. Spark: one under the last enemy. Never two on the same enemy |
| **Running Fire**: orange kills burst too | Works only 0.6 s after a quench | Rule 3: counts as long as the form lives. Keep the drawing limit of 24 bursts |
| **Undertow Trough**: orange pulls and deals double, white deals nothing | Storm would pull on every tick. Anvil gets a whole crowd under a 1.5 blow, doubled. White anvil is a leap for nothing | Pull once, at the start, toward the shape's middle (the line for the crack, the first enemy for the spark). On the anvil the doubling is x1.35. White keeps its price; the button says "No damage" |
| **Shut the Valve**: bursts after 3 s with 2.2 power, no quench by hand | With rule 6 the whole form would be gone | The exception: the valve releases the **form**. Storm does not lock Dash. Anvil falls on the nearest enemy and you stay standing. Red and orange lines are dimmed, since they never happen |
| **One Good Nail**: white x2 on a lone enemy, x0.25 on more | Spark always hits several. Anvil is always nearly alone: free double. Storm meets new enemies all the time | Storm: counted at each tick. Ring: counted at the final blast. Crack: counted along the line. Anvil: x1.35. Spark: at white it does not jump, and strikes one enemy at x1.5 |
| **Shallow Bucket**: red leaves 10 heat, never any folds | Red rings on top of each other. Anvil loses its folds | Rule 5 for rings. Heat is given back when the form ends. Anvil gets no replacement; the screen says "No folds" |
| **Empty Ladle**: white without folds reaches 35% further | "Further" has no meaning for anvil and spark | Rule 7. Anvil 0.24 to 0.32, spark jumps 35% further, all under the x1.75 limit |
| **Crack Line**: orange +60% on enemies whose shell it breaks | In the storm only the breaking tick gets it | The bonus lasts for the rest of that storm or ring on that enemy. Crack is its best home |

- [CALC] Nail on the anvil: plain with Nail and 5 folds is 9 x 2 x 2 = 36 blows. Anvil 9 x 1.5 x 2 x 1.35 = 36.5. So the pair buys certainty, not more damage. With the full x2 it would be 54.
- [CALC] Trough on the anvil: 4.2 x 1.5 x 1.35 = 8.5 blows, against 8.4 for plain with Trough.
- [CALC] Crack Line in an orange storm of about 10 ticks: one tick with +60% is only +6% in all. That is why the bonus must last.
- [CALC] Slag Edge: 0.9 x 3.5 s = 3.2 blows for an enemy that stays. Three circles of 0.20 cover 0.38, one of 0.34 covers 0.36, so the crack gets no extra floor.

**D. Other clashes found on the way**
- **Red is the escape** ([CODE]: pushes and makes Dash ready). A red storm without Dash turns it into a trap. Proposal: Dash may cut a *red* storm short; orange and white keep the lock. This bends the owner's "no Dash", so ask him.
- **The anvil's leap** must not be a free shield. Red costs only 25 heat. No protection at red; 0.25 s at orange and white.
- **Mill of Blades** changes only Cleave today, but the plan uses it as layer 4 of Bladestorm. Decide: either it also covers the storm (+60%, 35% less reach), or the storm gets another node. Only one keystone can be held, so Mill and a Quench keystone never meet.
- **Quick Dip, Heat Rebate, Cold Bite:** give their gift when the form *ends*, or storm time eats it.
- **Legendaries in `gems.json` overlap with forms.** Iron Wake turns orange Quench into a lane, which is the lava crack. Short Stack adds a lane to white. Proposal: Iron Wake becomes an item for the crack (for instance: orange cracks run twice as far).
- **The Warden:** cannot be penned or pulled. White staggers him, then not again for 6 s [CODE]. So the ring needs its damage, not its walls, to be useful on him.

### Inferences
**Where do supports for the form sit?** The plan says stones change the form, but only the four worn places have holes. Options:
- (a) The form gets **its own holes: one in Act 2, two from Act 3.** Recommended. It is easy to read, and two stones out of nine give enough variety.
- (b) Stones on the weapon also work on the form. Fewer holes, but one stone then has two jobs and balance is tied.
- With one copy of each stone, as in code, a stone on the form is taken from an ability. That is a good choice. With several copies, as in `gems.json`, the cap in rule 8 must hold.

**Pairs that look like builds** (each uses form + support + trait + tree)
- Storm: Kindle + Chain, Slag Edge, then Crack Line or Running the Kiln. Walk through, everything burns.
- Ring: Backdraft + Echo, Running Fire, Undertow Trough. Gather, shut, blow up.
- Crack: Split or Homeward, Living Far Quench, Crack Line. The shell breaker.
- Anvil: Echo + Kindle, Cold Bite, One Good Nail with Twice Turned. The boss hunter.
- Spark: Chain + Widen, Running Fire, Running the Kiln. Bursts all over the room.
- Plain: any trait, Boil Over or Held Breath at their best. The safe one.

**Order to build**
1. Rules 1-6 in code with plain Quench only, and no change in feel. Prove it with the present tests.
2. Bladestorm with Kindle, Widen, Echo and Chain. Let the owner play it.
3. Table B as data, with one test that fails if any pair has neither an effect nor a reason text.
4. The ring, then the other three. The crack is the cheapest of those; the anvil needs a new hero movement.

**Watch in the bot:** Held Breath + storm, Trough + anvil, Split + Echo + Homeward on the crack (three ways to hit again), and red ring with Shallow Bucket and Quick Dip.

### Gaps
- No number here has been run. All budgets, times and caps are first guesses.
- Not decided by the owner: holes for the form, which support texts apply, Dash out of a red storm, Mill of Blades for the storm.
- The exact effect on frame rate of a long ring or storm in a horde of 15 is unknown.
- The sketch names (Iron ring, Anvil drop and so on) were not checked against other games.
