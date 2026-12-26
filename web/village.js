// Ashford: the square the hero walks in. The floor plan is Village.kt; what stands on it, who lives there and what they do is here.
const HUB={
things:[['house0',-1.08,-1.52],['house1',1.5,-.2],['smithy',-1.55,.55],['stall',1.05,-1.5],['well',.05,.1],['anvil',-.95,.42],['loom',1.35,1.2],['herbs',.5,1.66],['casks',1.72,.62],['wood',-1.68,-.62],['oak',-1.5,1.5],['bench',.75,-.35],['gate',0,-2.0]],
flat:[['cobbles',.05,.55],['cobbles',-.5,.3],['cobbles',.3,-.6],['cobbles',-.1,-1.2],['cobbles',.8,.9],['cobbles',-.7,1.1]],
// colour, place, height above the floor in world units, reach, strength
lamps:[['#ff9a48',-1.42,.72,.12,1.15,1],['#ffb866',-1.05,-1.0,.2,.75,.85],['#ffb866',-.6,-1.05,.2,.6,.8],['#ffb866',1.3,.35,.2,.7,.85],['#ffc478',1.38,-1.25,.3,.7,.95],['#ffb866',.24,-1.92,.35,.62,.95],['#ffb866',-.24,-1.92,.35,.62,.95]],
// fire baskets round the square
posts:[[-.52,-.62],[.68,-.72],[-.3,.78],[.86,.8],[-1.02,1.62],[.9,1.72],[-.42,-1.86],[.42,-1.86]],
sparks:[-1.45,.5]};
const inHub=()=>!!V&&V.zone==='ASHFORD';
/** The people: where they stand, how big, what they are called. walk: a round they make. */
const FOLK=[
{id:'hilda',who:'smith',name:'Hilda',x:-.93,y:.66,face:[.5,.9]},
{id:'bram',who:'merchant',name:'Bram',x:1.05,y:-1.12,face:[-.2,1]},
{id:'vault',chest:1,name:'Vault',x:-.4,y:-1.2},
{id:'edric',who:'elder',name:'Edric',x:.42,y:.22,face:[.1,1]},
{id:'nell',who:'nell',name:'Nell',x:-.15,y:-.62,face:[.5,1]},
{id:'maren',name:'Maren',x:1.12,y:1.05,face:[.9,.5]},
{id:'toby',name:'Toby',x:.2,y:.6,walk:[[.45,.55],[.75,-.05],[.45,-.35],[-.2,-.25],[-.35,.15],[-.1,.55]],pace:.42},
{id:'orvar',name:'Orvar',x:1.52,y:.84,face:[.4,-1]},
{id:'signe',name:'Signe',x:.3,y:1.36,face:[.3,1]},
{id:'knut',name:'Knut',x:-.7,y:1.75,walk:[[-.9,1.78],[-.1,1.8],[-.1,1.55],[-.9,1.5]],pace:.2},
{id:'britta',name:'Britta',size:.62,dog:1,x:-.85,y:1.1,walk:[[-.95,1.05],[-.6,1.2],[-.45,.95],[-.7,.8]],pace:.3}];
const TALK={
maren:["Mind the loose flagstone; it has claimed three ankles this week.","At least the ore dust smells like iron instead of rot now.","Good. Now maybe the roof stops arguing with the wind.","Even my cold toes have run out of complaints. Almost."],
toby:["You look taller from further back, or maybe I am shrinking.","The lantern oil still tastes terrible, I checked.","Hilda smiled once. I think the sky is still there.","I can see my shadow in the sparks. That is a good shadow."],
orvar:["Water stays in the sky; everything else leaks out here.","Timber came back straighter. Shame the math did not.","Right, I suppose I actually have to finish the staves.","Hot enough to season oak without touching a match."],
signe:["Save the heroics for after supper; the broth is thin.","Fewer coughs tonight. Still plenty of stubbornness.","Keep your boots on. Heroes are terrible patients.","Smells like a proper town again, not a wet cellar."],
knut:["Half this wall is held up by habit and spite.","Found three good lintels. Only dropped one on my toe.","Edric asked for straight lines. I gave him polite ones.","Light enough to lay brick without squinting at the dark."],
britta:["Low huff. Tail stays tucked until the iron cools.","One sharp bark at the road, then a long yawn.","Thumps her tail twice and claims the warmest stone.","Chases a stray ember, misses, looks deeply offended."]};
let hubMenu=null,bubble=null,nearest=null,hubAt=0;
/** How far the story has come: 0 arrival, 1 the mine is free, 2 the Warden is dead, 3 the great forge has burned. */
const chapter=m=>m.firing.done?3:m.actDone?2:(m.zones.find(z=>z.id==='OLD_MINE')||{}).done?1:0;
const lives=f=>!f.who||here(hubMenu).some(q=>q.id===f.who);
/** What a neighbour asks for, if anything. */
const favourOf=(f,m=hubMenu)=>{const l=(m.favours||[]).filter(q=>q.giver===f.name);return l.find(q=>q.state!=="DONE")||l[l.length-1]};
const asksNow=f=>(q=>!!q&&(q.state==='OPEN'||q.state==='MET'))(favourOf(f)),wants=f=>f.who?(f.who==='nell'&&asksNow(f)||!met.has(f.who)||hubMenu.quests.some(k=>k.giver.includes(f.name)&&(k.ready||!k.taken))):(q=>!!q&&(q.state==='OPEN'||q.state==='MET'))(favourOf(f));
/** Home. The first time the pictures are fetched behind the painting of the village. */
function goHome(after){G.rest();runNo++;fresh();save();hubMenu=G.menu();bubble=null;nearest=null;FX.clear();for(const f of FOLK){f.px=f.x;f.py=f.y;f.leg=0;f.dir=null;f.wait=0}travel({id:'ASHFORD',title:'Ashford',goal:hubMenu.actDone&&!hubMenu.quests.length?forgeWords(hubMenu.firing):hubMenu.hint},after)}
function hubSheets(){return FOLK.filter(f=>!f.chest).map(f=>fetchSheet(f.id)).every(s=>!s||s.img)}
function hubStep(){if(T-hubAt>1||!hubMenu){hubMenu=G.menu();hubAt=T}const p=V.p;nearest=null;let best=.52;
for(const f of FOLK){if(!lives(f))continue;const d=Math.hypot(f.px-p.x,f.py-p.y),e=d-(f.who?.14:0);if(d<(f.chest?.42:.52)&&e<best){best=e;nearest=f}
if(f.walk){f.moving=false;if(d<.34||bubble&&bubble.f===f){f.look=[p.x-f.px,p.y-f.py]}else if(f.wait>0)f.wait-=DT;else{const t=f.walk[f.leg||0],dx=t[0]-f.px,dy=t[1]-f.py,l=Math.hypot(dx,dy);if(l<.03){f.leg=((f.leg||0)+1)%f.walk.length;if(Math.random()<.45)f.wait=R(.8,2.6)}else{const s=Math.min(l,f.pace*DT);f.px+=dx/l*s;f.py+=dy/l*s;f.gait=(f.gait||0)+s;f.look=[dx,dy];f.moving=true}}}
else f.look=d<.7?[p.x-f.px,p.y-f.py]:f.face}
if(bubble&&(T>bubble.t||Math.hypot(bubble.f.px-p.x,bubble.f.py-p.y)>.75))bubble=null;
if(p.y<-1.86&&Math.abs(p.x)<.42&&!kind)hubExit()}
/** Out through the gate: the next zone, or the choice of all of them. One step back, so that closing does not open it again. */
function hubExit(){open('road')}
function hubAct(){const f=nearest;if(!f)return;if(f.chest){sfx('LOOT_COMMON');open('vault');return}if(f.who&&!(f.who==='nell'&&met.has('nell')&&asksNow(f))){who=f.who;atCounter=false;sfx('LOOT_COMMON');open('talk');return}const q=favourOf(f);if(q&&(q.state==='OPEN'||q.state==='MET')){who=f.id;thanked=null;sfx('LOOT_COMMON');open('favour');return}bubble={f,s:q&&q.state==='TAKEN'?`${q.goal}. In ${q.zone}.`:TALK[f.id][chapter(hubMenu)],t:T+5};sfx('STEP')}
function folkItems(){return FOLK.filter(lives).map(f=>[f.px+f.py,()=>{if(f.chest)return WORLD.chest(f.px,f.py,kind==='vault');const X=sx(f.px,f.py),Y=sy(f.px,f.py),l=f.look||f.face||[0,1];let a=Math.atan2(l[0]-l[1],l[0]+l[1])/(TAU/8);if(f.dir==null)f.dir=a;let q=a-f.dir;q-=Math.round(q/8)*8;f.dir+=q*(1-Math.exp(-7*DT));
blob(X,Y,(f.dog?20:17)*Z*(f.size||1),.95);figure(f.id,f.moving?'run':'idle',f.dir,f.moving?f.gait/((f.dog?.42:.40)*(f.size||1)):T*.42+f.x*3,X,Y,{loop:1,mix:f.moving?0:1,shade:1,size:f.size||1})}])}
/** Names, marks and what they say. Drawn over everything. */
function hubTalk(){for(const f of FOLK){if(!lives(f))continue;const X=sx(f.px,f.py),Y=sy(f.px,f.py)-(f.chest?46:f.dog?34:88)*Z*(f.size||1),on=nearest===f;if(!f.chest&&wants(f)){const b=Math.sin(T*3.4)*3;const r=f.who?11:8.5;ell(X,Y-22+b,r,r,'#1a0d04');ell(X,Y-22+b,r-1.5,r-1.5,f.who?'#ffab58':'#e8dcc0');g.textAlign='center';g.font=`900 ${f.who?15:12}px system-ui`;g.fillStyle='#1a0d04';g.fillText('!',X,Y-(f.who?17:18)+b)}
if(on||f.who||f.chest){g.textAlign='center';g.font=`700 ${on?15:13}px Cinzel,Georgia,serif`;g.lineWidth=3;g.strokeStyle='#05040a';g.strokeText(f.name,X,Y);g.fillStyle=on?'#ffe2b0':'#cbb994';g.fillText(f.name,X,Y)}}
if(!hubMenu.actDone||hubMenu.firing.open){const X=sx(0,-2),Y=WD?Math.max(TOP+62,sy(0,-2)-118*Z):sy(0,-2)-118*Z;g.textAlign='center';g.font='700 14px Cinzel,Georgia,serif';g.lineWidth=3;g.strokeStyle='#05040a';g.strokeText('The road',X,Y);g.fillStyle='#ffd9a0';g.fillText('The road',X,Y)}
if(bubble){const f=bubble.f,W=Math.min(250,sw-40);g.font='500 15px Georgia,serif';const words=bubble.s.split(' '),L=[''];for(const w of words){const t=(L[L.length-1]+' '+w).trim();if(g.measureText(t).width>W-26)L.push(w);else L[L.length-1]=t}
const hh=L.length*20+18,X=clamp(sx(f.px,f.py),W/2+10,sw-W/2-10),Y=Math.max(TOP+80,sy(f.px,f.py)-(f.dog?62:112)*Z*(f.size||1)-hh);g.fillStyle='#120e0bee';g.strokeStyle='#a08657';g.lineWidth=1.5;g.beginPath();g.roundRect(X-W/2,Y,W,hh,5);g.fill();g.stroke();g.textAlign='center';g.fillStyle='#f0e4cd';L.forEach((l,i)=>g.fillText(l,X,Y+23+i*20))}}
const STANDS={smith:'Hilda',merchant:'Bram',elder:'Edric'};
function hubButtons(){const o=[{x:sw-(WD?274:86),y:TOP+(WD?20:126),r:WD?21:19,f:()=>open('pause'),icon:'pause$',glyph:1},{x:sw-(WD?112:34),y:TOP+(WD?20:122),r:WD?23:24,f:()=>open('bag'),icon:'bag',glyph:2,count:V.bag},{x:sw-(WD?166:34),y:TOP+(WD?20:182),r:23,f:()=>open('gems'),icon:'skills',glyph:2,dot:V.gemDot},{x:sw-(WD?220:34),y:TOP+(WD?20:240),r:23,f:()=>open('tree'),icon:'tree',glyph:2,dot:V.treeDot},{...chartSpot(),f:()=>open('road'),icon:'map$',name:'Map',hidden:1}];
if(nearest)o.push({x:sw-74,y:sh-(WD?84:120),r:46,f:hubAct,icon:'talk$',glyph:nearest.chest?2:nearest.dog?4:3,name:nearest.chest?'Open':nearest.dog?'Pat':'Talk',talk:1});return o}
/** Shards under the map, and what to do next along the bottom. */
function hubHud(){const m=hubMenu;g.textAlign='left';g.font='700 15px Cinzel,Georgia,serif';g.lineWidth=3;g.strokeStyle='#05040a';const s=String(m.shards),im=pics.shard;if(im&&im.width)g.drawImage(im,54,TOP+64,20,20);g.strokeText(s,78,TOP+80);g.fillStyle='#ffd27a';g.fillText(s,78,TOP+80);
if(!nearest){const t=m.actDone&&!m.quests.length&&m.zones.every(z=>z.done)?'Ask Hilda about the great forge':m.hint;g.textAlign='center';g.font='600 15px system-ui';g.lineWidth=4;g.strokeText(t,sw/2,sh-34);g.fillStyle='#e9dcc4';g.fillText(t,sw/2,sh-34)}}

let thanked=null;
/** Until a neighbour has a portrait (web/art/people/<id>.webp), the painting of the village stands behind the name. */
const faceOf=f=>pic(ICON[f.id]?f.id:'village',f.name);
/** A neighbour asks for a favour, or gives thanks for one. */
function favourScreen(m){const f=FOLK.find(f=>f.id===who),q=thanked||favourOf(f,m),job={maren:'Weaver',toby:'Edric’s grandson',orvar:'Cooper',signe:'Healer',knut:'Mason',britta:'Dog',nell:'Sluice keeper'}[f.id],done=q.state==='MET',leave=()=>{thanked=null;hubMenu=null;close()};
return h('div',{cls:'screen talk'},h('div',{cls:'face'},faceOf(f),h('div',{},h('h1',{},f.name),txt(job,'kind'))),h('div',{cls:'body'},h('p',{cls:'said'},f.dog?(thanked||done?q.thanks:q.ask):'“'+(thanked||done?q.thanks:q.ask)+'”'),thanked?h('div',{cls:'card on'},h('h2',{},q.gem?'A rare '+q.gem.title+' gem':'1 point for the tree'),h('p',{},q.gem?'Put it in any socket that takes passive gems.':'Spend it whenever you like.')):h('div',{cls:'card on'},h('h2',{},q.title),h('p',{style:'color:var(--ink)'},done?'Done.':`${q.goal}, in one visit to ${q.zone}.`),h('p',{},'Reward: '+q.reward))),
h('div',{cls:'foot'},h('button',{cls:thanked?'main':'',on:leave},thanked||done?'Leave':'Not now'),thanked?h('button',{on:()=>{thanked=null;hubMenu=null;open(q.gem?'gems':'tree')}},q.gem?'Open abilities':'Open the tree'):h('button',{cls:'main',on:()=>{if(done){thanked=q;G.favourDone(q.id);sfx('LEVEL_UP');save();render()}else{G.favour(q.id);sfx('FORGE');save();leave()}}},done?'Take the reward':'I will')))}
