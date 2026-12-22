---
tags:
  - gameplay
  - requirements
---

# Shared Gameplay Requirements

These requirements apply to both graphics and coding work.

## Character attributes

| Attribute | Intended effect |
|---|---|
| Strength | Provides Attack Power |
| Intelligence | Provides Spellpower |
| Dexterity | Supports critical specialization |
| Vitality | Provides health |
| Haste | Increases attack and cast speed |

The exact formulas should be documented and balanced during implementation.

## Weapons

- Weapons should display a damage range, for example `46–82`.
- Weapon damage is the weapon's core offensive stat.
- Avoid adding unrelated primary stats directly to the weapon damage display.

## Combat

- Haste should make attacks happen faster.
- Faster attacks should produce appropriately frequent damage numbers and combat feedback.
- Spellcasting should use Spellpower.
- Combat feedback must remain readable and performant.

## Items

- Equipment should support randomized stat rolls.
- Item power should scale with level.
- Legendary items should have distinctive unique effects.
- All in-game text must be English.

## Compatibility

Before replacing an existing system, inspect it and document the impact. Preserve existing functionality wherever possible.
