// Figures drawn from 3D models (tools/sprites). Eight directions: 0 faces the viewer, then turning towards screen right.
const SHEETS={/*SHEETS*/},FOOT=.42*Math.cos(34.06*Math.PI/180),UP=Math.cos(34.06*Math.PI/180);
// how tall each figure stands on the screen, and how much room it has in its cell
const TALLNESS={hero:[84,2],imp:[55,2.3],brute:[80,2],warlock:[62,2.3],warden:[124,2.5],shield:[58,2.9],mender:[58,2.9],hilda:[82,2],nell:[82,2],bram:[82,2],edric:[82,2],maren:[82,2],signe:[82,2],orvar:[82,2],knut:[82,2],toby:[82,2],britta:[62,3],mussel:[70,2],panback:[50,2.2],shoat:[50,2.2],needle:[84,2],ray:[52,2.3],leech:[29,2.3],hinge:[152,2.05],hinge_bare:[152,2.05],hound:[52,2.2],ringer:[88,2],choir:[74,2.1],bellows:[90,2.1],mother:[150,2.1],mother_bare:[150,2.1]},FIG={IMP:'imp',BRUTE:'brute',WARLOCK:'warlock',BOSS:'warden',SHIELDBEARER:'shield',MENDER:'mender'},
// The Salt Stair wears its own creatures over the same minds. The number is the size.
SALTFIG={IMP:['shoat',.62],BRUTE:['panback',1.5],WARLOCK:['needle',1],TUGMUSSEL:['mussel',1.1],UNDERWING:['ray',1.35],LEECH:['leech',1.0],BOSS:['hinge',1]},// and the Bell Foundry its own
BELLFIG={IMP:['hound',.95],BRUTE:['bellows',1.12],WARLOCK:['choir',1],BELL_RINGER:['ringer',1.02],BOSS:['mother',1]},skin=(t,bare)=>{if(bare&&t==='BOSS'&&FOUNDRY.here())return['mother_bare',1];if(FOUNDRY.here()&&BELLFIG[t])return BELLFIG[t];if(bare&&t==='BOSS'&&SALT.wet())return['hinge_bare',1];const q=SALT.wet()&&SALTFIG[t];return q||[FIG[t],1]};
const HEATCOL=['#c9d2e0','#ff5a24','#ff9a2e','#fff1cf'];
/** Pictures are fetched when they are first needed, and let go when the hero travels to a place that has no use for them. A phone shuts a page that keeps them all. */
function fetchSheet(n){const s=SHEETS[n];if(!s||s.asked)return s;const mine=s.asked={},i=new Image();i.onerror=()=>{if(s.asked===mine)s.asked=0};i.onload=async()=>{let im=i;try{im=await createImageBitmap(i)}catch{}if(s.asked!==mine){im.close&&im.close();return}s.img=im;s.from=i;/* kept beside the bitmap: without it the browser unpacks the picture again for every frame */const W=im.width,H=im.height,paint=(c,a)=>{const k=document.createElement('canvas');k.width=W;k.height=H;const q=k.getContext('2d');q.drawImage(im,0,0);q.globalCompositeOperation='source-atop';q.globalAlpha=a;q.fillStyle=c;q.fillRect(0,0,W,H);return k};
s.paint=paint;if(n.endsWith('_hot')){s.heat=HEATCOL.map((c,j)=>j?paint(c,1):null);/* only its colours are ever drawn */im.close&&im.close();s.img=s.heat[1]}if(n==='brute')s.open=paint('#6a2412',.3);if(n==='panback')s.open=paint('#5b3f38',.45)};i.src=s.src;return s}
/** Lets go of a sheet and everything painted from it. The space is given back at once, not when the browser finds the time. */
function dropSheet(n){const s=SHEETS[n];if(!s||!s.asked)return;s.asked=0;for(const c of[...(s.heat||[]),s.open,s.deep,s.rim,s.img])if(c){if(c.close)c.close();else if(c.getContext)c.width=c.height=0}if(s.from){s.from.onload=null;s.from.src=''}s.from=s.img=s.heat=s.open=s.deep=s.rim=s.paint=null;for(const[k,c]of SHAPES)if(k.startsWith(n)){c.width=0;SHAPES.delete(k)}}
/** What the place he stands in needs. Called while the picture of the road covers the screen. */
function tidySheets(){const keep=new Set([...suit(),suit()[1]+'_hot',...(V.zone==='ASHFORD'?FOLK.filter(f=>!f.chest).map(f=>f.id):foes())]);for(const n in SHEETS)if(!keep.has(n))dropSheet(n)}
const foes=()=>FOUNDRY.here()?Object.values(BELLFIG).map(q=>q[0]).filter(n=>n!=='mother'||V.zone==='BLACK_BELFRY').concat(V.zone==='CHAIN_WALK'?skin('SHIELDBEARER')[0]:V.zone==='BLACK_BELFRY'?[skin('SHIELDBEARER')[0],'mother_bare']:[]):SALT.wet()?Object.values(SALTFIG).map(q=>q[0]).filter(n=>n!=='hinge'||V.zone==='EMPTY_SLUICE').concat(V.zone==='EMPTY_SLUICE'?['hinge_bare']:[]):Object.values(FIG);
const suit=()=>['hero_'+(V.p.body||1),'weapon_'+(V.p.arms||1)];// weapon_n_hot: the same pictures, but only the part of the steel that glows
/** Asks for the hero's own sheets first, then the enemies. True when a fight can be drawn. */
function sheetsReady(){const own=[...suit(),suit()[1]+'_hot'].map(fetchSheet),all=(V?foes():Object.values(FIG)).map(fetchSheet);return[...own,...all].every(s=>!s||s.img)}
/** How far one full turn of the legs carries each figure, in world units. Measured on the models, so that a foot on the floor stays on its spot. */
const STRIDE={hero:.51,imp:.35,brute:.24,warden:.53,shield:.21,mender:.28,mussel:.28,panback:.25,shoat:.25,needle:.46,ray:.4,leech:.17,hinge:.36,hinge_bare:.36,hound:.40,ringer:.38,choir:.4,bellows:.42,mother:.40,mother_bare:.40};
/** The shape of one frame in black, kept, so that a figure throws its own shadow. */
const SHAPES=new Map();
function shapeOf(n,f){const key=n+f[0]+'.'+f[1];let k=SHAPES.get(key);if(k)return k;if(SHAPES.size>500)SHAPES.delete(SHAPES.keys().next().value);k=document.createElement('canvas');k.width=Math.max(1,f[2]>>2);k.height=Math.max(1,f[3]>>2);const q=k.getContext('2d');q.drawImage(SHEETS[n].img,f[0],f[1],f[2],f[3],0,0,k.width,k.height);q.globalCompositeOperation='source-in';q.fillStyle='#050308';q.fillRect(0,0,k.width,k.height);SHAPES.set(key,k);return k}
const BLOB=(()=>{const k=document.createElement('canvas');k.width=64;k.height=64;const q=k.getContext('2d'),r=q.createRadialGradient(32,32,2,32,32,32);r.addColorStop(0,'rgba(3,2,6,.85)');r.addColorStop(.45,'rgba(3,2,6,.55)');r.addColorStop(1,'rgba(3,2,6,0)');q.fillStyle=r;q.fillRect(0,0,64,64);return k})();
/** Dark under the feet. */
const blob=(X,Y,w,a=1)=>{g.globalAlpha=a;g.drawImage(BLOB,X-w,Y-w*K,w*2,w*2*K);g.globalAlpha=1};
/** Dust from the feet, lying flat and thinning out. */
const DUSTS=[];
function kick(x,y,n=2,s=1){for(let i=0;i<n;i++)DUSTS.push({x:x+R(-.02,.02),y:y+R(-.02,.02),vx:R(-.05,.05),vy:R(-.05,.05),t:0,L:R(.3,.5),s:R(5,8)*s});while(DUSTS.length>40)DUSTS.shift()}
function drawDust(){for(let i=DUSTS.length;i--;){const q=DUSTS[i];q.t+=DT;const k=q.t/q.L;if(k>=1){DUSTS.splice(i,1);continue}q.x+=q.vx*DT;q.y+=q.vy*DT;const w=q.s*Z*(.6+k*1.1);g.globalAlpha=.3*(1-k);ell(sx(q.x,q.y),sy(q.x,q.y)-(2+k*7)*Z,w,w*.55,'#b9a68c')}g.globalAlpha=1}
const dirOf=(fx,fy)=>((Math.round(Math.atan2(fx,fy)/(TAU/8))%8)+8)%8;
/** One frame, standing on X,Y. k goes from 0 to 1 through the move, or counts on for a loop. */
function figure(n,act,d,k,X,Y,o={}){const s=fetchSheet(n);if(!s||!s.img)return false;const[H,zoom]=TALLNESS[n[n.length-2]==='_'?'hero':n],A=s.m.acts[act],F=A[((Math.round(d*A.length/8)%A.length)+A.length)%A.length],i=o.loop?((Math.floor(k*F.length)%F.length)+F.length)%F.length:Math.min(F.length-1,Math.max(0,Math.floor(k*F.length))),f=F[i];if(!f)return true;
const q=H*Z*zoom/(UP*s.m.cell)*(o.size||1),x=X+(f[4]-s.m.cell/2)*q,y=Y+(f[5]-s.m.cell*(.5+FOOT/zoom))*q,im=o.img||s.img,w=f[2]*q,hh=f[3]*q;
if(o.shade){g.save();g.translate(X,Y);g.transform(1,0,-.62,.34,0,0);g.globalAlpha=.42;g.drawImage(shapeOf(n,f),x-X,y-Y,w,hh);g.restore()}
// legs and trunk can come from different moves: only the strip between o.top and o.low is drawn
let a0=0,a1=1;if(o.top!==undefined)a0=clamp((Y-o.top-y)/hh,0,1);if(o.low!==undefined)a1=clamp((Y-o.low-y)/hh,0,1);if(a1<=a0)return true;
const cut=[im,f[0],f[1]+f[3]*a0,f[2],f[3]*(a1-a0),x,y+hh*a0,w,hh*(a1-a0)];if(n.startsWith('hero'))(WORLD.hero=WORLD.hero||[]).push(cut);SALT.seen(cut,Y,n.startsWith('hero')||n.startsWith('weapon'));g.drawImage(...cut);
if(o.mix){const nx=F[(i+1)%F.length],r=k*F.length-Math.floor(k*F.length);g.save();g.globalAlpha*=r;g.drawImage(im,nx[0],nx[1],nx[2],nx[3],X+(nx[4]-s.m.cell/2)*q,Y+(nx[5]-s.m.cell*(.5+FOOT/zoom))*q,nx[2]*q,nx[3]*q);g.restore()}
const up=o.flash?o.soft||.8:o.bright||0;if(up){const a=g.globalAlpha;g.globalCompositeOperation='lighter';g.globalAlpha=a*up;g.drawImage(...cut);g.globalAlpha=a;g.globalCompositeOperation='source-over'}return true}
/** Weight: a body leans into a start, back when it stops, and gives way when it is struck. x: lean to the side, y: stretch, dx,dy: a step. */
const lean=(X,Y,l)=>{g.translate(X+(l.dx||0),Y+(l.dy||0));g.transform(1,0,-l.x,l.y||1,0,0);g.translate(-X,-Y)};
const heroLean={x:0,y:1,dx:0,dy:0,X:0,Y:0,fast:0,slow:0,up:0,vy:0,was:0};
function weigh(wx,wy,struck){const L=heroLean,q=1/Math.max(DT,.004),s=(wx-wy)*q;L.fast+=(s-L.fast)*(1-Math.exp(-22*DT));L.slow+=(s-L.slow)*(1-Math.exp(-6*DT));const want=V.p.dash>0?0:clamp((L.fast-L.slow)*.13+L.fast*.035,-.2,.2);L.x+=(want-L.x)*(1-Math.exp(-20*DT));
// a spring for the height: down when he plants his feet to strike or lands from the dash, then up again
if(struck)L.vy-=.95;if(L.was>0&&!(V.p.dash>0))L.vy-=1.7;L.was=V.p.dash;for(let i=0;i<2;i++){L.vy+=(-(L.up)*420-L.vy*19)*DT/2;L.up+=L.vy*DT/2}L.y=1+clamp(L.up,-.09,.06);
const k=H.atk>0?1-H.atk/H.dur:1,push=k<1?Math.sin(Math.PI*Math.min(1,k*1.5))*5.5*Z:0;L.dx=H.fx*push;L.dy=H.fy*push*K}
function foe(e,m){const X=sx(e.x,e.y),Y=sy(e.x,e.y);if(e.flash>.1&&!(m.was>.1)){const p=V.p,a=X-sx(p.x,p.y);m.rec=1;m.side=clamp(a/(26*Z),-1,1)}m.was=e.flash;if(!(m.rec>.02))return foe0(e,m);m.rec*=Math.exp(-9*DT);const w=e.type==='BOSS'?.05:e.type==='BRUTE'?.13:.3;g.save();lean(X,Y,{x:m.side*w*m.rec,y:1-.10*m.rec*(e.type==='BOSS'?.3:1)});const r=foe0(e,m);g.restore();return r}
function foe0(e,m){const[n,fat]=skin(e.type,e.rage),X=sx(e.x,e.y);let Y=sy(e.x,e.y);const dx=X-(m.px??X),dy=Y-(m.py??Y);m.px=X;m.py=Y;
const p=V.p,tx=sx(p.x,p.y)-X,ty=(sy(p.x,p.y)-Y)/K;if(m.d==null)m.d=Math.floor(R(0,8));if(!e.sleep&&!(e.stun>0)){const a=(e.face!==undefined?Math.atan2(Math.cos(e.face)-Math.sin(e.face),Math.cos(e.face)+Math.sin(e.face)):Math.atan2(tx,ty))/(TAU/8);let q=a-m.d;q-=Math.round(q/8)*8;if(Math.abs(q)>.62)m.d=dirOf(tx,ty)}
{const k=Math.exp(-10*DT);m.go=(m.go||0)*k+(Math.hypot(e.x-(m.wx??e.x),e.y-(m.wy??e.y))>.06*DT?1-k:0)}m.wx=e.x;m.wy=e.y;
const o={shade:1,flash:e.flash>.1,soft:e.type==='BOSS'?(n.startsWith('mother')?.13:.3):0,size:fat*(e.size||1)*(e.type==='BOSS'&&e.rage?1.08:1),img:e.type==='BRUTE'&&!e.shell&&SHEETS[n]?SHEETS[n].open:null},loop={...o,loop:1};
if(n==='warlock')Y-=6*Z+Math.sin(T*2.4+e.x*5)*2.5*Z;
// a ray on the surface lies on its back until it can turn over
if(n==='ray'&&!(m.slam>0))return figure(n,'death',m.d,.66+.07*Math.sin(T*(e.stun>0?16:9)+e.x*7),X,Y,o);
if(e.stun>0){m.st=Math.min(.99,(m.st||0)+DT*5.4);return figure(n,'hit',m.d,e.stun>.35?.5+.3*Math.sin(T*18):m.st,X+(e.stun>.35?Math.sin(T*34)*1.2:0),Y,o)}m.st=0;
// the Warden lifts his hammer high for everything but the sweep and the charge, and it stays in the floor after a slam
if(e.tel>0)m.act=n==='warden'&&e.move!=='COMBO'&&e.move!=='RUSH'||e.move==='PRESS'||e.move==='WALLS'||e.move==='RINGS'?'slam':'attack';const act=m.act||'attack';if(e.tel>0)return figure(n,act,m.d,(1-e.tel/e.telMax)*.5,X,Y,o);
if(e.run)return figure(n,'attack',m.d,.55,X,Y,o);if(m.slam>0)return figure(n,act,m.d,.5+(1-m.slam/.3)*.49,X,Y,o);if(act==='slam'&&(e.move==='SLAM'||e.move==='PRESS')&&e.rest>.25||e.move==='CLAPPER'&&e.rest>.4)return figure(n,act,m.d,.99,X,Y,o);
if(e.type==='WARLOCK'&&!e.sleep&&!e.move){if(e.cd<.45)return figure(n,'attack',m.d,(1-e.cd/.45)*.5,X,Y,o);if(e.cd>1.9)return figure(n,'attack',m.d,.5+(2.2-e.cd)/.3*.49,X,Y,o)}
if(n==='leech'&&!e.sleep&&Math.hypot(e.x-p.x,e.y-p.y)<.19)return figure(n,'attack',m.d,.5+.14*Math.sin(T*11+e.x*20),X,Y,o);
return m.go>.4?figure(n,'run',m.d,m.walk/(42*(STRIDE[n]||.25)*fat*(e.size||1)),X,Y,loop):figure(n,'idle',m.d,T*.8+m.d*.3,X,Y,loop)}
/** The body falls and stays on the floor for a while. */
function fallen(q){const[n,fat]=skin(q.type,q.rage),s=SHEETS[n];if(!s||!s.img)return false;const big=q.type==='BOSS',L=big?1.3:.6,k=q.t/L,out=big?6:4.5;q.t+=DT;if(q.t>out)return true;const e=1-Math.pow(1-Math.min(1,k),3),x=q.x+q.vx*e*(big?.02:.22),y=q.y+q.vy*e*(big?.02:.22);
/* the dead sink back into the floor, or a heap of them looks like a crowd that still stands */g.globalAlpha=q.t>out-1?(out-q.t)*.5:1-.5*clamp((q.t-.7)/.7,0,1);figure(n,'death',q.d||0,Math.min(.999,n==='ray'?.66+k*.34:k),sx(x,y),sy(x,y),{flash:q.t<.06,size:fat*(q.size||1)*(big&&q.rage?1.08:1),img:q.type==='BRUTE'?s.open:null});g.globalAlpha=1;if(q.burn>0&&q.t<1.4)flameOn(sx(x,y),sy(x,y),(big?70:26)*Z*(1-q.t/1.5));return true}
let heroDown=0,heroDir=1;
function heroFigure(X,Y,flash){const L=heroLean;L.X=X;L.Y=Y;g.save();lean(X,Y,L);const r=heroFigure0(X,Y,flash);
// from running to standing the last stride fades out, instead of one picture replacing the other
if(H.moving){H.lastRun=T;H.lastK=H.walk;H.lastD=heroDir}else if(r&&T-H.lastRun<.12&&!(H.atk>0)&&!(V.p.dash>0)&&V.phase==='PLAYING'){const keep=WORLD.hero,a=1-(T-H.lastRun)/.12,k=H.lastK+(1-a)*.05;g.globalAlpha=a;for(const n of suit())figure(n,'run',H.lastD,k,X,Y,{loop:1});g.globalAlpha=1;WORLD.hero=keep}
g.restore();return r}
function heroFigure0(X,Y,flash){const p=V.p,st=p.stage;{let a=Math.atan2(H.fx,H.fy)/(TAU/8)-heroDir;a-=Math.round(a/8)*8;heroDir+=a*(1-Math.exp(-22*DT))}const d=heroDir;let act='idle',k=T*.45,o={loop:1,mix:1},dd=d,legs=null;const gait=H.walk;
if(V.phase==='DEFEAT'){heroDown+=DT;act='death';k=Math.min(.999,heroDown/.7);o={}}else{heroDown=0;
if(p.storm>0){act='attack';k=.45;o={};dd=p.spin/(TAU/8)}
else if(p.dash>0){act='roll';k=1-p.dash/.18;o={}}
else if(H.atk>0){act='attack';k=.3+(1-H.atk/H.dur)*.6;o={};
// striking on the move: the trunk strikes, the legs keep running where he is going, backwards if they must
if(H.moving){let ld=Math.atan2(H.mx,H.my)/(TAU/8),turn=ld-d;turn-=Math.round(turn/8)*8;const back=Math.abs(turn)>2.4;legs=[back?ld+4:ld,back?-gait:gait]}}
else if(H.moving){act='run';k=gait;o={loop:1}}}
let[body,arms]=suit();fetchSheet(body);fetchSheet(arms);const worn=(n,k)=>SHEETS[n]&&SHEETS[n].img?n:[1,2,3,4,5].map(i=>k+i).find(n=>SHEETS[n]&&SHEETS[n].img)||n;body=worn(body,'hero_');arms=worn(arms,'weapon_');const b=SHEETS[arms];WORLD.hero=null;
if(legs){if(!SHEETS[body].img)return false;act='strike';figure(body,'legs',legs[0],legs[1],X,Y,{loop:1,shade:1});figure(body,act,dd,k,X,Y,{...o,shade:1,flash})}
else if(!figure(body,act,dd,k,X,Y,{...o,shade:1,flash}))return false;figure(arms,act,dd,k,X,Y,{...o,bright:.12});
const hot=st>0&&fetchSheet(arms+'_hot');if(hot&&hot.heat){g.globalCompositeOperation='lighter';const a=g.globalAlpha;g.globalAlpha=a*(st===1?.8:.95);figure(arms,act,dd,k,X,Y,{...o,img:hot.heat[st]});if(st>1){g.globalAlpha=a*(st>2?.6+.25*Math.sin(T*18):.35);figure(arms,act,dd,k,X,Y,{...o,img:hot.heat[st>2?3:2]})}g.globalAlpha=a;g.globalCompositeOperation='source-over'}return true}

// ---------- White Heat ----------
let lastAim=null,quenched=null,seenQ=0,seenF=0,seenLost=0,word=null;const QNAME=['','Breath','Crack','Release'];
const steam=[];
function hiss(st){if(!ac||TAPE.quench_white)return;const t=ac.currentTime,L=.35+st*.22,n=ac.createBuffer(1,ac.sampleRate*L|0,ac.sampleRate),q=n.getChannelData(0);for(let i=0;i<q.length;i++)q[i]=(Math.random()*2-1)*Math.pow(1-i/q.length,2);const s=ac.createBufferSource(),f=ac.createBiquadFilter(),v=ac.createGain();s.buffer=n;f.type='bandpass';f.frequency.setValueAtTime(5200,t);f.frequency.exponentialRampToValueAtTime(900,t+L);f.Q.value=.7;v.gain.value=.22+st*.13;s.connect(f);f.connect(v);v.connect(ac.destination);s.start(t);
const o=ac.createOscillator(),w=ac.createGain();o.frequency.setValueAtTime(150-st*20,t);o.frequency.exponentialRampToValueAtTime(34,t+.3);w.gain.setValueAtTime(.12+st*.16,t);w.gain.exponentialRampToValueAtTime(.001,t+.34);o.connect(w);w.connect(ac.destination);o.start(t);o.stop(t+.36)}
function watchQuench(){const p=V.p;if(p.folds>seenF){sfx('FOLD'+Math.min(5,p.folds));}if(p.foldsLost>seenLost){word={s:p.folds?'Fold lost':'Folds lost',c:'#ff5a4a',t:0};sfx('FOLD_LOST')}seenF=p.folds;seenLost=p.foldsLost;if(p.quenches<seenQ)seenQ=p.quenches;if(p.quenches>seenQ){seenQ=p.quenches;const st=p.lastQuench,r=[0,.40,.54,.72][st];const ox=lastAim?lastAim[0]:p.x,oy=lastAim?lastAim[1]:p.y;quenched={x:ox,y:oy,r:lastAim&&lastAim[2]||r,st,t:0};if(!p.whirl)FX.quench(ox,oy,quenched.r,st);word={s:p.whirl?'Storm':QNAME[st]+(p.lastFolds?' x'+p.lastFolds:''),c:HEATCOL[st],t:0};seenF=0;hiss(st);for(let i=0;i<(p.whirl?6:10+st*8);i++){const a=R(0,TAU),q=r*Math.sqrt(Math.random());steam.push({x:ox+Math.cos(a)*q,y:oy+Math.sin(a)*q,z:R(0,10),v:R(16,46),s:R(9,17)*(1+st*.2),t:0,L:R(.6,1.3)})}}}
function drawQuench(){const p0=V.p;lastAim=p0.stage&&p0.quenchX!==undefined?[p0.quenchX,p0.quenchY,p0.quenchR]:null;if(lastAim&&p0.stage>1&&Math.hypot(p0.quenchX-p0.x,p0.quenchY-p0.y)>.05)oval(p0.quenchX,p0.quenchY,p0.quenchR,null,HEATCOL[p0.stage]+'88',2);const q=quenched;if(q){q.t+=DT;const k=q.t/.42;if(k>=1)quenched=null;else{const e=1-Math.pow(1-k,3),c=HEATCOL[q.st];}}}
const PUFF=(()=>{const k=document.createElement('canvas');k.width=k.height=64;const q=k.getContext('2d'),r=q.createRadialGradient(32,32,0,32,32,32);r.addColorStop(0,'#e8e0d6');r.addColorStop(.5,'#cfc8c077');r.addColorStop(1,'#cfc8c000');q.fillStyle=r;q.fillRect(0,0,64,64);return k})();
const puff=(x,y,r)=>g.drawImage(PUFF,x-r,y-r*.8,r*2,r*1.6);
function drawSteam(){for(let i=steam.length-1;i>=0;i--){const q=steam[i];q.t+=DT;if(q.t>q.L){steam.splice(i,1);continue}const k=q.t/q.L;q.z+=q.v*DT;g.globalAlpha=Math.sin(k*Math.PI)*(q.a||.22);puff(sx(q.x,q.y),sy(q.x,q.y)-q.z*Z,q.s*(.8+k*1.3)*Z)}g.globalAlpha=1}
/** How hot the blade is: a thin curve round the blow itself, dark red through orange to white. Marks show where the colours change. At white it runs out with the time that is left. */
const HEATRAMP=Array.from({length:40},(_,i)=>{const k=i/39,s=[[0,[74,16,14]],[.25,[196,36,24]],[.6,[255,128,32]],[.9,[255,238,205]],[1,[255,255,250]]];let n=1;while(s[n][0]<k)n++;const[a,b]=[s[n-1],s[n]],q=(k-a[0])/(b[0]-a[0]);return'rgb('+a[1].map((v,j)=>Math.round(v+(b[1][j]-v)*q))+')'});
function heatCurve(b){const p=V.p,st=p.stage,r=b.r+6,a0=Math.PI*.66,span=Math.PI*1.68,at=k=>a0+span*k;g.lineCap='butt';g.strokeStyle='#050406d8';g.lineWidth=8;g.beginPath();g.arc(b.x,b.y,r,at(-.012),at(1.012));g.stroke();g.strokeStyle='#8fa4c044';g.lineWidth=1;g.beginPath();g.arc(b.x,b.y,r+4,at(0),at(1));g.stroke();
const k=st===3?clamp(p.white,0,1):p.heat/100,n=Math.ceil(k*40);if(st===3){g.globalCompositeOperation='lighter';g.globalAlpha=.45+.2*Math.sin(T*14);g.strokeStyle='#ff8a30';g.lineWidth=11;g.beginPath();g.arc(b.x,b.y,r,at(0),at(k));g.stroke();g.globalAlpha=1;g.globalCompositeOperation='source-over'}
g.lineWidth=5;for(let i=0;i<n;i++){g.strokeStyle=st===3?HEATRAMP[36]:HEATRAMP[i];g.beginPath();g.arc(b.x,b.y,r,at(i/40),at(Math.min(k,(i+1.15)/40)));g.stroke()}
if(st<3)for(const m of[.25,.6,.9]){const c=Math.cos(at(m)),s=Math.sin(at(m));g.strokeStyle=k>=m?'#fff2d8':'#93a4ba';g.lineWidth=1.6;g.beginPath();g.moveTo(b.x+c*(r-4),b.y+s*(r-4));g.lineTo(b.x+c*(r+5),b.y+s*(r+5));g.stroke()}}
/** The quench button: cold iron until the blade is hot, then embers. */
function heatRing(b){const p=V.p,st=p.stage,c=HEATCOL[st],r=b.r-1;if(st&&!p.rest){g.globalCompositeOperation='lighter';g.globalAlpha=.55+.2*Math.sin(T*(3+st*4));g.strokeStyle=c;g.lineWidth=st+1.5;g.beginPath();g.arc(b.x,b.y,r,0,TAU);g.stroke();g.globalAlpha*=.5;g.drawImage(glowOf(c),b.x-b.r*1.5,b.y-b.r*1.5,b.r*3,b.r*3);g.globalAlpha=1;g.globalCompositeOperation='source-over'}
// folds: small marks above the button
if(st===3||p.folds)for(let i=0,n=V.maxFolds||5;i<n;i++){const a=-Math.PI/2+(i-(n-1)/2)*.36*Math.min(1,5/n),X=b.x+Math.cos(a)*(r+12),Y=b.y+Math.sin(a)*(r+12),on=i<p.folds;const d=on?6.5:4.5;poly(on?'#ffe9a0':'#16171b',X,Y-d,X+d,Y,X,Y+d,X-d,Y);g.strokeStyle=on?'#ff9a2e':'#6d7b8e';g.lineWidth=1.3;g.stroke()}
// the anvil glows with the blade
const im=pics[p.form==='BLADESTORM'?'quench_bladestorm':'quench_plain'];if(im&&im.width){g.save();g.beginPath();g.arc(b.x,b.y,b.r-6,0,TAU);g.clip();const q=b.r*.74;if(st){g.globalAlpha=.8;g.drawImage(glowOf(c),b.x-b.r,b.y-b.r,b.r*2,b.r*2)}g.globalAlpha=st?1:.5;g.drawImage(im,b.x-q,b.y-q-5,q*2,q*2);g.globalAlpha=1;g.restore()}}
function drawWord(){if(!word)return;word.t+=DT;const k=word.t/1.1;if(k>=1){word=null;return}const X=sx(V.p.x,V.p.y),Y=sy(V.p.x,V.p.y)-(86+k*26)*Z;g.globalAlpha=Math.min(1,(1-k)*2);g.textAlign='center';g.font='700 '+(20+(1-Math.min(1,k*6))*14)+'px Cinzel,Georgia,serif';g.lineWidth=5;g.strokeStyle='#05040a';g.strokeText(word.s,X,Y);g.fillStyle=word.c;g.fillText(word.s,X,Y);g.globalAlpha=1}

/** Behind a boss, a brute or a pillar he shines through, so that he is never lost in his own fight. */
let through=0;function heroThrough(){const p=V.p,d=p.x+p.y,X=sx(p.x,p.y),Y=sy(p.x,p.y),over=(x,y,w,h)=>x+y>d+.01&&Math.abs(sx(x,y)-X)<w*Z&&sy(x,y)-Y<h*Z;
const hid=p.hp>0&&V.phase==='PLAYING'&&(V.enemies.some(e=>!e.sleep&&(e.type==='BOSS'?over(e.x,e.y,58,125):e.type==='BRUTE'&&over(e.x,e.y,24,62)))||(LV&&LV.pillars||[]).some(q=>over(q.x,q.y,24,78)));
through+=((hid?1:0)-through)*(1-Math.exp(-12*DT));const L=WORLD.last;if(through<.04||!L)return;g.save();lean(heroLean.X,heroLean.Y,heroLean);g.globalAlpha=through*.7;for(const c of L)g.drawImage(...c);g.restore()}
