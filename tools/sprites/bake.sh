#!/bin/bash
# Renders and packs figures: bake.sh <python with bpy> <work dir> <name:cell> ...
P=$1; W=$2; shift 2; cd "$(dirname "$0")"; mkdir -p ../../web/sprites
for q in "$@"; do n=${q%:*}; rm -rf $W/$n; $P render.py $n $W/$n ${q#*:} 2>&1 | grep -E "FRAMES|PART|rror"; python3 pack.py $W/$n ../../web/sprites/$n
if [ $n = hero ]; then rm -rf $W/blade; BLADE=1 $P render.py hero $W/blade ${q#*:} 2>&1 | grep -E "FRAMES|rror"; python3 pack.py $W/blade ../../web/sprites/blade .5; fi; done
