#!/bin/sh
# play.sh [folder with a built index.html]: starts the game for an agent. Without a folder: the version on the branch claude/play.
set -e
here=$(cd "$(dirname "$0")" && pwd); work=${WORK:-${TMPDIR:-/tmp}/emberforge_play}; port=${GAME_PORT:-8140}; mkdir -p "$work"
dir=$1
if [ -z "$dir" ]; then dir=$work/game
  if [ -d "$dir/.git" ]; then git -C "$dir" fetch -q --depth 1 origin claude/play; git -C "$dir" reset -q --hard FETCH_HEAD
  else git clone -q --depth 1 -b claude/play https://github.com/simonhultgren5-lang/My-gsme.git "$dir"; fi
fi
[ -f "$dir/index.html" ] || { echo "no index.html in $dir"; exit 1; }
cp "$here/agent_play.js" "$here/hero_level13.json" "$work/"; cd "$work"
if ! node -e "require('playwright')" 2>/dev/null; then [ -f package.json ] || npm init -y >/dev/null; npm install --silent playwright; npx playwright install --with-deps chromium || npx playwright install chromium; fi
python3 -m http.server "$port" --bind 127.0.0.1 -d "$dir" >"$work/server.log" 2>&1 & echo $! >"$work/server.pid"; sleep 1
kill -0 "$(cat "$work/server.pid")" 2>/dev/null || { echo "port $port is taken. Try GAME_PORT=8160 $0"; exit 1; }
trap 'kill $(cat "$work/server.pid") 2>/dev/null' EXIT INT TERM
SHOTS=${SHOTS:-$work/shots} node agent_play.js "http://localhost:$port/index.html" "${AGENT_PORT:-8151}"
