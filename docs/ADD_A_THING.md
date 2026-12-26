# When you add something
Rule of the owner: nothing new may stand alone. **Whatever you add, change the old so that it fits.** The build checks this and stops when something is missing.

| You add | Also change | The build asks |
|---|---|---|
| **Ability** (`SkillGemId`) | four heats in `SkillHeat`, a rule in `ArenaEngine.castSkill`, `HELPS` in web/cast.js, picture, sound, where it drops, a way to play | all but the sound |
| **Support** (`SupportGemId`) | `SupportGrades` (four grades), picture, its act, a way to play | yes |
| **Passive gem** (`PassiveId`) | ranges for four grades, picture `pg_*` | yes |
| **Trait or unique** (`TraitId`) | its rule in `TraitRules`, a test of its own, act, picture, a way to play | yes, but not that the rule feels good |
| **Place on the body** (`EquipmentSlot`) | stats, looks and the glowing one, its number, three traits, one unique, every way to play, `WSLOTS` in web/wide.js | all but WSLOTS |
| **Zone** (`ActOneZone`) | levels without a hole, quest, side quest, song, picture for the road, the great forge | all but the song |
| **Boss** | something of his own to give | yes |
| **Keystone, strong node** | the tree, a way to play for a keystone | yes |
| **Form of Quench** (`QuenchForm`) | a text for each heat, a way to play, picture | yes |
| **Stat** (`StatId`) | gear, a passive gem, picture `stat_*` | yes |
| **Act** | a row in `LootRules.ODDS`, the strength of stat lines (`LootRules.tier`), Bram's goods, side quests | yes |

## Where it is checked
- `WholeGameTest`: abilities, places, zones, tree, forms, stats.
- `ItemAuditTest`: every item, gem and drop. It prints what each zone gives (`AUDIT`).
- `tools/check/page_audit.js`: every picture and help text on the built page.
- `KNOWN` in both tests is the list of what is missing on purpose. It must be exactly true.

## Always, last
1. Numbers that change strength or drops: measure, show the owner, wait for his yes.
2. Old saves keep everything.
3. Write what you did in `DIARY.md`, change `GAME_MASTER.md` where it is no longer true, and take the loose end out of `SYSTEMS.md`.
