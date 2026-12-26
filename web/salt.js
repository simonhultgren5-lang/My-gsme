/* The Salt Stair: rain, rings in the water, still water that mirrors, the rope of the Tugmussel, rays under the surface,
   hot pools and salt that breaks. Everything here only draws and listens. Rain, rings and shards follow Gemini's sketch (docs/from_gemini/salt_effects.html). */
const SALT=(()=>{const ZONE={WHITE_FORD:{mirror:.15,rain:1},MIRROR_PANS:{mirror:.36,rain:0},ROPE_MILE:{mirror:0,rain:1},EMPTY_SLUICE:{mirror:0,rain:1},/* no salt here, but lumps that hide something all the same: clay moulds */BELL_FOUNDRY:{mirror:0,rain:0,dry:1},CHAIN_WALK:{mirror:0,rain:0,dry:1},BLACK_BELFRY:{mirror:0,rain:0,dry:1}};
const rings=[],shards=[],drops=[],clouds=[];let told={},lump={},bath={},key='',pulled=0,held=-9;
const here=()=>V&&ZONE[V.zone],lumps=()=>!!here(),dry=()=>!!(here()&&here().dry),wet=()=>lumps()&&!dry();
for(let i=0;i<60;i++)drops.push([Math.random(),Math.random(),.8+Math.random()*.5]);
const ring=(x,y,r=.16,a=.7)=>{if(r>.061&&here()&&!here().mirror&&!V.deep)return;rings.push({x,y,r,a,t:0,L:.45+r*1.4});if(rings.length>48)rings.shift()};
/** A crust that breaks: white pieces fly and lie still. */
function shatter(x,y,n=12,w=1){for(let i=0;i<n;i++){const a=R(0,TAU),v=R(.25,.8)*w;shards.push({x,y,z:R(14,40),vx:Math.cos(a)*v,vy:Math.sin(a)*v,vz:R(60,190),a:R(0,6),w:R(-9,9),s:R(3,7),t:0})}while(shards.length>90)shards.shift()}
/** Water thrown up. */
function splash(x,y,n=14,w=1){ring(x,y,.30*w,.95);ring(x,y,.18*w,.8);for(let i=0;i<n;i++){const a=R(0,TAU),v=R(.15,.7)*w;FX.put({x,y,z:4,vx:Math.cos(a)*v,vy:Math.sin(a)*v,vz:R(90,230)*w,grav:430,L:R(.45,.8),s:R(2.5,5),streak:1,c:'blue',k:.8})}}
/** A hot pool goes up: white all over, and it is over in a second. */
function boom(q){for(let i=0;i<40;i++){const a=R(0,TAU),r=.5*Math.sqrt(Math.random());clouds.push({x:q.x+Math.cos(a)*r*.6,y:q.y+Math.sin(a)*r*.6,vx:Math.cos(a)*r*1.1,vy:Math.sin(a)*r*1.1,z:R(0,12),v:R(20,130)*(1.2-r),s:R(20,40),t:-R(0,.10),L:R(.7,1.35)})}while(clouds.length>130)clouds.shift();FX.put({x:q.x,y:q.y,z:20,s:S*.55,L:.22,c:'white',grow:1.6,k:.5});splash(q.x,q.y,20,1.5);ring(q.x,q.y,.62,1);VOICES.say('steam_burst',1.1,.12)}
/** What the player has already done. A hint is given until he has. */
const learn=(()=>{let k={};try{k=JSON.parse(localStorage.getItem('emberforge_hints')||'{}')||{}}catch{}return{n:w=>k[w]||0,did(w){k[w]=(k[w]||0)+1;try{localStorage.setItem('emberforge_hints',JSON.stringify(k))}catch{}}}})();
/** The quench would reach the middle of this pool now, and set it off. */
const ripe=q=>{const p=V.p;return p.stage>0&&!q.dry&&p.quenchX!==undefined&&Math.hypot(q.x-p.quenchX,q.y-p.quenchY)<=p.quenchR};
function tip(){if(!lumps()||V.phase!=='PLAYING')return null;{const t=MIRE.tip()||FLOOD.tip()||MOTHER.tip()||FOUNDRY.tip();if(t)return t}const p=V.p,near=(q,d)=>Math.hypot(q.x-p.x,q.y-p.y)<d;if(p.pull&&learn.n('rope')<4)return'Dash or Quench snaps the rope';
if(learn.n('bath')<2&&(V.baths||[]).some(ripe)&&V.enemies.some(e=>!e.sleep&&near(e,.9)))return'Quench now: the pool goes up in steam';
if(learn.n('ray')<2&&V.enemies.some(e=>e.under&&!e.sleep&&near(e,.6)))return p.stage>0?'Quench throws it up out of the water':'No blade reaches it down there. Step out of its circle';
if(learn.n('crust')<2&&(V.crusts||[]).some(c=>!c.gone&&near(c,.36))&&!V.enemies.some(e=>!e.sleep&&near(e,.9)))return dry()?'Strike the mould. Something was cast in it':'Strike the salt. Something is inside';return null}
function watch(){if(!lumps())return;const p=V.p;if(V.zone+runNo!==key){key=V.zone+runNo;told={};lump={};bath={}}
for(const e of V.enemies){const o=told[e.id];if(!o){told[e.id]={x:e.x,y:e.y,shell:e.shell,under:e.under,a:R(0,TAU)};continue}if(o.shell&&!e.shell)shatter(e.x,e.y,20,1.2);
if(o.under&&!e.under){splash(e.x,e.y,16,e.size||1);VOICES.say('ray_rise',.9,.08);if(e.stun>0)learn.did('ray')}else if(!o.under&&e.under)splash(e.x,e.y,7,.6);
const dx=e.x-o.x,dy=e.y-o.y,d=Math.hypot(dx,dy);if(e.under){if(d>.004){const a=Math.atan2(dy,dx);let q=a-o.a;q-=Math.round(q/TAU)*TAU;o.a+=q*(1-Math.exp(-7*DT));o.x=e.x;o.y=e.y}if(!e.sleep&&Math.random()<DT*(e.tel>0?7:1.6))ring(e.x,e.y,.13,.5)}
else if(!e.sleep&&d>.10){if(here().mirror)ring(e.x,e.y,.09*(e.type==='IMP'?.8:1.3),.4);o.x=e.x;o.y=e.y}o.shell=e.shell;o.under=e.under}
for(const c of V.crusts||[]){const o=lump[c.id]=lump[c.id]||{n:c.n,gone:c.gone,hit:-9};if(c.n>o.n){o.hit=T;shatter(c.x,c.y,c.gone?26:6,c.gone?1.25:.7);c.gone?(VOICES.say(dry()?'mould_break':'boar_salt_break',1,.05),learn.did('crust')):VOICES.say(dry()?'mould_crack':'step_salt_'+(1+(Math.random()*3|0)),1,.05)}o.n=c.n;o.gone=c.gone}
for(const q of V.baths||[]){const o=bath[q.id]=bath[q.id]||{dry:q.dry};if(q.dry>o.dry+.3){boom(q);learn.did('bath')}o.dry=q.dry;if(!q.dry&&Math.random()<DT*2.2&&steam.length<60){const a=R(0,TAU),r=q.r*Math.sqrt(Math.random())*.8;steam.push({x:q.x+Math.cos(a)*r,y:q.y+Math.sin(a)*r,z:2,v:R(12,24),s:R(8,14),t:0,L:R(1.2,2.2),a:.3})}}
if(p.pull&&!pulled){shatter(p.x,p.y,5,.6);ring(p.x,p.y,.3,.9);learn.did('rope')}if(p.pull)held=T;if(p.pull&&Math.random()<DT*26)ring(p.x,p.y,.13,.7);pulled=!!p.pull;
if(!dry()&&Math.random()<DT*(here().rain?22:2.5))ring((camX+R(0,sw)-sw/2)/S/2+(camY+R(0,sh)-sh*MID)/S/K/2,(camY+R(0,sh)-sh*MID)/S/K/2-(camX+R(0,sw)-sw/2)/S/2,R(.03,.06),.45)}
// --- the mirror: every figure is noted when it is drawn, and hangs upside down under its own feet in the next picture ---
let now=[],me=[],cam=[0,0],mute=0;const log=[];let odd=0,next=30;
const seen=(c,Y,hero)=>{if(mute||now.length>120||!wet()||!here().mirror)return;(hero?me:now).push(c,Y)};
function mirror(){const z=here();if(!z){now.length=me.length=log.length=0;return}const was=now,mine=me,at=cam;now=[];me=[];cam=[camX,camY];
g.save();g.beginPath();for(const r of LV.rooms.concat(LV.halls))if(onScreen(r)){g.moveTo(sx(r.x0,r.y0),sy(r.x0,r.y0));g.lineTo(sx(r.x1,r.y0),sy(r.x1,r.y0));g.lineTo(sx(r.x1,r.y1),sy(r.x1,r.y1));g.lineTo(sx(r.x0,r.y1),sy(r.x0,r.y1));g.closePath()}g.clip();
const hang=(L,c0,k)=>{const dx=c0[0]-camX,dy=c0[1]-camY;g.globalAlpha=k;for(let i=0;i<L.length;i+=2){g.setTransform(dpr,0,0,-dpr,dx*dpr,(2*L[i+1]+dy)*dpr);g.drawImage(...L[i])}};hang(was,at,z.mirror);
// in the pans his own reflection is now and then a little late
if(V.zone==='MIRROR_PANS'&&V.phase==='PLAYING'){log.push({t:T,at,L:mine});while(log.length&&T-log[0].t>.7)log.shift();next-=DT;if(next<0&&!V.enemies.some(e=>!e.sleep&&Math.hypot(e.x-V.p.x,e.y-V.p.y)<1.1)){next=R(28,50);odd=2.4}odd=Math.max(0,odd-DT)}
const late=odd>0?log.find(q=>T-q.t<.55*Math.min(1,odd*1.6)):null;if(late)hang(late.L,late.at,z.mirror*1.1);else hang(mine,at,z.mirror*1.1);g.restore();g.setTransform(dpr,0,0,dpr,0,0)}
/** Rays under the surface: a dark shape that looks like the reflection of a bird. */
function depths(){const s=fetchSheet('ray');if(!s||!s.img)return;if(!s.deep){s.deep=s.paint('#04202b',.9);s.rim=s.paint('#dff6fb',1)}mute=1;for(const e of V.enemies){if(!e.under)continue;const o=told[e.id]||{a:0},X=sx(e.x,e.y),Y=sy(e.x,e.y),k=e.tel>0?1-e.tel/e.telMax:0,z=(e.size||1)*SALTFIG.UNDERWING[1]*(1+.12*k),dir=dirOf(Math.cos(o.a)-Math.sin(o.a),Math.cos(o.a)+Math.sin(o.a));
const f=T*(.55+k*.8)+e.id*.37,x=X+Math.sin(T*1.7+e.id)*1.5*Z,how={loop:1,size:z,img:s.rim};g.globalAlpha=.20;for(const[a,b]of[[-2,-1.4],[2.2,1.6]])figure('ray','run',dir,f,x+a*Z,Y+23*Z*z+b*Z,how);g.globalAlpha=.72+.25*k;figure('ray','run',dir,f,x,Y+23*Z*z,{...how,img:s.deep});g.globalAlpha=.16;figure('ray','run',dir,f,x,Y+23*Z*z,{loop:1,size:z})}g.globalAlpha=1;mute=0}
/** On the floor, under everybody: pools, what is left of broken salt, reflections, rays and rings. */
function floor(){if(!lumps()){rings.length=0;now.length=me.length=log.length=0;return}if(!here().mirror)now.length=me.length=log.length=0;if(WORLD.ready()){for(const q of V.baths||[]){const k=q.r/.176;if(q.dry)WORLD.shot('bath1',q.x,q.y,k);g.globalAlpha=q.dry?Math.pow(1-q.dry,2):1;if(g.globalAlpha>.02)WORLD.shot('bath0',q.x,q.y,k);g.globalAlpha=1;if(ripe(q)){// how far the steam will reach
const r=.5*S*Q;g.globalAlpha=.30+.16*Math.sin(T*7);g.strokeStyle='#eafcff';g.lineWidth=2.4;g.setLineDash([9,7]);g.lineDashOffset=-T*16;g.beginPath();g.ellipse(sx(q.x,q.y),sy(q.x,q.y),r,r*K,0,0,TAU);g.stroke();g.setLineDash([]);g.globalAlpha=1}}for(const c of V.crusts||[])if(c.gone)WORLD.shot('sx',c.x,c.y,.95);if(here().mirror)mirror()}
if(V.zone==='MIRROR_PANS')depths();g.strokeStyle='#e8f6fa';for(let i=rings.length;i--;){const q=rings[i];q.t+=DT;const k=q.t/q.L;if(k>=1){rings.splice(i,1);continue}const r=q.r*S*Q*(.25+.75*Math.sqrt(k));g.globalAlpha=q.a*(1-k);g.lineWidth=1.8*(1-k*.5);g.beginPath();g.ellipse(sx(q.x,q.y),sy(q.x,q.y),r,r*K,0,0,TAU);g.stroke()}g.globalAlpha=1}
/** A lump of salt that hides something. Each crack lets out a little more light. Something alive inside makes it breathe. */
const veins={};function vein(id){return veins[id]||(veins[id]=(()=>{let s=id*7919+13;const r=()=>{s=s*16807%2147483647;return s/2147483647};return[0,1,2,3,4].map(i=>{let x=(i-2)*.3+r()*.2-.1,y=.95-r()*.12;const P=[[x,y]];for(let j=0;j<4;j++){x+=(r()-.5)*.36;y-=.13+r()*.13;P.push([x,y])}return P})})())}
function crust(c){const o=lump[c.id]||{hit:-9},X=sx(c.x,c.y),Y=sy(c.x,c.y),j=T-o.hit<.16?Math.sin(T*90)*3*Z*(1-(T-o.hit)/.16):0,b=c.breathes?1+.035*Math.max(0,Math.sin(T*2.1+c.id)):1,u=S*.145;g.save();g.translate(X+j,Y);g.scale(1/Math.sqrt(b),b);g.translate(-X,-Y);WORLD.shot('s'+c.id%3,c.x,c.y,1.28);
if(c.n){g.lineJoin='round';g.lineCap='round';const n=Math.min(5,c.n+1);for(const[w,a,col]of[[5.6,.75,'#6a3a10'],[3.2,1,'#ffa32e'],[1.3,1,'#fff0be']]){g.globalAlpha=a*(.85+.15*Math.sin(T*5));g.strokeStyle=col;g.lineWidth=w*Z*.7;for(const P of vein(c.id).slice(0,n)){g.beginPath();P.forEach(([x,y],i)=>i?g.lineTo(X+x*u,Y-u*1.35+y*u*1.35):g.moveTo(X+x*u,Y-u*1.35+y*u*1.35));g.stroke()}}g.globalAlpha=1;g.globalCompositeOperation='source-over'}g.restore()}
const items=()=>lumps()&&WORLD.ready()?(V.crusts||[]).filter(c=>!c.gone).map(c=>[c.x+c.y,()=>crust(c)]):[];
/** Light from the pools and out of the cracks. L is the page's lamp. */
function lights(L){if(!lumps())return;for(const q of V.baths||[])L('#58d8dc',sx(q.x,q.y),sy(q.x,q.y),S*.62,.6*(1-q.dry));for(const c of V.crusts||[])if(!c.gone)L('#ffd890',sx(c.x,c.y),sy(c.x,c.y)-14*Z,S*.4,.42+.13*c.n)}
/** A knotted rope hanging between two points, tight or slack. */
function rope(x1,y1,x2,y2,sag){const mx=(x1+x2)/2,my=(y1+y2)/2+sag;for(const[c,w]of[['#2c1e0c',7*Z],['#b98f3e',4.8*Z],['#f2d98c',1.5*Z]]){g.strokeStyle=c;g.lineWidth=w;g.lineCap='round';g.beginPath();g.moveTo(x1,y1);g.quadraticCurveTo(mx,my,x2,y2);g.stroke()}const n=Math.max(2,Math.round(Math.hypot(x2-x1,y2-y1)/(17*Z)));for(let i=1;i<n;i++){const k=i/n,u=1-k;ell(u*u*x1+2*u*k*mx+k*k*x2,u*u*y1+2*u*k*my+k*k*y2,3.7*Z,3.1*Z,'#7d5a22')}}
const mouth=(x,y,a)=>[sx(x+Math.cos(a)*.09,y+Math.sin(a)*.09),sy(x+Math.cos(a)*.09,y+Math.sin(a)*.09)-42*Z];
function above(){if(!lumps())return;const p=V.p,l=p.pull;if(l){const a=Math.atan2(p.y-l.y,p.x-l.x);rope(...mouth(l.x,l.y,a),sx(p.x,p.y),sy(p.x,p.y)-26*Z,3*Z)}
// a throw that missed: out along the lane, and back again
else if(T-held>1.1)for(const e of V.enemies)if(e.move==='HOOK'&&!(e.tel>0)&&e.rest>.55){const L=e.telLen*Math.sin(Math.min(1,1-(e.rest-.55)/.45)*Math.PI);rope(...mouth(e.x,e.y,e.telA),sx(e.x+Math.cos(e.telA)*L,e.y+Math.sin(e.telA)*L),sy(e.x+Math.cos(e.telA)*L,e.y+Math.sin(e.telA)*L)-8*Z,8*Z)}
for(let i=shards.length;i--;){const q=shards[i];q.t+=DT;if(q.t>1.5){shards.splice(i,1);continue}if(q.z>0||q.vz>0){q.vz-=560*DT;q.z=Math.max(0,q.z+q.vz*DT);q.x+=q.vx*DT;q.y+=q.vy*DT;q.a+=q.w*DT;if(q.z<=0){if(q.vz<-70){q.vz*=-.3;q.vx*=.4;q.vy*=.4}else q.vz=0}}const X=sx(q.x,q.y),Y=sy(q.x,q.y)-q.z*Z,s=q.s*Z*.7,c=Math.cos(q.a)*s,d=Math.sin(q.a)*s;g.globalAlpha=Math.min(1,(1.5-q.t)*3);poly(dry()?'#8a8078':'#f6fbfd',X+c,Y+d*.7,X-d*.6,Y+c*.5,X-c*.8,Y-d*.6);poly(dry()?'#3b3330':'#a9c6d2',X+c,Y+d*.7,X+d*.6,Y-c*.5,X-c*.8,Y-d*.6)}g.globalAlpha=1}
/** Boiling water where another place would have flames. */
function boil(X,Y,h){const k=(T*1.7+X*.013+Y*.007)%1;g.globalAlpha*=.75;ell(X,Y,h*(.25+.5*k),h*(.12+.24*k),'#e9fbff66');ell(X+Math.sin(X)*3,Y-h*k*.9,h*.24*(1-k*.4),h*.24*(1-k*.4),'#eefcffaa');g.globalAlpha/=.75}
const PUFFW=(()=>{const k=document.createElement('canvas');k.width=k.height=64;const q=k.getContext('2d'),r=q.createRadialGradient(32,32,0,32,32,32);r.addColorStop(0,'#fbffffee');r.addColorStop(.4,'#eaf8fba0');r.addColorStop(.75,'#d8eef43c');r.addColorStop(1,'#d8eef400');q.fillStyle=r;q.fillRect(0,0,64,64);return k})();
/** White steam: up in a moment, then it thins out. */
function steamed(){for(let i=clouds.length;i--;){const q=clouds[i];q.t+=DT;if(q.t<0)continue;const k=q.t/q.L;if(k>=1){clouds.splice(i,1);continue}const e=Math.exp(-3.2*DT);q.x+=q.vx*DT;q.y+=q.vy*DT;q.vx*=e;q.vy*=e;q.z+=q.v*DT;const r=q.s*(.7+1.5*Math.sqrt(k))*Z;g.globalAlpha=.62*Math.min(1,k*9)*Math.pow(1-k,1.35);g.drawImage(PUFFW,sx(q.x,q.y)-r,sy(q.x,q.y)-q.z*Z-r*.8,r*2,r*1.6)}g.globalAlpha=1}
/** Thin silver rain, over the picture. */
function rain(){if(!wet())return;steamed();if(!here().rain)return;g.strokeStyle='#e6f4fb';g.lineWidth=1.1;g.globalAlpha=.34;g.beginPath();for(const q of drops){q[1]+=DT*2.1*q[2];if(q[1]>1.05){q[1]=-.08;q[0]=Math.random()}const x=((q[0]*sw-camX*.6)%sw+sw)%sw,y=q[1]*sh,l=20*q[2];g.moveTo(x,y);g.lineTo(x-l*.16,y+l)}g.stroke();g.globalAlpha=1}
return{learn,water:()=>wet()&&here().mirror>0,wet,ring,shatter,watch,floor,above,rain,seen,items,lights,tip,boil,odd:()=>{next=0}}})();
