#!/bin/bash
# usage: run.sh <repo dir> [extra .kt files] ; compiles the game rules without Android and runs the pure tests
H=$(cd "$(dirname "$0")" && pwd); K=${KOTLINC:-$HOME/kotlinc}; JU=${JUNIT:-/usr/share/java/junit4.jar}; HC=${HAMCREST:-$HC}; R=$(realpath ${1:-$H/../..}); shift; W=$(mktemp -d); S=$H/stub; export JAVA_TOOL_OPTIONS=
J=$R/app/src/main/java/com/example; T=$R/app/src/test/java/com/example
python3 -I - "$J" "$W" <<'P'
import sys,re
J,W=sys.argv[1:3]
def enum(s,n):
    i=s.index('enum class '+n); d=0
    for k in range(s.index('{',i),len(s)):
        d+={'{':1,'}':-1}.get(s[k],0)
        if d==0: return s[i:k+1]
s=open(J+'/data/models/KnowledgeModels.kt').read()
open(W+'/K.kt','w').write('package com.example.data.models\n'+'\n'.join(enum(s,n) for n in('KnowledgePhase','KnowledgeCategory','KnowledgeSource')))
open(W+'/S.kt','w').write('package com.example.core\n'+enum(open(J+'/core/ForgeSoundSynth.kt').read(),'CombatSfx'))
P
tests=""; names=""
for t in $(grep -L "androidx\|R\.string" $T/*.kt); do n=$(basename $t .kt); grep -vE "Robolectric|RunWith|@Config|annotation.Config" $t > $W/$n.kt; tests="$tests $W/$n.kt"; names="$names com.example.$n"; done
CP=$H/json:$JU
$K/bin/kotlinc -nowarn $S/*.kt $W/K.kt $W/S.kt $(ls $J/data/models/*.kt | grep -v KnowledgeModels) $J/data/repository/{GrindSimulatorEngine,InventoryRepository,ArpgCodexRepository}.kt $J/ui/viewmodels/ArenaEngine.kt $tests "$@" -cp $CP -d $W/out 2>&1 | grep -A2 "error:" | head -40 && [ ! -d $W/out ] && exit 1
java $JOPT -cp $W/out:$CP:$HC:$K/lib/kotlin-stdlib.jar org.junit.runner.JUnitCore $names 2>&1 | grep -vE "^\s+at (org.junit|java|jdk)" | grep -v "^\s*at com.example.*lambda" | head -140
