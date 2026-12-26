/* Emberforge — Canvas 2D. Positions are screen pixels at the feet. Time in seconds.
   FORGEFX.hit(x,y,damage,critical,stage)
   FORGEFX.quench(x,y,reach,stage,folds)
   FORGEFX.draw(g,x,y,stage,folds,dt,zoom)
   Call draw once per frame after STORMS.step and before warning rings and hero. */
window.FORGEFX=(()=>{
 'use strict';
 const {sin,cos,min,max,PI}=Math,T=2*PI;
 const ink=['#9cddff','#ff3a22','#ff9228','#fff5c8'];
 const ease=v=>1-(1-v)**3;
 const reduced=window.matchMedia('(prefers-reduced-motion: reduce)');
 const flares=[...ink,'#7deaff'].map(c=>{
  const a=document.createElement('canvas');a.width=a.height=64;
  const g=a.getContext('2d'),f=g.createRadialGradient(32,32,0,32,32,32);
  f.addColorStop(0,c);f.addColorStop(.28,c+'88');f.addColorStop(1,c+'00');
  g.fillStyle=f;g.fillRect(0,0,64,64);return a;
 });
 function glow(g,i,x,y,w,h=w){g.drawImage(flares[i],x-w/2,y-h/2,w,h)}
 const cuts=Array.from({length:10},()=>({age:2}));
 let cursor=0,time=0,wave=null;
 function hit(x,y,amount,crit,stage){
  const n=cursor++%cuts.length;
  Object.assign(cuts[n],{x,y,amount,crit,s:stage,age:0,side:n%2?1:-1});
 }
 function quench(x,y,r,stage,folds){
  if(stage<1)return;
  wave={x,y,r,s:stage,n:stage===3?min(5,max(0,folds)):0,age:0};
 }
 function facet(g,c,...pts){
  const p=new Path2D();p.moveTo(pts[0],pts[1]);
  for(let i=2;i<pts.length;i+=2)p.lineTo(pts[i],pts[i+1]);
  p.closePath();g.fillStyle=c;g.fill(p);
 }
 function wings(g,x,y,folds,z){
  g.save();g.translate(x,y-30*z);g.scale(z,z);
  for(const d of [-1,1]){
   g.save();g.scale(d,1);
   const wave=reduced.matches?0:sin(time*4)*.06;
   g.rotate(wave);
   for(let j=folds-1;j>=0;j--){
    const len=47+folds*6-j*5;
    g.save();g.translate(7,4);g.rotate(-.8+j*.27);
    g.globalCompositeOperation='lighter';g.globalAlpha=.55;glow(g,2,len*.71,0,len*.88,25);
    g.globalAlpha=1;g.globalCompositeOperation='source-over';
    facet(g,'#ff842b',1,0,len*.53,-10,len,-5,len*.74,3,len*.38,7);
    facet(g,'#211821',3,0,len*.51,-8,len-5,-5,len*.69,2,len*.38,5);
    facet(g,'#754239',len*.43,-1,len*.54,-8,len-6,-5);
    facet(g,'#fff4c4',6,1,len*.43,-3,len*.57,-2,len,-5,len*.61,0,len*.45,-1);
    g.restore();
   }
   g.restore();
  }
  g.restore();
 }
 function discharge(g,w,z){
  const u=w.age,phase=min(1,max(0,(u-.12)/.58)),fade=1-phase*phase;
  g.save();g.translate(w.x,w.y);g.scale(1,.56);g.globalCompositeOperation='lighter';
  const radius=u<.12?95*z*(1-u*6):24*z+(w.r-24*z)*ease(phase);
  g.globalAlpha=fade*(reduced.matches?.45:.9);
  for(let i=0;i<3;i++){
   const p=new Path2D();p.arc(0,0,radius*(1-i*.055),0,T);
   g.strokeStyle=i===0?'#fff5d5':i===1?ink[w.s]:'#76dafa';
   g.lineWidth=z*(i===1?6:1.6);g.stroke(p);
  }
  const count=10+2*w.n;
  for(let i=0;i<count;i++){
   g.rotate(T/count);
   glow(g,w.s,radius,0,42*z,22*z);
   if(u>.12){
    const l=z*(17+w.n*4)*(1-phase);
    facet(g,ink[w.s],radius-l,-4*z,radius+l*.58,0,radius-l,4*z,radius-l*.5,0);
    if(w.s===3)glow(g,4,radius*.84,0,55*z,21*z);
    if(w.s===2)facet(g,'#ffbe64',radius-12,-6,radius+8,0,radius-4,9);
   }
  }
  g.restore();
  if(w.s===3 && u>.17){
   g.save();g.globalCompositeOperation='lighter';
   g.globalAlpha=.36*sin(phase*PI);
   for(let i=0;i<12;i++){
    const a=i*T/12,b=w.r*.58;
    glow(g,4,w.x+cos(a)*b,w.y+sin(a)*b*.56-55*z*phase,38*z,100*z*phase);
   }
   g.restore();
  }
 }
 function draw(g,x,y,stage,folds,dt,z=1){
  time+=dt;g.save();g.globalAlpha=1;g.globalCompositeOperation='source-over';
  if(wave){wave.age+=dt;if(wave.age<.7)discharge(g,wave,z);else wave=null}
  if(stage===3&&folds>0)wings(g,x,y,min(5,folds),z);
  for(const h of cuts){
   if(h.age>=.72)continue;
   h.age+=dt;const v=min(1,h.age/.72);
   g.save();g.translate(h.x,h.y-16*z);g.scale(z,z);
   if(v<.26){
    g.save();g.rotate(h.side*.72);g.globalCompositeOperation='lighter';g.globalAlpha=1-v/.26;
    glow(g,h.s,0,0,95,21);
    facet(g,'#fffae5',-38,1,1,-2,38,0,1,3);
    if(h.crit)facet(g,'#ffc450',-2,0,0,-28,3,0,0,28);
    g.restore();
   }
   const size=h.crit?25:17;
   g.translate(h.side*12*v,-17-(reduced.matches?4:39*ease(v)));
   if(h.crit&&!reduced.matches)g.rotate(h.side*.15);
   const scale=1+(h.crit?.38:.15)*max(0,1-v*4);g.scale(scale,scale);
   g.globalAlpha=min(1,(1-v)*3);g.font='900 '+size+'px system-ui';g.textAlign='center';
   g.lineJoin='round';g.lineWidth=4;g.strokeStyle='#140d10';g.fillStyle=h.crit?'#ffcd56':'#fff6dd';
   g.strokeText(h.amount,0,0);g.fillText(h.amount,0,0);
   g.restore();
  }
  g.restore();
 }
 return Object.freeze({hit,quench,draw});
})();
