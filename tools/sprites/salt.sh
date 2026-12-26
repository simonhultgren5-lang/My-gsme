#!/bin/bash
# Draws and packs the creatures of the Salt Stair: salt.sh <work dir> [names]
W=$1; shift; cd "$(dirname "$0")"
for q in ${@:-tugmussel:mussel:184 panback:panback:168 needlewife:needle:192 underwing:ray:168}; do IFS=: read n o c <<< "$q"; rm -rf $W/$o; python3 salt.py $n $W/$o $c 2>&1 | grep -E "FRAMES|rror"; python3 pack.py $W/$o ../../web/sprites/$o; done; echo SALTED
