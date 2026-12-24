// Bladestorm: five hot blades that whirl around the hero. Look and timing from Gemini's study (docs/from_gemini/bladestorm_light.html); bigger blades, and every blade is sorted with the enemies.
const STORM=(()=>{const N=5,W=[null,
{spin:7.5,big:.9,edge:'#ff9a5a',core:'#d8501f',mid:'#8a2410',tip:'#3a0d06',t0:'rgba(200,60,22,.62)',t1:'rgba(120,26,10,.24)',scar:'#8a2910',c:'red'},
{spin:9.5,big:1.05,edge:'#ffe0a0',core:'#ff9d3b',mid:'#cc4e14',tip:'#6e2208',t0:'rgba(250,122,30,.7)',t1:'rgba(176,54,12,.28)',scar:'#c44d12',c:'ember'},
{spin:12.5,big:1.2,edge:'#fffbe8',core:'#ffd888',mid:'#f07a24',tip:'#8f2e08',t0:'rgba(255,168,70,.78)',t1:'rgba(220,84,18,.32)',scar:'#e0701b',c:'white'}];
const blade=c=>{const k=document.createElement('canvas');k.width=192;k.height=96;const q=k.getContext('2d'),y=48,r=q.createLinearGradient(0,y-27,0,y+24);r.addColorStop(0,c.edge);r.addColorStop(.3,c.core);r.addColorStop(.72,c.mid);r.addColorStop(1,c.tip);q.beginPath();q.moveTo(6,y+12);q.quadraticCurveTo(92,y-48,188,y-6);q.quadraticCurveTo(100,y+30,6,y+12);q.closePath();q.fillStyle=r;q.fill();q.strokeStyle='#160604';q.lineWidth=2.5;q.stroke();
q.lineCap='round';q.beginPath();q.moveTo(20,y+4);q.quadraticCurveTo(94,y-41,182,y-7);q.lineWidth=4.5;q.strokeStyle=c.edge;q.stroke();q.beginPath();q.moveTo(40,y+7);q.quadraticCurveTo(100,y-10,158,y-3);q.lineWidth=2;q.strokeStyle=c.tip;q.stroke();return k};
const trail=c=>{const k=document.createElement('canvas');k.width=240;k.height=96;const q=k.getContext('2d'),y=48,r=q.createLinearGradient(0,0,232,0);r.addColorStop(0,'rgba(60,12,4,0)');r.addColorStop(.55,c.t1);r.addColorStop(1,c.t0);q.beginPath();q.moveTo(4,y+26);q.quadraticCurveTo(130,y-26,232,y-20);q.lineTo(226,y+12);q.quadraticCurveTo(120,y+12,4,y+26);q.closePath();q.fillStyle=r;q.fill();return k};
for(const c of W)if(c){c.blade=blade(c);c.trail=trail(c)}
let on=false,out=0,open=0,a=0,at={x:0,y:0,r:.5,st:1},hum=0,scarT=0,cut=0;const scars=[];
function watch(){const w=V.p.whirl,c=W[at.st];if(w){if(!on){on=true;open=0;out=0;hum=0}at={x:w.x,y:w.y,r:w.r,st:w.stage};open=Math.min(1,open+DT/.15);a+=W[at.st].spin*DT;
if(T>hum){hum=T+[0,.27,.21,.16][at.st];cut=cut%3+1;reel('cleave_'+cut,.3+.07*at.st,.8+.1*at.st)}
if(T>scarT){scarT=T+.06;scars.push({x:at.x,y:at.y,r:at.r,a:a+(scars.length%N)*TAU/N-.35,t:0,c:W[at.st].scar});if(scars.length>16)scars.shift()}
for(let i=FX.drip('storm',26+22*at.st);i>0;i--){const q=a+Math.floor(R(0,N))*TAU/N,r=at.r*R(.86,1.02);FX.put({x:at.x+Math.cos(q)*r,y:at.y+Math.sin(q)*r,z:R(12,26),vx:-Math.sin(q)*1.1+Math.cos(q)*.5,vy:Math.cos(q)*1.1+Math.sin(q)*.5,vz:R(10,90),grav:200,s:R(2.5,5),L:R(.2,.45),streak:1,c:at.st>1&&Math.random()<.4?'gold':c.c})}}
else if(on){on=false;out=.001}if(out){out+=DT/.25;a+=W[at.st].spin*DT*.6;if(out>=1)out=0}
for(let i=scars.length-1;i>=0;i--)if((scars[i].t+=DT)>.5)scars.splice(i,1)}
/** One blade at its place on the floor. again: a second coat of light, after the darkness. */
function one(i,again){const c=W[at.st],e=open*(2-open),r=at.r*(on?e:1+out*1.1)*.94,q=a+i*TAU/N,x=at.x+Math.cos(q)*r,y=at.y+Math.sin(q)*r,X=sx(x,y),Y=sy(x,y)-19*Z,t=Math.atan2((Math.cos(q)-Math.sin(q))*K,-Math.sin(q)-Math.cos(q)),far=.8+.2*Math.abs(Math.cos(t)),w=S*Q*Math.min(.7,Math.max(at.r,.42))*.6*c.big*(.4+.6*(on?e:1)),k=on?.35+.65*e:1-out;
g.save();g.translate(X,Y);g.rotate(t);if(!again){g.globalAlpha=k*.85;g.drawImage(c.trail,-w*1.28,-w*.27*far,w*1.4,w*.54*far);g.globalAlpha=k;g.drawImage(c.blade,-w*.52,-w*.25*far,w,w*.5*far)}else{g.globalAlpha=k*(at.st>2?.4:.45);g.drawImage(c.blade,-w*.52,-w*.25*far,w,w*.5*far)}g.restore()}
const live=()=>on||out>0;
const items=()=>live()?Array.from({length:N},(_,i)=>{const q=a+i*TAU/N;return[at.x+at.y+(Math.cos(q)+Math.sin(q))*at.r*.94,()=>one(i)]}):[];
function floor(){if(!scars.length)return;g.save();g.lineCap='round';g.lineWidth=5*Z;for(const s of scars){g.globalAlpha=(1-s.t/.5)*.42;g.strokeStyle=s.c;g.beginPath();for(let i=0;i<=6;i++){const q=s.a+i*.09;g.lineTo(sx(s.x+Math.cos(q)*s.r*.94,s.y+Math.sin(q)*s.r*.94),sy(s.x+Math.cos(q)*s.r*.94,s.y+Math.sin(q)*s.r*.94))}g.stroke()}g.restore()}
function glow(){if(!live())return;g.save();g.globalCompositeOperation='lighter';for(let i=0;i<N;i++)one(i,1);g.restore()}
function lights(L){if(live())L(['','#ff5a28','#ff9438','#ffd9a0'][at.st],sx(at.x,at.y),sy(at.x,at.y),S*(at.r*2.6),on?.95:.95*(1-out))}
return{watch,items,floor,glow,lights}})();
