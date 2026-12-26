// Plays all of Act 1 on the rules alone, without drawing. First take the rules out of a built page:
//   node tools/bot-rules.js extract page.html rules.js
// then: node tools/bot-rules.js rules.js <smart|best|white|instant|never> <runs> [DUMB]   (DUMB never dodges)
if(process.argv[2]==='extract'){const fs=require('fs'),h=fs.readFileSync(process.argv[3],'utf8');fs.writeFileSync(process.argv[4],[...h.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/g)].map(m=>m[1]).find(x=>x.includes('ASHFORD_FIELDS')&&x.length>3e5));process.exit()}
const fs=require('fs'),vm=require('vm');const [,,file,Q='smart',N='2',DUMB='']=process.argv;const src=fs.readFileSync(file,'utf8');
const Z=['ASHFORD_FIELDS','OLD_MINE','BURNED_VILLAGE','FORGE_DEPTHS'];
function run(seed){let s=seed*7919+13;const M=Object.create(Math);for(const k of Object.getOwnPropertyNames(Math))M[k]=Math[k];M.random=()=>{s=(s*1103515245+12345)&0x7fffffff;return s/0x7fffffff};
const ctx={Math:M,console,out:null};vm.createContext(ctx);vm.runInContext(src+';this.out=(typeof Rules!=="undefined"?Rules:(typeof game!=="undefined"?game.com.example.web.Game:null));',ctx);let G=ctx.out;if(G&&G.getInstance)G=G.getInstance();if(!G)throw 'no G '+Object.keys(ctx);
G.start(null);let V,LV,last=0,links;const st={ms:0,n:0,max:0,maxAwake:0,msBig:0,nBig:0,over:0,overN:0,inHero:0,dmg:{},moods:{},boss:0};
const dist=(a,b)=>Math.hypot(a.x-b.x,a.y-b.y);
const turn=a=>{while(a>Math.PI)a-=2*Math.PI;while(a<-Math.PI)a+=2*Math.PI;return a};
const inside=(sh,x,y,a,len,w,px,py,m)=>{const dx=px-x,dy=py-y,d=Math.hypot(dx,dy);if(sh==='CIRCLE')return d<=len+m;if(sh==='RING')return d<=len+m&&d>=len-w-m;if(sh==='CONE')return d<=len+m&&(d<.05||Math.abs(turn(Math.atan2(dy,dx)-a))<=w+m/Math.max(.1,d));const al=dx*Math.cos(a)+dy*Math.sin(a);return al>=-.02-m&&al<=len+m&&Math.abs(dy*Math.cos(a)-dx*Math.sin(a))<=w+m};
function way(){const t=V.target;if(!t)return null;if(V.room>=0)last=V.room;if(last===t.room)return t;const back={[t.room]:-1},todo=[t.room];while(todo.length){const a=todo.shift();for(const b of links[a])if(!(b in back)){back[b]=a;todo.push(b)}}const n=back[last];if(n==null||n<0)return t;const r=LV.rooms[n];return{x:(r.x0+r.x1)/2,y:(r.y0+r.y1)/2,room:n}}
const onFloor=(x,y)=>(LV.rooms.some(r=>x>r.x0+.07&&x<r.x1-.07&&y>r.y0+.07&&y<r.y1-.07)||LV.halls.some(r=>x>r.x0&&x<r.x1&&y>r.y0&&y<r.y1))&&!LV.pillars.some(p=>Math.hypot(p.x-x,p.y-y)<p.r+.05);
const res=[];
for(let z=0;z<4;z++){for(const q of G.menu().quests||[])if(!q.taken)G.accept(q.id);G.equipBest();G.zone(Z[z]);V=G.view();LV=G.level();last=0;const hit=(a,b)=>a.x0<b.x1&&b.x0<a.x1&&a.y0<b.y1&&b.y0<a.y1;links=LV.rooms.map(()=>[]);for(const h of LV.halls){const r=LV.rooms.map((q,i)=>hit(h,q)?i:-1).filter(i=>i>=0);for(const a of r)for(const b of r)if(a!==b)links[a].push(b)}
let deaths=0,i=0,t=0,boss=0,stuckT=0,lx=0,ly=0,wig=0,why=[];
for(;i<60000;i++){V=G.view();
if(V.phase==='LEVEL_UP'){const b=G.menu().boons;if(b&&b.length)G.boon(b[0].id);const L=G.view().p.level;const tryS=(a,b)=>{const m=G.menu(),k=m.skills.find(s=>s.id===a),u=k&&k.supports.find(u=>u.id===b);if(k&&u&&k.on&&!u.on)G.support(a,b)};tryS('CLEAVE','KINDLE');if(L>=5){const m=G.menu();if(!m.skills[2].on)G.skill('FLAME_WAVE')}if(L>=6)tryS('CLEAVE','ECHO');continue}
if(V.phase==='VICTORY')break;if(V.phase==='DEFEAT'){deaths++;if(deaths>25)break;why.push(Object.entries(st.last||{}).map(x=>x[0]).join());G.retry();G.equipBest();continue}
if(V.phase!=='PLAYING')throw V.phase;
const p=V.p,aw=V.enemies.filter(e=>!e.sleep),near=aw.slice().sort((a,b)=>dist(a,p)-dist(b,p)),e=near[0];
if(aw.length>st.maxAwake)st.maxAwake=aw.length;if(aw.some(e=>e.type==='BOSS'))boss+=.02;
for(const x of aw)st.moods[x.mood]=(st.moods[x.mood]||0)+1;
if(i%10===0){for(const x of aw)if(!x.run){const d=dist(x,p);st.overN++;if(d<.1)st.inHero++}for(let a=0;a<aw.length;a++)for(let b=a+1;b<aw.length;b++)if(dist(aw[a],aw[b])<.085)st.over++}
const l=V.loot.find(l=>dist(l,p)<1);let g=l||(e&&dist(e,p)<1.6&&(V.room<0||onFloor(e.x,e.y))?e:null),x=0,y=0;const atk=e&&dist(e,p)<.7;
const m0=aw.find(e=>e.type==='MENDER'||e.type==='WARLOCK');if(g===e&&m0&&dist(m0,p)<.9)g=m0;
if(!g){const q=way();if(q){const here=LV.rooms[last],c=V.room>=0?{x:(here.x0+here.x1)/2,y:(here.y0+here.y1)/2}:null,ax=Math.abs(q.x-p.x),ay=Math.abs(q.y-p.y);g=ax<.12||ay<.12||V.room===q.room?q:(c||q);const sl=V.enemies.filter(s=>s.sleep).sort((a,b)=>dist(a,p)-dist(b,p))[0];if(V.room===q.room&&sl)g=sl}}
if(g){x=g.x-p.x;y=g.y-p.y;const q=Math.hypot(x,y)||1;if(g===e&&q<.24)x=y=0;else{x/=q;y/=q}}
// stuck on a pillar: slide
if(Math.hypot(p.x-lx,p.y-ly)<.003&&Math.hypot(x,y)>.5)stuckT++;else stuckT=Math.max(0,stuckT-1);lx=p.x;ly=p.y;if(stuckT>15){wig=25;stuckT=0}if(wig-->0){[x,y]=[-y,x]}
if(!DUMB){const th=[];for(const k of aw)if(k.telShape&&(k.tel>0?k.tel<k.telMax-.2:true))th.push([k.telShape,k.telX,k.telY,k.telA,k.telLen,k.telW,k.type]);for(const h of V.hazards)if(h.armed||h.k>.2)th.push([h.shape,h.x,h.y,h.a,h.shape==='LANE'?h.len:h.r,h.w,h.kind]);for(const k of V.links)if(k.armed)th.push(['LANE',k.x1,k.y1,Math.atan2(k.y2-k.y1,k.x2-k.x1),Math.hypot(k.x2-k.x1,k.y2-k.y1),.045,'CHAIN']);for(const s of V.shots)if(!s.mine&&dist(s,p)<.8)th.push(['LANE',s.x,s.y,Math.atan2(s.vy,s.vx),.8,.13,'SHOT']);
const risk=(X,Y,m=.03)=>th.reduce((n,h)=>n+(inside(...h.slice(0,6),X,Y,m)?1:0),0);const r0=risk(p.x,p.y);
if(r0||risk(p.x+x*.1,p.y+y*.1)){let best=[1e9,0,0];for(let k=0;k<=16;k++){const a=k*Math.PI/8,c=k<16?Math.cos(a):0,s=k<16?Math.sin(a):0;let v=0;for(const d of[.08,.16,.26])v+=(risk(p.x+c*d,p.y+s*d)*3+(onFloor(p.x+c*d,p.y+s*d)?0:2))*(d>.2?1.2:1);v+=.4*(1-(c*x+s*y));if(v<best[0])best=[v,c,s]}
x=best[1];y=best[2];if(r0&&p.dashCd<=0&&(x||y)&&(risk(p.x+x*.12,p.y+y*.12)||aw.some(k=>k.type==='BOSS'&&k.tel>0&&k.tel<.35)))G.dash(x,y)}}
{const n=aw.filter(e=>dist(e,p)<p.quenchR+.03),danger=aw.some(e=>e.tel>0&&dist(e,p)<.4),sh=p.stage===2&&n.some(e=>e.shell);if(p.stage&&n.length&&(Q==='instant'||Q==='white'&&(p.stage===3||sh)||Q==='best'&&(sh||p.stage===3&&(n.length>=4||!n.some(e=>e.rank==='ELITE'||e.type==='BOSS')||p.folds>=4||p.folds>1&&danger||p.white>.8))||Q==='smart'&&(sh||p.stage===3&&(p.folds>=4||p.folds>1&&danger||p.white>.8||n.length>4&&p.folds>1))))G.quench()}
if(i%3===0&&atk)for(const s of V.skills)G.cast(s.id);
if(t>170&&t<173&&(i%15===0)){console.log('STALL',JSON.stringify([p.x.toFixed(2),p.y.toFixed(2),V.room,x.toFixed(1),y.toFixed(1),wig,g&&[g.x.toFixed(2),g.y.toFixed(2),g.type]]),JSON.stringify(near.slice(0,3).map(e=>[e.type,e.x.toFixed(2),e.y.toFixed(2),e.mood,e.cd.toFixed(1)])),'pil',JSON.stringify(LV.pillars.filter(q=>dist(q,p)<1).map(q=>[q.x.toFixed(2),q.y.toFixed(2)])))}if(t>404)break;const a=process.hrtime.bigint();G.step(.02,x*.95,y*.95);const ms=Number(process.hrtime.bigint()-a)/1e6;st.ms+=ms;st.n++;st.max=Math.max(st.max,ms);if(aw.length>=20){st.msBig+=ms;st.nBig++}t+=.02}
if(DUMB!=='x'){const mv=G.menu();for(const q of mv.quests||[])if(q.ready)G.handIn(q.id)}
G.save&&0;res.push({z:Z[z].slice(0,6),t:Math.round(G.view().t),phase:V.phase,deaths,boss:+boss.toFixed(0),lvl:V.p.level,wave:V.wave+'/'+V.waves});if(V.phase!=='VICTORY'){console.log(JSON.stringify({p:V.p.x+','+V.p.y,room:V.room,target:V.target,aw:V.enemies.slice(0,3)}));break}
{for(const q of G.menu().quests||[])if(q.ready)G.handIn(q.id)}G.rest();for(const q of G.menu().quests||[])if(q.ready)G.handIn(q.id)}
return{res,st}}
const tot=[];for(let k=1;k<=+N;k++){const{res,st}=run(k);console.log(Q+DUMB,k,res.map(r=>`${r.z} ${r.t}s d${r.deaths} L${r.lvl}${r.boss?' boss'+r.boss:''}${r.phase!=='VICTORY'?' '+r.phase+r.wave:''}`).join(' | '),'total',res.reduce((a,r)=>a+r.t,0),'deaths',res.reduce((a,r)=>a+r.deaths,0),`ms ${(st.ms/st.n).toFixed(3)} max ${st.max.toFixed(1)} awake${st.maxAwake} big ${(st.msBig/st.nBig).toFixed(3)} overlap/enemy ${(st.over/st.overN).toFixed(3)} inHero ${(st.inHero/st.overN).toFixed(3)}`);tot.push(res.reduce((a,r)=>a+r.t,0));if(k==1)console.log(JSON.stringify(st.moods))}
console.log(Q+DUMB,'MEAN',(tot.reduce((a,b)=>a+b)/tot.length).toFixed(0));
