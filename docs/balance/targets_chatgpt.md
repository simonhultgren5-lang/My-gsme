Measurable balance targets

Use the following as initial balance targets, not confirmed values. Validate them through playtesting and adjust based on evidence.

P0 — Core combat targets

Metric| Target
Cold → Red| 1–2 seconds of active combat
Red → Orange| 1–2 seconds
Orange → White| 2–3 seconds
Cold → White| 4–7 seconds
Five Folds| 3–5 additional seconds at white
Quench activation| Under 150 ms input latency
Quench damage scaling| No infinite or recursive scaling
Maximum Folds| 5
Life leech recovery| Maximum 8% max HP/sec
Maximum resistance| 75% damage reduction
Maximum crit chance| 60%
Maximum Bladestorm uptime| 40% over 60 seconds
Quench-generated heat| 0

Heat and Quench balance

Use Red Quench as the baseline for comparing releases.

Heat| Target damage| Purpose
Red| 100%| Fast release
Orange| 160–190%| Balanced release
White| 230–270%| High commitment
White + 5 Folds| 330–400%| Maximum burst

These are initial burst damage targets, not DPS targets.

- Early Quench must remain useful.
- Fully charged Quench must not dominate every encounter.
- At least two heat levels must be optimal in different combat situations.
- No single heat level should account for more than 70% of Quenches across mixed encounters.
- Folds must provide diminishing returns or meaningful commitment.

P1 — Build diversity targets

Metric| Target
Viable builds| At least 8
DPS difference on neutral targets| Within 15%
Specialized encounter advantage| 20–35%
Specialized encounter weakness| 15–30%
Mandatory support gems| 0
Mandatory passive nodes| 0
Identical support gem stacking| Disabled
Dominant build across all encounters| None

Every build must have:

- At least one measurable strength.
- At least one measurable weakness.
- A distinct combat rhythm.
- A meaningful reason to exist.

P2 — Encounter targets

Test builds against the same standardized encounters.

Encounter| Target duration
Single normal enemy| 1–3 sec
Small enemy group| 3–6 sec
Large enemy group| 6–10 sec
Elite enemy| 10–20 sec
Standard boss| 60–120 sec
Difficult boss| 120–180 sec

Use equal-level equipment and equal investment for comparisons.

P2 — Passive tree targets

- Total available points: 35.
- Total nodes: 88.
- No single node should appear in more than 70% of viable builds.
- At least 30% of allocated points should involve meaningful specialization.
- No single passive path should outperform all alternatives.
- Gameplay-changing nodes must have measurable effects.

P3 — Replayability targets

- At least 8 distinct combat rotations.
- At least 3 viable heat-release strategies.
- At least 3 builds should outperform each other in different encounter types.
- Switching builds must change player behaviour within the first 10 seconds.
- No build should win every standardized encounter.

P4 — Android performance targets

Metric| Target
Preferred frame rate| 60 FPS
Minimum stable frame rate| 30 FPS
Input response| Under 100 ms preferred
Combat feedback| Within 100 ms
Sustained combat test| 10 minutes
Crashes during stress test| 0

Mandatory balance testing

Run every build through:

1. Single-target damage test — 60 seconds.
2. Multi-target damage test — 60 seconds.
3. Boss combat test.
4. Survival and life leech test.
5. Maximum heat generation test.
6. Maximum critical damage test.
7. Maximum Fold burst test.
8. Bladestorm uptime test.
9. Stamina consumption test.
10. Android performance test.

Record:

- Average DPS.
- Peak burst damage.
- Time to kill.
- Damage received.
- Health recovered.
- Stamina consumption.
- Heat generated per second.
- Quench frequency.
- Average Folds per Quench.
- Heat colour distribution.
- Ability usage frequency.

Balance acceptance rules

Classify every result:

- PASS: Within target range.
- WARNING: Up to 10% outside target.
- FAIL: More than 10% outside target.
- CRITICAL: Infinite loops, permanent uptime, unlimited healing or dominant strategies.

Fix CRITICAL issues before proceeding.

Do not compensate for broken mechanics by globally nerfing all damage.

Prefer the smallest effective rule change.

Required balance report

For every proposed adjustment, provide:

- Current measured value.
- Target value.
- Proposed change.
- Expected impact.
- Test procedure.
- Actual result after testing.
- Pass or fail.

Never claim that a target has been achieved without testing it.

If the current project lacks the data required to measure a target, mark it as UNVERIFIED.

Do not implement balance changes until I approve the proposed targets.