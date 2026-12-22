---
tags:
  - loot
  - items
  - systems
---

# Loot and Item Systems

## Rarity tiers

The game should support five rarity tiers. Names, colors, drop rates, and stat budgets should be centralized so they can be balanced consistently.

Suggested visual hierarchy:

1. Common
2. Uncommon
3. Rare
4. Epic
5. Legendary

Confirm the final names and colors against the existing game's design before implementation.

## Item generation

Generated equipment should support:

- Item type and equipment slot.
- Item level.
- Rarity.
- Randomized stat values within defined ranges.
- Level-appropriate power.
- Legendary identity and unique effect, when applicable.

## Ground loot presentation

- Make rarity readable at a glance.
- Use stronger visual treatment for high-value drops.
- Give legendary drops a distinctive presence.
- Display item names clearly near the drop.
- Add a clear pickup response.

## Inventory and equipment

- Support collecting, equipping, and unequipping items.
- Show useful item information and comparisons.
- Update character stats immediately and correctly after equipment changes.
- Ensure save/load preserves inventory and equipped items.

## Balance notes

Keep drop rates, stat ranges, and scaling formulas configurable. Avoid scattering balance constants throughout unrelated code.
