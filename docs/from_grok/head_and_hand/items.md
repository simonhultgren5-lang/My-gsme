# Items: Helmets and Rings

## Helmet Traits

### NEAR_COAL
ID: NEAR_COAL
Title: Near Coal
Slot: HELMET
Rule (rare): Blows close to an enemy after three unhit seconds gain forty percent more heat.
Rule (epic): Blows close to an enemy after two unhit seconds gain double heat.
What the thumbs do now: Stay close to enemies without taking a hit so the blade heats faster.
Exact rule for the programmer: While the player is within SUGGESTION 0.35 units of any enemy and the time since last hit is greater than SUGGESTION 3 seconds, each blow multiplies heat gain by SUGGESTION 1.4. A hit resets the timer. Epic: time SUGGESTION 2 seconds, multiplier SUGGESTION 2.0.
Numbers: 0.35 units, 3s, 1.4, 2s, 2.0 all SUGGESTION
Touches: heat, crowds
Closest thing that exists: Last Coal (below half health double heat) – this uses proximity and unhit time instead of health.
Works well with: Flint Step, Coal Walker
Can go wrong: Player circles slowly at the edge of range to farm heat – the hit risk and needing to actually strike near them stops pure farming.
During Bladestorm: no blows, so the effect does not apply.

### REBOUND_QUENCH
ID: REBOUND_QUENCH
Title: Rebound Quench
Slot: HELMET
Rule (rare): A quench within one and a half seconds of a hit reaches thirty percent farther.
Rule (epic): A quench within two seconds of a hit reaches twice as far.
What the thumbs do now: Quench quickly after being hit to throw enemies farther.
Exact rule for the programmer: If a Quench is used within SUGGESTION 1.5 seconds after taking a hit, its radius is multiplied by SUGGESTION 1.3. Does not restore folds. Epic: SUGGESTION 2 second window, multiplier SUGGESTION 2.0. Applies to both Burst and Bladestorm radius.
Numbers: 1.5s, 1.3, 2s, 2.0 SUGGESTION
Touches: Quench, crowds
Closest thing that exists: Bellows Plate (folds lost to a hit burst as a wave) – this improves the next Quench after any hit, without returning folds.
Works well with: Held Breath, Far Quench
Can go wrong: Player intentionally tanks a hit then quenches for range – the health cost and timing limit it.
During Bladestorm: the radius bonus applies if the Bladestorm was started in the window after a hit.

### CROWD_STRIKE
ID: CROWD_STRIKE
Title: Crowd Strike
Slot: HELMET
Rule (rare): With four or more enemies close, the next ability strikes twice.
Rule (epic): With three or more enemies close, the next ability strikes twice.
What the thumbs do now: Gather enemies around you then use an ability to hit them twice.
Exact rule for the programmer: When the player casts an ability, if the number of enemies within SUGGESTION 0.5 units is at least SUGGESTION 4, the ability effect is applied a second time. Epic: threshold SUGGESTION 3. Does not chain further.
Numbers: 0.5, 4, 3 SUGGESTION
Touches: abilities, crowds
Closest thing that exists: The Last Ration (Cleave bites twice when it hits only one) – this requires being surrounded and works on any ability.
Works well with: Tongs Grip, Running Fire
Can go wrong: Player over-gathers and dies before casting – the danger of crowds is the limit.
During Bladestorm: no abilities, so no effect.

## Ring Traits

### NEXT_TEMPER
ID: NEXT_TEMPER
Title: Next Temper
Slot: RING
Rule (rare): The next ability after a dash counts as one heat colour higher.
Rule (epic): The next two abilities after a dash count as one heat colour higher.
What the thumbs do now: Dash then choose the ability that benefits most from higher heat.
Exact rule for the programmer: After a Dash, the next ability (or two for epic) uses heat tier +1 for its colour effects (white stays white). Flag clears after use.
Numbers: none extra
Touches: Dash, abilities
Closest thing that exists: Last Step (dash just before a blow lands and the blade jumps to its next colour) – this affects the ability after the dash, not the blade colour itself.
Works well with: Flint Step, Backdraft Sabatons
Can go wrong: Player dashes into safety then uses a strong ability – still needs positioning.
During Bladestorm: cannot dash.

### RED_CHAIN
ID: RED_CHAIN
Title: Red Chain
Slot: RING
Rule (rare): Enemies thrown by a red quench give heat if they hit another.
Rule (epic): Enemies thrown by a red quench give double heat if they hit another.
What the thumbs do now: Quench at red into groups so thrown enemies chain heat.
Exact rule for the programmer: When a red Quench throws an enemy and that enemy collides with another enemy within SUGGESTION 0.4 seconds, the player gains SUGGESTION 8 heat (epic SUGGESTION 16). Once per thrown enemy.
Numbers: 0.4s, 8, 16 SUGGESTION
Touches: Quench, heat, crowds
Closest thing that exists: Running Fire (enemies killed at orange burst too) – this rewards intentional red pushes that collide, not kills.
Works well with: Rimehook, Far Quench
Can go wrong: Always quenching red for small heat – misses the power of orange and white.
During Bladestorm: if Bladestorm can throw or interact similarly at red, the chain applies; otherwise no.

### WHITE_HOLD
ID: WHITE_HOLD
Title: White Hold
Slot: RING
Rule (rare): Each second at white with no blow adds ten percent to the next quench. A hit drops heat to cold.
Rule (epic): Each second at white with no blow adds twenty percent to the next quench. A hit drops heat to cold.
What the thumbs do now: Delay the quench a little at white for a stronger burst, risking a hit that kills the heat.
Exact rule for the programmer: While heat >=90, every SUGGESTION 1 second without a blow, add SUGGESTION 0.1 to a quench multiplier (epic SUGGESTION 0.2). On Quench, apply the multiplier to strength or radius then clear. On any hit while white, set heat to 0 and clear multiplier. Max multiplier SUGGESTION 1.5.
Numbers: 1s, 0.1, 0.2, 1.5 SUGGESTION
Touches: heat, Quench
Closest thing that exists: Held Breath (white lasts until he is hit, then bursts) – this is voluntary extra power for holding, with a worse drop on hit.
Works well with: Boil Over, Temper-Crown Visor
Can go wrong: Player holds too long and gets hit, losing everything – the risk is the point, and white already has a timer.
During Bladestorm: Bladestorm consumes the heat immediately, so holding does not apply.

## Unique Helmet

### STEADY_LID
ID: STEADY_LID
Title: Steady Lid
Slot: HELMET
Rule: Hits do not take folds, but white lasts only three seconds.
Flavour: The lid holds the temper. The blade does not.
What the thumbs do now: Play safer, keep folds through hits, but quench white sooner.
Exact rule for the programmer: Any hit that would remove folds removes none. White heat duration is reduced to SUGGESTION 3 seconds (from 5). No other change.
Numbers: 3s SUGGESTION
Touches: heat, Quench
Closest thing that exists: Gatekeeper (a hit costs no folds, dash is shorter) – this is on helmet, shortens white instead of dash, for the steady player.
Works well with: Last Coal, Bellows Plate
Can go wrong: Player tanks more hits knowing folds are safe – the shorter white forces earlier quenches.
During Bladestorm: folds protection still applies if hit during it; white time does not matter once started.

## Side Quests

### First Lid
Giver: Toby
What they say: Everybody gets a helmet after the boss, but bet you two suppers you can wear it the whole foundry without the ringers calling once. The bronze runs loud.
Goal: Wear a helmet and stop 3 Bell Ringers before they finish their call, in one run.
Afterwards: You wore it and they stayed quiet. Suppers on me.
Exactly what the game must count: number of Bell Ringers stopped while a helmet is equipped.

### Ring the Mother
Giver: Maren
What they say: The Bellmother wears a bell. Wear a ring and crack it with one mould drop. I have no time for people who miss.
Goal: Crack the Bellmother's bell with exactly 1 falling mould while wearing a ring.
Afterwards: One mould. Clean. Now go wash.
Exactly what the game must count: moulds used to crack her bell while a ring is equipped, and that the count is exactly one.
