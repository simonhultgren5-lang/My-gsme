# For Grok: read this before every job

You work on Emberforge, a dark fantasy 2.5D action RPG in the phone browser, held sideways (about 800x350). It must still work upright (360x740). Simon owns it and has the last word. Claude leads the building, tests what you make and puts it in the game. You make effects, pictures and tools.

## Before you start
1. Read this file and the job. For the story and the rules, read `docs/GAME_MASTER.md` (the newest dates are right).
2. Look at the approved work in `docs/from_grok/act3/bell_foundry_fx.html`. That is the level to reach.
3. Do not ask questions. Choose well and write the choice in your notes.

## What has been learned (do not repeat these)
- Outlines are not enough. Paint real objects with light and shadow once to hidden canvases, and reuse them.
- Split what lies on the floor from what stands over it: `drawFloor` and `drawAir`. The hero is drawn between them and must always be easy to see.
- A warning is exactly the shape and size that hits. Red on the floor means danger and nothing else.
- Never write that something works if you have not run it.
- Files are complete, never shortened. Fix what is asked and leave the rest as it is.

## Always true
- Cold blue moonlight from the upper left, warm fire from below. Blackened iron, worn bronze, ash. Original, never like an existing game.
- Screen place: `sx = (x - y) * S`, `sy = (x + y) * S * 0.56`. A room is about 2 units wide, the hero 0.12. Code gets `toScreen(x, y)` and never assumes a screen size.
- Plain JavaScript and Canvas 2D, one global object, `step(dt)` in seconds. No libraries, network calls, `shadowBlur` or `filter`. At most 200 particles. Ten effects under 4 ms.
- Pictures: flat even grey background (#808080), no text, no shadow on the background, light from the upper left. Figures: front, side (facing left) and back, the same height.
- Loading pictures are 1536x1024 with the important things in the middle, because the top and bottom are cut off on long phones.
- Buttons at least 44 px. Everything fits at 800x350 and at 360x740.

## Check your own work, twice
1. Run it. No errors in the console, all buttons work, nothing left afterwards.
2. Look at screenshots like a strict art director. Write down the three weakest things and fix them. Then deliver.

## Hand over
The file and `NOTES.md`: what works, what you could not test, what you chose. With write access: the branch `grok/work`, under `docs/from_grok/`. Never `main` or `claude/first-build`. Otherwise as files in the chat.
