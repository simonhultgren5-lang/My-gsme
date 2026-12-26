# Sockets and links on gear, and a design for Emberforge

Labels: **[FACT]** page, patch notes or guide data. **[DEV]** said by the developers. **[PLAYER]** opinion. **[CODE]** read in our repo, 24 Dec 2026. **[CALC]** my arithmetic. **[PROPOSAL]** my idea, untested.
Method: web pages were read through a tool that summarises them. Check a quote on the page before printing it. poewiki.net blocked the reader, so PoE 1 numbers come from poedb and guides.

## Path of Exile 1: how sockets, colours and links work, and what hurts

### Takeaway
A skill gem sits in an item, and supports affect it only if their sockets are linked in that same item. The depth is loved, but colour, link luck and rebuilding after every swap are known pains. In July 2026 (3.29) the developers dropped the colour lock after 13 years. Do not build socket colours.

### Cited Findings
**Numbers**
- [FACT] Most sockets per item: body armour and two-handers 6; helmet, gloves, boots 4; one-handers and shields 3; normally none on amulets, rings and belts. — [poedb](https://poedb.tw/us/Item_socket)
- [FACT] Item level needed: 3 sockets at 2, 4 at 25, 5 at 35, 6 at 50. So sockets themselves pace the campaign. — [poedb](https://poedb.tw/us/Item_socket)
- [FACT] Two copies of one support do not both count on a skill; the highest level is used. — [poedb](https://poedb.tw/us/Item_socket)
- [FACT] Orb of Fusing rerolls links. A 100,000-orb test at 20% quality gave about 1 in 1,000 for six links. About 5% of players would need over 3,000. The bench sells a certain six-link for 1,500, five links for 150. — [poedb](https://poedb.tw/us/Orb_of_Fusing)
- [FACT] A guide (3.26) puts the 5th and 6th link at about 40% more damage each. — [Mobalytics](https://mobalytics.gg/poe/guides/6-link-early-game-methods)

**Colours, before and after 3.29 (Curse of the Allflame, 24 July 2026)**
- [FACT] Before: a socket tended to roll the colour of the item's attribute, more so with higher requirements. — [PoE Fandom wiki](https://pathofexile.fandom.com/wiki/Chromatic_Orb)
- [FACT] Now: any gem fits any socket. Sockets are white by default. A matching coloured socket is a bonus of +10% gem quality. — [3.29 patch notes](https://www.pathofexile.com/forum/view-thread/3985332/filter-account-type/staff)
- [DEV] Mark Roberts tied the change to letting people who found the game too complex come back. Another designer said colours never engaged him much. — [PC Gamer, 16 July 2026](https://www.pcgamer.com/games/rpg/after-13-years-path-of-exiles-devs-are-finally-ready-to-ditch-one-of-its-most-iconic-and-frustrating-mechanics/)
- The lock became a small bonus. Links stayed.

**Changing gear**
- [PLAYER] A player in Act 4 could barely keep one three-link while the guide wanted two. Advice: hoard socket orbs, do not spend them on gear you will soon replace, and early on put links and colours before the item's stats. (Nov 2024) — [PoE forum](https://pathofexile.com/forum/view-thread/3590669)

### Inferences
- That advice shows the harm: sockets outrank the item, and the player learns to hoard instead of improving.
- Luck on links needs a bench as a safety net. Emberforge already promises that Hilda never fails, so it should have no link luck.

### Gaps
- No survey says what share of players dislike links. The evidence is forum posts and the developers' own change.

## Path of Exile 2: why skills left the gear, and what sockets became

### Takeaway
Supports sit in the skill gem itself, so a new item no longer breaks a skill. Gear sockets became small stat upgrades (runes, soul cores). It fixed swapping, but some players miss the tie between gear and skill.

### Cited Findings
- [DEV, paraphrased by the press] Jonathan Rogers (ExileCon 2019): tying sockets and colours to items was a mistake. It was meant as depth, then the game had to become so generous that the original goal was lost. — [Massively OP](https://massivelyop.com/2019/11/21/exilecon-2019-path-of-exile-2s-skill-system-reboot-and-ascendancy-classes/)
- [FACT] The 2019 preview named the pain as moving gems at every gear change. It let any skill gem reach six sockets. That was a plan, not the release. — [PC Gamer, 2019](https://www.pcgamer.com/uk/path-of-exile-2-preview/)
- [FACT] Rune sockets: up to 2 on body armour and two-handed martial weapons; 1 on helmet, gloves, boots, one-handed martial weapons; none on caster weapons, quivers, jewellery. Ten shards make the orb that adds one. — [Mobalytics](https://mobalytics.gg/poe-2/guides/runes-sockets) (says it is partly based on pre-release information)
- [FACT] A rune adds one modifier, e.g. +12% cold resistance. Soul cores come from Trials of Chaos and use the same sockets. — [Mobalytics](https://mobalytics.gg/poe-2/guides/runes-sockets)
- [FACT] At launch a rune could not be replaced. Patch 0.1.1 allowed overwriting, which destroys the old one. [PLAYER] People had left sockets empty so as not to ruin their resistances later. — [Mein-MMO](https://mein-mmo.de/en/players-are-grateful-for-a-tiny-change-in-path-of-exile-2-because-it-prevents-them-from-wasting-their-items,1218242)
- [FACT] 0.5.0 (May 2026) added over 100 runes. — [Vulkk](https://vulkk.com/2026/05/22/path-of-exile-2-patch-0-5-0-changes-overview/)

**Players**
- Against runes that cannot be removed: unintuitive and not fun (Dec 2024). — [PoE forum](https://pathofexile.com/forum/view-thread/3629933)
- One wants sockets back on gear, linked automatically; two others call a return to PoE 1 sockets a step back or oppose it. One support per character is also disputed: it limits builds, or it makes you think. (Dec 2024) — [PoE forum](https://pathofexile.com/forum/view-thread/3617330)
- Gear feels cut off from play style, and a fixed 9 skills gives no growth (Aug 2023, before release). — [PoE forum](https://pathofexile.com/forum/view-thread/3410466)
- New pain: sockets on the gem make it costly to try another skill, since that gem needs sockets of its own (Jan 2025). — [PoE forum](https://pathofexile.com/forum/view-thread/3712561)

### Inferences
- Each home for the socket punishes something. On the item: a new item. On the skill: a new skill. A socket that belongs to the **place on the body** punishes neither, and still sits "on the gear".

### Gaps
- Did not confirm today's PoE 2 rule for duplicate supports, or most supports per skill.

## Other games: what works and what does not, especially on phones

### Takeaway
The clearest models are Final Fantasy VII (a visible bar between two slots) and Diablo Immortal (one free tap moves everything to the new item). Runeword recipes and stat gems teach least and hoard most.

### Cited Findings
| Game | How it works | Lesson |
|---|---|---|
| Diablo 2 Resurrected runewords | [FACT] Exact socket count, item type and rune order on a plain grey base ([Gamepressure](https://www.gamepressure.com/diablo-ii-resurrected/runewords-rules-and-features/z4f08f)). Wrong order wastes the runes; a Hel rune saves the base but destroys a rune ([Icy Veins](https://www.icy-veins.com/d2/rune-word-guide)) | Great goal to hunt; hidden recipes and lost runes are harsh |
| Diablo 4 runewords (guide marked Season 16) | [FACT] One rune fills a meter by an action, one spends it on an effect. Two runewords at most, no repeated rune, never with gems on the same item ([Icy Veins](https://icy-veins.com/d4/guides/runewords-guide)) | "When I do X, Y happens" is readable. Hard limits and cooldowns tame it |
| Last Epoch idols (Season 2, 2025) | [FACT] 20 squares in a separate bag, opened by quests; idols come in 8 shapes ([Icy Veins](https://www.icy-veins.com/last-epoch/unlocking-idols)) | Slots from quests, untouched by gear swaps. Fitting shapes is fiddly for a thumb (my view) |
| Torchlight Infinite (phone and PC) | [FACT] 5 active skills, up to 5 supports each ([Maxroll](https://maxroll.gg/torchlight-infinite/getting-started/skill-system-overview)). Supports 1 to 5 cost 0, 10, 15, 50, 100 Energy, from gear and level. After a swap, supports can go inactive ([Maxroll](https://maxroll.gg/torchlight-infinite/getting-started/energy-system)) | One budget and one main skill is good. Silent shut-off is a trap. [PLAYER] One found Energy confusing ([TapTap, 2022](https://www.taptap.io/post/1674664)) |
| Diablo Immortal (phone) | [FACT] 6 main items with one legendary gem socket each, 13 normal sockets on the other six; 3 equal gems make the next rank ([Blizzard, pre-launch](https://news.blizzard.com/en-us/article/23574266/itemization-in-diablo-immortal)). On equipping, the game offers to move rank and gems, free, same slot ([Den of Geek](https://www.denofgeek.com/games/diablo-immortal-rank-transfer-explained)) | **Copy the principle:** one tap, all comes along |
| Final Fantasy VII | [FACT] A support materia changes the one it is paired with: hit all, absorb life, cast by itself on a knock-out ([StrategyWiki](https://strategywiki.org/wiki/Final_Fantasy_VII/Support_Materia)). On a weapon "Elemental" adds an element to hits; on armour it protects ([same](https://strategywiki.org/wiki/Final_Fantasy_VII/Support_Materia)) | **One stone, two meanings by where it sits** |
| FF VII Rebirth | [FACT] 0 to 6 sockets, a black bar marks a link, and unpaired sockets work for most materia. Weapons can gain sockets by upgrades ([Gamer Guides](https://www.gamerguides.com/final-fantasy-vii-rebirth/guide/gameplay/basics/equipping-materia-and-materia-sockets-final-fantasy-vii-rebirth)) | The link is visible without text |

### Inferences
- What survives on a phone: few sockets, a drawn link, tap instead of drag, and nothing lost on a swap.
- Stat gems fused three by three are upkeep, not choice. Skip them.

### Gaps
- Diablo 3 gems and Diablo 2 jewels were not looked up here; no claims are made about them.
- Found no published test of socket screens on phones. The phone lessons are inference.

## How to avoid punishing a player for a better item

### Takeaway
Let the sockets follow the player, never let gems be destroyed, and show before the tap that nothing is lost.

### Cited Findings
- Free move of gems at the moment of equipping: Diablo Immortal — [Den of Geek](https://www.denofgeek.com/games/diablo-immortal-rank-transfer-explained)
- Slots earned once, outside gear: Last Epoch — [Icy Veins](https://www.icy-veins.com/last-epoch/unlocking-idols)
- Permanent runes made players leave sockets empty: PoE 2 before 0.1.1 — [Mein-MMO](https://mein-mmo.de/en/players-are-grateful-for-a-tiny-change-in-path-of-exile-2-because-it-prevents-them-from-wasting-their-items,1218242)

### Inferences
Rules, weakest to strongest: (1) gems can always be taken out, (2) they move by themselves, (3) sockets cannot be worse on the new item, (4) sockets are not a property of the item at all.
- [CALC] Cost of breaking rule 3: we have 3 traits per slot and 4 slots, so a given trait is 1 item in 12. If only 1 item in 4 also had full links, the wanted item would be 1 in 48. At about two items a zone, that is 24 zones instead of 6.

## What Emberforge has today

### Takeaway
[CODE] Skills and supports already behave like PoE 2: the item does not matter to them. The parts for four abilities are mostly there: four worn slots, four button places, tag rules and unique supports.

### Cited Findings
All from `/home/claude/my-gsme` (read only).
- **Skills** (`GemModels.kt`): Cleave and Bolt at level 1, Flame Wave at 3. Skill slots 2, then 3 at level 5, 4 at level 12. **The fourth slot has no skill to hold.**
- **Supports:** 12, found as loot, one copy of each. Sockets per skill: 1 at level 2, 2 at level 6, 3 at level 12. So 6 seats at level 10, 9 at level 12.
- Fit: 6 supports go anywhere (Kindle, Echo, Afterglow, Force, Swift, Chill), 3 need Projectile, 2 Area, 1 Spell.
- **Items** (`ItemRules.kt`): one number that follows the hero's level, one trait, strength 0-3 found and up to 5 at Hilda. One Living item at a time.
- **Heat** (`HeatRules.kt`): red from 25, orange 60, white 90. A Cleave gives 8, or up to 14 in a pack. White lasts 5 s. A quench empties the blade.
- **Tree:** 88 nodes, 35 points, 8 keystones.
- **Prices** (`ShopRules.kt`, `KNOWLEDGE.md` 4c): steps 70 to 210, trait 180. A first clear pays 175 to 373 shards.
- **Buttons** (`web/index.html`, `buttons()`): four skill places, radius 46, 29, 29, 26, plus Quench and Dash. [CALC] No two of the circles overlap.
- **Save** (`InventoryRepository.kt`): `gems.skills`, `gems.supports` by skill, `ownedSupports`, version 2. Unknown names are skipped.
- **Conflict to know about:** `docs/research/Emberforge loot skills and UI.md` said five buttons is the limit and wanted the fourth skill button removed. The owner now asks for four abilities, so his wish wins. That is why the fourth must be slow and need no aim.

### Inferences
- [CALC] Four abilities with 3 supports each is 12 seats, and there are exactly 12 supports. Everyone would own the same set and only choose where. **More seats need more stones, or fewer seats.** Aim for at least 1.6 stones per seat.

### Gaps
- Nothing was run or measured for this note. How it feels to a person is unknown.

## Design A (recommended): The Fitting. Sockets live in the place, heat wakes the links

### Takeaway
[PROPOSAL] Each of the four worn places holds one ability and up to three linked supports. The links wake one by one as the blade heats. Sockets belong to the place, so a better item is always just better. **This is the one to build.**

### Cited Findings
All of this section is [PROPOSAL] unless marked. Ideas taken as principles: free move (Diablo Immortal), visible bar and double meaning (FF VII), no colour lock (PoE 3.29), one budget (Torchlight Infinite). Sources are above.

**1. Place is button**
| Place | Button | Starts with |
|---|---|---|
| Weapon | The big one | Cleave |
| Gloves | Second | Bolt |
| Cuirass | Third | Flame Wave |
| Amulet | Fourth | Firepot (new) |

Any ability may go in any place, so a caster can put Bolt on the big button. A place works even with no item worn, since a new hero has only a weapon.
In the story: Hilda makes *fittings* that clip into whatever you wear. On screen the sockets are drawn on the item.

**2. A link carries heat. This is our own idea.**
| Stone in the chain | Awake when the blade is |
|---|---|
| First | Always |
| Second | Red or hotter |
| Third | Orange or hotter |
| Bridge to a neighbour (endgame) | White |

- Order becomes a choice: what must work cold goes first, what is a reward goes last.
- A quench puts the outer stones to sleep, so letting go costs something more, and holding on gives something more. Loot and heat become one system.
- Links look at the real heat of the blade, not at the colour a skill acts as. Otherwise Cold Core would switch off its own chain.
- A repeat uses the heat from when it was set off, as today. Afterglow reads the heat just before the quench.

[CALC] Cleave from cold until three folds at white, no speed bonuses:

| Enemies | Blows | Second stone awake | Third stone awake |
|---|---|---|---|
| Pack (14 heat a blow) | 10 | 80% | 50% |
| One enemy (8 heat) | 15 | 73% | 47% |

If each stone gave 25% more damage, three always-on stones give x1.95. With waking links the average is about x1.70 in a pack and x1.66 against one, 13-15% lower, with the full x1.95 at orange and white.

**3. One loose socket per place (the owner's passive socket)**
No new item type. **The same support stone does something else when it sits alone:** linked it changes a skill, loose it changes *you*. Loose stones are always awake and never give plain damage.

| Stone | Loose effect (first draft) |
|---|---|
| Kindle | Enemies that strike you up close catch fire |
| Split | Your quench throws two sparks at enemies outside its ring |
| Echo | Every fourth dash is ready again at once |
| Widen | Your quench reaches 10% further |
| Chain | When a burning enemy dies, the fire jumps to one more |
| Backdraft | Hits from behind hurt 30% less |
| Homeward | Shards fly to you from across the room |
| Afterglow | After a quench you run 20% faster for 2 s |
| Cold Core | While the blade is cold you take 15% less damage |
| Force | Your first blow after a dash stops any enemy but a boss |
| Swift | Dash is ready 15% sooner |
| Chill | Enemies you dash past are slowed for 2 s |

This also makes every stone useful to every build, since a Projectile stone still has a use without Bolt.

**4. Growth from start to endgame**
| When | Abilities | Links in all | Most on one item | Loose | Seats | Stones in the game | Stones per seat |
|---|---|---|---|---|---|---|---|
| Level 1 | 2 | 0 | 0 | 0 | 0 | 12 | |
| Level 2-5 | 2, then 3 | 2, then 3 | 1 | 0 | 3 | 12 | 4.0 |
| Old Mine cleared, Hilda opens | 3 | 4 | 2 | 0 | 4 | 12 | 3.0 |
| Warden down | 4 | 6 | 2 | 1 | 7 | 12 | 1.7 |
| Act 2 ends | 4 | 8 | 3 | 2 | 10 | 16 | 1.6 |
| Act 3 ends | 4 | 10 | 3 | 3 | 13 | 21 | 1.6 |
| Endgame | 4 | 10 + 1 bridge | 3 | 4 | 14 | 24 | 1.7 |

Never 12 links: at 10 the player chooses 3-3-3-1 or 3-3-2-2. Six links at the end of Act 1 equals today's 2 per skill on three skills, so nobody loses.
New question per stage: Act 1 "what goes on my skill?", Act 2 "in what order?", Act 3 "which skill is the main one?", endgame "which two belong together?".

**5. The bridge (endgame, exactly one)**
Hilda joins two items next to each other. At white, the last stone of the first also helps the ability in the second, if its tags fit. It adds no stone, only shares one.

**6. Hilda**
- The story decides **how many** links exist. Hilda forges them. Shards pay, luck never enters.
- First link at Hilda: free, as thanks and as the lesson. The next two in Act 1: 150 and 200 shards. Act 2: 300 and 350. Act 3: 500 and 600. First guesses; Act 1 zones pay 175 to 373, later acts have no income numbers yet.
- **Moving a link between items is free in Ashford,** like giving back tree points. Stones can be moved any time outside a fight.
- A loose socket is a reward from a boss or a big quest, never bought.

**7. Swapping an item**
Nothing in the chain moves. The comparison shows number and trait, plus one line: "Your stones stay." The item never lists sockets, so there is nothing to compare.
Weakness: found gear has no socket surprise. New stones and traits must carry the excitement. If that feels thin later, let a **Living** item wake its links one colour early. That is only ever a bonus, and only one can be worn.

**8. On a 412 px screen**
- [CALC] Four rows, one per place. Page edge 16 + card edge 12 leaves 356 px. Item 56 + gap 8 + ability 56 + three times (link 8 + stone 48) + gap 16 + loose 48 = **352 px**. Four rows of 88 px are 352 px high, so all fits without scrolling.
- 48 px and 8 px apart is what Google advises for touch — [Google](https://support.google.com/accessibility/android/answer/7101858?hl=en).
- The link is a drawn bar with one, two or three notches, so colour is not the only sign.
- **Tap a row:** a sheet slides up in reach of the thumb. The chain is shown large (64 px), with the stones you own below. Tap a socket, tap a stone, done. No dragging.
- Stones that do not fit are dimmed and say why in three words. Each shows both texts: "Linked" and "Loose".
- **In a fight:** one to three small marks on the ability button light up as links wake, with the existing colour tones. No new meter.
- Keep the 0.45 s guard against double taps.

**9. Old saves**
1. Back up the old save under its own key first, as was done for version 2.
2. The skill list becomes places in order: first to weapon, second gloves, third cuirass, fourth amulet. Buttons stay where they are.
3. The supports of each skill become its chain, in the same order. Supports on a skill that is not in use go back to the pouch. Owned stones are untouched.
4. Links = what the story gives, or what is already in use if that is more. A level 12 hero with 9 seated supports keeps all 9.
5. Unknown names are skipped and never throw. Tell the player once: "Your skills now sit in your gear. Nothing was lost."

In code: a new map from slot to `Fitting(skill, stones, links, loose)`. `GemLoadout.skills` and `.supports` can be derived from it, so most of the engine stays as it is. `modsFor(skill)` must also take the heat stage. That call is the real work, along with the tests around it.

**10. Keeping power under control**
- One copy of each stone. Three on an ability at most, ten links in all, one bridge.
- A stone that is only damage: at most 30-35%, as `KNOWLEDGE.md` already says.
- Repeats never start repeats; Chain's fire jumps once; every loose trigger has a cooldown.
- Bot goals: full chain against none at most about twice as fast. No single stone outside 0.6 to 1.6 times (the test already checks this). No ability order more than 25% better than all others.
- **Must be tested first:** quick-quench builds. "Three Quick Dips" quenches at red, so its third stone almost never wakes. Shut the Valve, Shallow Bucket and Held Breath also need a run each. If red builds fall behind, let the third stone wake at red for Shallow Bucket.

### Inferences
Build in this order, each step playable:
1. Places and chains with today's stones and all links awake. New screen and save.
2. Links that wake with heat. The owner plays it and judges. **If it is not fun, stop here; step 1 still stands.**
3. Firepot, then the first loose socket.
4. Bridge and later abilities, with their acts.

### Gaps
- The biggest risk is that sleeping stones feel like a punishment. Only play can tell. The fallback is to make waking stones a bonus on top (50% asleep, 100% awake).

## Design B: Sockets on the item itself, like Path of Exile

### Takeaway
[PROPOSAL] Closest to the owner's words, but it brings back the swap problem. Second choice.

### Cited Findings
[PROPOSAL]
- Every found item has its own 1-3 links and perhaps a loose socket. Act decides the range.
- When you put it on, ability and stones move over by themselves. If the new item has fewer links, the outermost stone goes to the pouch and the screen says so before you tap.
- Hilda moves a whole fitting from the old item to the new, sure and for shards.
- **For:** finding a three-link item is a thrill, and it looks like PoE.
- **Against:** three things to compare instead of two; the 1 in 48 problem above; Hilda's service becomes a tax on every good find; more to save per item.

### Inferences
- If the owner insists on sockets that differ between items, choose B with one rule from A: **a new item always takes over the old item's links if they are more.** Then sockets only go up. After some hours it plays like A, with more text.

## Design C: One ring of heat through all four items

### Takeaway
[PROPOSAL] The most original and the hardest to read. Borrow only its bridge.

### Cited Findings
[PROPOSAL]
- All sockets form one ring: weapon, gloves, cuirass, amulet, back to weapon. Abilities and stones go anywhere.
- A stone helps the nearest ability on each side, so one between two abilities helps both. Heat runs round the ring from the weapon.
- **For:** a real puzzle, very much ours.
- **Against:** moving one stone changes two skills; hard to show at 412 px; twelve shared places cannot be balanced by hand; too much for Act 1.

### Inferences
| | A: Fitting | B: On the item | C: Ring |
|---|---|---|---|
| Better item is always better | Yes | Only with extra rules | Yes |
| Like PoE to look at | Yes | Most | Some |
| Our own | High | Low | Highest |
| Easy with a thumb | Best | Good | Weak |
| Work and risk | Medium | Medium to high | High |

**Recommendation: A, with C's bridge as the endgame step.**

## Which fourth ability, and at most four later

### Takeaway
[PROPOSAL] **Firepot**: a pot of coals you set down that gathers enemies and works by itself. Nothing today stays on the ground, protects you or makes a second place on the field.

### Cited Findings
[CODE] What exists: Cleave is close and round, Bolt is far and thin, Flame Wave is a fan with burning. They already push, drag, pierce, split and burst with heat. Dash moves you. All three are pressed often (base 0.46, 0.55 and 1.0 s) and act at once.

**Firepot** [PROPOSAL]: set at your feet, stands 5 s, ready again after 8 s. Tags Spell, Area, Fire, and a new tag Placed. No aiming, so it suits the small far button. 8 heat for each enemy hit when it lands, at most three. None after that, or it would keep the blade white by itself.

| Blade | What it does |
|---|---|
| Cold | Light enemies go for the pot instead of you |
| Red | It lands with a push that stops their blows |
| Orange | The floor round it burns |
| White | Your next quench also bursts from the pot, at half power. Costs 20 heat and adds a fold, like the other white spells |

- Fits: Kindle, Widen, Echo (a second pot), Chill, Force, Swift, Afterglow, Cold Core. Backdraft must be shut out, since it already works all round.
- Limits: bosses and heavy enemies ignore the lure. One pot at a time, two with Echo. The second burst never sets off another.
- Opens when the Warden falls: into the great forge hordes, and the empty fourth slot gets its use. Nothing of Act 2 is needed.

**Later, one question each:**
| Name | Act | What is new |
|---|---|---|
| Long Hook | 2 | Pulls a light enemy to you, or you to a heavy one. Aimed movement, good against Act 2's ropes and shells |
| Brace | 2 | Stand still for a moment; a blow you take becomes heat instead of a lost fold. The owner said no to the bell mini game, so ask him first |
| Clinkers | 3 | The dead rise as two or three small slag helpers. The first build that fights for you |
| White Line | 3 or endgame | A held beam that eats heat. The boss killer |

Four abilities are worn at a time, eight exist at most.

### Inferences
- Start with Firepot only. Each ability needs four colour rules, art, sound, tree links and a test for every support, so one good one beats four thin ones.

### Gaps
- Names were not checked against other games. Search them before they go in.
- Firepot's numbers are guesses. Measure with `SkillBalanceTest` and `tools/loot-bot.js`.
