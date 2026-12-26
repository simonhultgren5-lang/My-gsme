// Light means heat. What glows here is a hot blade, a living fire, an enemy about to strike, or somebody who just died of it.
/** The effects count in pixels on a sheet that moves with the floor, so they stay where they happened when the camera moves. */
const HEATLIGHT=['','#ff5a30','#ff9438','#ffe9c4'],GL={arcs:new Set(),cracked:new Set(),falls:[],q:0,zone:null,white:-9};
const glowOf=c=>lampOf2[c]||(lampOf2[c]=(()=>{const k=document.createElement('canvas');k.width=k.height=96;const q=k.getContext('2d'),r=q.createRadialGradient(48,48,0,48,48,48);r.addColorStop(0,c);r.addColorStop(.3,c+'88');r.addColorStop(.65,c+'22');r.addColorStop(1,c+'00');q.fillStyle=r;q.fillRect(0,0,96,96);return k})()),lampOf2={};
const onSheet=(x,y)=>[sx(x,y)+camX,sy(x,y)+camY],wide=r=>r*S*1.414/Z;
/** Listens for the moments that have an effect of their own. */
function glowWatch(){const v=V,p=v.p,k=v.key||'';if(v.zone!==GL.zone){GL.zone=v.zone;GL.falls=[];GL.q=p.quenches;POWERS.clear()}
if(k==='MILL_OF_BLADES')for(const a of v.arcs)if(a.full&&!a.nova&&!GL.arcs.has(a.id)){GL.arcs.add(a.id);POWERS.mill(...onSheet(p.x,p.y),Z,wide(a.r)*.96,p.stage)}if(GL.arcs.size>60)GL.arcs.clear();
if(p.quenches!==GL.q){if(p.quenches>GL.q){const st=p.lastQuench;if(st===3)GL.white=T;const x=lastAim?lastAim[0]:p.x,y=lastAim?lastAim[1]:p.y,r=lastAim&&lastAim[2]||.6,at=onSheet(x,y);
if(k==='UNDERTOW_TROUGH'&&st===2)POWERS.undertow(...at,Z,wide(r));if(k==='SHUT_THE_VALVE')POWERS.valve(...at,Z,wide(r),p.lastFolds||0);if(k==='ONE_GOOD_NAIL'&&st===3)POWERS.nail(...at,Z,v.enemies.filter(e=>!e.sleep&&Math.hypot(e.x-x,e.y-y)<r+.06).length<2)}GL.q=p.quenches}
for(const t of v.texts)if(t.s==='CRACKED'){const id=t.x.toFixed(1)+t.y.toFixed(1)+p.quenches;if(!GL.cracked.has(id)){GL.cracked.add(id);const[X,Y]=onSheet(t.x,t.y+.2);POWERS.shell(X,Y,Z*1.15)}}if(GL.cracked.size>80)GL.cracked.clear();
for(let i=GL.falls.length-1;i>=0;i--)if(T-GL.falls[i].t>.5)GL.falls.splice(i,1)}
/** One dies of white heat: the fire jumps to it from the one that burst just before. */
function glowFall(x,y,st,big){if(big||st<3&&T-GL.white>.9)return;let from=null,d=.42;for(const f of GL.falls){const q=Math.hypot(f.x-x,f.y-y);if(q>.03&&q<d&&T-f.t<.25){d=q;from=f}}if(from){const a=onSheet(from.x,from.y),b=onSheet(x,y);POWERS.chain(a[0],a[1]-16*Z,b[0],b[1]-16*Z,Z)}GL.falls.push({x,y,t:T})}
/** Under the figures: the floor takes on the light of the blade. */
function glowFloor(){const p=V.p,st=p.stage;if(!st||inHub())return;const X=sx(p.x,p.y),Y=sy(p.x,p.y),shake=st===3?1+.05*Math.sin(T*41)+.03*Math.sin(T*67):1+.03*Math.sin(T*6),r=S*(.26+.09*st+.022*(p.folds||0))*shake;g.globalCompositeOperation='lighter';g.globalAlpha=[0,.3,.4,.5][st];g.drawImage(glowOf(HEATLIGHT[st]),X-r*1.414,Y-r*1.414*K,r*2.83,r*2.83*K);g.globalAlpha=1;g.globalCompositeOperation='source-over'}
/** Over the figures: the heart of an enemy lights up while it draws breath for a blow, and the dead cool down. */
function glowBodies(){const crowd=1/(1+Math.max(0,FX.count()-90)/110);g.globalCompositeOperation='lighter';for(const e of V.enemies){if(!(e.tel>0)||e.sleep||e.under)continue;const k=clamp(1-e.tel/(e.telMax||1),0,1),big=e.type==='BOSS'?(HINGE.boss()||MOTHER.boss()?1.7:2.6):e.type==='BRUTE'?1.6:1,r=(13+17*k)*Z*big,X=sx(e.x,e.y),Y=sy(e.x,e.y)-(e.type==='IMP'?17:30)*Z*Math.sqrt(big);g.globalAlpha=crowd*(.25+.6*k*k)*(.88+.12*Math.sin(T*(14+k*26)));g.drawImage(glowOf(k>.75?'#ffd48a':'#ff7a24'),X-r,Y-r,r*2,r*2)}
for(const q of deaths){if(q.t>1.5)continue;const X=sx(q.x,q.y),Y=sy(q.x,q.y)-9*Z,k=1-q.t/1.5,r=(q.type==='BOSS'?70:q.type==='BRUTE'?34:21)*Z*(.7+.3*k);g.globalAlpha=crowd*k*k*.5;g.drawImage(glowOf(k>.72?'#ffc070':k>.4?'#ff6a20':'#b02a0c'),X-r,Y-r*.7,r*2,r*1.4)}
g.globalAlpha=1;const p=V.p,row=V.combo||0,k=V.key==='RUNNING_THE_KILN'&&row>=10?1:Math.min(.55,Math.floor(row/10)*.12);if(k>0&&V.phase==='PLAYING')POWERS.kiln(g,sx(p.x,p.y),sy(p.x,p.y),Z,k,T);
g.save();g.translate(-camX,-camY);POWERS.step(g,DT);g.restore();g.globalAlpha=1;g.globalCompositeOperation='source-over'}
/** Fires throw sparks that rise and die. */
function glowFires(){if(!LV||SALT.wet()||FOUNDRY.here())return;for(const r of LV.rooms)if(onScreen(r))for(const l of r.posts)if(Math.random()<DT*3.2)FX.put({x:l[0]+R(-.02,.02),y:l[1]+R(-.02,.02),z:46*Z,vx:R(-.05,.09),vy:R(-.07,.03),vz:R(38,85),L:R(.6,1.3),s:R(2,4.2),drag:.985,c:Math.random()<.25?'gold':'ember'})}
