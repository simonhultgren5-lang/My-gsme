import base64,io,glob
from PIL import Image
R='/home/claude/my-gsme/';W=R+'web/icons/'
names={n:W+n+'.webp' for n in ['cleave','bolt','flame_wave','mill_of_blades','shard']+[f'{s}_{i}' for s in ['weapon','gloves','cuirass','amulet'] for i in (1,2,3)]+['stat_'+x for x in ['cooldown','strength','crit','leech','stamina']]}
names.update({n:R+f'app/src/main/res/drawable-nodpi/gem_{n}.webp' for n in ['kindle','split','echo','widen','chain','force']})
names.update({n:R+f'docs/from_chatgpt/currency/{n}.webp' for n in ['whetstone','trait_brand','hildas_mark','rune_chisel','ability_scroll','slag','bellows_dust','wardens_seal']})
def enc(i,s):
    i=i.convert('RGBA');i.thumbnail((s,s),Image.LANCZOS);b=io.BytesIO();i.save(b,'WEBP',quality=86);return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
d={k:enc(Image.open(v),112) for k,v in names.items()}
d['hero']=enc(Image.open('hero.png'),420)
h=open('src.html').read().replace('/*IC*/',','.join(f'{k}:"{v}"' for k,v in d.items()))
open('index.html','w').write(h);print(len(h))
