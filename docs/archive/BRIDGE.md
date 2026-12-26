# The bridge between the page and the rules
`web/WebGame.kt` is the only door from the page into the shared Kotlin rules. The page calls `Game` (`G`). Change this file when the door changes.

## Moments
- `view()` every frame. `level()` once per zone. `menu()` when a menu opens. `lootItem(id)` when a card opens.
- Every item has one id. It is the same on the ground, in the bag and on the end screen.

## Item object
`{id, name, slot, kind, icon, num, trait, found, locked, pair}`
- `slot`: `Weapon`, `Gloves`, `Cuirass`, `Amulet`. `kind`: `PLAIN`, `MARKED`, `LIVING`.
- `icon`: `weapon_1` to `weapon_3`, and the same for `gloves`, `cuirass`, `amulet`. Pictures in order: Blade, Axe, Hammer; Wraps, Grips, Gauntlets; Vest, Mail, Plate; Pendant, Charm, Locket.
- `num`: `{label, value, delta}`. `value` is text to show, such as `23` or `+12%`. `delta` is the number against what is worn, 0 when it is worn.
- `trait`: `null` or `{id, title, text, icon}`. `icon` is the id in lowercase. A Living item gives the Living text.
- `found`: true when the trait is NEW to the hero. (In `menu().traits` the same word means the opposite: the hero has had it.)
- `pair` (added): beams with the same number exclude each other. 0 for all other items.

## view()
- `loot`: `{id, x, y, name, kind, slot, icon, gem, n, beam, pair, r, age}`. `r` is the old rarity number, for colours.
  - Items have the kinds above. `SHARDS` is a small pile with `n` shards. `GEM` is a support gem: `gem` is its id in lowercase and `name` its title. For these two `slot` and `icon` are null, and `lootItem(id)` gives null.
  - Everything with `beam` false is picked up by walking over it, after it has been on the floor for 0.3 seconds.
- `pickups`: rises for each thing picked up by walking. Taking a beam does not count.
- `near`: id of the beam the hero stands at and may take now, or `null`.
- `enemies[].carrier`: this one drops the two beams.
- `levelUps`: rises at each level-up. The game never stops for one. There is no `LEVEL_UP` phase.
- `p.strikes` 0-3, where 3 means the next quench counts as white. `p.coal`: Last Coal is active.
- `p.cold` (added): blows left that always crit (Cold Bite).
- `p.quenchX`, `p.quenchY` (added): where a quench would land now. The same as the hero without Far Quench. `p.quenchR` includes the traits.
- With Held Breath `p.white` stays 0, because white heat does not run out.

## Functions
| Call | What happens |
|---|---|
| `take(id)` | Takes a beam, from the floor when `near` belongs to the same pair, or from `choice`. It goes to the bag. The other one gives 10 shards |
| `wear(id)` | From the bag. A second Living item takes the first one off |
| `melt(id)` | Returns the shards. 0 for a worn or locked item |
| `lock(id)` | Turns the lock on or off, also on a worn item |
| `meltAll()` | Melts spare copies and returns the shards. The best copy of each trait always stays, and so do locked and Plain items |
| `buy(id)` | From `menu().stock`. True when it was bought. It goes to the bag |
| `sell(id)` | Returns the shards, 0 for a worn or locked item. The same value as melting |
| `forge(id)` | What Hilda can do with an item: `{step, maxStep, label, now, next: {step, value, price} or null, traits: [{id, title, text, icon, name, price}]}` |
| `strengthen(id, step)` | `step` is `next.step`. Any other number does nothing, so a double tap pays once |
| `changeTrait(id, trait)` | True when it was changed |
| `zone(id)`, `retry()`, `rest()` | Start a zone, get back up in it, go to the village |
| `start(save)`, `save()` | See below |

Removed: `boon`, `equip`, `equipBest`, `salvage`, `takeOff`, `shop`, `buy`, `forge`, `replay`.

## menu()
- `skills[].supports[].owned`: the hero has found this support. `lvl` is always 1 for supports, because only `owned` decides. A support that is not owned cannot be set.
- `newGems` only names skills now.
- `worn`: four of `{slot, item or null}`. `bag`: items. `drops`: items found in this zone.
- `traits`: all eight, `{id, title, text, icon, slot, found}`.
- `choice`: beams that were left when the zone ended. In the Forge Depths there can be two pairs, so group by `pair` and read `menu()` again after each `take`. What is still there when the next zone starts becomes 10 shards each.
- `converted`: `{items, shards}` **the first time `menu()` is called** after an old save was loaded, then `null`.
- `merchant` is true when Ashford Fields is cleared, `smith` when the Old Mine is. The shop calls only work in the village.
- `stock`: Bram's items, with `price` and `special` added. `sellFor`: what he pays for any item.
- `boons` is empty and `costs` has nothing in it.

## Saves
- `save()` writes `"v": 2`. A save without `v` is old: its items and masteries become shards when it is loaded.
- Before that, `start` copies the old text to `emberforge_save_v1_backup` in the browser's storage. A save that cannot be read goes to `emberforge_save_unreadable`.
- `ownedSupports` is a list of support ids. A save without it owns every support its level had opened.
- Loose loot on the floor is saved as picked up, and beams as `choice`, so closing the page in a zone loses nothing.
- `stock` is Bram's pack. It changes when a zone is cleared, never on loading. An older save without it gets goods that are the same each time it is loaded.
- The bag has no size limit.
