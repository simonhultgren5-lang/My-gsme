# Art tasks
One task at a time, top to bottom. The rules are in .claude/agents/graphics-artist.md.

## Now
- [x] 1. Gem icons: cleave, bolt, flame wave, dash, echo, kindle, widen, split (one sheet, at most 9 credits)
  - Done: all eight painted with code as gem_*.webp; the SpriteCook sheet (9 credits) exists but could not be downloaded.
- [x] 2. Effects: Flame Wave cone, burning enemies
  - Done: drawFlameWave and drawBurning in ArenaVisuals.kt.
- [x] 3. Loot beams by rarity: tall, bright core, readable among enemies
  - Done: soft glow, thin bright core and ground ring; Common is only a glint.
- [x] 3b. Gem icons: force, swift, chill
  - Done: painted with code in the same style.

## Next
- [ ] 4. Enemy attack warnings for imps and brutes, same red language as the boss
  - Partly done: the Warlock's staff turns red in the last 0.5 s before its bolt. Imps and brutes still hit with no wind-up, so there is nothing true to show until the rules set telegraphTimer, telegraphDuration and telegraphRadius for them.
- [x] 5. Skill buttons: icon art, cooldown sweep, ready flash
  - Done: gem icons, dark sweep, seconds left and a flash when ready.
- [x] 6. Forge Warden: armor, molten core, hammer
  - Done: the hammer rises with telegraphTimer; enraged he turns ember red with a white-hot core.
  - 23 Dec: new Warden in the browser, a walking furnace with a great hammer; slam (haft white) and sweep have their own poses.
- [x] 7. Imp, brute and warlock silhouettes that differ at a glance
  - Done: crouching horned imp, wide obsidian brute, floating hooded warlock with a staff.
  - 23 Dec: all enemies rebuilt for the browser in tools/sprites/foes.py, each with its own colour and outline; shieldbearer and mender too.
- [ ] 8. Hero gear that visibly changes with rarity

## Later
- [ ] 9. Inventory and item comparison look
- [ ] 10. Icons for normal gear and the new screens (four slots: weapon, gloves, cuirass, amulet)
  - Partly done: 44 icons in web/icons (gear, traits, UI, zones, skills), made by tools/sprites/icons.py. Left: wiring them into the screens.
- [ ] 11. Act 1 places: Ashford village, old mine, burned village, forge depths
  - Partly done: web/props.js has 16 props for the four zones plus a chest and a pillar. Left: wiring them into the maps, and the village itself.
  - 23 Dec: the four zones are now rendered from 3D (tools/world, web/world, web/world.js): ground, walls, pillars, lights, chest, things and colored light. Left: the village of Ashford as a place, and the Android app still draws the old way.
- [ ] 12. Merchant, blacksmith and quest giver portraits
- [ ] 13. App icon and title screen
