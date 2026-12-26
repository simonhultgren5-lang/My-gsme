// The map: the small round one on the fight screen, and the big one behind a tap. Both are drawn by the same hand, so they never disagree.
/** What he knows: rooms he has stood in, the rooms next to them as dark shapes, and always the way to the goal. */
function known(){way();const near=new Set(LV.seen);if(LV.links)for(const i of LV.seen)for(const j of LV.links[i])near.add(j);if(V.target)near.add(V.target.room);return near}
const FIGHTS=r=>r.kind==='FIGHT'||r.kind==='FINAL';
const inRoom=(r,q)=>q.x>r.x0&&q.x<r.x1&&q.y>r.y0&&q.y<r.y1;
/** Draws the zone on c. at(x,y) turns a place in the zone into a place on the picture, z is the size of the signs. */
function drawChart(c,at,z,big){const near=known(),shape=(r,fill,edge,w)=>{const q=[at(r.x0,r.y0),at(r.x1,r.y0),at(r.x1,r.y1),at(r.x0,r.y1)];c.beginPath();q.forEach((p,i)=>i?c.lineTo(...p):c.moveTo(...p));c.closePath();if(fill){c.fillStyle=fill;c.fill()}if(edge){c.strokeStyle=edge;c.lineWidth=w||1;c.stroke()}};
const dot=(q,r,fill,edge)=>{const p=at(q.x,q.y);c.beginPath();c.arc(p[0],p[1],r*z,0,TAU);c.fillStyle=fill;c.fill();if(edge){c.strokeStyle=edge;c.lineWidth=1;c.stroke()}};
const gem=(q,r,fill)=>{const p=at(q.x,q.y),k=r*z;c.beginPath();c.moveTo(p[0],p[1]-k);c.lineTo(p[0]+k*.8,p[1]);c.lineTo(p[0],p[1]+k);c.lineTo(p[0]-k*.8,p[1]);c.closePath();c.fillStyle='#0a0705';c.lineWidth=2;c.strokeStyle='#0a0705';c.stroke();c.fillStyle=fill;c.fill()};
const touch=(a,b)=>a.x0<b.x1&&b.x0<a.x1&&a.y0<b.y1&&b.y0<a.y1;
for(const h of LV.halls)if([...LV.seen].some(i=>touch(h,LV.rooms[i])))shape(h,'#5d5140');
for(const[i,r]of LV.rooms.entries()){if(!near.has(i))continue;const been=LV.seen.has(i),clean=V.cleared.includes(i),goal=V.target&&V.target.room===i;
shape(r,been?(i===V.room?'#c8b084':clean?'#6d6350':r.kind==='TREASURE'?'#7d6430':'#8d7c5c'):'#241d17',goal?'#ffb45c':been?'#1a130d':'#6a5a44',goal?Math.max(1.5,z*1.1):1);
if(r.kind==='FINAL'&&!clean){const p=at((r.x0+r.x1)/2,(r.y0+r.y1)/2),k=z*3.4;/* the one who waits at the end */c.fillStyle='#ff8a3c';c.beginPath();c.arc(p[0],p[1]-k*.2,k,0,TAU);c.fill();c.fillRect(p[0]-k*.55,p[1]+k*.5,k*1.1,k*.7);c.fillStyle='#1a0d06';for(const s of[-1,1]){c.beginPath();c.arc(p[0]+s*k*.38,p[1]-k*.1,k*.27,0,TAU);c.fill()}}}
for(const q of V.chests||[])if(!q.open&&LV.rooms.some((r,i)=>LV.seen.has(i)&&inRoom(r,q)))gem(q,2.7,'#ffd257');
for(const q of V.loot||[])if(q.beam)gem(q,2.5,'#c99cff');
for(const q of V.wheels||[])if(LV.seen.has(q.room)&&!(q.turned>=1))dot(q,1.7,'#7fd0f0','#0a0705');
for(const e of V.enemies)if(!e.sleep&&e.type!=='BOSS')dot(e,e.lead||e.rank==='ELITE'?2:1.25,'#ff5a3c');
const b=V.enemies.find(e=>e.type==='BOSS'&&!e.sleep);if(b)dot(b,3,'#ff5a3c','#fff')}
/** Himself: an arrow the way he looks, with a dark edge so it is seen on every floor. */
function chartMe(c,x,y,k){const a=Math.atan2((V.p.fx+V.p.fy)*K,V.p.fx-V.p.fy);c.save();c.translate(x,y);c.rotate(a);c.beginPath();c.moveTo(k*1.5,0);c.lineTo(-k,-k);c.lineTo(-k*.45,0);c.lineTo(-k,k);c.closePath();c.lineJoin='round';c.lineWidth=k*.7;c.strokeStyle='#120c08';c.stroke();c.fillStyle='#fff';c.fill();c.restore()}
const chartSpot=()=>({x:sw-(WD?44:54),y:TOP+(WD?28:42),r:WD?27:40});
function miniMap(){const{x:cx,y:cy}=chartSpot(),q=WD?.76:1,R=42*q,k=(inHub()?11:8.2)*q,ox=(V.p.x-V.p.y)*k,oy=(V.p.x+V.p.y)*k*K,at=(x,y)=>[cx+(x-y)*k-ox,cy+(x+y)*k*K-oy];
g.save();g.translate(cx,cy);g.scale(q,q);g.translate(-cx,-cy);g.beginPath();g.arc(cx,cy,46,0,TAU);g.fillStyle='#070506d8';g.fill();HUD.plate(cx,cy,49);g.restore();
g.save();g.beginPath();g.arc(cx,cy,R,0,TAU);g.clip();if(inHub()){for(const r of LV.rooms){const p=[at(r.x0,r.y0),at(r.x1,r.y0),at(r.x1,r.y1),at(r.x0,r.y1)];poly('#7d6f56',...p.flat())}
for(const f of FOLK)if(!f.dog&&f.at!==false){const[x,y]=at(f.x,f.y),w=wants(f);if(w)ell(x,y,2.6,2.6,'#ffb347');else ell(x,y,1.6,1.6,'#2a211a')}}else drawChart(g,at,q,false);chartMe(g,cx,cy,4.2*q);g.restore();
// on the rim: where to go, when it lies outside
if(!inHub()){const t=way();if(t){const[x,y]=at(t.x,t.y),d=Math.hypot(x-cx,y-cy);if(d>R-4){const a=Math.atan2(y-cy,x-cx);g.save();g.translate(cx+Math.cos(a)*(R-3),cy+Math.sin(a)*(R-3));g.rotate(a);poly('#ffb45c',5,0,-4,-5,-4,5);g.restore()}}}}
/** The big one. The fight stands still while he reads it. */
function mapScreen(m){const z=m.zones.find(q=>q.id===V.zone)||{title:ZONES[V.zone],goal:V.goal},all=LV.rooms.filter(FIGHTS).length,done=LV.rooms.filter((r,i)=>FIGHTS(r)&&V.cleared.includes(i)).length,shut=(V.chests||[]).filter(q=>!q.open&&LV.rooms.some((r,i)=>LV.seen.has(i)&&inRoom(r,q))).length;
const cv2=h('canvas',{cls:'chart',role:'img','aria-label':'Map of '+z.title});requestAnimationFrame(()=>chartBig(cv2));
const sign=(c,t,sq)=>h('p',{},h('i',{cls:sq?'sq':'',style:'background:'+c}),t),asks=(V.favours||[]).map(f=>h('p',{},h('b',{},f.title),` ${f.n} of ${f.need}`));
return h('div',{cls:'wd wmap'},cv2,h('aside',{cls:'wside'},h('div',{cls:'wscroll keep'},h('h1',{},z.title),h('p',{},V.firing?`Step ${V.firing} of the great forge. `:'',V.goal||z.goal),h('p',{cls:'big'},h('b',{},`${done} of ${all}`),' rooms cleared'),shut?h('p',{},`${shut} ${shut===1?'chest':'chests'} left unopened`):null,asks,
h('div',{cls:'signs'},sign('#ffb45c','The way on'),sign('#ff5a3c','Enemy'),sign('#ffd257','Chest',1),sign('#c99cff','A find',1),(V.wheels||[]).length?sign('#7fd0f0','Water wheel'):null,sign('#241d17','Not been there'))),h('div',{cls:'wacts'},h('button',{cls:'main grow',on:close},'Back to the fight'))))}
function chartBig(e){if(!e.isConnected)return;const d=Math.min(2,devicePixelRatio||1),w=e.clientWidth,ht=e.clientHeight,c=e.getContext('2d');e.width=w*d;e.height=ht*d;c.scale(d,d);const near=known(),b=[1e9,1e9,-1e9,-1e9];
for(const i of near){const r=LV.rooms[i];for(const[x,y]of[[r.x0,r.y0],[r.x1,r.y0],[r.x1,r.y1],[r.x0,r.y1]]){const X=x-y,Y=(x+y)*K;b[0]=Math.min(b[0],X);b[1]=Math.min(b[1],Y);b[2]=Math.max(b[2],X);b[3]=Math.max(b[3],Y)}}
const k=Math.min(46,(w-44)/(b[2]-b[0]),(ht-44)/(b[3]-b[1])),ox=w/2-(b[0]+b[2])/2*k,oy=ht/2-(b[1]+b[3])/2*k,at=(x,y)=>[ox+(x-y)*k,oy+(x+y)*k*K],z=Math.max(1.25,Math.min(2.6,k/11));drawChart(c,at,z,true);const[x,y]=at(V.p.x,V.p.y);
c.beginPath();c.arc(x,y,z*8,0,TAU);c.strokeStyle='#ffffffb0';c.lineWidth=1.5;c.stroke();chartMe(c,x,y,z*3.6)}
// ---------- the road, sideways: every place on one page, and the chosen one beside it ----------
let stopOn=null;const ROMAN=['','I','II','III','IV'];
function wideRoad(m){const next=m.zones.find(q=>q.open&&!q.done),acts=[3,2,1].filter(n=>m.zones.some(q=>q.act===n&&q.open)),forge=m.firing.open,F={id:'FORGE',open:true,title:'The great forge',forge:1},on=(stopOn==='FORGE'&&forge?F:m.zones.find(q=>q.id===stopOn&&q.open))||next||(forge?F:m.zones[0]);
const art=q=>`background-image:url(${q.forge?ICON.scene_hilda:ICON['scene_'+q.id.toLowerCase()]})`,asked=q=>(m.favours||[]).filter(f=>f.zoneId===q.id&&(f.state==='TAKEN'));
const stop=q=>h('button',{cls:'stop'+(q===on||q.id===on.id?' on':'')+(q===next?' next':'')+(q.done?' done':''),off:!q.open,'aria-label':q.title+(q.done?', cleared':q.open?'':', closed'),on:()=>{stopOn=q.id;render()}},h('span',{cls:'stopface '+q.id,style:art(q)},q.done?h('i',{},'✓'):!q.open?pic('lock'):null,asked(q).length?h('u',{},'!'):null),h('b',{},q.open?q.title.replace(/^The /,''):'?'));
const names={1:'Act I: Ashford',2:'Act II: The Salt Stair',3:'Act III: The Hanging Furnace'};
return h('div',{cls:'wd wroad'},h('section',{cls:'wstops wscroll keep'},h('header',{},h('h1',{},'The road'),h('button',{cls:'wtext',on:leave},'Back')),acts.map(n=>[h('h3',{},names[n]),h('div',{cls:'line',style:'--n:'+(m.zones.filter(q=>q.act===n).length+(n===1&&forge?1:0))},m.zones.filter(q=>q.act===n).map(stop),n===1&&forge?stop(F):null)])),
h('aside',{cls:'wplace '+on.id,style:art(on)},h('div',{},h('h1',{},on.title),h('small',{},on.forge?`Step ${Math.min(m.firing.steps,m.firing.done+1)} of ${m.firing.steps}`:on.done?`Cleared. Level ${on.from} to ${on.to}`:`Level ${on.from} to ${on.to}`),h('p',{},on.forge?forgeWords(m.firing):on.goal),asked(on).map(f=>h('p',{cls:'ask'},h('b',{},f.title+'. '),f.goal)),
h('div',{cls:'wacts'},h('button',{cls:'main grow',on:()=>{const q=on;stopOn=null;q.forge?open('forge'):go(q)}},on.forge?'See the cards':on.done?'Fight here again':'Travel')))))}
// ---------- the vault, sideways: small boxes, so a whole shelf is seen ----------
function wideVault(m,acts){const V0=m.vault[shelfOn]||[],full=V0.length>=m.shelfMax,done=n=>{sfx(n);picked=null;save();render()},cell=i=>h('div',{cls:'wcell','data-thing':i.id,role:'button','aria-label':i.name},wideBox(i,i.id===picked)),hole=n=>Array.from({length:Math.max(0,n)},()=>h('div',{cls:'wi hole'}));
return h('div',{cls:'wd wvault'},h('nav',{cls:'wtabs'},m.vault.map((l,n)=>h('button',{cls:n===shelfOn?'on':'','data-shelf':n,'aria-label':'Shelf '+ROMAN[n+1],on:()=>toShelf(n)},ROMAN[n+1],h('small',{},l.length)))),
h('section',{cls:'wbag','data-side':'vault'},h('header',{},h('h1',{},'Vault'),h('small',{},V0.length+'/'+m.shelfMax),h('button',{cls:'wtext',off:!V0.length,on:()=>{G.sortShelf(shelfOn);done('LOOT_COMMON')}},'Sort')),h('div',{cls:'wgrid wscroll keep'},V0.map(cell),hole(m.shelfMax-V0.length))),
h('section',{cls:'wbag','data-side':'bag'},h('header',{},h('h1',{},'Bag'),h('small',{},m.bag.length+'/'+m.bagMax),h('button',{cls:'wtext',off:!m.bag.length||full,on:()=>{G.storeAll(shelfOn);done('FORGE')}},'Store all'),h('button',{cls:'wx','aria-label':'Close',on:leave},'×')),h('div',{cls:'wgrid wscroll keep'},m.bag.map(cell),hole(Math.max(30,m.bag.length+6)-m.bag.length))))}
