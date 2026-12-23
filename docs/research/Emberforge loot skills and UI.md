# Let heat drive Emberforge's whole build

**Build everything around one question: quench now, or risk one more blow?** Level-ups permanently teach skills. Supports change one skill each. Items change the rules of heat. The smith moves those rules between items, and the merchant helps you find the next one. A stick and five buttons control it all. In every zone, one glowing enemy drops two items on the ground, and you keep one. Any enemy can also drop a surprise.

Build in this order: heat rules, real drops, item screens, skills, smith, village and merchant, boss reward. The first step matters most: with today's numbers, holding white heat is always a mistake.

**No person has playtested this design.** Labels used below:

- **Developers:** said by people who make games.
- **Players and guides:** opinions, wikis, reviews and press.
- **Our calculation:** worked out from Emberforge's code.
- **Our suggestion:** everything else, including names and starting numbers.

## One job for each system

In the notes, level-up choices, item traits and supports all tried to change your attacks. We suggest this split:

| System | Its only job | Kept? |
|---|---|---|
| Level-up | Teaches skills, supports and sockets | For ever |
| Support | Changes one skill | For ever, swap freely |
| Item trait | Changes a heat rule | Found, worn, moved by the smith |

**Remove the level-up choices that vanish after each zone.** A build that lives for a minute is hard to care about. Their good ideas become supports and traits.

**A full build has at most eight special rules:** four item traits and four supports, spread over three skills. The notes added up to eleven, too many for a small screen.

### Heat weapons already exist

Heat itself is not new:

- **Guild Wars 2, Holosmith:** heat levels, colours and stronger sword skills ([wiki](https://wiki.guildwars2.com/wiki/Heat)).
- **Darktide, Relic Blade:** a blade that heats up and locks when too hot ([patch notes](https://darktide.gameslantern.com/news/grim-protocols-patch-notes-pt-1)).
- **Monster Hunter, Long Sword:** three colours that raise damage ([Capcom](https://game.capcom.com/manual/MH_Gen/en/page-102.html)).
- **Atlas Fallen:** a bar that strengthens your weapon and can be spent in a burst ([wiki](https://atlasfallen.wiki.fextralife.com/Momentum)).

Emberforge's own part is the mix: Quench does a different job at each colour, enemies react to your heat, and the smith works in the same colours. No game in our notes joins all of these, but we did not search every game.

## Fix the heat choice first

**Our calculation:** one cold swing counts as 1. Against one enemy, quenching the moment the blade turns white gives 1.82 per swing. Holding white for five seconds first gives only 1.58.

**Our suggestion is folds.** Each blow landed at white adds one fold, up to five. Each fold makes the next quench 20% stronger.

| Folds at quench | One enemy | Four or more |
|---|---|---|
| 0 | 1.82 | 2.35 |
| 3 | 2.08 | 2.59 |
| 5 | 2.21 | 2.68 |

Greed now pays 14–21% more. But folds alone only move the right answer from "at once" to "always five". So add a risk: **if an enemy hits you while the blade is white, you lose your folds.** Now the right moment depends on who is near. Imps already rush a hot blade, and warlocks steal heat.

Each colour also gets its own job:

- **Red, Breath:** pushes light enemies away, interrupts attacks and readies your dash. Little damage.
- **Orange, Crack:** breaks brute shells.
- **White, Release:** the big burst, plus folds.

Wait too long and the blade drops to 30 heat, as today. Never lock the button or burn the player.

**Players** notice when heat does too little. One Final Fantasy XIV player measured only 1–2% gain from managing it and called it almost meaningless ([forum](https://forum.square-enix.com/ffxiv/showthread.php?p=4316930)).

## Loot that falls, then asks you to choose

### Keep the drop on the ground

One note wanted loot chosen on a menu after each zone. That is fair and tidy, but it loses the thrill of metal hitting the floor when you do not expect it. The evidence points both ways:

- **Developers:** Diablo 4 cut its drops and made each item stronger ([GameSpot](https://gamespot.com/articles/how-diablo-4-loot-reborn-update-will-make-its-items-and-players-more-powerful-than-ever/1100-6523061/)).
- **Developers:** Path of Exile 2 had to raise its drops soon after launch ([PC Gamer](https://pcgamer.com/games/rpg/path-of-exile-2-devs-respond-to-the-cries-of-the-loot-starved-masses-buffing-drops-and-promising-more-fixes-in-upcoming-patches)).
- **Research:** in a Diablo-like test game, players preferred moderate variation in rewards to fixed rewards. They disliked all-or-nothing ([Kao, 2012](https://people.csail.mit.edu/dkao/pdf/kao2012rewardpreference.pdf)).

**Our suggestion combines them:**

1. **The carrier.** One enemy per zone visibly glows with loot. Kill it and two items burst out, each under a beam of light with a heavy metal sound.
2. **The choice.** The beams wait until the zone is clear. Step into one to read it, then press Take. The other melts into 10 shards.
3. **The surprise.** In about one zone in three, any enemy may drop an extra item. You do not know when.

At least one of the carrier's two items has a trait you lack, while any remain. You keep about 1.3 items per zone. If zones become longer, add a second carrier.

**What you still lose:** the rain of items, and the tiny chance of something huge from every kill. If you miss that, raise the surprise rate first.

### Four slots and three rarities

| Slot | What it changes | Its number |
|---|---|---|
| Weapon | Your swing | Damage |
| Gloves | How you gain heat | Attack speed |
| Cuirass | Holding heat | Health |
| Amulet | Your quench | Quench power |

Helm and ring go away for now. Six traits are too many to track.

- **Plain:** only a number. Your starting gear, never sold.
- **Marked:** a number and a trait. Normal loot.
- **Living:** a number and a stronger trait. You can wear one. It comes from the Forge Warden or the smith.

Remove Strength and the other four stats from items. The item's number grows with your hero level, so a loved item never gets too old.

### The first eight traits

Two rivals per slot give every slot a real choice:

| Trait | Slot | What it does |
|---|---|---|
| **Cold Bite** | Weapon | First blow after a quench always crits |
| **Sledge Rhythm** | Weapon | Swing half as often; huge blows, triple heat |
| **Flint Step** | Gloves | Dash through an attack to gain 30 heat |
| **Last Coal** | Gloves | Blows heat twice as much below half health |
| **Boil Over** | Cuirass | White quenches itself when time runs out |
| **Held Breath** | Cuirass | White lasts until you are hit, then bursts at half power |
| **Far Quench** | Amulet | Quench lands where you aim |
| **Three Strikes** | Amulet | After three red quenches, the next counts as white |

**Developers:** Dead Cells' team wanted weapons to differ in how they work, not only in damage ([Game Developer](https://www.gamedeveloper.com/design/designing-each-of-the-50-weapons-in-i-dead-cells-i-to-feel-distinctive)).

### Brannoc the smith moves your rules

| Job | Price | Result |
|---|---|---|
| **Melt** | Pays 10 | Item is gone, trait is learned for ever |
| **Draw out** | 25 | One step more on the number, at most three |
| **Stamp** | 100 | Puts a learned trait on an item for the same slot |
| **Awaken** (later) | 250 + Warden core | Turns a Marked item Living |

Nothing fails, and you always see before and after. This replaces Temper, Reforge and Upgrade.

**Developers:** Last Epoch replaced surprise breakage with a visible crafting budget, because small risks added up and felt unfair ([forum](https://forum.lastepoch.com/t/crafting-changes-coming-to-eternal-legends-update-0-8-4/45597/1)).

### The merchant sells direction, not gear

- **One-zone help, 50 shards.** For example: start at orange, or one extra life.
- **A word about the road, 100 shards.** You pick the slot of the next carrier's items.
- **A torn pattern, 250 shards.** Teaches a trait you lack.

Aim for about 100 shards per zone.

## Skills that change with the blade

Attack is always **Hew**. You choose two more skills from five. To save art, each skill gets two looks at first: *cool* (cold and red) and *hot* (orange and white).

| Skill | Cool blade | Hot blade |
|---|---|---|
| **Hew** (heats) | Arc in front | Glowing cut hits again; white adds a fold |
| **Slagshot** (lets out heat) | Piercing nail, +4 heat | Costs 15 heat, splashes; saves you from overheating |
| **Rivet** (waits) | Pins an enemy | Pops when you quench, at any distance |
| **Fire Front** (prepares) | Wave that slows; burns at red | Leaves a burning strip |
| **Bellows** (feeds) | Hold to pull enemies in | Eats fire on enemies for heat |
| **Steam** (protects) | Damp patch; enemies break more easily | Cloud that blinds; spends heat |

One rule helps you discover builds: **anything that waits answers to Quench.** Marks on enemies last six seconds.

Each skill must also be worth pressing alone. **Players:** a Path of Exile 2 thread says combos feel bad when the first step only charges the second ([forum](https://www.pathofexile.com/forum/view-thread/3884151)).

### The first four supports

- **Fork:** a thrown skill splits at the first enemy it hits.
- **Afterglow:** if this was your last skill, it repeats at 45% power when you quench. It gives no heat and cannot set off a rivet again.
- **Banked Coals:** hits pause the white timer briefly, at most three seconds per white.
- **Cold Iron:** the skill gives double heat but always acts cold.

**Cold Iron needs a limit.** As written in the notes, it reaches white so fast that it beats a perfect five-fold quench. Our fix: with Cold Iron on Hew, the blade stops at orange. That gives 2.05 against one enemy, close to 2.21.

Later supports are Ember Seed (burning enemies drop heat), Late Bloom (the hit waits for your quench) and Open Vent (pay heat to skip a cooldown).

### Four builds to aim for

1. **Long White.** Hew with Banked Coals, plus Slagshot. Wear Held Breath and Far Quench. Stay white, avoid hits, release five folds. *Weak against warlocks.*
2. **Quick Dip.** Hew with Cold Iron, plus Slagshot, later Steam. Wear Cold Bite, Flint Step and Three Strikes. Quench often, never reach white. *Weak against big health pools.*
3. **Riveter.** Rivet with Fork, plus Hew with Afterglow. Wear Boil Over. Prepare the room, then set it off. *Weak when rushed.*
4. **Wildfire (later).** Fire Front with Ember Seed, plus Bellows. Wear Last Coal. Light everyone, then breathe the fire in. *Weak against a lone boss.*

The first three need only the first traits and supports. Watch Cold Iron with Three Strikes: we calculate about 2.6 against one enemy, which may be too strong.

### What each level gives

| Level | You get | New question |
|---|---|---|
| 1 | Hew, dash, Quench at first red | When do I let go? |
| 2 | Slagshot | Hit or shoot? |
| 3 | First socket, on Hew or Slagshot; Fork or Afterglow | How should it behave? |
| 4 | Folds | One more blow? |
| 5 | Fire Front, second skill button, other support | Which two? |
| 6 | One socket on every skill; Banked Coals | Hold longer? |
| 7 | Rivet | Prepare or attack? |
| 8 | Cold Iron | Do I need white? |
| 9 | One extra socket, on any skill | What is my main skill? |
| 10 | Bellows, Ember Seed | Feed the fire? |
| 11 | Steam, Late Bloom | Now or later? |
| 12 | Open Vent; test an automatic skill | What happens by itself? |

Fork fits only thrown skills. Levels 11–12 lie beyond today's Act 1 limit of level 10. The automatic skill is the first idea to cut. Swapping is free between zones.

## Screens that stay out of the way

**Five buttons are the limit:** Attack, Quench, Dash and two skills. The planned fourth skill button goes away. This is our judgement; we found no published test for portrait action games.

**Players and guides:** a reviewer of Hades on iPhone kept hitting Cast instead of Dash ([Pocket Gamer](https://www.pocketgamer.com/hades/review/)). In the version our notes measured, Emberforge's Dash and Bolt touch areas overlap, and Bolt wins.

Common rules:

- **Look:** a smith's workbench of cold iron, ash and bone. Bright orange belongs to your blade and the button to press now.
- **Size:** menu buttons at least 48 pixels, as Google advises ([Google](https://support.google.com/accessibility/android/answer/7101858?hl=en)). Fight buttons are 56–84.
- **Colour is never alone.** Heat also has one, two or three notches and its own sound. Rarity also has a frame shape and a word.
- **Icons:** one object, light from the top left, readable at 40 pixels in grey.

### Fight

- **Top:** health, goal, small map, Bag and Pause.
- **Middle:** the hero, slightly above centre. Glow on the blade and floor.
- **Bottom left:** a stick that appears under your thumb.
- **Bottom right:** large Attack in the corner, Quench above it. Dash sits to the left in its own shape, with two skills above.
- **Quench ring:** fills with heat, then drains while white. Five small marks show folds.

### Zone end

- **Top:** your blade cools from white to steel. Below it are kills, time and best folds.
- **Middle:** what you took, and anything a new level taught you.
- **Bottom:** "To Ashford".

Level-ups only flash during a fight. You read and choose here instead.

### Village

- One painted night scene fills the screen. Forge, stall, elder and gate are the buttons.
- The forge is cold until Brannoc is freed. The stall is dark until the first quest is done.
- **Bottom:** quest line, four zone pictures, then Bag, Skills and one large Go button.

Do not make the player walk here. **Developers:** a solo developer removed a walkable hub because it slowed a game with short levels ([C.T. Matthews](https://buttondown.com/ctmatthews/archive/what-happened-to-my-new-games-hub-area)).

### Bag

- **Top:** your hero with two slots on each side.
- **Middle:** 12 large item pictures, four across.
- **Tap an item:** a card slides up. Your worn trait sits above the new one, with one arrow for the number.
- **Bottom of card:** Wear, Lock, Melt.

Show no total "power" score. It hides the trait.

### Skills

- **Top:** your three skills.
- **Middle:** the chosen skill as a large stone with its sockets.
- **Below:** support pictures. Tap one to read one sentence, then press Set.

### Smith

- **Top:** Brannoc and your item on the anvil, even if you wear it.
- **Middle:** now and after, side by side. Below are Melt, Draw out, Stamp and the pattern book of found traits.
- **Bottom:** one button with the price. The metal glows through your three colours, then hisses.

### Merchant

- **Top:** the stall and one spoken line.
- **Middle:** three large cards with picture, sentence and price.
- **Too expensive:** write "24 short" instead of showing a dead red button.

## Seven steps you can play

World art can continue beside these steps. Bots check balance, but only you can judge the feeling.

1. **Heat that asks a question.** Colour jobs, folds, the new Quench ring and safer button positions.
   *Judge:* do you quench at different colours on purpose? *Bots:* three to five folds should beat an instant quench. If this fails twice, stop and rethink.
2. **The first real drop.** Eight traits, the carrier, two beams, the surprise drop and a simple item card. Remove blank items, old stats and vanishing choices. Close the old smith and merchant for now.
   *Judge:* did your heart jump, and did a find change how you played? If not, fix this first.
3. **Bag and zone end in the new look.** Four slots, item pictures, comparison card.
   *Judge:* can you wear the better item within about six seconds?
4. **Skills.** Hew, Slagshot, Rivet and today's Flame Wave reworked as Fire Front. Four supports, the Skills screen, and levels 1–9.
   *Judge:* try the first three builds. Do they feel different?
5. **The smith.** Melt, Stamp, Draw out and the pattern book.
   *Judge:* was it hard to decide what to melt?
6. **The living village and merchant.** The painted scene, three offers and short lines from Brannoc.
   *Judge:* does coming home feel like a place?
7. **The Warden's reward and the rest.** Living items, Awaken, Bellows, Steam, later supports and more traits. Add settings for text size, left hand and automatic attack.
   *Judge:* do you want to play Act 1 again with another build?

## Four decisions only you can make

1. **Two beams, or a rain of loot?** We recommend one carrier with a choice, plus surprises.
2. **Four slots, or today's six?** We recommend four. Add a fifth when you can remember all your traits.
3. **May Act 1 have one Living item?** Your current rule saves legendaries for Act 2. We recommend one from the Warden as a taste, and saving the five old legendaries for Act 2.
4. **May old items in your save be turned into shards?** We recommend yes, with a backup first. Old stats will not fit the new rules.

## What we could not verify

- **Fun:** no person has tested any of this. The project notes say the same about today's White Heat version.
- **Our calculations** assume every swing hits. They ignore movement, wasted damage and the risk of being hit.
- **All prices and drop rates** are starting guesses. We found no study of how much loot suits a phone.
- **Phone fit:** layouts were planned for a 390 × 780 screen, not tried on your phone.
- **Vibration** is unreliable on iPhone, so sound and picture must be enough ([browser support](https://www.mintlify.com/lochie/web-haptics/advanced/browser-support)).
- **Names** have not been checked against other games or trademarks.
- **Sources** were read through a tool that summarises pages, so there are no direct quotes. Some guides may describe older versions.

## Sources

**Developers and official pages**
- [Diablo 4 loot changes, GameSpot](https://gamespot.com/articles/how-diablo-4-loot-reborn-update-will-make-its-items-and-players-more-powerful-than-ever/1100-6523061/)
- [Path of Exile 2 drop changes, PC Gamer](https://pcgamer.com/games/rpg/path-of-exile-2-devs-respond-to-the-cries-of-the-loot-starved-masses-buffing-drops-and-promising-more-fixes-in-upcoming-patches)
- [Last Epoch crafting](https://forum.lastepoch.com/t/crafting-changes-coming-to-eternal-legends-update-0-8-4/45597/1)
- [Dead Cells weapons](https://www.gamedeveloper.com/design/designing-each-of-the-50-weapons-in-i-dead-cells-i-to-feel-distinctive)
- [Darktide patch notes](https://darktide.gameslantern.com/news/grim-protocols-patch-notes-pt-1)
- [Monster Hunter manual](https://game.capcom.com/manual/MH_Gen/en/page-102.html)
- [C.T. Matthews on hubs](https://buttondown.com/ctmatthews/archive/what-happened-to-my-new-games-hub-area)
- [Google on touch size](https://support.google.com/accessibility/android/answer/7101858?hl=en)

**Players, guides and reviews**
- [Holosmith heat](https://wiki.guildwars2.com/wiki/Heat)
- [Atlas Fallen momentum](https://atlasfallen.wiki.fextralife.com/Momentum)
- [Final Fantasy XIV heat test](https://forum.square-enix.com/ffxiv/showthread.php?p=4316930)
- [Path of Exile 2 combos](https://www.pathofexile.com/forum/view-thread/3884151)
- [Hades on iPhone](https://www.pocketgamer.com/hades/review/)

**Research and technical**
- [Kao, reward preference](https://people.csail.mit.edu/dkao/pdf/kao2012rewardpreference.pdf)
- [Vibration support](https://www.mintlify.com/lochie/web-haptics/advanced/browser-support)

**Our own work:** Emberforge's code and heat calculations, 22–23 December 2026.
