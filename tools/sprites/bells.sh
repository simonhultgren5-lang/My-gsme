#!/bin/bash
# Draws and packs the four of the Bell Foundry: bells.sh <work dir> [figure:sheet:cell ...]
W=$1; shift; cd "$(dirname "$0")"
for q in ${@:-slag_hound:hound:176:.86:1.9:1.22 bell_ringer:ringer:184:1.0:2.0:1.16 ash_choir:choir:176:.88:1.5:1.18 bellows_brute:bellows:184:.98:1.9:1.16 bellmother:mother:416:1.1:1.5:1.1:.846 bellmother_bare:mother_bare:416:1.1:1.5:1.1:.846}; do IFS=: read n o c l s k h <<< "$q"; rm -rf $W/$o; python3 salt.py $n $W/$o $c 2>&1 | grep -E "FRAMES|rror"; python3 tone.py $W/$o $c $l $s $k; python3 pack.py $W/$o ../../web/sprites/$o ${h:-1}; done; echo FOUNDRY DRAWN
