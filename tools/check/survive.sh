#!/bin/bash
# survive.sh <points in the tree> [-Dsurvival.zones=ROPE_MILE -Dsurvival.runs=12]: who lives through a fight. Works on a copy with only that test.
P=$1; shift; H=$(cd "$(dirname "$0")" && pwd); D=$(mktemp -d); cp -a "$H/../../app" $D/
find $D/app/src/test/java/com/example -name '*.kt' ! -name SurvivalReportTest.kt -delete
JOPT="-Dsurvival=$P $*" "$H/rules.sh" $D
