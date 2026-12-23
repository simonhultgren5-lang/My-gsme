#!/bin/bash
# Renders and packs figures: bake.sh <python with bpy> <work dir> <name:cell[:share]> ...
P=$1; W=$2; shift 2; cd "$(dirname "$0")"; mkdir -p ../../web/sprites
for q in "$@"; do IFS=: read n c k <<< "$q"; rm -rf $W/$n; $P render.py $n $W/$n $c 2>&1 | grep -E "FRAMES|rror"; python3 pack.py $W/$n ../../web/sprites/$n ${k:-1}; done
