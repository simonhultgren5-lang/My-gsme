#!/bin/bash
# Draws and packs the four of the Bell Foundry: bells.sh <work dir> [figure:sheet:cell ...]
W=$1; shift; cd "$(dirname "$0")"
for q in ${@:-slag_hound:hound:176 bell_ringer:ringer:184 ash_choir:choir:176 bellows_brute:bellows:184}; do IFS=: read n o c <<< "$q"; rm -rf $W/$o; python3 salt.py $n $W/$o $c 2>&1 | grep -E "FRAMES|rror"; python3 tone.py $W/$o $c 1.12 1.45 1.06; python3 pack.py $W/$o ../../web/sprites/$o; done; echo FOUNDRY DRAWN
