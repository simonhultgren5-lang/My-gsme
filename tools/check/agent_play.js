// Lets an agent play the real game with plain text commands. See docs/FOR_TESTER.md.
// node agent_play.js [address of the game] [port]     then:  curl -s localhost:8151 -d "state"
const {chromium}=require('playwright'),http=require('http'),fs=require('fs'),path=require('path');
const PAGE=process.argv[2]||'http://localhost:8140/index.html',PORT=+(process.argv[3]||8151),SHOTS=process.env.SHOTS||path.join(require('os').tmpdir(),'emberforge_shots');
const HERO=path.join(__dirname,'hero_level13.json');fs.mkdirSync(SHOTS,{recursive:true});
// Everything in here runs on the page. Time stands still between commands, so a slow agent loses nothing.
const inside=()=>{if(window.AGENT)return;const real=G.step.bind(G);window.fullScreen=()=>{};const A=window.AGENT={live:false,lowest:1};G.step=(...a)=>{if(A.live){real(...a);const p=G.view().p;A.lowest=Math.min(A.lowest,p.hp/p.maxHp)}};
const d=a=>Math.hypot(a.x-V.p.x,a.y-V.p.y),r2=v=>Math.round(v*100)/100,HEAT=['cold','red','orange','white'];
A.tick=(x,y)=>{moveLen=Math.hypot(x,y);mx=x*.78;my=y*.78;T+=.02;real(.02,mx,my);fresh();A.lowest=Math.min(A.lowest,V.p.hp/V.p.maxHp)};
A.over=()=>V.phase!=='PLAYING';
A.walk=(x,y,s)=>{const q=Math.hypot(x,y)||1;for(let i=0;i<s*50&&!A.over();i++)A.tick(x/q,y/q)};
/** A plain player: goes to the nearest enemy, strikes, steps out of red marks and lets go at white. He does not know builds. */
A.auto=s=>{let i=0;for(;i<s*50&&!A.over();i++){if(V.near)return 'a choice of two items lies here: use take, or walk on';
const aw=V.enemies.filter(e=>!e.sleep),e=aw.sort((a,b)=>d(a)-d(b))[0];let t=V.loot.filter(l=>d(l)<1&&!(l.beam&&aw.length)).sort((a,b)=>d(a)-d(b))[0]||(e&&d(e)<1.6?e:null),x=0,y=0;
if(!t){const q=way();if(q){const h=LV.rooms[V.room],c=h&&{x:(h.x0+h.x1)/2,y:(h.y0+h.y1)/2};t=Math.abs(q.x-V.p.x)<.12||Math.abs(q.y-V.p.y)<.12||V.room===q.room||!c?q:c;const z=V.enemies.filter(s=>s.sleep&&d(s)<1.2)[0];if(V.room===q.room&&z)t=z}}
if(t){x=t.x-V.p.x;y=t.y-V.p.y;const q=Math.hypot(x,y)||1;if(t===e&&q<.2)x=y=0;else{x/=q;y/=q}}
const hot=aw.find(e=>e.tel>0&&e.tel<e.telMax-.3&&Math.hypot(V.p.x-(e.telShape?e.telX:e.x),V.p.y-(e.telShape?e.telY:e.y))<(e.telLen||e.telR)+.05);
if(hot){const a=Math.atan2(V.p.y-hot.y,V.p.x-hot.x);x=Math.cos(a);y=Math.sin(a);if(V.p.dashCd<=0&&i%5===0)G.dash(x,y)}
// rings of sound: he walks to the hole in the next one, and dashes when he will not get there
const ri=!hot&&V.bellRings;if(ri){const u=V.p.x-ri.x,v=V.p.y-ri.y,D=Math.hypot(u,v),i=[0,1,2].find(i=>ri.at[i]!=null?ri.at[i]<D+.03:ri.t<ri.warn+i*ri.apart);if(i!==undefined&&D<ri.reach){let q=ri.gaps[i]-Math.atan2(v,u);q-=Math.round(q/TAU)*TAU;const w=ri.half-.1;if(D<.3){x=Math.cos(ri.gaps[i]);y=Math.sin(ri.gaps[i])}else if(Math.abs(q)>w){const s=Math.sign(q);x=-v/D*s;y=u/D*s;if(ri.at[i]!=null&&D-ri.at[i]<.16&&Math.abs(q)>ri.half&&V.p.dashCd<=0)G.dash(x,y)}else{x=y=0}}}
// moulds that fall and channels that fill: he sees the mark like anybody else
const mo=!hot&&!ri&&(V.moulds||[]).find(m=>!m.landed&&m.t>.3&&d(m)<m.r+.06);if(mo){const a=d(mo)>.03?Math.atan2(V.p.y-mo.y,V.p.x-mo.x):Math.atan2(y,x);x=Math.cos(a);y=Math.sin(a);if(V.p.dashCd<=0&&mo.t>.95)G.dash(x,y)}
const po=!hot&&!ri&&!mo&&(V.pours||[]).find(m=>{if(!(m.age>.25)||m.room!==V.room)return 0;const u=-(V.p.x-m.x)*Math.sin(m.a)+(V.p.y-m.y)*Math.cos(m.a);return Math.abs(u)<m.half+.04});if(po){const u=-(V.p.x-po.x)*Math.sin(po.a)+(V.p.y-po.y)*Math.cos(po.a),s=u<0?-1:1;x=-Math.sin(po.a)*s;y=Math.cos(po.a)*s}
const near=aw.filter(e=>d(e)<V.p.quenchR);if(near.length&&(V.p.stage===3&&(V.p.folds>1||V.p.white<.4)||V.p.stage===2&&near.some(e=>e.shell)))G.quench();
if(i%3===0&&e&&d(e)<.7)for(const s of V.skills)use(s.id);A.tick(x,y)}return (i/50).toFixed(1)+' seconds played'};
A.state=()=>{V=G.view();const p=V.p,o={screen:kind||(inHub()?'ashford':'fight'),level:p.level};if(kind){o.words=menu.innerText.split('\n').map(s=>s.trim()).filter(Boolean).slice(0,60);o.canTap=[...menu.querySelectorAll('button')].filter(b=>b.offsetParent).map(b=>(b.innerText||b.getAttribute('aria-label')||'').replace(/\s+/g,' ').trim()).filter(Boolean).slice(0,60)}
if(!kind||kind==='end')Object.assign(o,{zone:V.zone,phase:V.phase,seconds:r2(V.t),life:Math.round(p.hp)+' of '+Math.round(p.maxHp),lowestLife:Math.round(A.lowest*100)+'%',heat:Math.round(p.heat)+' '+HEAT[p.stage],folds:p.folds,dashReadyIn:r2(Math.max(0,p.dashCd)),at:[r2(p.x),r2(p.y)],room:V.room,roomsCleared:V.cleared.length+' of '+(LV&&LV.rooms?LV.rooms.length:0)});
if(!kind&&!inHub())Object.assign(o,{enemies:V.enemies.filter(e=>!e.sleep).sort((a,b)=>d(a)-d(b)).slice(0,12).map(e=>({type:e.type,away:r2(d(e)),dir:[r2(e.x-p.x),r2(e.y-p.y)],life:Math.round(100*e.hp/(e.maxHp||e.hp))+'%',strikingIn:e.tel>0?r2(e.tel):undefined,shell:e.shell||undefined})),asleep:V.enemies.filter(e=>e.sleep).length,loot:V.loot.length,choiceHere:!!V.near});
if(!kind)o.buttons=buttons().map(b=>b.name||b.icon);return o};
A.hero=()=>{const m=G.menu();return{level:m.level,shards:m.shards,worn:m.worn.map(w=>w.slot+': '+(w.item?w.item.name+' ('+w.item.kind+')':'empty')),bag:m.bag.map(i=>i.id+' | '+i.slot+' | '+i.name+' | '+i.kind),abilities:m.skills.filter(s=>s.on).map(s=>s.id),treePoints:m.tree.points,zones:m.zones.map(z=>z.id+(z.done?' done':z.open?' open':' closed')),favours:m.favours.map(f=>f.title+': '+f.state)}}};
(async()=>{const b=await chromium.launch();let c,p,E=[],log=[];
const begin=async save=>{if(c)await c.close();c=await b.newContext({viewport:{width:800,height:350},hasTouch:true,isMobile:true});p=await c.newPage();E=[];p.on('pageerror',e=>E.push(e.message));p.on('console',m=>{if(m.type()==='error')E.push('console: '+m.text())});
if(save)await p.addInitScript(s=>{if(!localStorage.getItem('emberforge_save_v1'))localStorage.setItem('emberforge_save_v1',s)},save);
await p.goto(PAGE);await p.waitForFunction(()=>typeof G!=='undefined'&&!!document.querySelector('button'),null,{timeout:60000});await p.waitForTimeout(800);await p.evaluate(inside);await p.getByRole('button',{name:save?/Continue|Play/:/Begin/}).first().tap();await p.waitForFunction(()=>!kind&&inHub(),null,{timeout:60000});await p.waitForTimeout(300)};
const state=()=>p.evaluate(()=>AGENT.state()),settle=()=>p.waitForTimeout(350);let n=0;
const DIR={up:[-1,-1],down:[1,1],left:[-1,1],right:[1,-1],upleft:[-1,0],upright:[0,-1],downleft:[0,1],downright:[1,0]};
const way=a=>{if(DIR[a])return DIR[a];const q=(a||'').split(',').map(Number);if(q.length===2&&q.every(isFinite))return q;throw Error('direction: '+Object.keys(DIR).join(' ')+' or x,y as in "dir"')};
const secs=(v,def)=>Math.min(120,Math.max(.02,+v||def));
const DO={
help:async()=>Object.keys(DO).join(' ')+'   (docs/FOR_TESTER.md)',
new:async()=>{await begin();return state()},
hero:async f=>{await begin(fs.readFileSync(f||HERO,'utf8'));return state()},
state,look:async name=>{const f=path.join(SHOTS,String(++n).padStart(3,'0')+(name?'_'+name.replace(/[^\w-]/g,''):'')+'.png');await p.screenshot({path:f});return f},
me:()=>p.evaluate(()=>AGENT.hero()),
go:async z=>{const r=await p.evaluate(z=>{const m=G.menu(),q=z?m.zones.find(q=>q.id===z.toUpperCase()):m.zones.find(q=>q.open&&!q.done)||m.zones[0];if(!q)return 'no such zone: '+m.zones.map(q=>q.id).join(' ');if(!q.open)return q.id+' is closed';AGENT.lowest=1;go(q)},z);if(r)throw Error(r);await p.waitForFunction(()=>!kind&&!inHub(),null,{timeout:60000});return state()},
auto:async s=>{const r=await p.evaluate(s=>AGENT.auto(s),secs(s,10));if(await p.evaluate(()=>AGENT.over()))await p.waitForFunction(()=>kind==='end',null,{timeout:15000}).catch(()=>{});await settle();return{did:r,...await state()}},
walk:async(a,s)=>{await p.evaluate(([x,y,s])=>AGENT.walk(x,y,s),[...way(a),secs(s,.5)]);await settle();return state()},
cast:async(id,s)=>{const r=await p.evaluate(([id,s])=>{const k=V.skills.find(k=>k.id===(id||'CLEAVE').toUpperCase());if(!k)return 'he has: '+V.skills.map(k=>k.id).join(' ');for(let i=0;i<s*50&&!AGENT.over();i++){use(k.id);AGENT.tick(0,0)}},[id,secs(s,.5)]);if(r)throw Error(r);await settle();return state()},
quench:async()=>{await p.evaluate(()=>{G.quench();for(let i=0;i<10;i++)AGENT.tick(0,0)});await settle();return state()},
dash:async a=>{await p.evaluate(([x,y])=>{const q=Math.hypot(x,y)||1;G.dash(x/q,y/q);for(let i=0;i<12;i++)AGENT.tick(0,0)},way(a));await settle();return state()},
take:async()=>{const r=await p.evaluate(()=>{if(!V.near)return 'nothing to choose here';const i=G.lootItem(V.near);G.take(V.near);fresh();return 'took '+(i?i.name:'it')});return r},
wear:async id=>{await p.evaluate(id=>{G.wear(id);fresh()},id);return DO.me()},
menu:async k=>{await p.evaluate(k=>{if(!k||k==='close')close();else open(k)},k);await settle();return state()},
tap:async(...w)=>{const t=w.join(' ');const l=p.getByRole('button',{name:t}).filter({visible:true});if(!await l.count())throw Error('no button says "'+t+'"');await l.first().tap({timeout:4000});await settle();return state()},
press:async(...w)=>{const t=w.join(' '),q=await p.evaluate(t=>{const b=buttons().find(b=>[b.name,b.icon].some(q=>q&&q.toLowerCase()===t.toLowerCase()));return b&&[b.x,b.y]},t);if(!q)throw Error('no round button is called "'+t+'"');await p.touchscreen.tap(...q);await settle();return state()},
touch:async(x,y)=>{await p.touchscreen.tap(+x,+y);await settle();return state()},
live:async s=>{await p.evaluate(()=>{AGENT.live=true});await p.waitForTimeout(1000*Math.min(60,+s||3));await p.evaluate(()=>{AGENT.live=false});return state()},
turn:async()=>{const v=p.viewportSize();await p.setViewportSize({width:v.height,height:v.width});await p.waitForTimeout(700);return state()},
save:async f=>{const s=await p.evaluate(()=>G.save());f=f||path.join(SHOTS,'save.json');fs.writeFileSync(f,s);return f},
errors:async()=>E,log:async()=>log.join('\n'),stop:async()=>{setTimeout(()=>process.exit(0),200);return 'stopped'}};
await begin(fs.readFileSync(HERO,'utf8'));let line=Promise.resolve();
http.createServer((q,r)=>{let t='';q.on('data',x=>t+=x);q.on('end',()=>{line=line.then(async()=>{const out=[];for(const l of t.split('\n').map(l=>l.trim()).filter(Boolean)){const[a,...w]=l.split(/\s+/);const before=E.length;log.push(l);let v;try{if(!Object.hasOwn(DO,a))throw Error('no such command. '+await DO.help());v=await DO[a](...w)}catch(e){v={failed:e.message.split('\n')[0]}}
if(E.length>before)v={PAGE_ERRORS:E.slice(before),result:v};out.push(typeof v==='string'?v:JSON.stringify(v))}r.end((out.join('\n')||await DO.help())+'\n')})})}).listen(PORT,'127.0.0.1',()=>console.log('READY on '+PORT+', pictures in '+SHOTS))})().catch(e=>{console.error('STOPPED '+e.message);process.exit(1)});
