/* What helmets and rings do, shown in the fight (the rules are in TraitRules.kt). Bronze, gold, blue and white, never red: red is danger. Ideas and pictures by Grok. */
const HEADHAND=(()=>{let key='',was={},rings=[],bits=[];
const ring=(x,y,r,c,L=.6,w=5,flat=0)=>{rings.push({x,y,r,c,L,w,flat,t:0});while(rings.length>8)rings.shift()};
/** Splinters of bronze that crack loose above him and fall. */
const crack=(n,c)=>{for(let i=0;i<n;i++)bits.push({a:R(0,TAU),v:R(.2,.7),z:R(34,52),t:0,L:R(.5,.8),s:R(2.5,5),c});while(bits.length>40)bits.shift()};
function watch(){if(!V||!V.p.worn||V.phase!=='PLAYING')return;const p=V.p,o=was;if(key!==V.zone+runNo){key=V.zone+runNo;rings.length=bits.length=0;was={q:p.quenches,...p};return}
if(p.quenches>o.quenches){const at=[p.quenchX??p.x,p.quenchY??p.y];if(p.worn.QUENCH_BELL!==undefined){const fresh=o.sinceKill<=1;ring(...at,o.quenchR,fresh?'#ffd48a':'#8d8478',fresh?.75:.4,fresh?7:3,!fresh);if(fresh)VOICES.say('bell_toll',.45,.3,1.6)}if(o.rebound)ring(...at,o.quenchR,'#ffe2a8',.55,5);if(o.hold>.1)ring(...at,o.quenchR*.9,'#eef6ff',.6,3+8*o.hold)}
if(p.lid&&!o.lid)ring(p.x,p.y,.2,'#e0b878',.45,4);if(o.lid&&!p.lid&&p.quenches===o.quenches){crack(9,'#c79a58');VOICES.say('shield_block',.9,.1)}
if(p.temper>o.temper)ring(p.x,p.y,.17,'#7fc0ff',.4,4);if(p.worn.THIRD_BLOW!==undefined&&o.studs===2&&p.studs===0&&p.heat>o.heat){ring(p.x,p.y,.24,'#fff0c4',.35,6);crack(5,'#ffe0a0')}
if(p.worn.TEMPER_CROWN!==undefined&&o.folds>5&&p.folds===0&&p.quenches===o.quenches)crack(12,'#d2a55e');was={...p}}
function floor(){if(!V||!V.p.worn||inHub())return;const p=V.p,X=sx(p.x,p.y),Y=sy(p.x,p.y);
for(let i=rings.length;i--;){const q=rings[i];q.t+=DT;const k=q.t/q.L;if(k>=1){rings.splice(i,1);continue}const r=S*Q*q.r*(q.flat?.6+.4*k:Math.sqrt(k));g.globalCompositeOperation='lighter';g.globalAlpha=(1-k)*.85;g.strokeStyle=q.c;g.lineWidth=q.w*(1-k*.6);g.beginPath();g.ellipse(sx(q.x,q.y),sy(q.x,q.y),r,r*K,0,0,TAU);g.stroke();g.globalCompositeOperation='source-over'}
// calm marks that last as long as the rule does
const calm=(r,c,a,dash)=>{g.globalAlpha=a;g.strokeStyle=c;g.lineWidth=2;if(dash){g.setLineDash(dash);g.lineDashOffset=-T*20}g.beginPath();g.ellipse(X,Y,S*Q*r,S*Q*r*K,0,0,TAU);g.stroke();g.setLineDash([])};
if(p.lid)calm(.125,'#e6bd7c',.8);if(p.temper>0)for(let i=0;i<p.temper;i++)calm(.10+.025*i,'#7fc0ff',.75,[7,6]);if(p.rebound)calm(.15,'#ffe2a8',.35+.3*Math.sin(T*14));if(p.hold>0)calm(.11+.10*p.hold,'#f3f8ff',.3+.6*p.hold/.75);
if(p.worn.NEAR_COAL!==undefined&&p.warmed){g.globalCompositeOperation='lighter';g.globalAlpha=.22+.05*Math.sin(T*4);const r=S*.16;g.drawImage(glowOf('#ffb050'),X-r,Y-r*K,r*2,r*2*K);g.globalCompositeOperation='source-over'}g.globalAlpha=1}
function above(){if(!V||!V.p.worn||inHub())return;const p=V.p,X=sx(p.x,p.y),Y=sy(p.x,p.y);
for(let i=bits.length;i--;){const b=bits[i];b.t+=DT;const k=b.t/b.L;if(k>=1){bits.splice(i,1);continue}const x=X+Math.cos(b.a)*b.v*S*k*.5,y=Y+Math.sin(b.a)*b.v*S*K*k*.5-(b.z*(1-k*k*1.1))*Z;g.globalAlpha=1-k*k;poly(b.c,x-b.s,y,x,y-b.s*.7,x+b.s,y+b.s*.3,x,y+b.s*.8)}
// the notches of the crown behind his head, one for each fold above five
if(p.worn.TEMPER_CROWN!==undefined&&p.folds>5)for(let i=0;i<p.folds-5;i++){const a=-Math.PI/2+(i-(p.folds-6)/2)*.7,x=X+Math.cos(a)*17*Z,y=Y-50*Z+Math.sin(a)*15*Z;g.globalAlpha=.95;poly('#ffdf9a',x-3*Z,y+4*Z,x-2*Z,y-6*Z,x+2*Z,y-6*Z,x+3*Z,y+4*Z)}
if(p.worn.THIRD_BLOW!==undefined&&p.studs>0)for(let i=0;i<p.studs;i++){const x=X+(i-.5)*11*Z,y=Y-66*Z;g.globalAlpha=1;ell(x,y,3.6*Z,3.6*Z,'#2a1a0c');ell(x,y,2.7*Z,2.7*Z,'#d8a860')}g.globalAlpha=1}
return{watch,floor,above}})();
