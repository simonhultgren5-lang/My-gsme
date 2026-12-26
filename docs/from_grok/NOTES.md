2026-12-25 | Complete Emberforge Workshop (steps 1–6) built from the attached workshop spec | tools/workshop/app/index.html, docs/from_grok/NOTES.md | Not yet reconciled against docs/GAME_MASTER.md or tools/workshop/PROMPT.md on claude/first-build (pending GitHub access)

---
## Checked by Claude, 25 December 2026
Grok's page ran without errors with the real engine. Changed: the engine is loaded by itself (`emberforge_engine.js` beside the page), The Empty Sluice added, the level 13 test hero is the standard hero, a chosen hero becomes the active one, saving files works on claude.ai, sharing falls back to copying, and the page says that edits do not reach the real rules. Bots in tests may enter every zone.
Update `tools/workshop/app/emberforge_engine.js` (= compiled `game.js`) when the rules change.
