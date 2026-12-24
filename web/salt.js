/* The Salt Stair: rain, rings in the water, the rope of the Tugmussel, and salt that breaks. Everything here only draws.
   Rain, ripples and shards follow Gemini's sketch (docs/from_gemini/salt_effects.html). */
const SALT=(()=>{const rings=[],shards=[],drops=[],told={};let pulled=0,held=-9;
const wet=()=>V&&V.zone==='WHITE_FORD';
for(let i=0;i<60;i++)drops.push([Math.random(),Math.random(),.8+Math.random()*.5]);
const ring=(x,y,r=.16,a=.7)=>{rings.push({x,y,r,a,t:0,L:.45+r*1.4});if(rings.length>48)rings.shift()};
/** A crust that breaks: white pieces fly and lie still. */
function shatter(x,y,n=12,w=1){for(let i=0;i<n;i++){const a=R(0,TAU),v=R(.25,.8)*w;shards.push({x,y,z:R(14,40),vx:Math.cos(a)*v,vy:Math.sin(a)*v,vz:R(60,190),a:R(0,6),w:R(-9,9),s:R(3,7),t:0})}while(shards.length>90)shards.shift()}
function watch(){if(!wet())return;const p=V.p;for(const e of V.enemies){const o=told[e.id];if(o){if(o.shell&&!e.shell)shatter(e.x,e.y,20,1.2);if(!e.sleep&&Math.hypot(e.x-o.x,e.y-o.y)>.10){ring(e.x,e.y,.09*(e.type==='IMP'?.8:1.3),.4);o.x=e.x;o.y=e.y}o.shell=e.shell}else told[e.id]={x:e.x,y:e.y,shell:e.shell}}
if(p.pull&&!pulled){shatter(p.x,p.y,5,.6);ring(p.x,p.y,.3,.9)}if(p.pull)held=T;if(p.pull&&Math.random()<DT*26)ring(p.x,p.y,.13,.7);pulled=!!p.pull;
if(Math.random()<DT*22)ring((camX+R(0,sw)-sw/2)/S/2+(camY+R(0,sh)-sh*.47)/S/K/2,(camY+R(0,sh)-sh*.47)/S/K/2-(camX+R(0,sw)-sw/2)/S/2,R(.03,.06),.45)}
/** Rings lie on the floor, under everybody. */
function floor(){if(!wet()){rings.length=0;return}g.strokeStyle='#e8f6fa';for(let i=rings.length;i--;){const q=rings[i];q.t+=DT;const k=q.t/q.L;if(k>=1){rings.splice(i,1);continue}const r=q.r*S*Q*(.25+.75*Math.sqrt(k));g.globalAlpha=q.a*(1-k);g.lineWidth=1.8*(1-k*.5);g.beginPath();g.ellipse(sx(q.x,q.y),sy(q.x,q.y),r,r*K,0,0,TAU);g.stroke()}g.globalAlpha=1}
/** A knotted rope hanging between two points, tight or slack. */
function rope(x1,y1,x2,y2,sag){const mx=(x1+x2)/2,my=(y1+y2)/2+sag;for(const[c,w]of[['#2c1e0c',7*Z],['#b98f3e',4.8*Z],['#f2d98c',1.5*Z]]){g.strokeStyle=c;g.lineWidth=w;g.lineCap='round';g.beginPath();g.moveTo(x1,y1);g.quadraticCurveTo(mx,my,x2,y2);g.stroke()}const n=Math.max(2,Math.round(Math.hypot(x2-x1,y2-y1)/(17*Z)));for(let i=1;i<n;i++){const k=i/n,u=1-k;ell(u*u*x1+2*u*k*mx+k*k*x2,u*u*y1+2*u*k*my+k*k*y2,3.7*Z,3.1*Z,'#7d5a22')}}
const mouth=(x,y,a)=>[sx(x+Math.cos(a)*.09,y+Math.sin(a)*.09),sy(x+Math.cos(a)*.09,y+Math.sin(a)*.09)-42*Z];
function above(){if(!wet())return;const p=V.p,l=p.pull;if(l){const a=Math.atan2(p.y-l.y,p.x-l.x);rope(...mouth(l.x,l.y,a),sx(p.x,p.y),sy(p.x,p.y)-26*Z,3*Z)}
// a throw that missed: out along the lane, and back again
else if(T-held>1.1)for(const e of V.enemies)if(e.move==='HOOK'&&!(e.tel>0)&&e.rest>.55){const L=e.telLen*Math.sin(Math.min(1,1-(e.rest-.55)/.45)*Math.PI);rope(...mouth(e.x,e.y,e.telA),sx(e.x+Math.cos(e.telA)*L,e.y+Math.sin(e.telA)*L),sy(e.x+Math.cos(e.telA)*L,e.y+Math.sin(e.telA)*L)-8*Z,8*Z)}
for(let i=shards.length;i--;){const q=shards[i];q.t+=DT;if(q.t>1.5){shards.splice(i,1);continue}if(q.z>0||q.vz>0){q.vz-=560*DT;q.z=Math.max(0,q.z+q.vz*DT);q.x+=q.vx*DT;q.y+=q.vy*DT;q.a+=q.w*DT;if(q.z<=0){if(q.vz<-70){q.vz*=-.3;q.vx*=.4;q.vy*=.4}else q.vz=0}}const X=sx(q.x,q.y),Y=sy(q.x,q.y)-q.z*Z,s=q.s*Z*.7,c=Math.cos(q.a)*s,d=Math.sin(q.a)*s;g.globalAlpha=Math.min(1,(1.5-q.t)*3);poly('#f6fbfd',X+c,Y+d*.7,X-d*.6,Y+c*.5,X-c*.8,Y-d*.6);poly('#a9c6d2',X+c,Y+d*.7,X+d*.6,Y-c*.5,X-c*.8,Y-d*.6)}g.globalAlpha=1}
/** Thin silver rain, over the picture. */
function rain(){if(!wet())return;g.strokeStyle='#e6f4fb';g.lineWidth=1.1;g.globalAlpha=.34;g.beginPath();for(const q of drops){q[1]+=DT*2.1*q[2];if(q[1]>1.05){q[1]=-.08;q[0]=Math.random()}const x=((q[0]*sw-camX*.6)%sw+sw)%sw,y=q[1]*sh,l=20*q[2];g.moveTo(x,y);g.lineTo(x-l*.16,y+l)}g.stroke();g.globalAlpha=1}
return{wet,ring,shatter,watch,floor,above,rain}})();
