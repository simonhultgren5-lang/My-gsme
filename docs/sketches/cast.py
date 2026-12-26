import base64,io,glob,os,re
from PIL import Image
s=open('wild.html').read()
def r(a,b,c=1):
    global s
    assert s.count(a)==c,(a[:90],s.count(a)); s=s.replace(a,b)
R='/home/claude/my-gsme/'
def enc(f):
    i=Image.open(f).convert('RGBA');i.thumbnail((116,116),Image.LANCZOS);b=io.BytesIO();i.save(b,'WEBP',quality=86);return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
im={'g_'+os.path.basename(f)[:-5]:enc(f) for f in glob.glob(R+'docs/from_chatgpt/gems/*.webp')}
im['chill']=enc(R+'app/src/main/res/drawable-nodpi/gem_chill.webp')
r('const IC={','const IC={'+','.join(f'{k}:"{v}"' for k,v in im.items())+',')
r('<title>Emberforge, tre nya idéer</title>','<title>Emberforge, gjutningen</title>')
a=s.index("holes:{weapon:[A(");b=s.index("cur:[['whetstone'")
s=s[:a]+"""holes:{weapon:[A('CLEAVE','rare','cleave','Cleave',['area'],'Swing your weapon. Every blow that lands feeds the heat.'),S('kindle','uncommon','Kindle',null,'Adds fire to the first hit.','burns'),null,null],gloves:[A('BOLT','common','bolt','Bolt',['shot'],'Fires a shot at the nearest enemy.'),null,null,null],cuirass:[null,null,null,null],amulet:[A('FLAME','uncommon','flame_wave','Flame Wave',['area'],'A wave of fire in front of you.'),null,null,null]},
bag:[A('COAL','unique','g_coal_pack','Coal Pack',['call'],'Call two coal hounds to an enemy you see. Each bites once and fades.'),P('cooldown','rare','Cooldown','2.5%','2%','3%'),S('chain','rare','Chain',null,'Sends one hit on to another enemy.','jumps'),S('chill','uncommon','Chill',null,'Slows the first enemy it hits.','slows'),L('long_eye','Long Eye','+12 focus','Bolt and Coal Pack aim at the farthest enemy you see.','They ignore closer threats until you aim yourself.'),A('LOOM','unique','g_fuse_loom','Fuse Loom',['trap'],'Tie a burning thread to the floor and walk to stretch it. Everyone who crosses it is cut.'),S('widen','rare','Widen',null,'Wider area.','wider'),P('strength','epic','Strength',13,9,14),S('split','rare','Split',null,'Two side shots.','2 more shots'),P('cooldown','rare','Cooldown','2.9%','2%','3%'),S('echo','common','Echo',null,'Repeats the first strike once.','repeats'),A('CART','unique','g_slag_runner','Slag Runner',['ride'],'Ride a slag cart through them. Steer with your thumb.'),L('bread_oven','Bread Oven','+11 stamina','A quench drops a loaf. Walk over it to heal.','Your quench deals 15% less.'),P('stamina','uncommon','Stamina',5,4,7),P('resilience','rare','Resistance','4.1%','3%','5%'),S('force','rare','Force',null,'Staggers harder.','stops blows'),P('crit','epic','Crit','2.9%','2%','3.5%'),I('weapon',1,'rare','Blade of Cold Bite','41 damage',1),P('heat','uncommon','Heat','5%','4%','6%'),P('leech','common','Leech','0.3%','0.2%','0.4%'),I('weapon',2,'legendary','Axe of the Long Winter','39 damage',1),I('gloves',2,'rare','Wraps of Last Coal','+17% attack speed',1),I('cuirass',3,'uncommon','Heavy Plate','+66 health'),I('amulet',2,'epic','Living Charm of Three Strikes','+31% quench power',1)],
"""+s[b:]
r("gloves:I('gloves',1,'uncommon','Rough Grips'","gloves:I('gloves',1,'common','Rough Grips'")
r("img:'stat_'+img,name:stat","img:'g_'+(img==='resilience'?'resistance':img),name:stat")
r("const SR={","const L=(img,name,plus,rule,cost)=>({k:'passive',id:'l'+n++,r:'legendary',img:'g_'+img,name,legend:1,plus,text:rule,cost,sum:plus+', '+name});const SR={")
# which supports go where
r("const HEAT={CLEAVE:","""const FIT={CLEAVE:'Kindle Widen Force Chill Echo',BOLT:'Split Chain Kindle Chill Echo Force',FLAME:'Widen Force Kindle Chill Echo',COAL:'Chain Chill',LOOM:'Widen',CART:'Force'};
/* unique abilities bring their own metal */const METAL={COAL:['#a80f0f','#ff3a2a','#ffb0a0'],LOOM:['#5a1fb0','#a86aff','#ead8ff'],CART:['#8a5a10','#ffc02a','#fff0b0']};
const HEAT={COAL:['Both hunt the same enemy.','The second bites another one.','They drag a small enemy to you.','They come from both sides.'],LOOM:['One straight thread.','It slows whoever crosses.','Your turn leaves a corner.','It closes into a triangle.'],CART:['Rolls two steps.','Pushes enemies aside.','A wall throws stone behind you.','The wheels roll on by themselves.'],CLEAVE:""")
r("READY={CLEAVE:0,","READY={COAL:6,LOOM:5,CART:7,CLEAVE:0,")
a=s.index("if(g.k==='support'&&a&&g.need");b=s.index(";return null}",a)
s=s[:a]+"if(g.k==='support'&&a&&!FIT[a.id].includes(g.name))return`${g.name} does not work with ${a.name}`"+s[b:]
r("function why(g,slot,i){","function why(g,slot,i){if(g.k==='cur')return curWhy(g,slot);")
a=s.index("if(g.need)mid+=");b=s.index(";",s.index("Flame Wave'}.</p>`",a))+1
s=s[:a]+"if(g.k==='ability')mid+=`<p>Works with ${FIT[g.id].split(' ').join(', ')}.</p>`;"+s[b:]
r("if(g.k==='passive')mid=","if(g.legend)mid=`<p style=\"font-weight:700;color:var(--ink);font-size:18px\">${g.plus}</p><p style=\"color:var(--ink)\">${g.text}</p><p class=\"down\" style=\"font-weight:400\">The price: ${g.cost}</p>`;else if(g.k==='passive')mid=")
r("mid+=`<p>${g.text}</p>`;if(g.k==='ability')","if(!g.legend)mid+=`<p>${g.text}</p>`;if(g.k==='ability')")
# top bar
a=s.index("""<div class="note">${['Gjutningen'""");b=s.index('</div>',a)+6
s=s[:a]+"""<div class="note"><button data-e="1">${st.end?'Endgame: 4 hål':'Akt 1: 2 hål'} ⇄</button><button data-snd="1">${st.snd?'Ljud på':'Ljud av'}</button></div>"""+s[b:]
r("const st={w:1,","const st={w:1,snd:true,tall:false,")
r("app.className='';document.body.dataset.w","app.className=st.tall?'tall':'';document.body.dataset.w")
r("if(d.w){st.w=+d.w;fill={}}","if(d.snd){st.snd=!st.snd;clank(1)}if(d.tall)st.tall=!st.tall;if(d.core){st.open={core:1};render();return}if(d.pick){const o=st.open.roll;if(d.pick==='new')o.item.lines=o.lines;st.open=null;render();sync();toast(d.pick==='new'?'The new stat is set':'You keep the old one');clank(1);return}")
r("""<button data-t="${a}" class="${st.tab===a?'on':''}">${b}</button>`).join('')}</div>`}""","""<button data-t="${a}" class="${st.tab===a?'on':''}">${b}</button>`).join('')}<button data-tall="1" aria-label="Bigger bag">${st.tall?'▼':'▲'}</button></div>`}""")
r("<div class=\"strip\">${sum(st.slot)}</div></div>`}","<button class=\"core\" data-core=\"1\" aria-label=\"The whole cast\"></button><div class=\"strip\">${sum(st.slot)}</div></div>`}")
r("</style>",""".core{position:absolute;left:50%;top:48.8%;width:64px;height:64px;margin:-32px;border-radius:50%!important;border:0!important;background:none!important;box-shadow:none!important;z-index:2}#app.tall .stage{height:0;overflow:hidden}.tabs{grid-template-columns:repeat(4,1fr) 44px!important}.stage .it.hit{outline:0;border-radius:50%!important;box-shadow:0 0 0 3px #8fd6c0,0 0 24px #8fd6c0!important}.stage .it.off{opacity:.3}
[data-w="1"] .gem.legendary img,[data-w="1"] .gem.unique img{width:112%!important;height:112%!important;margin:-6%}[data-w="1"] .gem.passive img{width:112%!important;height:112%!important;margin:-6%}.two{display:grid;grid-template-columns:1fr 1fr;gap:10px}.two div{padding:12px;background:#0c0605;border:1px solid #6b3a20;text-align:center}.two b{display:block;font-size:24px}.casts{display:grid;gap:8px}.casts div{display:flex;gap:10px;align-items:center;font-size:15px}.casts img{width:40px;height:40px;object-fit:contain}.tot{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;text-align:center}.tot b{display:block;font-size:21px;color:#ffc48a}.tot span{font-size:13px;color:var(--ash)}
</style>""")
# currency can be dragged
r("function hit(e){","function hit(e){const cu=e.target.closest('.cell[data-cur]');if(cu)return{g:{k:'cur',id:'c'+cu.dataset.cur,i:+cu.dataset.cur,r:'rare',img:st.cur[+cu.dataset.cur][0],name:st.cur[+cu.dataset.cur][1]},el:cu};")
r("if(D.g){st.open={g:D.g};","if(D.g&&D.g.k==='cur'){st.open={g:st.cur[D.g.i],cur:1};render();return}if(D.g){st.open={g:D.g};")
r("const pic=g=>g.k==='item'?","const pic=g=>g.k==='cur'?`<img src=\"${IC[g.img]}\" style=\"width:72px;height:72px;object-fit:contain\" alt=\"\">`:g.k==='item'?")
r("const item=drag.g.k==='item';","const item=drag.g.k==='item'||drag.g.k==='cur';")
r("if(g.k!=='item')e.classList.add(why","if(g.k!=='item'&&g.k!=='cur')e.classList.add(why")
r("if(g.k==='item'&&g.slot===e.dataset.gear)e.classList.add('hit');","{if(g.k==='item'&&g.slot===e.dataset.gear||g.k==='cur'&&!why(g,e.dataset.gear))e.classList.add('hit');else if(g.k==='cur')e.classList.add('off')}")
r("function put(g,from,slot,i){","""const CW={whetstone:['common','Only a common item can take a whetstone'],trait_brand:['uncommon','Only an uncommon item can be branded']};
function curWhy(g,slot){const it=st.gear[slot],c=CW[g.img];if(st.cur[g.i][2]<1)return'You have none left';return c?it.r===c[0]?null:c[1]:g.img==='hildas_mark'?null:`${g.name} is not used on gear`}
function spend(g,slot){const no=curWhy(g,slot);if(no){render();toast(no);buzz([20,30,20]);return}const it=st.gear[slot];st.cur[g.i][2]--;st.slot=slot;const left=POOL[slot].filter(t=>!it.lines.some(l=>l[0]===t)),roll=t=>{const[lo,hi,u='']=SR[t],v=lo+(hi-lo)*rnd();return[t,u?+v.toFixed(1):Math.round(v),lo,hi,u]};
if(g.img==='hildas_mark'){const k=Math.floor(rnd()*it.lines.length),L=it.lines.map((l,i)=>i===k?roll(l[0]):l);render();strike(slot);setTimeout(()=>{st.open={roll:{item:it,lines:L,k}};render()},420);return}
if(g.img==='whetstone'){it.r='uncommon';if(left[0])it.lines.push(roll(left[0]))}else{it.r='rare';it.name+=' of Boil Over'}render();strike(slot);toast(`${it.name} is now ${it.r}`)}
/** A blow of the hammer on one mould. */function strike(slot){const p=POS[1][slot][0];for(let i=0;i<3;i++)fx.push({x:p[0],y:p[1],t:-i*.05,big:1});quake=9;clank(1.5);buzz(40)}
let quake=0;
function put(g,from,slot,i){if(g.k==='cur'){spend(g,slot);return}""")
r("flash(slot,i);","flash(slot,i);clank(g.r==='unique'||g.r==='legendary'?2:0);const full=st.holes[slot].slice(0,openHoles()).every(Boolean);if(full)setTimeout(()=>{const all=SL.every(q=>st.holes[q].slice(0,openHoles()).every(Boolean));strike(slot);if(all){SL.forEach((q,n)=>setTimeout(()=>strike(q),160*n+200));toast('Masterwork! All four are cast')}else toast(`${LEG[slot]} cast!`)},900);")
r("if(st.ask){","if(st.open&&st.open.core)return coreSheet();if(st.open&&st.open.roll)return rollSheet();if(st.ask){")
r("function sheet(){","""function rollSheet(){const o=st.open.roll,a=o.item.lines[o.k],b=o.lines[o.k];return`<div class="sheet"><h2>Hilda strikes again</h2><p>Choose which ${a[0].toLowerCase()} to keep. ${a[2]} to ${a[3]}${a[4]} is possible.</p><div class="two"><div><span>Old</span><b>${a[1]}${a[4]}</b></div><div><span>New</span><b class="${b[1]>=a[1]?'up':'down'}">${b[1]}${b[4]}</b></div></div><div class="btns"><button class="${b[1]<a[1]?'main':''}" data-pick="old">Keep old</button><button class="${b[1]>=a[1]?'main':''}" data-pick="new">Take new</button></div></div>`}
function coreSheet(){const T={};const add=(k,v,u)=>{T[k]=T[k]||[0,u];T[k][0]+=v};for(const q of SL){st.gear[q].lines.forEach(l=>add(l[0].replace(' chance','').replace(' gain',''),l[1],l[4]));st.holes[q].slice(1,openHoles()).forEach(g=>{if(g&&g.k==='passive'&&!g.legend&&g.name!=='Cooldown')add(g.name,parseFloat(g.v),String(g.v).includes('%')?'%':'');if(g&&g.legend){const m=g.plus.match(/(\\d+) (\\w+)/);add(cap(m[2]),+m[1],'')}})}
return`<div class="sheet"><h2>The whole cast</h2><div class="tot">${Object.entries(T).map(([k,[v,u]])=>`<div><b>${+v.toFixed(1)}${u}</b><span>${k}</span></div>`).join('')}</div><div class="casts">${SL.map(q=>`<div><img src="${IC[st.gear[q].img]}" alt=""><span>${sum(q)}</span></div>`).join('')}</div><div class="btns"><button data-x="1">Close</button></div></div>`}
function sheet(){""")
r("const s=app.querySelector('.sheet');if(s)s.remove();","const s=app.querySelector('.sheet');if(s)s.remove();app.classList.remove('tall');st.tall=false;")
# metal: own colour, cooling slag, cracks
r("let ok=true;for(const e of runs(q)){const f0=fill[e.id]||0;const f=fill[e.id]=e.on&&ok?Math.min(1,f0+dt*2.4):Math.max(0,f0-dt*4);ok=ok&&f>=1;","let ok=true;const ab=st.holes[q][0],mt=ab&&METAL[ab.id],done=st.holes[q].slice(0,openHoles()).every(Boolean);for(const e of runs(q)){let f=fill[e.id]||0;const on=e.on&&ok;if(on){cold[e.id]=0;f=Math.min(1,f+dt*2.4)}else if(f>0){cold[e.id]=(cold[e.id]||0)+dt/1.8;if(cold[e.id]>=1){f=0;cold[e.id]=0}}fill[e.id]=f;ok=on&&f>=1;const cd=cold[e.id]||0;")
r("if(f<=0)continue;const C=e.i===1","if(f<=0)continue;if(cd>0){g.setLineDash([f*L,L*2]);seg(g,e.a,e.b,e.k);for(const[c,w,al]of[['#1c1311',13,1-cd*cd],['#3a2620',8,1-cd*cd],['#ff5a1a',5,Math.max(0,1-cd*2.2)]]){g.globalAlpha=al;g.strokeStyle=c;g.lineWidth=w;g.stroke()}g.globalAlpha=1;g.setLineDash([]);if(Math.random()<.2){const u=Math.random();steam.push({x:e.a[0]+(e.b[0]-e.a[0])*u,y:e.a[1]+(e.b[1]-e.a[1])*u,t:0})}continue}const C=mt&&(e.i||e.b===POS[1][q][1])?mt:e.i===1")
r("g.lineWidth=30;g.stroke();","g.lineWidth=done?44:30;g.stroke();")
r("let fill={},","let fill={},cold={},steam=[],")
r("if(st.w===1){const b=1+.05*Math.sin(T*2.3);","""if(st.w===1){for(const q of SL){const H=st.holes[q],p=POS[1][q];H.slice(0,openHoles()).forEach((h,i)=>{if(!h||h.r!=='legendary'&&h.r!=='unique')return;const[x,y]=p[i+1],R0=i?22:28,col=h.r==='unique'?(METAL[h.id]||['','#ff5a2a'])[1]:'#ffb03a';g.globalCompositeOperation='lighter';g.strokeStyle=col;for(let k=0;k<7;k++){const a=k/7*TAU+hsh(i+k)*.6,z=R0+13+hsh(k*3+i)*15;g.globalAlpha=.45+.35*Math.sin(T*2.4+k);g.lineWidth=1.6;g.beginPath();g.moveTo(x+Math.cos(a)*R0,y+Math.sin(a)*R0);g.lineTo(x+Math.cos(a+.16)*(R0+6),y+Math.sin(a+.16)*(R0+6));g.lineTo(x+Math.cos(a-.05)*z,y+Math.sin(a-.05)*z);g.stroke()}});if(H.slice(0,openHoles()).every(Boolean)){const[x,y]=p[0],m=H[0]&&METAL[H[0].id],r=54+3*Math.sin(T*3);g.globalCompositeOperation='lighter';const l=g.createRadialGradient(x,y,14,x,y,r);l.addColorStop(0,(m?m[1]:'#ffb050')+'88');l.addColorStop(1,'#0000');g.globalAlpha=1;g.fillStyle=l;g.fillRect(x-60,y-60,120,120);g.strokeStyle=m?m[2]:'#ffe6b0';g.lineWidth=2;g.setLineDash([10,7]);g.lineDashOffset=-T*14;g.globalAlpha=.8;g.beginPath();g.arc(x,y,38,0,TAU);g.stroke();g.setLineDash([])}}g.globalCompositeOperation='source-over';g.globalAlpha=1;
steam=steam.filter(q=>(q.t+=dt)<1.1);for(const q of steam){g.globalAlpha=.16*Math.sin(q.t/1.1*Math.PI);g.fillStyle='#cfc4bc';g.beginPath();g.arc(q.x+Math.sin(q.t*5+q.x)*4,q.y-q.t*42,5+q.t*13,0,TAU);g.fill()}g.globalAlpha=1;
const b=1+.05*Math.sin(T*2.3);""")
r("for(const f of fx){const u=f.t/.7;","for(const f of fx){const u=f.t/.7;if(u<0)continue;if(f.big){g.globalAlpha=(1-u)*.9;g.strokeStyle='#ffe6b0';g.lineWidth=5*(1-u)+1;g.beginPath();g.arc(f.x,f.y,30+u*70,0,TAU);g.stroke()}")
r("g.save();g.translate(0,box.y);g.scale(1,box.sy);\nfor(const q of SL){","g.save();quake*=Math.pow(.004,dt);g.translate((Math.random()-.5)*quake,box.y+(Math.random()-.5)*quake);g.scale(1,box.sy);\nfor(const q of SL){")
r("if(!s||st.open){if(!s)cvs","if(!s||st.open||st.tall){if(!s||st.tall)cvs")
r("const cvs=document.getElementById('cv')","""/* a small forge in sound: hiss of the pour, ring of the steel */
let ac=null;function clank(k){if(!st.snd)return;try{ac=ac||new (window.AudioContext||window.webkitAudioContext)();if(ac.state==='suspended')ac.resume();const t=ac.currentTime,out=ac.createGain();out.gain.value=.22;out.connect(ac.destination);const nb=ac.createBuffer(1,ac.sampleRate*.7,ac.sampleRate),d=nb.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=(Math.random()*2-1)*Math.pow(1-i/d.length,2.2);const s=ac.createBufferSource(),f=ac.createBiquadFilter(),v=ac.createGain();s.buffer=nb;f.type='bandpass';f.frequency.setValueAtTime(k===1?900:5200,t);f.frequency.exponentialRampToValueAtTime(k===1?300:2100,t+.6);v.gain.value=k===1?.5:.75;s.connect(f).connect(v).connect(out);s.start(t);const base=k>=2?392:k>=1?196:523;[1,2.76,5.4,8.93].forEach((m,i)=>{const o=ac.createOscillator(),e=ac.createGain();o.frequency.value=base*m;e.gain.setValueAtTime(.5/(i+1.4),t);e.gain.exponentialRampToValueAtTime(.0008,t+(k?1.3:.6)/(1+i*.6));o.connect(e).connect(out);o.start(t);o.stop(t+1.5)})}catch(e){}}
const sync=()=>{};
const cvs=document.getElementById('cv')""")
r("st.holes[from.slot][from.i]=null;st.bag.unshift(g);render()}","st.holes[from.slot][from.i]=null;st.bag.unshift(g);render();if(from.i===0)for(let k=1;k<4;k++);}")
open('cast.html','w').write(s);print(len(s))
