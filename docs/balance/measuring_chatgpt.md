Measurement definitions — Median and DPS

1. Sustained DPS

DPS means damage per second.

Formula:

Sustained DPS = Total effective damage dealt / Total elapsed combat time in seconds.

Example: A build deals 120,000 damage over 60 seconds.

Sustained DPS = 120,000 / 60 = 2,000 DPS.

Include:

- Basic attacks.
- All equipped abilities.
- Quench damage.
- Fold bonuses.
- Critical hits.
- Time spent building heat.
- Time spent recovering stamina.
- Time spent repositioning.
- Ability animations and recovery time.

Do not pause the timer when the player stops attacking.

Count only actual HP damage. Exclude overkill damage, and do not count life leech as damage.

2. Burst DPS

Burst DPS measures short-term damage output.

Measure the highest damage dealt within a rolling two-second window.

Burst DPS = Highest damage dealt in any two-second window / 2.

Report burst DPS separately from sustained DPS.

A build with high burst DPS should generally pay for it through lower sustained DPS, longer setup or greater vulnerability.

3. Median DPS

The median is the middle value after sorting the results from lowest to highest.

For eight builds, calculate the average of the fourth and fifth values.

Example:

Build| Sustained DPS
A| 1,600
B| 1,750
C| 1,850
D| 1,950
E| 2,050
F| 2,150
G| 2,250
H| 2,400

Median DPS = (1,950 + 2,050) / 2 = 2,000 DPS.

Use the median rather than the mean because one broken build should not significantly distort the comparison baseline.

4. DPS deviation

Calculate each build's deviation from the median.

Deviation (%) = ((Build DPS − Median DPS) / Median DPS) × 100.

Example with a median of 2,000 DPS:

Build DPS| Deviation| Status
1,600| −20%| FAIL
1,700| −15%| PASS
1,800| −10%| PASS
2,000| 0%| PASS
2,200| +10%| PASS
2,300| +15%| PASS
2,400| +20%| FAIL

Target: Within ±15% of median sustained DPS on the neutral single-target test.

This is a neutral-target balance requirement, not a requirement for every encounter.

5. Standardized DPS test

Use the following conditions:

- Test duration: 60 seconds.
- At least five runs per build.
- Identical character level.
- Identical gear quality and item budget.
- Identical number of allocated passive points.
- Identical gem quality and socket budget.
- Identical target resistance and defensive stats.
- Identical starting health, stamina and heat.
- Start at cold heat with zero Folds.
- No external buffs.
- No overkill damage.

Use a neutral target with sufficient HP to survive the full test.

Run two separate tests:

Stationary test: Measures theoretical sustained damage without movement.

Mobile test: Measures practical damage while responding to the same scripted movement requirements.

For each build, use the median DPS of its five runs as its representative DPS.

Then calculate the median across all eight builds.

Do not combine stationary and mobile results into one number.

6. Encounter completion time

For actual encounters, prioritize completion time over raw DPS.

Completion time starts when combat begins and ends when the final required enemy is defeated.

Include:

- Movement.
- Setup time.
- Heat generation.
- Quench preparation.
- Enemy invulnerability periods.
- Stamina recovery.

Calculate the median completion time separately for each encounter type.

Completion time deviation (%) = ((Build time − Median time) / Median time) × 100.

Example:

Median boss completion time: 100 seconds.

- 80 seconds = 20% faster.
- 100 seconds = baseline.
- 125 seconds = 25% slower.
- 150 seconds = 50% slower.

Never compare completion times from different encounter types.

7. Measurement priority

Use this order when judging build viability:

1. Encounter completion and success rate.
2. Survival consistency.
3. Practical sustained DPS.
4. Encounter completion time.
5. Burst DPS.
6. Theoretical stationary DPS.

A build must not be declared overpowered solely because it has the highest stationary DPS.

Likewise, a build must not be declared viable solely because it matches the median DPS.

8. Required reporting

For every build, record:

- Median stationary DPS.
- Median practical DPS.
- Maximum two-second burst DPS.
- Median encounter completion time.
- Encounter success rate.
- Percentage deviation from the relevant median.
- Damage received and health recovered.
- Number of test runs.

Mark all untested measurements as UNVERIFIED.

Never invent benchmark results.