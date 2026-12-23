const {chromium}=require('playwright');
(async()=>{const b=await chromium.launch();const c=await b.newContext({viewport:{width:390,height:780},hasTouch:true});const p=await c.newPage();const errs=[];p.on('pageerror',e=>errs.push(e.stack.slice(0,500)));
await p.goto('file:///home/claude/web/index.html');await p.waitForTimeout(500);
let n=0;const snap=async()=>{n++;await p.screenshot({path:'a'+n+'.png'})};const tap=async(t,i=0)=>{const l=p.getByRole('button',{name:t});await l.nth(i).tap();await p.waitForTimeout(60)};
await snap();
const fight=(stop)=>p.evaluate((stop)=>{let shot=null;for(let i=0;i<25000;i++){V=G.view();if(stop&&eval(stop)){for(let q=0;q<14;q++)draw();return ['stop',V.wave]}
if(V.phase==='LEVEL_UP'){G.boon(G.menu().boons[0].id);const L=G.view().p.level;const tryS=(a,b)=>{const m=G.menu(),k=m.skills.find(s=>s.id===a),u=k.supports.find(u=>u.id===b);if(k.on&&!u.on)G.support(a,b)};tryS('CLEAVE','KINDLE');if(L>=5){const m=G.menu();if(!m.skills[2].on)G.skill('FLAME_WAVE')}if(L>=6)tryS('CLEAVE','ECHO');continue}
if(V.phase!=='PLAYING')return [V.phase,V.wave,Math.round(V.t),V.p.level];
const d=(a)=>Math.hypot(a.x-V.p.x,a.y-V.p.y),aw=V.enemies.filter(e=>!e.sleep),e=aw.sort((a,b)=>d(a)-d(b))[0],l=V.loot.find(l=>d(l)<1);let t=l||(e&&d(e)<1.6?e:null),x=0,y=0,atk=!!e&&d(e)<.7;
if(!t){const q=way();if(q){const here=LV.rooms[V.room>=0?V.room:0],c=V.room>=0?{x:(here.x0+here.x1)/2,y:(here.y0+here.y1)/2}:null,ax=Math.abs(q.x-V.p.x),ay=Math.abs(q.y-V.p.y);const sl=V.enemies.find(s=>s.sleep&&s.room===undefined&&d(s)<1.2);t=ax<.12||ay<.12||V.room===q.room?q:(c||q);if(V.room===q.room&&sl)t=sl}}
if(t){x=t.x-V.p.x;y=t.y-V.p.y;const q=Math.hypot(x,y)||1;if(t===e&&q<.2)x=y=0;else{x/=q;y/=q}}
const k=aw.find(e=>e.tel>0&&e.tel<e.telMax-(window.SLOW||.2)&&d(e)<e.telR+.03);if(k&&!window.DUMB){x=(V.p.x-k.x)||.1;y=(V.p.y-k.y)||.1;const q=Math.hypot(x,y);x/=q;y/=q;if(k.type==='BOSS')G.dash(x,y)}
{const m=window.Q||'smart',p=V.p,near=aw.filter(e=>d(e)<p.quenchR+.03);if(p.stage&&near.length&&(m==='instant'||m==='smart'&&(p.stage===3||p.stage===2&&near.some(e=>e.shell))))G.quench()}moveLen=Math.hypot(x,y);mx=x*.78;my=y*.78;if(i%3===0&&atk)for(const s of V.skills)use(s.id);T+=.02;G.step(.02,mx,my);if(i%4===0)draw()}return ['never',V.wave,JSON.stringify([V.p.x,V.p.y,V.room,V.target,V.enemies.filter(e=>!e.sleep).length])]},stop);
const zones=['ASHFORD_FIELDS','OLD_MINE','BURNED_VILLAGE','FORGE_DEPTHS'];
for(let z=0;z<4;z++){while(await p.getByRole('button',{name:'Accept'}).count())await tap('Accept');
 await p.evaluate(()=>{G.equipBest()});const go=p.locator('button.main',{hasText:'Go'});await go.first().tap();await p.waitForTimeout(700);
 await fight(z===3?'V.enemies.some(e=>e.type==="BOSS"&&e.tel>0&&e.tel<.5)||V.p.hp<=0':'V.wave===3&&V.enemies.filter(e=>!e.sleep).length>2&&V.enemies.some(e=>e.tel>0)');await snap();
 let deaths=0,total=0;for(;;){const r=await fight();total+=r[2]||0;if(r[0]==='VICTORY'){console.log(zones[z],'cleared, deaths',deaths,'seconds',total,'level',r[3]);break}if(r[0]!=='DEFEAT'||deaths>15){console.log(zones[z],r,deaths);break}deaths++;await p.evaluate(()=>{G.retry();G.equipBest();fresh()})}
 await p.waitForTimeout(1100);if(z===0||z===3)await snap();await tap('To the village');if(z===0)await snap();if(await p.getByRole('button',{name:'Hand in'}).count())await tap('Hand in');
 if(z===1){await snap();await tap('Merchant');await snap();const buy=p.getByRole('button',{name:/^Buy/});for(let i=0;i<4;i++)if(await buy.nth(i).isEnabled()){await buy.nth(i).tap();break}await p.waitForTimeout(80);await tap('Back');await tap('Smith');const t=p.getByRole('button',{name:/^Temper/});if(await t.count()&&await t.first().isEnabled())await t.first().tap();await p.waitForTimeout(80);await snap();await tap('Back')}}
await p.waitForTimeout(150);await snap();require("fs").writeFileSync("mid.json",await p.evaluate(()=>G.save()));console.log(await p.evaluate(()=>JSON.stringify(JSON.parse(G.save()).act1)));await p.reload();await p.waitForTimeout(400);console.log(await p.evaluate(()=>[G.view().p.level,G.menu().actDone,kind].join()));
console.log(errs);await b.close()})();
