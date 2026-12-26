// The places: ground, walls, things and light, made from the pictures in web/world (rendered by tools/world).
// Everything here only draws. The rooms, halls, pillars and chests come from the rules. Until a zone's pictures
// have loaded, WORLD.ready() is false and the page draws the old way.
const WORLD=(()=>{const ART={/*WORLDART*/},RS=300,TW=4,TH=2.24;
// base: ground in the middle of a room, side: ground that creeps in from the edges, out: beyond the walls (and how dark)
// air: the faint cold light everywhere; lamp: color and reach of the lights; ash: what drifts in the air
const ZONES={
ASHFORD_FIELDS:{sky:['#7ea2ff',.75],s:'field',base:'path',side:'field',out:'field',dark:.62,air:'#4d5f8e',lamp:['#ffb066',1.18],fire:[.74,-1.2],ash:['#b9b4ae',.5],fog:'#8fa0c0',fogK:.10,walls:[0,1,0,2,1,0],hall:[2,1],far:['o0','o1','o2','o3','p1','o0'],n:4},
OLD_MINE:{sky:['#74a4ff',1],s:'mine',base:'mine',side:'mine',out:'rock',dark:.95,air:'#3d5078',lamp:['#ffc27a',1.12],ash:['#8d97a6',.3],fog:'#6f86a8',fogK:.10,walls:[0,1,0,2,3,1],hall:[1,0],far:['o0','o1'],n:4,rails:1},
BURNED_VILLAGE:{sky:['#7f9cf0',.85],s:'village',base:'cobble',side:'ruin',out:'ruin',dark:.85,air:'#554f72',lamp:['#ff9c58',1.15],fire:[.85,-.22],ash:['#ffa050',.8],fog:'#8a7f88',fogK:.12,walls:[0,1,2,0,1,2],hall:[2,0],far:['o0','o1','o2','o3','o1'],n:4},
ASHFORD:{sky:['#86a6ff',.7],s:'ashford',base:'cobble',side:'field',out:'field',dark:.8,air:'#7d7ba6',lamp:['#ffb56a',1.15],fire:[.6,-1.2],ash:['#c9c4b4',.25],fog:'#9fb0d0',fogK:.10,walls:[0,1,0,2,1,0],hall:[2,1],far:['oak','wood'],n:1},
FORGE_DEPTHS:{sky:['#6d9cff',1.05],s:'forge',base:'slab',side:'slab',out:'lava',dark:.8,air:'#4d4058',lamp:['#ffa04e',1.22],fire:[.72,-1.02],ash:['#ff9a3c',1],fog:'#8a4a2c',fogK:.07,walls:[0,1,0,2,3,0],hall:[0,2],far:['o0','o1','o2','o3'],n:4,seams:1},
WHITE_FORD:{sky:['#bcd4f0',.5],s:'ford',base:'water',side:'ford',out:'ford',dark:.8,air:'#a9b6c6',lamp:['#ffd9a0',.95],ash:['#f2f7fa',.3],fog:'#cfdde6',fogK:.09,walls:[0,1,2,0,1,2],hall:[2,0],far:['o0','o1','o2','o3','o0','p1'],n:6},
MIRROR_PANS:{sky:['#b4cdf0',.6],s:'pans',base:'mirror',side:'pans',out:'pans',foot:'#76859a',soft:1,dark:.70,air:'#8f9db6',lamp:['#ffd9a0',1.05],ash:['#f2f7fa',.22],fog:'#e2ebf2',fogK:.13,walls:[0,1,2,0,1,0],hall:[0,1],far:['o0','o3','o1','o0','o2','p1'],n:6},
ROPE_MILE:{sky:['#a6c6ee',.6],s:'rope',base:'ford',side:'ford',deck:'rope',out:'water',foot:'#2b2723',dark:.46,air:'#8fa3b4',lamp:['#ffd08a',1.12],ash:['#dfe9ee',.4],fog:'#c3d2da',fogK:.12,walls:[0,1,0,2,1,0],hall:[0,1],far:['o0','o1','o2','o0','o1'],n:5},
EMPTY_SLUICE:{sky:['#a6c8ee',.75],s:'sluice',base:'sluice',side:'sluice',out:'water',foot:'#46595f',dark:.5,air:'#7f94a8',lamp:['#ffd08a',1.12],ash:['#dfe9ee',.35],fog:'#c3d6de',fogK:.12,walls:[0,1,2,0,1,2],hall:[0,1],far:['o0','o1','o1'],n:3},
// Act 3: the sea of melt lies under it, the moon looks in through tall windows
BELL_FOUNDRY:{sky:['#8fb2ff',1.1],s:'bells',base:'bells',side:'slab',out:'lava',dark:.9,air:'#565066',lamp:['#ffb066',1.2],ash:['#ffa24a',.8],fog:'#8a5a3c',fogK:.08,walls:[0,1,2,0,1,2],hall:[0,2],far:['o0','o1','o2','o1'],n:10},
// no walls out here, only rails, chains and the melt far below
CHAIN_WALK:{sky:['#8fb2ff',1.15],s:'chains',base:'plate',side:'plate',out:'lava',dark:.86,air:'#5a5068',lamp:['#ffb066',1.2],ash:['#ffa24a',1],fog:'#8a5a3c',fogK:.10,walls:[0,1,0,2,0,1],hall:[0,2],far:['o0','o1','o0','o2'],n:10},
// where the walls of the foundry and the iron of the walks meet
BLACK_BELFRY:{sky:['#86a8ff',.6],s:'bells',base:'plate',side:'slab',out:'lava',dark:.94,air:'#4c4a66',lamp:['#ff9a4a',1.25],ash:['#ffa24a',1.2],fog:'#7a4a34',fogK:.10,walls:[2,1,2,0,2,1],hall:[2,0],far:['o1','o0','o1','o2'],n:10}};
const GLOW={wy1:{FORGE_DEPTHS:['#ffa04a',.95,.25,.2]},wy3:{OLD_MINE:['#5cb4ff',.6,.25,.18]}};const AFAR={BURNED_VILLAGE:{o1:[.7,.1],o3:[.5,.05]},FORGE_DEPTHS:{o0:[.7,.1],o2:[.8,.45]}};GLOW.wy1.BELL_FOUNDRY=['#ffa04a',.95,.135,.2];GLOW.wy2={BELL_FOUNDRY:['#9cc0ff',.85,.385,.24]};GLOW.wy2.CHAIN_WALK=['#ffa04a',.7,.15,.07];GLOW.wy1.BLACK_BELFRY=GLOW.wy1.BELL_FOUNDRY;GLOW.wy2.BLACK_BELFRY=['#9cc0ff',1,.385,.24];AFAR.BLACK_BELFRY={o0:[.8,.12],o1:[.8,.12],o2:[.6,.1]};GLOW.wx2=GLOW.wy2;AFAR.CHAIN_WALK={o0:[.9,.10],o1:[.8,.10],o2:[.6,.1]};AFAR.BELL_FOUNDRY={o0:[.8,.12],o1:[.8,.12],o2:[.6,.1]};GLOW.wx1=GLOW.wy1;GLOW.wx3=GLOW.wy3;
const pic={},cv2=(w,h)=>{const c=document.createElement('canvas');c.width=Math.max(1,Math.ceil(w));c.height=Math.max(1,Math.ceil(h));return c};
let Zn=null,sheet=null,M=null,far=[],bits=[],motes=[],outTile=null,seed=1,rest=0;
const rnd=()=>{seed=seed*16807%2147483647;return seed/2147483647},rr=(a,b)=>a+rnd()*(b-a),any=a=>a[Math.floor(rnd()*a.length)];
const need=n=>{if(pic[n])return pic[n];const i=new Image();pic[n]=i;i.onload=async()=>{try{const b=await createImageBitmap(i);b.ok=1;if(pic[n]===i){b.from=i;pic[n]=b}else b.close()}catch{i.ok=1}};i.src=ART[n].src;return i};
const ground=k=>'g_'+k;
/** Soft round light, painted once per color. */
const lamps={};const lampOf=c=>{let q=lamps[c];if(!q){q=lamps[c]=cv2(128,128);const f=q.getContext('2d'),r=f.createRadialGradient(64,64,0,64,64,64);for(const[p,a]of[[0,1],[.18,.86],[.4,.46],[.65,.16],[.85,.04],[1,0]])r.addColorStop(p,c+Math.round(a*255).toString(16).padStart(2,'0'));f.fillStyle=r;f.fillRect(0,0,128,128)}return q};
/** Cuts a run into pieces that overlap, so any length comes out whole. */
const runs=(a,b,L)=>{const n=Math.max(1,Math.ceil((b-a)/L-.02)),o=[];for(let i=0;i<n;i++)o.push(n>1?a+i*(b-a-L)/(n-1):a);return o};
function plan(){const z=ZONES[V.zone];Zn=z;outTile=null;if(!z||!ART[z.s])return;for(const k in pic)if(![z.s,ground(z.base),ground(z.side),ground(z.out),ground(z.deck||z.base),'chest','flame'].includes(k)){if(pic[k].close)pic[k].close();if(pic[k].from){pic[k].from.onload=null;pic[k].from.src=''}delete pic[k]}
for(const k of new Set([z.s,ground(z.base),ground(z.side),ground(z.out),ground(z.deck||z.base),'chest','flame']))need(k);M=ART[z.s].m;sheet=z.s;
seed=Math.floor(Math.abs(LV.rooms.reduce((s,r)=>s+r.x0*7919+r.y1*104729,17))*1000)%2147483000+1;
bits=[];far=[];const put=(n,x,y,key,o={})=>{if(M[n])bits.push({n,x,y,key,a:1,...o})};
const cuts=(r,side,back)=>LV.halls.filter(h=>{const v=h.x1-h.x0<h.y1-h.y0;return side==='y'?v&&(back?Math.abs(h.y1-.14-r.y0):Math.abs(h.y0+.14-r.y1))<.02&&h.x0>=r.x0-.01&&h.x1<=r.x1+.01:!v&&(back?Math.abs(h.x1-.14-r.x0):Math.abs(h.x0+.14-r.x1))<.02&&h.y0>=r.y0-.01&&h.y1<=r.y1+.01}).map(h=>side==='y'?[h.x0,h.x1]:[h.y0,h.y1])[0];
const back=(side,at,a,b,list,small)=>{if(b-a<.05)return;const big=b-a>=.5&&!small,L=big?.5:.25;for(const p of runs(a,b,L)){const v=any(list),n='w'+side+(big?v:Math.min(1,v)+'h');put(M[n]?n:'w'+side+(big?0:'0h'),side==='y'?p:at,side==='y'?at:p,p+at,{wall:side,L})}};
const front=(side,at,a,b)=>{if(b-a<.05)return;for(const p of runs(a,b,.25))put('f'+side+(rnd()<.6?0:1),side==='y'?p:at,side==='y'?at:p,p+at+.25,{low:1})};
const post=(x,y)=>put('post',x-.03,y-.03,x+y-.02,{}),corner=(x,y)=>M.cap?put('cap',x-.03,y-.03,x+y-.02,{}):post(x,y);
for(const r of LV.rooms){r.wx=r.wy=null;for(const side of['y','x']){const a=side==='y'?r.x0:r.y0,b=side==='y'?r.x1:r.y1;
const c=cuts(r,side,1),at=side==='y'?r.y0:r.x0;r['w'+side]=c;if(c){back(side,at,a,c[0],z.walls);back(side,at,c[1],b,z.walls);for(const q of c)side==='y'?post(q+(q===c[0]?-.03:.05),at):post(at,q+(q===c[0]?-.03:.05))}else back(side,at,a,b,z.walls);
const f=cuts(r,side,0),at2=side==='y'?r.y1:r.x1;if(f){front(side,at2,a,f[0]);front(side,at2,f[1],side==='y'?b+.06:b)}else front(side,at2,a,side==='y'?b+.06:b)}
corner(r.x0,r.y0);corner(r.x1+.03,r.y0);const lumps=(V.crusts||[]).concat(V.mouths||[],V.pours||[]);corner(r.x0,r.y1+.03);if(V.zone==='ASHFORD'){r.posts=HUB.posts;for(const[n,x,y]of HUB.things)put(n,x,y,x+y+(n==='gate'?.02:0),{prop:1});continue}
// things stand along the back walls, clear of the doors, the lights and each other
const taken=[];const many=r.kind==='TREASURE'?2:Math.round((r.x1-r.x0+r.y1-r.y0)*1.35);for(let i=0;i<many*3;i++){const side=rnd()<.5?'y':'x',a=side==='y'?r.x0:r.y0,b=side==='y'?r.x1:r.y1,p=rr(a+.29,b-.2),c=r['w'+side];if(c&&p>c[0]-.17&&p<c[1]+.17||taken.some(t=>t[0]===side&&Math.abs(t[1]-p)<.3)||taken.length>=many||lumps.some(q=>Math.hypot(q.x-(side==='y'?p:r.x0+.055),q.y-(side==='y'?r.y0+.055:p))<.3))continue;taken.push([side,p]);
const n='p'+Math.floor(rnd()*z.n),x=side==='y'?p:r.x0+.055,y=side==='y'?r.y0+.055:p;put(n,x,y,x+y-.03,{prop:1})}}
for(const h of LV.halls){const v=h.y1-h.y0>h.x1-h.x0;if(v){back('x',h.x0,h.y0+.16,h.y1-.16,z.hall);front('x',h.x1,h.y0+.16,h.y1-.16)}else{back('y',h.y0,h.x0+.16,h.x1-.16,z.hall);front('y',h.y1,h.x0+.16,h.x1-.16)}}
// beyond the walls: only where nothing can stand in front of a floor
const floor=[...LV.rooms,...LV.halls],on=(x,y,m)=>floor.some(r=>x>r.x0-m&&x<r.x1+m&&y>r.y0-m&&y<r.y1+m);
for(const r of LV.rooms)for(let i=0;i<26;i++){const x=rr(r.x0-1,r.x1+.7),y=rr(r.y0-1,r.y1+.7),n=any(z.far),h=M[n]?M[n][5]/RS/.56/2+.1:9;let ok=!on(x,y,.24);for(let t=.1;ok&&t<h;t+=.12)if(on(x-t,y-t,.1)||M[n][2]>220&&(on(x-t+.25,y-t-.25,.05)||on(x-t-.25,y-t+.25,.05)))ok=false;if(ok&&!far.some(q=>Math.hypot(q.x-x,q.y-y)<.42))far.push({n,x,y,key:x+y})}
far.sort((a,b)=>a.key-b.key);for(const q of LV.pillars){q.v=rnd()<.5?0:1}
if(!motes.length)for(let i=0;i<44;i++)motes.push([Math.random(),Math.random(),.4+Math.random()*.9,Math.random()*9])}
const ready=()=>!!(LV&&Zn&&M&&[sheet,ground(Zn.base),ground(Zn.side),ground(Zn.out),ground(Zn.deck||Zn.base),'chest','flame'].every(k=>pic[k]&&pic[k].ok));
const stamp=(f,im,m,x,y,q)=>f.drawImage(im,m[0],m[1],m[2],m[3],x-m[4]*q,y-m[5]*q,m[2]*q,m[3]*q);
const shot=(n,x,y,k=1)=>stamp(g,pic[sheet],M[n],sx(x,y),sy(x,y),S/RS*k);
const seen=(X,Y,m,q)=>X-m[4]*q<sw&&X+(m[2]-m[4])*q>0&&Y-m[5]*q<sh&&Y+(m[3]-m[5])*q>0;
/** The floor of one room or hall, painted once: ground, patches, worn edges, what lies about. */
function paint(r){const q=S*Math.min(2,dpr),w=r.x1-r.x0,h=r.y1-r.y0,W=Math.ceil((w+h)*q),H=Math.ceil((w+h)*q*K),c=cv2(W,H),f=c.getContext('2d'),X=(x,y)=>(x-y-r.x0+r.y1)*q,Y=(x,y)=>(x+y-r.x0-r.y0)*q*K;seed=Math.floor(Math.abs(r.x0*7727+r.y0*3331)*1000)%2147480000+7;
const deck=Zn.deck&&!r.kind;const fill=(t,n,over)=>{if(over){// planks lie across the way he walks, so for one of the two directions the picture is mirrored
const i=pic[ground(n)],p=t.createPattern(i,'repeat'),k=TW*q/i.width,v=TH*q/i.height,o=[X(0,0),Y(0,0)];t.save();t.setTransform(-k,0,0,v,o[0]+TW*q/2,o[1]-TH*q/2);t.fillStyle=p;t.fillRect((o[0]+TW*q/2-W)/k,-(o[1]-TH*q/2)/v,W/k,H/v);t.restore();return}const i=pic[ground(n)],p=t.createPattern(i,'repeat'),k=TW*q/i.width,o=[X(0,0),Y(0,0)];t.save();t.setTransform(k,0,0,TH*q/i.height,o[0]-TW*q/2,o[1]-TH*q/2);t.fillStyle=p;t.fillRect(-(o[0]-TW*q/2)/k,-(o[1]-TH*q/2)*i.height/(TH*q),W/k,H*i.height/(TH*q));t.restore()};
f.save();f.beginPath();f.moveTo(X(r.x0,r.y0),0);f.lineTo(W,Y(r.x1,r.y0));f.lineTo(X(r.x1,r.y1),H);f.lineTo(0,Y(r.x0,r.y1));f.closePath();f.clip();fill(f,deck?Zn.deck:Zn.base,deck&&w>h);
const blob=lampOf('#000000');
if(Zn.side!==Zn.base&&!deck){const t=cv2(W,H),e=t.getContext('2d'),m=(x,y,R)=>{e.drawImage(blob,X(x,y)-R*q,Y(x,y)-R*q*K,R*2*q,R*2*q*K)},hall=!r.kind;for(const[ax,ay,bx,by]of[[r.x0,r.y0,r.x1,r.y0],[r.x0,r.y0,r.x0,r.y1],[r.x0,r.y1,r.x1,r.y1],[r.x1,r.y0,r.x1,r.y1]]){if(hall&&(w>h?ax===bx:ay===by))continue;const n=Math.ceil(Math.hypot(bx-ax,by-ay)/.09);for(let i=0;i<=n;i++){const k=i/n,R=hall?rr(.08,.15):rr(.12,.34);m(ax+(bx-ax)*k,ay+(by-ay)*k,R);if(rnd()<.5)m(ax+(bx-ax)*k,ay+(by-ay)*k,R*.8)}}
if(!hall)for(let i=0;i<w*h*2.2;i++){const x=rr(r.x0,r.x1),y=rr(r.y0,r.y1);for(let k=0;k<3;k++)m(x+rr(-.12,.12),y+rr(-.12,.12),rr(.1,.24))}
e.globalCompositeOperation='source-in';fill(e,Zn.side);f.drawImage(t,0,0)}
const sq=q/RS,lay=(n,x,y,k=1)=>{if(M[n])stamp(f,pic[sheet],M[n],X(x,y),Y(x,y),sq*k)};if(V.zone==='ASHFORD'&&r.kind)for(const[n,x,y]of HUB.flat)lay(n,x,y);
if(Zn.rails&&!r.kind){const v=h>w;for(const p of v?runs(r.y0,r.y1,.5):runs(r.x0,r.x1,.5))v?lay('dx',(r.x0+r.x1)/2,p):lay('dy',p,(r.y0+r.y1)/2)}
if(Zn.rails&&r.kind)for(const d of['x','y']){const mx=(r.x0+r.x1)/2,my=(r.y0+r.y1)/2;for(const b of[0,1]){const hit=LV.halls.some(l=>d==='y'?l.x1-l.x0<l.y1-l.y0&&l.x0>=r.x0-.01&&l.x1<=r.x1+.01&&(b?Math.abs(l.y1-.14-r.y0):Math.abs(l.y0+.14-r.y1))<.02:l.x1-l.x0>l.y1-l.y0&&l.y0>=r.y0-.01&&l.y1<=r.y1+.01&&(b?Math.abs(l.x1-.14-r.x0):Math.abs(l.x0+.14-r.x1))<.02);if(!hit)continue;
if(d==='y')for(const p of b?runs(r.y0,my-.05,.5):runs(my+.1,r.y1,.5))lay('dx',mx,p);else for(const p of b?runs(r.x0,mx-.05,.5):runs(mx+.1,r.x1,.5))lay('dy',p,my)}}
r.hot=[];if(Zn.seams&&r.kind)for(let i=0;i<3;i++){// cracks in the floor, near the walls, never in the middle
const side=rnd()<.5,x0=side?rr(r.x0+.2,r.x1-.3):any([r.x0+.13,r.x1-.16]),y0=side?any([r.y0+.13,r.y1-.16]):rr(r.y0+.2,r.y1-.3),P=[];const B=[P];const walk=(p,a,n)=>{let x=x0,y=y0;if(p!==P)[x,y]=p.pop();for(let k=0;k<n;k++){p.push([x,y]);x=clamp(x+Math.cos(a)*.03,r.x0+.05,r.x1-.05);y=clamp(y+Math.sin(a)*.03,r.y0+.05,r.y1-.05);a+=(k%2?1:-1)*rr(.1,.9)}};
const a0=side?0:1.57;walk(P,a0+rr(-.2,.2),17);for(const k of[4,8,12]){const b=[P[k]];B.push(b);walk(b,a0+any([-1,1])*rr(.7,1.3),6)}
const line2=(wd,col,al)=>{f.lineCap=f.lineJoin='round';f.strokeStyle=col;f.globalAlpha=al;for(const p of B)for(let k=0;k<p.length-1;k++){f.lineWidth=wd*q*(p===P?1:.6)*(.25+Math.sin((k+.5)/(p.length-1)*(p===P?Math.PI:1.5)+(p===P?0:1.6))*(k%3?.8:1.15));f.beginPath();f.moveTo(X(...p[k]),Y(...p[k]));f.lineTo(X(...p[k+1]),Y(...p[k+1]));f.stroke()}f.globalAlpha=1};line2(.09,'#7a2a08',.12);line2(.055,'#a83a0a',.16);line2(.026,'#0d0706',.9);line2(.015,'#d8560f',1);line2(.007,'#ffc45a',1);r.hot.push(P[8])}
f.fillStyle='rgba(9,9,18,.3)';f.fillRect(0,0,W,H);// the ground stays calmer than what walks on it
if(r.kind){for(let i=0;i<w*h*1.3;i++)lay(rnd()<.35?'b'+(rnd()<.5?0:1):'r'+(rnd()<.5?0:1),rr(r.x0+.2,r.x1-.2),rr(r.y0+.2,r.y1-.2),rr(.55,.9))}
// the walls keep the light out of the corners
f.setTransform(q,q*K,-q,q*K,(r.y1-r.y0)*q,0);const shade=(x,y,W2,H2,gx,gy)=>{const e=f.createLinearGradient(0,0,gx,gy);e.addColorStop(0,'#0009');e.addColorStop(.35,'#0005');e.addColorStop(1,'#0000');f.fillStyle=e;f.fillRect(x,y,W2,H2)};
if(r.kind){for(const[a,b]of r.wy?[[0,r.wy[0]-r.x0],[r.wy[1]-r.x0,w]]:[[0,w]])shade(a,0,b-a,.17,0,.17);for(const[a,b]of r.wx?[[0,r.wx[0]-r.y0],[r.wx[1]-r.y0,h]]:[[0,h]])shade(0,a,.17,b-a,.17,0)}else h>w?shade(0,.14,.12,h-.28,.12,0):shade(.14,0,w-.28,.12,0,.12);
f.restore();f.setTransform(q,q*K,-q,q*K,(r.y1-r.y0)*q,0);
if(Zn.soft&&!r.kind){// still water has no seams: a hall fades in where it lies over the rooms
const v=h>w,L=v?h:w,e=v?f.createLinearGradient(0,0,0,h):f.createLinearGradient(0,0,w,0);e.addColorStop(0,'#0000');e.addColorStop(.13/L,'#000');e.addColorStop(1-.13/L,'#000');e.addColorStop(1,'#0000');f.globalCompositeOperation='destination-in';f.fillStyle=e;f.fillRect(-.01,-.01,w+.02,h+.02);f.globalCompositeOperation='source-over'}return c}
/** Paints one more floor and tells how many are left. Runs behind the loading card, so walking never waits for it. */
function prepare(){if(!ready())return LV&&Zn&&M?99:0;if(!LV.mine){LV.mine=1;for(const r of LV.rooms.concat(LV.halls))r.c=null}const n=LV.rooms.concat(LV.halls).filter(r=>!r.c);if(n.length)n[0].c=paint(n[0]);return Math.max(0,n.length-1)}
/** Everything that lies flat or stands behind the rooms. */
function under(){if(!LV.mine){LV.mine=1;for(const r of LV.rooms.concat(LV.halls))r.c=null}// floors painted the old way while loading
const px=v=>Math.round(v*dpr)/dpr;// whole points: no resampling, and no seams
if(!outTile||outTile.s!==S*dpr){const i=pic[ground(Zn.out)];outTile=cv2(Math.round(TW*S*dpr),Math.round(TH*S*dpr));const f=outTile.getContext('2d');f.drawImage(i,0,0,outTile.width,outTile.height);f.fillStyle=`rgba(5,6,14,${1-Zn.dark})`;f.fillRect(0,0,outTile.width,outTile.height);outTile.s=S*dpr}
const w=outTile.width/dpr,h=outTile.height/dpr,x0=px(((sx(0,0)-w/2)%w+w)%w-w),y0=px(((sy(0,0)-h/2)%h+h)%h-h);for(let y=y0;y<sh;y+=h)if(y+h>0)for(let x=x0;x<sw;x+=w)if(x+w>0)g.drawImage(outTile,x,y,w,h);
const q=S/RS;for(const o of far){const X=sx(o.x,o.y),Y=sy(o.x,o.y),m=M[o.n];if(seen(X,Y,m,q)){g.globalAlpha=.9;stamp(g,pic[sheet],m,X,Y,q)}}g.globalAlpha=1;
const all=LV.halls.concat(LV.rooms).filter(onScreen),e=.05;for(const r of all)poly(Zn.foot||'#0b0a0e',sx(r.x0-e,r.y0-e),sy(r.x0-e,r.y0-e),sx(r.x1+e,r.y0-e),sy(r.x1+e,r.y0-e),sx(r.x1+e,r.y1+e),sy(r.x1+e,r.y1+e),sx(r.x0-e,r.y1+e),sy(r.x0-e,r.y1+e));// footing, so nothing shines through under the walls
const off=r=>Math.hypot(Math.max(r.x0-V.p.x,0,V.p.x-r.x1),Math.max(r.y0-V.p.y,0,V.p.y-r.y1));if(rest%30===7)for(const[i,r]of LV.rooms.entries())if(r.c&&V.cleared.includes(i)&&off(r)>6){r.c.width=0;r.c=null}// a cleared floor far behind him is let go
if(all.every(r=>r.c)){const n=!LV.painted&&LV.rooms.concat(LV.halls).filter(r=>!r.c&&off(r)<5).sort((a,b)=>Math.hypot(a.x0-V.p.x,a.y0-V.p.y)-Math.hypot(b.x0-V.p.x,b.y0-V.p.y))[0];if(n&&++rest%20===0)n.c=paint(n)}// the next room is painted before it is seen
for(const r of all.reverse()){r.c=r.c||paint(r);const k=Math.min(2,dpr);g.drawImage(r.c,px(sx(r.x0,r.y1)),px(sy(r.x0,r.y0)),r.c.width/k,r.c.height/k)}}
/** A wall steps back when somebody is behind it. */
const hides=(b,e)=>{const d=b.wall==='y'?b.y-e.y:b.x-e.x,k=b.wall==='y'?e.x+d-b.x:e.y+d-b.y;return d>-.01&&d<.5&&k>-.12&&k<b.L+.12};
function fire(x,y,up,k){const X=sx(x,y),Y=sy(x,y)+up*S*.2343,w=S*.2*k,h=w*1.5,i=Math.floor(T*15+x*31+y*17&1023)%16;g.globalCompositeOperation='lighter';g.drawImage(pic.flame,i*64,0,64,96,X-w/2,Y-h*.93,w,h);g.globalCompositeOperation='source-over'}
function items(){const v=V,p=v.p,o=[],q=S/RS,who=[p,...v.enemies.filter(e=>!e.sleep)];
for(const b of bits){const X=sx(b.x,b.y),Y=sy(b.x,b.y),m=M[b.n];if(!seen(X,Y,m,q))continue;if(b.wall){const t=who.some(e=>hides(b,e))?.3:1;b.a+=(t-b.a)*.2}else if(m[3]*q>46*Z){const dx=sx(p.x,p.y)-X,dy=sy(p.x,p.y)-Y,over=b.x+b.y>p.x+p.y&&dx>-m[4]*q*.8&&dx<(m[2]-m[4])*q*.8&&-dy<m[5]*q*.95;b.a+=((over?.32:1)-b.a)*(1-Math.exp(-12*DT))}o.push([b.key,()=>{if(b.a<.98)g.globalAlpha=b.a;stamp(g,pic[sheet],m,X,Y,q);g.globalAlpha=1}])}
for(const r of LV.rooms)if(onScreen(r))for(const l of r.posts)o.push([l[0]+l[1],()=>{shot('light',...l,.9);if(Zn.fire)fire(l[0],l[1],Zn.fire[1]*.9,Zn.fire[0])}]);
for(const l of LV.pillars)o.push([l.x+l.y,()=>shot('pil'+(l.v||0),l.x,l.y)]);
for(const c of v.chests)o.push([c.x+c.y,()=>{const m=ART.chest.m[c.open?'open':'closed'];stamp(g,pic.chest,m,sx(c.x,c.y),sy(c.x,c.y),q)}]);
if(V.zone==='ASHFORD')o.push(...folkItems());for(const e of v.enemies)o.push([e.x+e.y,()=>enemy(e)]);for(const d of deaths)if(d.t<6)o.push([d.x+d.y-(d.t>.6?.25:.01),()=>drawDeath(d)]);o.push([p.x+p.y,knightNow],...STORM.items(),...SALT.items(),...MIRE.items(),...FLOOD.items(),...FOUNDRY.items());
return o.sort((a,b)=>a[0]-b[0])}
/** Colored light is multiplied over the picture: faint and cold everywhere, warm where something burns. */
let lm=null,l2=null,edgeDark=null;
/** Moonlight that falls in where the roof or the clouds have broken: a cold pool on the floor, a beam over it, dust in the beam. */
const beams={};const beamOf=c=>{let q=beams[c];if(!q){q=beams[c]=cv2(96,160);const f=q.getContext('2d'),im=f.createImageData(96,160),n=[1,3,5].map(i=>parseInt(c.slice(i,i+2),16));for(let y=0;y<160;y++)for(let x=0;x<96;x++){const v=y/159,u=(x/95-.5)*2/(.62+.36*v),e=Math.max(0,1-u*u);const a=e*e*(.62+.24*Math.sin(u*9+1)+.14*Math.sin(u*21))*Math.min(1,v*2.2)*Math.min(1,(1-v)*3.4),i=(y*96+x)*4;im.data[i]=n[0];im.data[i+1]=n[1];im.data[i+2]=n[2];im.data[i+3]=Math.max(0,a)*255}f.putImageData(im,0,0)}return q};
const moonAt=r=>{if(!r.moon){const w=r.x1-r.x0,h=r.y1-r.y0,k=Math.abs(Math.sin(r.x0*12.9+r.y0*78.2)*437.5)%1,m=Math.abs(Math.sin(r.x0*39.3+r.y0*11.1)*917.3)%1;r.moon=w<1.1||h<1.1?[]:[[r.x0+w*(.26+.2*k),r.y0+h*(.26+.2*m),1.05]];if(w*h>5)r.moon.push([r.x0+w*(.6+.16*m),r.y0+h*(.56+.18*k),.8])}return r.moon};
function light(){const v=V,p=v.p,W=Math.ceil(sw/4),H=Math.ceil(sh/4);if(!lm||lm.width!==W||lm.height!==H){lm=cv2(W,H);l2=lm.getContext('2d');edgeDark=l2.createRadialGradient(W/2,H/2,Math.max(W,H)*.40,W/2,H/2,Math.max(W,H)*.80);edgeDark.addColorStop(0,'#0000');edgeDark.addColorStop(1,'#000a')}const d=l2;d.globalCompositeOperation='source-over';d.globalAlpha=1;d.fillStyle=Zn.air;d.fillRect(0,0,W,H);d.globalCompositeOperation='lighter';
const L=(c,x,y,r,k=1,flat=.8)=>{x/=4;y/=4;r/=4;if(x+r<0||y+r<0||x-r>W||y-r>H)return;d.globalAlpha=k;d.drawImage(lampOf(c),x-r,y-r*flat,r*2,r*2*flat)};
const wrap=(v,m)=>((v%m)+m)%m;for(let i=0;i<4;i++){const r=S*(1+.25*i);L(Zn.fog,wrap(i*197+T*(5+i*1.6)-camX,sw+r*2)-r,wrap(i*263+Math.sin(T*.13+i)*30-camY,sh+r*2)-r,r,Zn.fogK*2.2,.55)}// pale drifts of fog
const halo=[],moon=[];for(const r of LV.rooms)if(onScreen(r)){for(const m of moonAt(r)){const X=sx(m[0],m[1]),Y=sy(m[0],m[1]),R=S*m[2],k=Zn.sky[1]*(.92+.08*Math.sin(T*.5+m[0]*7));if(X<-R||X>sw+R||Y<-R||Y>sh+R*2.6)continue;L(Zn.sky[0],X,Y,R*.95,.95*k,.62);moon.push([X,Y,R,k,m[0]*31])}for(const l of r.posts){const X=sx(...l),Y=sy(...l),f=.94+.06*Math.sin(T*9+l[0]*7)+.04*Math.sin(T*23+l[1]*5);L(Zn.lamp[0],X,Y-.1*S,S*Zn.lamp[1]*f,.95);halo.push([X+(Zn.s==='mine'?.075*S:0),Y+(Zn.fire?Zn.fire[1]*.21*S:-.24*S)-.05*S,f])}for(const h of r.hot||[])L('#ff9040',sx(...h),sy(...h),S*.42,.8)}
for(const b of bits){const e=GLOW[b.n]&&GLOW[b.n][V.zone];if(e&&b.wall){const X=sx(b.wall==='y'?b.x+e[2]:b.x,b.wall==='y'?b.y:b.y+e[2]),Y=sy(b.wall==='y'?b.x+e[2]:b.x,b.wall==='y'?b.y:b.y+e[2]);L(e[0],X,Y-e[3]*S*.6,S*e[1],.9+.08*Math.sin(T*5+b.x*9))}}
if(V.zone==='ASHFORD')for(const[c,x,y,up,r,k]of HUB.lamps)L(c,sx(x,y),sy(x,y)-up*S,S*r*(1+.03*Math.sin(T*8+x*9)),k);const fg=AFAR[V.zone];if(fg)for(const o of far){const e=fg[o.n];if(e)L('#ff8a3c',sx(o.x,o.y),sy(o.x,o.y)-e[1]*S,S*e[0],.75+.1*Math.sin(T*6+o.x*9))}
SALT.lights(L);FLOOD.lights(L);FOUNDRY.lights(L);MOTHER.lights(L);for(const c of v.chests)if(!c.open)L('#ffd890',sx(c.x,c.y),sy(c.x,c.y),S*.6,.9);
// the hero carries the best light, and whoever is awake is never lost in the dark
const X=sx(p.x,p.y),Y=sy(p.x,p.y);L('#ffdfb8',X,Y-14,S*(1.75+.03*Math.sin(T*7)+.02*Math.sin(T*17)),1);L('#fff4e6',X,Y-24*Z,S*.4,1,1.2);
for(const e of v.enemies){if(e.under)continue;if(!e.sleep)L('#d8d4e0',sx(e.x,e.y),sy(e.x,e.y)-20*Z,S*.42,.5,1);if(e.tel>0)L('#ffffff',sx(e.x,e.y),sy(e.x,e.y),S*e.telR*2.4,1)}
for(const l of v.loot)L('#fff0d0',sx(l.x,l.y),sy(l.x,l.y),S*.45,.9);for(const w of v.flames)L('#ffb060',sx(w.x,w.y),sy(w.x,w.y),S*1.5,1);FX.lights(L);if(quenched)L('#ffd9a8',sx(quenched.x,quenched.y),sy(quenched.x,quenched.y),S*(1.6+quenched.st*.5),1);
d.globalAlpha=1;d.globalCompositeOperation='source-over';d.fillStyle=edgeDark;d.fillRect(0,0,W,H);g.globalCompositeOperation='multiply';g.drawImage(lm,0,0,sw,sh);g.globalCompositeOperation='lighter';for(const[x,y,f]of halo){const r=S*.5*f;g.globalAlpha=.42;g.drawImage(lampOf(SALT.wet()?'#c8a070':'#c8641e'),x-r,y-r,r*2,r*2)}for(const[X,Y,R,k,n]of moon){g.globalAlpha=.55*k;g.save();g.transform(1,0,-.22,1,X,Y);g.drawImage(beamOf(Zn.sky[0]),-R*.7,-R*2.6,R*1.4,R*2.85);g.restore();g.fillStyle='#cfe0ff';for(let i=0;i<9;i++){const u=((i*.37+n+T*.021*(1+i%3))%1+1)%1,a=Math.sin(i*2.4+n)*.52,y=-u*R*2.1;g.globalAlpha=.5*k*Math.sin(u*Math.PI)*(.6+.4*Math.sin(T*1.3+i*2));g.fillRect(X+a*R+Math.sin(T*.4+i)*5-y*.22,Y+y+R*.1,1.6,1.6)}}
if(api.hero){g.globalAlpha=.09;g.save();lean(heroLean.X,heroLean.Y,heroLean);for(const c of api.hero)g.drawImage(...c);g.restore();api.last=api.hero;api.hero=null}// the hero stands out from any ground
g.globalAlpha=1;g.globalCompositeOperation='source-over';drawSteam();air();MIRE.mist();SALT.rain()}
/** Ash or sparks in the air. */
function air(){const wrap=(v,m)=>((v%m)+m)%m;const[c,k]=Zn.ash,hot=c[1]==='f';g.fillStyle=c;if(hot)g.globalCompositeOperation='lighter';for(const m of motes){const s=m[2],x=wrap(m[0]*sw+Math.sin(T*.7*s+m[3])*22-camX*s+T*9*s,sw),y=wrap(m[1]*sh+(hot?-1:1)*T*(hot?34:15)*s-camY*s,sh),w=(hot?1.5:1.9)*s;g.globalAlpha=k*(.35+.3*Math.sin(T*(hot?5:1)*s+m[3]))*s;g.fillRect(x,y,w,w)}g.globalAlpha=1;g.globalCompositeOperation='source-over'}
const chest=(x,y,open)=>{const m=ART.chest.m[open?'open':'closed'];stamp(g,pic.chest,m,sx(x,y),sy(x,y),S/RS*1.35)};const api={shot:(n,x,y,k)=>{if(M&&M[n]&&pic[sheet])shot(n,x,y,k)},chest,prepare,plan,ready,under,items,light,hero:null};return api})();
