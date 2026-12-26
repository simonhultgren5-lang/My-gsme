# What the page gets about enemies
From `Game.view()` in web/WebGame.kt. All lengths are world units, all angles are world angles (0 is +x, turning towards +y). Old fields (`tel`, `telMax`, `telR`, `stun`, `shell`, `cd`, `rage`, `sleep`) still work.

## enemies[]
| Field | Meaning |
|---|---|
| `type` | IMP, BRUTE, WARLOCK, BOSS, and new: **SHIELDBEARER**, **MENDER**. The page needs a figure for both, or it stops with an error |
| `rank` | NORMAL, EMPOWERED, ELITE, BOSS |
| `title` | Name of an elite ("Kiln Maw"), else null |
| `powers` | Short names, for example `["Last Ember"]`. Table below |
| `size` | Draw scale: weak imp 0.85, empowered 1.1, elite 1.4 |
| `mood` | IDLE, ALARM (looks up, `alarm` = seconds left), CHASE, CIRCLE, FLEE, RAGE, STUNNED |
| `move` | NONE, CLAW, LEAP, SMASH, CHARGE, SHOT, PIT, BASH, MEND, ASH_STEP, COMBO, SLAM, RUSH, RAIN, FLOOR |
| `run` | true while it flies or charges along its lane |
| `rest` | Seconds it still stands open after a move. SLAM + rest = the hammer is stuck |
| `face` | Where it looks. Matters for the Shieldbearer: draw the shield there |
| `takes` | How much of a hit gets through. Under 0.5 = shield up or protected by an Oath. Over 1 = open, extra damage |
| `open` | true when a White Hunger has been cracked by a quench |
| `telShape` | CIRCLE, LANE, CONE, RING, or null when nothing should be drawn on the floor |
| `telX`, `telY` | Where the shape starts (circle: its middle) |
| `telA` | Direction of a lane or cone |
| `telLen` | Radius of a circle, ring or cone, or length of a lane |
| `telW` | Lane: half the width. Cone: half the angle in radians. Ring: thickness, measured inwards |

The drawn shape is exactly what hits, measured at the hero's middle. The warning has run `1 - tel / telMax` of its time. While `run` is true the lane is still dangerous.

## hazards[]
`{id, kind, shape, x, y, r, a, len, w, k, armed}`. LANE uses `a`, `len`, `w` (half width). CIRCLE and RING use `r`; RING also `w` (thickness).
`armed` false: a warning, `k` goes 0 to 1 and then it goes off. `armed` true: it burns now, `k` goes 1 to 0.

| kind | What it is |
|---|---|
| PIT | Warlock's late circle, bursts once |
| LAST_EMBER | A dead body about to burst |
| CINDERS | Burning footprints |
| EMBER_RAIN | Warden from 60% life, bursts once |
| FLOOR | Warden from 25% life, burning strips |
| SHOCK | Warden from 25% life, ring after a slam: stay close to him |

## links[]
`{x1, y1, x2, y2, kind, armed}`. CHAIN burns the hero when `armed`; dark and harmless otherwise. MEND is a Mender's healing thread: any blow on the Mender stops it.

## Powers
| Name | What it does | Answer | Show |
|---|---|---|---|
| Cinder Steps | Leaves burning ground | Do not follow in its steps | hazards |
| Last Ember | Bursts after death | Step away | hazards |
| Blood Rush | Faster as it bleeds | Finish it quickly | redder as `hp` falls |
| Heat Thief | Its blows steal 35 heat | Quench before it hits | cold glow on its hands |
| Slag Skin | Hard shell | Orange or white quench | `shell` |
| Oath | Guards take 45% damage | Kill the leader first | guards with `takes` under 0.5 |
| Cinder Call | Calls 3 imps at 66% and 33% life | Sweep them up | sparks |
| Cold Iron | Cools the blade within 0.42 | Hit from afar, or in short visits | ring of frost, radius 0.42 |
| White Hunger | Heals and speeds up while your blade is white within 0.8 | Any quench cracks it: +60% damage for 4 s | `open` |
| Ash Step | Marks the ground behind you, then appears there | Keep moving | CIRCLE at `telX`, `telY` |
| Twice Cast | Splits in two | Save a swing | two small ones |
| Chain Gang | Burning chains to its guards | Do not stand on the line | links |
