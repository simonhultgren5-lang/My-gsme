# For the agent that tests the game
You play the real game with text commands, look at pictures, and write down what is wrong. **You do not change the game.**

## Start
Needs git, node and python3. The first start fetches a browser and can take a few minutes.

    git clone -b claude/first-build https://github.com/simonhultgren5-lang/My-gsme.git
    cd My-gsme
    sh tools/check/play.sh > /tmp/play.log 2>&1 &      # wait until /tmp/play.log says READY

Without a folder it plays the version Simon has (branch `claude/play`). To test a version you built yourself: `sh tools/check/play.sh <folder with index.html and pics>`.
Is a port taken: `GAME_PORT=8160 AGENT_PORT=8161 sh tools/check/play.sh`.

## Play
Send one command, or several on their own lines. The answer is JSON. **Time stands still between commands**, so think as long as you like.

    curl -s localhost:8151 -d "go WHITE_FORD"
    curl -s localhost:8151 -d "auto 20"
    curl -s localhost:8151 -d "look after_fight"

| Command | Does |
|---|---|
| `hero` / `new` | A test hero of level 13 / a new hero of level 1. `hero <file>` opens a saved one |
| `state` / `me` | What is on the screen now / gear, bag, abilities, quests, zones |
| `look [name]` | Takes a picture and answers where it lies. **Open it and look at it** |
| `go [ZONE]` | Travels. Without a name: the next one. Names stand in `me` |
| `auto 20` | A plain bot plays 20 seconds. It stops at a choice of two items, at a win and at a death |
| `walk left 1` | up, down, left, right, upleft, upright, downleft, downright, or `walk 0.3,-0.2 1` with a `dir` from `state` |
| `cast CLEAVE 1` | Uses an ability for 1 second |
| `quench`, `dash left` | The other two buttons |
| `take`, `wear <id>` | Takes the item he stands at, puts on one from the bag (id from `me`) |
| `menu bag` | Opens bag, gems, stats, tree or pause. `menu close` |
| `tap Close` | Taps a button in a menu by its words |
| `press bag` | Taps a round button on the fight screen. Names stand in `state` |
| `touch 400 200` | Taps a point. The screen is 800 x 350 |
| `live 3` | Lets the game run 3 seconds in real time |
| `turn` | Turns the phone upright, or back |
| `save`, `errors`, `log` | Saves the hero to a file, errors on the page, all commands so far |
| `stop` | Ends |

## What to look for
1. **Broken:** `PAGE_ERRORS` in an answer, a button that does nothing, a place he cannot leave, a text that is cut off or lies over another, a picture that is missing.
2. **Wrong:** the text says one thing and the game does another. Try it, do not guess.
3. **Unclear:** a new player would not understand what to do or what hit him.
4. **Unfair:** a blow without a red mark first, or a death that could not be avoided.

## What you may not say
- That it is **fun**, or how it **feels** in the hand. Only Simon can say that.
- That it is **too hard or too easy** from one fight. `auto` is a poor player. Three runs at least, and say how many.
- That it works on his **phone**. You play in a browser on a computer.

## Report
`docs/reports/test_<date>.md` on your own branch, worst first. For each fault: what happened, what should happen, the commands that lead there, the picture. Then what you tried that worked, and what you did not try. Do not repair anything in the same round.
