# How the systems hold together
Read 25 December 2026 from the rules in code, not from memory. Update it when something new comes in.

## The one test
White Heat is the heart: strike, heat, choose when to let go. A new thing belongs in the game when it touches **at least two** of these: heat, Quench, Dash, abilities, crowds. If it touches none it is only a number.

## What feeds what (checked in code)
| System | Touches | Holds together? |
|---|---|---|
| Abilities | every one does something else at each colour, gives heat, white ones fold | yes |
| Quench and its forms | heat, folds, gems, traits, tree, water, pools, shells | yes |
| Zones of Act 2 | salt, pools, mire, water and wheels all answer to Quench or blows | yes |
| Gems | supports and passive gems share the places, so each place is a choice | yes |
| Traits on gear | heat, Quench, Dash, folds | yes |
| Boots | Dash (Coal Walker, Last Step), feet (Wet Soles) | half: Dash itself does not live there |
| Tree | Blows, Fire, Quench, Endurance, Speed | half: written before Shockwave, Brinehook, Bladestorm and boots |
| Ways to play | eight ready ways | no: none names Shockwave, Brinehook, Bladestorm, boots, passive gems or a unique |
| Favours | six, each changes how one zone is played, each gives a tree point | only Act 1 |
| Great forge | twelve hotter visits | Act 1, and each Act 2 zone once it is cleared. Loot follows the step |
| Shards | Hilda's five steps, change of trait, Bram | whetstone and mark are built and wait for yes |

## Loose ends, worst first
**25 December, 1, 2 and the wrong text in 7 are live since 09:45** (`docs/balance/dash_25dec.txt`).
1. **Ways to play are older than half the game.** `PassiveTree.builds`.
2. **Dash has no home.** Its gem places close as soon as he has four abilities (`PassiveGems.open`), while tree and gear have eight things about Dash: Hot Crossing, Open Road, Braced Boots, Flint Step, Tongs Grip, Gatekeeper, Coal Walker, Last Step. The plan (GAME_PLAN, "Fler platser för gear") says that Dash moves into the boots with places of its own. That was not done when the boots were built.
3. **The great forge still pays by the step.** A cleared Act 2 zone can be a card, with its waters and, in the Empty Sluice, Old Hinge. Items of act 3 still come from step 5, and of the endgame from step 9.
4. **Fire is two different things.** Fed Flame in the tree makes burning stronger, but not the fire that lies on the floor: Slag Edge and Coal Walker (`HeroPool.perSecond`).
5. **Nobody in Ashford asks for anything in Act 2**, although every zone there has something of its own to play with.
6. **Shards end.** 700 brings one item to the top. Whetstone and Hilda's Mark are built and wait for yes. Trait Brand and the later stones are not built.
7. **A text is wrong:** Bell Runner says Cleave and Flame Wave, but the rule also gives Shockwave and Brinehook the longer reach.
8. Coal Walker and Last Step sleep while Bladestorm runs, because he cannot Dash then. Wet Soles still works. Fine as a choice, but the cards should say so.

**Live since 25 December 10:19:** 4 (fire on the floor follows the tree: The Long Bake with Slag Edge and Coal Walker needs 28 s for the Warden and 43 s for Old Hinge both before and after) and 5 (four side quests for Act 2, words by Grok, pay with a rare passive gem).

## Found by the check of all items, not decided
- Best stat lines on steps 9 to 12, and Bram's lines from the current act, are built and wait for yes. Unique boots are built and wait for yes on the numbers. Whetstone and Hilda's Mark are built and wait for yes.
Mended: Bram said 10 shards for everything but paid 3 to 60. A buy with a full bag went over 40. The second trait of a legendary was not counted as found, so Hilda could not make it. Texts said that Strength only helps Cleave.

## Proposed order (waits for the owner)
A. Dash moves into the boots, with its own gem places that never close. B. Ways to play rewritten for everything there is, with one for Dash and one for Bladestorm. C. Fire counts as fire everywhere, and the wrong text. D. One favour for each zone of Act 2. E. The great forge takes in the zones of Act 2: kept. Its loot follows the step. F. Two kinds of currency: Whetstone and Hilda's Mark: built, numbers shown, waits for yes. Then Act 3.
A and C change strength: measure before and after, show him.
