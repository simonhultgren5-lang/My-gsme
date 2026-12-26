#!/bin/bash
# Turns the shared game rules into JavaScript and packs one HTML file: web/build.sh <kotlinc dir> <out.html>
set -e
K=$1; OUT=$2; cd "$(dirname "$0")/.."; W=$(mktemp -d); J=app/src/main/java/com/example
python3 - "$W" <<'P'
import sys
J='app/src/main/java/com/example/'; W=sys.argv[1]
def enum(s,n):
    i=s.index('enum class '+n); d=0
    for k in range(s.index('{',i),len(s)):
        d+={'{':1,'}':-1}.get(s[k],0)
        if d==0: return s[i:k+1]
s=open(J+'data/models/KnowledgeModels.kt').read()
open(W+'/K.kt','w').write('package com.example.data.models\n'+'\n'.join(enum(s,n) for n in('KnowledgePhase','KnowledgeCategory','KnowledgeSource')))
open(W+'/S.kt','w').write('package com.example.core\n'+enum(open(J+'core/ForgeSoundSynth.kt').read(),'CombatSfx'))
P
export JAVA_TOOL_OPTIONS=
L=$K/lib/kotlin-stdlib-js.klib
$K/bin/kotlinc-js -nowarn -libraries $L -Xir-produce-klib-dir -ir-output-dir $W/klib -ir-output-name game \
  $(ls $J/data/models/*.kt | grep -v KnowledgeModels) $J/data/repository/{GrindSimulatorEngine,InventoryRepository,ArpgCodexRepository}.kt \
  $J/ui/viewmodels/ArenaEngine.kt web/shim/*.kt web/WebGame.kt $W/K.kt $W/S.kt
$K/bin/kotlinc-js -nowarn -libraries $L -Xir-produce-js -Xir-dce -Xir-minimized-member-names -module-kind plain -main noCall \
  -Xinclude=$W/klib -ir-output-dir $W/js -ir-output-name game
[ -n "$KEEP_JS" ] && cp $W/js/game.js "$KEEP_JS"
python3 - $W/js/game.js "$OUT" <<'P'
import sys,base64,glob,os
js=open(sys.argv[1]).read().replace('</script','<\\/script')
h=open('web/index.html').read()
import hashlib,shutil
out=os.path.join(os.path.dirname(os.path.abspath(sys.argv[2])),'pics'); shutil.rmtree(out,ignore_errors=True); os.makedirs(out)
def ship(f):
    # big pictures lie beside the page and are fetched when needed; the name changes with the content
    b=open(f,'rb').read(); n=os.path.basename(f)[:-5]+'-'+hashlib.sha1(b).hexdigest()[:8]+'.webp'; open(os.path.join(out,n),'wb').write(b); return 'pics/'+n
inline=lambda f:'data:image/webp;base64,'+base64.b64encode(open(f,'rb').read()).decode()
small={os.path.basename(f)[4:-5]:inline(f) for f in sorted(glob.glob('app/src/main/res/drawable-nodpi/gem_*.webp'))}
small.update({os.path.basename(f)[:-5]:inline(f) for f in glob.glob('web/icons/*.webp')})
small.update({os.path.basename(f)[:-5]:ship(f) for f in glob.glob('web/art/*.webp')+glob.glob('web/art/people/*.webp')+glob.glob('web/art/scenes/*.webp')})
icons=','.join('%s:"%s"'%kv for kv in sorted(small.items()))
h=h.replace('/*CSS*/',open('web/ui.css').read()).replace('/*FX*/',open('web/fx.js').read()+open('web/powers.js').read()+open('web/glow.js').read()+open('web/storm.js').read()+open('web/salt.js').read()+open('web/mire.js').read()+open('web/flood.js').read()+open('web/foundry.js').read()+open('web/hinge.js').read()+open('web/mother.js').read()+open('web/boots.js').read()+open('web/headhand.js').read()+open('web/drops.js').read()+open('web/abilities.js').read()).replace('/*VOICES*/',open('web/voices.js').read()).replace('/*HUD*/',open('web/hud.js').read()).replace('/*THREATS*/',open('web/threats.js').read()).replace('/*MENUS*/',open('web/menus.js').read()+open('web/cast.js').read()+open('web/village.js').read()+open('web/tree.js').read()+open('web/wide.js').read()+open('web/map.js').read())
sheets=','.join('%s:{src:"%s",m:%s}'%(os.path.basename(f)[:-5],ship(f),open(f[:-5]+'.json').read()) for f in sorted(glob.glob('web/sprites/*.webp')))
art=','.join('%s:{src:"%s",m:%s}'%(os.path.basename(f)[:-5],ship(f),open(f[:-5]+'.json').read() if os.path.exists(f[:-5]+'.json') else 'null') for f in sorted(glob.glob('web/world/*.webp')))
h=h.replace('/*WORLD*/',open('web/world.js').read().replace('/*WORLDART*/',art))
h=h.replace('/*FIGURES*/',open('web/figures.js').read().replace('/*SHEETS*/',sheets))
takes=','.join('%s:"%s"'%(os.path.basename(f)[:-4],base64.b64encode(open(f,'rb').read()).decode()) for f in sorted(glob.glob('web/sounds/*.mp3')))
h=h.replace('/*TAKES*/',takes)
songs=[]
for f in sorted(glob.glob('web/music/*.mp3')):
    d=open(f,'rb').read(); n=os.path.basename(f)[:-4]+'-'+hashlib.sha1(d).hexdigest()[:8]+'.mp3'; open(os.path.join(out,n),'wb').write(d); songs.append('%s:"pics/%s"'%(os.path.basename(f)[:-4],n))
h=h.replace('/*SONGS*/',','.join(songs))
h=h.replace('/*PROPS*/',open('web/props.js').read() if os.path.exists('web/props.js') else '').replace('/*ART*/',open('web/art.js').read()).replace('/*RULES*/',js).replace('/*ICONS*/',icons)
open(sys.argv[2],'w').write(h); print(len(js),len(h))
P
