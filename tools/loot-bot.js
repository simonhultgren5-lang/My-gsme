// node lootbot.js page.html config.json runs : plays all of Act 1 through the bridge only
const {chromium}=require('/opt/node22/lib/node_modules/playwright');const fs=require('fs');
(async()=>{const [,,page,cfg,n]=process.argv;const b=await chromium.launch();const p=await b.newPage({viewport:{width:390,height:780}});p.on('pageerror',e=>console.log('ERR',e.stack.slice(0,300)));
await p.goto('file://'+page);await p.waitForTimeout(400);
for(const c of JSON.parse(fs.readFileSync(cfg))){const R=[];for(let i=0;i<(+n||4);i++)R.push(await p.evaluate(({m,trait,living,take,dodge,flint,allgems})=>{
const old=!G.take,SLOT={COLD_BITE:'WEAPON',SLEDGE_RHYTHM:'WEAPON',FLINT_STEP:'GLOVES',LAST_COAL:'GLOVES',BOIL_OVER:'CUIRASS',HELD_BREATH:'CUIRASS',FAR_QUENCH:'AMULET',THREE_STRIKES:'AMULET'};
if(old||take)G.start(null);else{const eq={};for(const s of['WEAPON','GLOVES','CUIRASS','AMULET'])eq[s]={id:s,slot:s,kind:'PLAIN',look:1};for(const t of trait?trait.split('+'):[])eq[SLOT[t]]={id:t,slot:SLOT[t],kind:living?'LIVING':'MARKED',trait:t,look:1};G.start(JSON.stringify({v:2,characterLevel:1,equipped:eq,found:Object.keys(SLOT),act1:{zones:[],accepted:[],done:[],services:[]},...(allgems?{ownedSupports:['KINDLE','SPLIT','ECHO','WIDEN','FORCE','SWIFT','CHILL']}:{})}))}
const o={t:0,deaths:0,hurt:0,q:[0,0,0,0],folds:0,zones:[],lv:0,taken:[],own:[],kills:0};
const own=()=>{const a=new Set();for(const s of G.menu().skills)for(const u of s.supports)if(u.owned)a.add(u.id);return a.size};
for(const z of['ASHFORD_FIELDS','OLD_MINE','BURNED_VILLAGE','FORGE_DEPTHS']){for(const q of G.menu().quests)if(!q.taken)G.accept(q.id);
if(old)G.equipBest();G.zone(z);runNo++;fresh();
const gems=()=>{const L=G.view().p.level,tryS=(a,b)=>{const m=G.menu(),k=m.skills.find(s=>s.id===a),u=k.supports.find(u=>u.id===b);if(k.on&&!u.on&&!u.owner&&u.owned!==false)G.support(a,b)};tryS('CLEAVE','KINDLE');if(L>=5&&!G.menu().skills[2].on)G.skill('FLAME_WAVE');if(L>=6)tryS('CLEAVE','ECHO');
if(!old&&!allgems){for(const u of['WIDEN','FORCE','SWIFT','CHILL'])tryS('CLEAVE',u);for(const u of['SPLIT','FORCE','SWIFT','CHILL'])tryS('BOLT',u)}};
let hp=G.view().p.hp,qs=0,seen='';gems();
for(let i=0;i<40000;i++){V=G.view();
const now=V.p.level+'/'+V.pickups;if(now!==seen){seen=now;gems()}
if(V.phase==='LEVEL_UP'){G.boon(G.menu().boons[0].id);continue}
if(V.p.hp<hp)o.hurt+=hp-V.p.hp;hp=V.p.hp;
if(V.p.quenches!==qs){if(V.p.quenches>qs){o.q[V.p.lastQuench]++;o.folds+=V.p.lastFolds}qs=V.p.quenches}
if(V.phase==='VICTORY'){if(take)for(const i of G.menu().choice){if(!G.menu().choice.some(c=>c.id===i.id))continue;G.take(i.id);G.wear(i.id);o.taken.push('end:'+i.name)}break}
if(V.phase==='DEFEAT'){o.deaths++;if(o.deaths>25)return o;G.retry();if(old)G.equipBest();fresh();hp=G.view().p.hp;continue}
if(take&&V.near){const it=G.lootItem(V.near),w=G.menu().worn.find(w=>w.slot===it.slot).item;G.take(V.near);if(!w||w.kind==='PLAIN')G.wear(it.id);o.taken.push(it.name);continue}
const d=(a)=>Math.hypot(a.x-V.p.x,a.y-V.p.y),aw=V.enemies.filter(e=>!e.sleep),e=aw.sort((a,b)=>d(a)-d(b))[0],l=V.loot.filter(l=>d(l)<1.2&&(!l.beam||take&&!e))[0];
let t=l||(e&&d(e)<(V.room>=0&&LV.rooms[V.room]&&(e.x<LV.rooms[V.room].x0||e.x>LV.rooms[V.room].x1||e.y<LV.rooms[V.room].y0||e.y>LV.rooms[V.room].y1)?.35:1.6)?e:null),x=0,y=0,atk=!!e&&d(e)<.7;
if(!t){const q=way();if(q){const here=LV.rooms[V.room>=0?V.room:0],c=V.room>=0?{x:(here.x0+here.x1)/2,y:(here.y0+here.y1)/2}:null,ax=Math.abs(q.x-V.p.x),ay=Math.abs(q.y-V.p.y);const sl=V.enemies.find(s=>s.sleep&&d(s)<1.2);t=ax<.12||ay<.12||V.room===q.room?q:(c||q);if(V.room===q.room&&sl)t=sl}}
if(t){x=t.x-V.p.x;y=t.y-V.p.y;const q=Math.hypot(x,y)||1;if(t===e&&q<.2)x=y=0;else{x/=q;y/=q}}
const k=aw.find(e=>e.tel>0&&e.tel<e.telMax-.2&&d(e)<e.telR+.03);if(k&&dodge!==0){if(flint&&V.p.dashCd<=0&&d(k)<k.telR){G.dash((V.p.x-k.x)||.1,(V.p.y-k.y)||.1)}x=(V.p.x-k.x)||.1;y=(V.p.y-k.y)||.1;const q=Math.hypot(x,y);x/=q;y/=q;if(k.type==='BOSS')G.dash(x,y)}
{const p=V.p,qx=p.quenchX??p.x,qy=p.quenchY??p.y,near=aw.filter(e=>Math.hypot(e.x-qx,e.y-qy)<p.quenchR+.03);const safe=!aw.some(e=>e.tel>0&&d(e)<e.telR+.05),sh=p.stage===2&&near.some(e=>e.shell),boss=near.some(e=>e.type==='BOSS');
if(p.stage&&near.length&&(m==='instant'||m==='strikes'&&(p.strikes<3||near.length>1||boss)||m==='white'&&(p.stage===3||sh)||m==='hold'&&(sh||p.stage===3&&p.folds>=5&&(near.length>1||boss))||m==='smart'&&(sh||p.stage===3&&(p.folds>=4||p.folds>1&&!safe||p.white>.8||near.length>4&&p.folds>1))))G.quench()}
mx=x*.78;my=y*.78;if(i%3===0&&atk)for(const s of V.skills)G.cast(s.id);G.step(.02,mx,my)}
V=G.view();o.t+=V.t;o.kills+=V.kills;o.zones.push(Math.round(V.t));o.lv=V.p.level;o.own.push(own());
for(const q of G.menu().quests)if(q.ready)G.handIn(q.id)}
o.shards=G.menu().shards;return o},c));
const a=f=>R.reduce((s,r)=>s+f(r),0)/R.length,mt=a(r=>r.t);
console.log(JSON.stringify(c),'| t',mt.toFixed(0),'sd',Math.sqrt(a(r=>(r.t-mt)**2)).toFixed(0),'deaths',a(r=>r.deaths).toFixed(1),'hurt',a(r=>r.hurt).toFixed(0),'q',[1,2,3].map(i=>a(r=>r.q[i]).toFixed(0)).join('/'),'folds/w',(a(r=>r.folds)/Math.max(1,a(r=>r.q[3]))).toFixed(1),'zones',[0,1,2,3].map(i=>a(r=>+r.zones[i]||0).toFixed(0)).join('/'),'lv',a(r=>r.lv).toFixed(1),'shards',a(r=>r.shards).toFixed(0),'own',[0,1,2,3].map(i=>a(r=>r.own[i]||0).toFixed(1)).join('/'),c.take?R[0].taken.join('; '):'')}
await b.close()})();
