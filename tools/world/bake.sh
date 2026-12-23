#!/bin/bash
# Renders the places and packs them for the page: bake.sh <python with bpy> <work dir> [ground] [field mine village forge chest flame]
# KAYKIT: folder with the KayKit Dungeon Remastered GLB files. LOWPOLY: folder with unpacked low poly GLB files. Both are CC0.
P=$1; W=$2; shift 2; cd "$(dirname "$0")"; O=../../web/world; mkdir -p $O $W
for z in "$@"; do case $z in
ground) for g in field path mine rock cobble ruin slab lava; do [ -f $W/g/$g.png ] || $P -W ignore ground.py $g $W/g/$g.png 2>&1 | grep -E "DONE|rror"; python3 -c "
from PIL import Image; Image.open('$W/g/$g.png').convert('RGB').save('$O/g_$g.webp',quality=66,method=6)"; done;;
flame) python3 flame.py $W/flame.png; python3 -c "
from PIL import Image; Image.open('$W/flame.png').save('$O/flame.webp',quality=70,method=6)";;
*) $P -W ignore pieces.py $z $W/$z 2>&1 | grep -E "PIECES|rror|line"; python3 sheet.py $W/$z $O/$z 80;;
esac; done
