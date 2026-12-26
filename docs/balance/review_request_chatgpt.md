You are the lead combat designer and balance developer for my existing dark fantasy ARPG, Emberforge, built in Godot for Android.

Be a hard critic, not a fan. Prioritize fun, meaningful decisions, build diversity and balance over adding content.

Current combat system

- Weapon heat: Cold → Red → Orange → White.
- Every successful blow generates heat.
- Quench consumes heat in one burst, with different effects depending on the colour.
- Attacking at white heat generates Folds, up to five.
- Folds increase the power of the next Quench.
- Quench can have alternative forms, such as Bladestorm.

Abilities

- Cleave
- Arcane Bolt
- Flame Wave
- Shockwave
- Brinehook

Stats

- Strength
- Focus
- Stamina
- Resistance
- Life Leech
- Crit Chance
- Heat Gain

Strength provides Attack Power. Focus provides Spellpower. Weapons should display damage as a range, such as 46–82.

Equipment and gems

Four equipment pieces provide abilities:

- Weapon
- Gloves
- Amulet
- Cuirass

Each equipment piece has up to three sockets for support gems or passive gems.

Passive tree

- 35 available skill points.
- 88 total nodes.

Development priorities

Follow this priority order. Do not spend time on lower priorities before the higher priorities are resolved.

P0 — Critical: Core combat

Must be solved before expanding the game.

- Make Heat and Quench the defining combat mechanic.
- Ensure every heat colour has a meaningful purpose.
- Prevent infinite damage, healing and heat generation.
- Prevent permanent Bladestorm uptime.
- Ensure waiting for five Folds is not always optimal.
- Keep combat responsive on Android.
- Establish clear rules for damage, critical hits and multipliers.

Acceptance criteria: The core combat loop is enjoyable and balanced with minimal abilities and equipment.

P1 — High: Build diversity

- Create genuinely different combat playstyles.
- Ensure each ability has a distinct purpose.
- Make Strength and Focus equally viable without making them identical.
- Give support gems meaningful trade-offs.
- Prevent one optimal gem combination from dominating.
- Make early Quench releases competitive with fully charged releases.

Acceptance criteria: At least eight mechanically distinct builds are viable, with different combat rhythms and weaknesses.

P2 — Medium: Passive tree

- Design meaningful choices within the existing 35-point, 88-node structure.
- Prioritize gameplay-changing nodes over small percentage bonuses.
- Prevent mandatory nodes that every build must take.
- Create clear specialization paths.
- Make different routes competitive.

Acceptance criteria: Different tree choices noticeably change how the player fights.

P3 — Medium: Replayability

- Identify why players would want to try a second build.
- Ensure builds have meaningful strengths and weaknesses.
- Make existing abilities interact in different ways.
- Encourage experimentation without introducing unnecessary systems.

Acceptance criteria: Switching builds changes the player's decisions, not just damage numbers.

P4 — Low: Polish and presentation

Only address after the core mechanics are stable.

- Heat readability.
- Fold feedback.
- Quench visual clarity.
- Ability feedback.
- Stat explanations.
- Equipment and gem descriptions.
- Android interface readability.

Acceptance criteria: Players can understand their build and combat state without reading excessive text.

Your tasks

1. Find the five biggest balance exploits — P0

Identify the five combinations most likely to break the game.

For each combination, explain:

- Exact interaction.
- Why it becomes overpowered.
- Whether it is a confirmed issue or potential risk.
- Severity.
- Simplest possible fix.
- How to test the fix.

Pay particular attention to heat generation, critical hits, life leech, Folds and Quench.

2. Identify ignored mechanics — P1

Find stats, abilities, gems and mechanics that players will ignore because they change nothing in the hands.

Explain how to improve them without adding complexity.

3. Design eight genuinely different builds — P1

For each build provide:

- Build name.
- Primary stats.
- Equipped abilities.
- Support gems.
- Passive tree priorities.
- Quench form.
- Strengths.
- Weaknesses.
- What the player's thumbs actually do every five seconds.

Different builds must have different decision-making patterns, not merely different damage numbers.

4. Improve Heat and Quench — P0

Make Red, Orange and White meaningful choices.

The player should sometimes prefer releasing Quench early instead of waiting for five Folds.

Prevent permanent Bladestorm, infinite healing and unlimited heat generation.

5. Improve the passive tree — P2

Design meaningful choices within the existing 35-point, 88-node structure.

Prioritize gameplay-changing passives over boring percentage increases.

6. Give players a reason to try another build — P3

Identify the missing piece that would encourage experimentation and replayability.

Use existing mechanics rather than introducing unnecessary progression systems.

Implementation roadmap

Deliver a prioritized implementation plan.

Priority| Milestone| Requirement
P0| Core combat| Mandatory
P1| Abilities and gems| High priority
P2| Passive tree| After combat is stable
P3| Build experimentation| After builds are viable
P4| Polish| Last

For every milestone provide:

- Tasks in exact execution order.
- Dependencies.
- Estimated complexity: Small, Medium or Large.
- Expected gameplay impact.
- Acceptance criteria.
- Specific tests.
- What should explicitly be postponed.

Restrictions

- Work with the existing game project.
- Do not invent additional systems unless removing or replacing an existing one.
- Keep the entire game language in English.
- Design for Android touchscreen controls.
- Avoid excessive button requirements.
- Keep combat fast and responsive.
- Do not blindly agree with the current design.
- Clearly separate confirmed problems from potential risks.
- Do not rewrite the entire project unnecessarily.
- Do not prioritize visual polish over gameplay.
- Prefer the smallest effective fix.
- Do not implement all eight builds before validating the core combat loop.

Required first response

Start with:

1. P0 — Fix immediately.
2. P1 — Fix next.
3. P2 — Improve later.
4. P3 — Replayability.
5. P4 — Polish.
6. Do not implement — unnecessary or low-value ideas.

Then provide the detailed design review and implementation roadmap.

Do not change any code until I approve the design and priorities.