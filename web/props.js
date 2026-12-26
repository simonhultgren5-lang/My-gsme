// Scenery for the zones. Every prop is drawn as f(g, x, y, s, t): x, y is the ground point in pixels,
// s = 1 fits a hero about 60 px tall, t is seconds. Light comes from the upper left. Nothing here is red.
// PROPS.chest takes a sixth argument: opened. The still part of each prop is painted once and reused as an image;
// only embers, glows and sparks are drawn every frame.
const PROPS=(()=>{let g;const K=.56,OUT='#07060c';
// a runs down to the right, b down to the left, z up
const P=(a,b,z=0)=>[a-b,(a+b)*K-z];
const trace=(p,shut)=>{g.beginPath();g.moveTo(p[0][0],p[0][1]);for(let i=1;i<p.length;i++)g.lineTo(p[i][0],p[i][1]);if(shut)g.closePath()};
const F=(c,...p)=>{trace(p,1);g.fillStyle=c;g.fill()};
const O=(c,...p)=>{F(c,...p);g.strokeStyle=OUT;g.lineWidth=1.8;g.stroke()};
const L=(c,w,...p)=>{trace(p);g.strokeStyle=c;g.lineWidth=w;g.stroke()};
const E=(c,x,y,rx,ry=rx)=>{g.fillStyle=c;g.beginPath();g.ellipse(x,y,rx,ry,0,0,7);g.fill()};
const EO=(c,x,y,rx,ry)=>{E(c,x,y,rx,ry);g.strokeStyle=OUT;g.lineWidth=1.8;g.stroke()};
const shadow=(rx,ry,x=5,y=2)=>E('#0007',x,y,rx,ry);
// a long shadow for things that stand in a row along a
const strip=(a0,a1,b0,b1)=>{F('#0004',P(a0-4,b0-5),P(a1+7,b0-5),P(a1+7,b1+3),P(a0-4,b1+3));F('#0005',P(a0,b0-2),P(a1+3,b0-2),P(a1+3,b1),P(a0,b1))};
// colors: [top, left side (lit), right side (dark), light edge]
const WOOD=['#76614c','#57463a','#2f2521','#a08868'],CHAR=['#443c49','#2f2833','#19151e','#6d6275'],STONE=['#77728a','#535065','#2e2b3b','#a5a0ba'],IRON=['#87829b','#4f4a61','#292533','#bdb8d2'],HAY=['#a08a52','#77632f','#46391c','#cdb678'],PLASTER=['#7b7382','#57505f','#332e3b','#a49bab'];
const box=(a0,a1,b0,b1,z0,z1,c)=>{O(c[1],P(a0,b1,z0),P(a1,b1,z0),P(a1,b1,z1),P(a0,b1,z1));O(c[2],P(a1,b1,z0),P(a1,b0,z0),P(a1,b0,z1),P(a1,b1,z1));O(c[0],P(a0,b0,z1),P(a1,b0,z1),P(a1,b1,z1),P(a0,b1,z1));L(c[3],1,P(a0,b0,z1-.8),P(a0,b1,z1-.8),P(a1,b1,z1-.8))};
// a board from one point to another, seen from its lit side
const board=(a0,b0,z0,a1,b1,z1,h,c)=>{O(c[1],P(a0,b0,z0),P(a1,b1,z1),P(a1,b1,z1+h),P(a0,b0,z0+h));L(c[3],1,P(a0,b0,z0+h-1),P(a1,b1,z1+h-1))};
// limbs share one outline, so joints look grown together
const limbs=(c,hi,list)=>{for(const[w,...p]of list)L(OUT,w+3.2,...p);for(const[w,...p]of list)L(c,w,...p);for(const[w,...p]of list)if(w>2.5)L(hi,w*.28,...p.map(q=>[q[0]-w*.28,q[1]-.4]))};
const rock=(x,y,w,h,c=STONE)=>{O(c[1],[x-w,y],[x-w*.8,y-h*.62],[x-w*.2,y-h],[x+w*.5,y-h*.84],[x+w,y-h*.25],[x+w*.8,y+w*.18],[x-w*.4,y+w*.24]);F(c[2],[x+w*.12,y-h*.5],[x+w*.5,y-h*.8],[x+w*.95,y-h*.24],[x+w*.76,y+w*.14],[x,y+w*.18]);F(c[0],[x-w*.74,y-h*.6],[x-w*.2,y-h*.94],[x+w*.45,y-h*.8],[x+w*.12,y-h*.5]);L(c[3],1,[x-w*.76,y-h*.6],[x-w*.2,y-h*.95])};
// soft light: the gradient is painted once per color
const soft={};const glow=(c,x,y,rx,ry,k)=>{let q=soft[c];if(!q){q=soft[c]=document.createElement('canvas');q.width=q.height=64;const f=q.getContext('2d'),r=f.createRadialGradient(32,32,0,32,32,32);r.addColorStop(0,c);r.addColorStop(.35,c+'77');r.addColorStop(1,c+'00');f.fillStyle=r;f.fillRect(0,0,64,64)}
g.globalCompositeOperation='lighter';g.globalAlpha=Math.min(1,k);g.drawImage(q,x-rx,y-ry,rx*2,ry*2);g.globalAlpha=1;g.globalCompositeOperation='source-over'};
const embers=(t,...p)=>{g.globalAlpha=.55+.35*Math.sin(t*2.2);for(const q of p)E('#ffb04a',q[0],q[1],1.7);g.globalAlpha=1};
const crystal=(x,y,w,h,q)=>{const X=x+q*h,ty=y-h;O('#2f78c4',[x-w,y-2],[X-w,ty+w*1.5],[X,ty],[X+w,ty+w*1.7],[x+w,y-1],[x,y+w*.5]);F('#8fd2ff',[x-w+.8,y-3],[X-w+.8,ty+w*1.5],[X,ty+1],[X-w*.15,ty+w*2],[x-w*.15,y]);F('#1b4583',[x+w*.45,y],[X+w*.45,ty+w*2],[X+w-.6,ty+w*1.8],[x+w-.6,y-1.5]);L('#e4f6ff',1.2,[X-w*.15,ty+w*2],[X,ty+1.4],[X-w+1,ty+w*1.55])};
// draws in the upright plane that faces the lower left: x along a, y up is negative
const plane=(a,b,z,f)=>{g.save();const p=P(a,b,z);g.transform(1,K,0,1,p[0],p[1]);f();g.restore()};
const wheel=(a,b,z,r,c)=>{plane(a,b,z,()=>{EO(c[2],0,0,r,r);E(c[1],-.6,-.6,r-1.6,r-1.6);E('#0b0910',0,0,r-4,r-4);for(let i=0;i<3;i++){const q=i*1.05+.3,x=Math.cos(q)*(r-3),y=Math.sin(q)*(r-3);L(c[1],2.2,[-x,-y],[x,y])}E(c[0],0,0,2.6)})};
const tuft=(x,y,c)=>{for(const q of[-4,-1.5,1.5,4])L(c,1.4,[x+q*.4,y],[x+q,y-6+Math.abs(q)*.5])};

// ---------- Ashford Fields ----------
function fence(){strip(-40,38,-3,8);
box(-40,-35,-3,3,0,34,WOOD);board(-36,3,22,-2,3,20,6,WOOD);board(-36,3,9,-2,3,10,6,WOOD);
box(-3,2,-3,3,0,31,WOOD);board(2,3,9,32,3,2,6,WOOD);
O(WOOD[1],P(2,3,20),P(15,3,17),P(18,3,21),P(14,3,22),P(16,3,25),P(2,3,26));
box(33,38,-3,3,0,20,WOOD);F(WOOD[3],P(33,3,20),P(34.5,3,26),P(36,3,20));tuft(-38,-12,'#4b5836');tuft(3,9,'#4b5836');tuft(34,28,'#414d30')}
function hay(){shadow(38,17,6,3);box(-20,20,-13,13,0,24,HAY);
for(let i=0;i<9;i++){const a=-17+i*4.3;L(i%2?'#5d4c25':'#92793f',1.2,P(a,13,4+i%3*3),P(a+2,13,12+i%4*2.4))}
for(let i=0;i<5;i++)L('#33290f',1.2,P(20,9-i*4.6,5+i%2*4),P(20,8-i*4.6,14+i%3*3));
for(const a of[-9,9]){L('#33291a',2,P(a,13,0),P(a,13,24),P(a,-13,24))}
for(let i=0;i<6;i++)L(HAY[3],1.2,P(-15+i*6,-8+i%3*6,24.5),P(-11+i*6,-6+i%3*6,24.5));
for(const[x,y]of[[-34,4],[-27,12],[27,18],[36,9],[6,24]])L('#8a7440',1.4,[x,y],[x+7,y-2])}
const cq=(a,b,h)=>P(a,b,13-a*.22+h);
function cart(){strip(-32,34,-16,18);const Q=cq;
L(OUT,6.4,Q(30,-9,3),P(60,-9,1));L(CHAR[1],3.4,Q(30,-9,3),P(60,-9,1));
wheel(-18,-15,12,11,CHAR);
O(CHAR[2],Q(-30,-14,0),Q(30,-14,0),Q(30,-14,15),Q(8,-14,14),Q(4,-14,8),Q(-6,-14,15),Q(-30,-14,15));
F('#0d0a11',Q(-30,-14,1),Q(30,-14,1),Q(30,14,1),Q(-30,14,1));
for(let i=0;i<4;i++)L('#2a2430',2,Q(-22+i*14,-13,1.4),Q(-22+i*14,13,1.4));
O(CHAR[1],Q(-30,14,0),Q(30,14,0),Q(30,14,9),Q(22,14,15),Q(17,14,8),Q(6,14,15),Q(-30,14,16));L(CHAR[3],1.1,Q(-30,14,15),Q(6,14,14));L(OUT,1.2,Q(-30,14,8),Q(29,14,7));
O(CHAR[2],Q(30,14,0),Q(30,-14,0),Q(30,-14,13),Q(30,-4,14),Q(30,2,7),Q(30,14,10));
L(OUT,6.4,Q(30,9,3),P(62,9,1));L(CHAR[1],3.4,Q(30,9,3),P(62,9,1));
wheel(-18,16,12,12,CHAR);
g.save();g.translate(-24,29);g.scale(1,.5);EO(CHAR[2],0,0,13,13);E(CHAR[0],-.6,-1,11,11);E('#120f17',0,0,8.5,8.5);for(let i=0;i<3;i++){const q=i*1.05;L(CHAR[1],2.6,[-Math.cos(q)*9,-Math.sin(q)*9],[Math.cos(q)*9,Math.sin(q)*9])}g.restore()}
const cartLive=t=>embers(t,cq(6,14,14.4),cq(18,14,8.6),cq(-4,-14,13));
function tree(){shadow(34,11,8,2);const w=0;
limbs('#4a4046','#7d7078',[[5,[-3,-3],[-17,4]],[5,[4,-2],[18,5]],[4,[1,0],[3,8]],[13,[0,0],[-2,-26]],[10,[-2,-24],[3,-48]],[7,[3,-46],[-3,-70],[2+w,-90]],[6,[-1,-34],[-20,-52],[-27+w,-70]],[3,[-19,-51],[-36+w,-56]],[2.2,[-26+w,-68],[-37+w,-80]],[2.2,[-27+w,-69],[-21+w,-84]],[5,[2,-50],[20,-64],[27+w,-82]],[3,[19,-63],[37+w,-66]],[2.2,[27+w,-81],[38+w,-92]],[2.2,[26+w,-80],[20+w,-96]],[2.4,[-2,-70],[-14+w,-88]],[2,[1+w,-88],[7+w,-101]]]);
E('#120e14',-1,-20,3,4.6);L('#7d7078',1.1,[-4,-22],[-2.4,-25.4])}

// ---------- Old Mine ----------
function support(){strip(-42,42,-4,6);
box(-42,-34,-4,4,0,76,WOOD);L(WOOD[2],1.2,P(-39,4,8),P(-39.5,4,40));
board(-34,0,54,-18,0,74,6,WOOD);
box(34,42,-4,4,0,76,WOOD);board(18,0,74,34,0,54,6,WOOD);L(WOOD[2],1.2,P(38,4,20),P(37,4,62));
box(-50,50,-5,5,76,87,WOOD);for(const a of[-38,38]){const p=P(a,5,81.5);E(IRON[0],p[0],p[1],1.8)}
L(WOOD[2],1.2,P(-30,5,82),P(2,5,80),P(24,5,83))}
function supportLive(t){const l=Math.sin(t*1.3)*1.6,p=P(-8,5,76);L('#8f8aa0',1.2,p,[p[0]+l,p[1]+12]);glow('#ffb04a',p[0]+l,p[1]+19,30,30,.5+.06*Math.sin(t*9));
O('#2b2733',[p[0]+l-4.5,p[1]+12],[p[0]+l+4.5,p[1]+12],[p[0]+l+5.5,p[1]+25],[p[0]+l-5.5,p[1]+25]);E('#ffd58a',p[0]+l,p[1]+19,3,4.2)}
function orecart(){shadow(44,17,6,4);
for(const b of[-11,11])L('#5d5870',2.6,P(-42,b,0),P(42,b,0));for(const a of[-32,-11,11,32])L('#3b2f29',3.4,P(a,-15),P(a,15));for(const b of[-11,11])L('#77728a',1.3,P(-42,b,1.4),P(42,b,1.4));
O(IRON[2],P(-27,-17,34),P(27,-17,34),P(27,17,34),P(-27,17,34));
for(const[a,b,r]of[[-14,-8,9],[4,-9,10],[17,-3,8],[-15,6,9],[2,4,11],[15,9,7]]){const p=P(a,b,31);rock(p[0],p[1],r,r*1.15,['#6e6a80','#4b485c','#2c293a','#9b96b0'])}
for(const[a,b]of[[-9,1],[9,-4],[10,8]]){const p=P(a,b,41);F('#8fd2ff',[p[0]-2.6,p[1]],[p[0],p[1]-3.6],[p[0]+2.6,p[1]],[p[0],p[1]+2.6])}
const M=['#6a5f5c','#5a4d4b','#302829','#94857e'];
O(M[1],P(-20,12,7),P(20,12,7),P(27,17,34),P(-27,17,34));O(M[2],P(20,12,7),P(20,-12,7),P(27,-17,34),P(27,17,34));
L(M[3],2,P(-27,17,33),P(27,17,33));L('#443b3b',2.4,P(27,17,33),P(27,-17,33));
for(const a of[-13,13])L('#3a3131',3,P(a*.9,12.4,8),P(a*1.2,16.6,32));for(const a of[-19,-6,6,19]){const p=P(a,16,29);E(M[3],p[0],p[1],1.2)}
wheel(-12,14,6,6.5,IRON);wheel(12,14,6,6.5,IRON)}
function crystals(){shadow(34,12,4,3);
rock(-17,2,11,9);rock(18,3,12,10);crystal(-9,-3,6,40,-.32);crystal(11,-3,6.5,45,.3);crystal(0,0,8.5,62,-.03);crystal(-19,3,4.5,22,-.5);crystal(19,4,4.8,25,.46);rock(-4,8,10,7);rock(9,9,7,5)}
function crystalsLive(t){glow('#4aa8ff',0,-24,58,50,.42+.12*Math.sin(t*1.7));g.globalAlpha=.5+.5*Math.sin(t*2.6);L('#fff',1.2,[-3,-52],[-3,-44]);L('#fff',1.2,[-7,-48],[1,-48]);g.globalAlpha=1}
function rubble(){shadow(40,14,5,4);rock(-16,-5,16,19);rock(12,-6,18,25);rock(-28,5,9,8);rock(28,5,11,11);rock(0,7,15,14);rock(-13,12,6,5);rock(18,14,5,4);
L(OUT,7,[-34,0],[6,-22]);L(WOOD[1],4,[-34,0],[6,-22]);L(WOOD[3],1.1,[-34,-1.4],[5,-23])}

// ---------- Burned Village ----------
const HA=38,hb=(q,z)=>P(-HA,q,z),ha=(q,z)=>P(q,-HA,z);
function house(){const A=HA;E('#0005',0,8,66,34);E('#141018',0,2,56,29);
const wall=(m,c,tops,posts)=>{const n=tops.length-1,pts=[];for(let i=0;i<=n;i++)pts.push(m(-A+2*A*i/n,tops[i]));O(c,m(-A,0),...pts,m(A,0));for(const[q,h]of posts){L(OUT,8,m(q,0),m(q,h));L(CHAR[1],5,m(q,0),m(q,h));L(CHAR[3],1.1,[m(q,0)[0]-1.8,m(q,0)[1]],[m(q,h)[0]-1.8,m(q,h)[1]])}};
const mb=hb,ma=ha;
wall(mb,PLASTER[2],[74,70,58,62,40,30,18,9],[[-A+3,80],[2,62],[A-3,24]]);
L(OUT,7,mb(-A,34),mb(A-3,20));L(CHAR[1],4.2,mb(-A,34),mb(A-3,20));
wall(ma,PLASTER[1],[74,78,60,66,52,34,38,16],[[-A+3,82],[4,70],[A-3,42]]);
F('#0a080e',ma(-24,30),ma(-6,30),ma(-6,54),ma(-24,54));L(CHAR[1],3,ma(-24,30),ma(-6,30),ma(-6,54),ma(-24,54),ma(-24,30));L(CHAR[1],2.2,ma(-15,30),ma(-15,54));
L(OUT,7,ma(-A,24),ma(A-3,24));L(CHAR[1],4.2,ma(-A,24),ma(A-3,24));L(CHAR[3],1,ma(-A,25.4),ma(A-3,25.4));
F('#1c1822',ma(10,48),ma(18,44),ma(24,34),ma(16,30),ma(9,34));F('#1c1822',ma(28,20),ma(34,14),ma(30,2),ma(24,8));
L(OUT,8,P(-A+4,6,2),P(18,-A+8,50));L(CHAR[1],5,P(-A+4,6,2),P(18,-A+8,50));L(CHAR[3],1.1,P(-A+4,6,4),P(18,-A+8,52));
rock(-22,8,9,7,CHAR);rock(4,16,11,8,CHAR);rock(22,6,8,7,PLASTER)}
const houseLive=t=>embers(t,P(-6,-14,24),hb(20,21),ha(22,36));
function well(){shadow(36,15,6,4);const r=24,q=r*K;
L(OUT,7,[-19,-14],[-19,-62]);L(WOOD[1],4,[-19,-14],[-19,-62]);L(WOOD[3],1.1,[-20.4,-14],[-20.4,-62]);
g.beginPath();g.ellipse(0,0,r,q,0,0,Math.PI);g.lineTo(-r,-19);g.lineTo(r,-19);g.closePath();g.fillStyle=STONE[1];g.fill();g.strokeStyle=OUT;g.lineWidth=1.8;g.stroke();
g.beginPath();g.ellipse(0,0,r-1,q-.6,0,0,1.25);g.lineTo(7,-9);g.lineTo(r-1,-19);g.closePath();g.fillStyle=STONE[2];g.fill();
for(const[a,b]of[[2.85,2.3],[2.2,1.65],[1.55,1],[.9,.35]])L(OUT,1.1,[Math.cos(a)*r,Math.sin(a)*q-9.5],[Math.cos(b)*r,Math.sin(b)*q-9.5]);
for(const[a,z]of[[2.5,0],[1.9,9.5],[1.3,0],[.75,9.5]])L(OUT,1.1,[Math.cos(a)*r,Math.sin(a)*q-z],[Math.cos(a)*r,Math.sin(a)*q-z-9.5]);
EO(STONE[0],0,-19,r+2,q+1.4);EO('#08070d',0,-19,r-5,q-3.4);g.strokeStyle=STONE[3];g.lineWidth=1.2;g.beginPath();g.ellipse(0,-19.6,r+1,q+.6,0,2.7,4.9);g.stroke();
const w=.6;L('#8c7f6a',1.4,[2,-54],[2+w,-31]);O(WOOD[1],[-3+w,-32],[7+w,-32],[6+w,-22],[-2+w,-22]);L(IRON[1],1.4,[-3+w,-29],[7+w,-29]);
L(OUT,7,[19,-12],[19,-60]);L(WOOD[2],4,[19,-12],[19,-60]);L(OUT,6,[-22,-55],[22,-53]);L(WOOD[1],3.4,[-22,-55],[22,-53]);
O(CHAR[1],[-31,-58],[-3,-80],[3,-78],[-1,-70],[4,-66],[-4,-60]);O(CHAR[2],[-3,-80],[3,-78],[8,-70],[13,-72],[31,-55],[20,-58],[10,-62],[4,-66],[-1,-70]);L(CHAR[3],1.2,[-29,-59],[-3,-79])}
const bq=(a,b,h)=>P(a,b,2+(a+42)*.34+h);
function beam(){strip(-40,40,-8,10);board(-14,30,0,24,-26,3,8,CHAR);rock(26,-2,13,15);
const Q=bq;
O(CHAR[1],Q(-42,5,0),Q(38,5,0),Q(42,5,5),Q(37,5,7),Q(40,5,11),Q(-42,5,11));O(CHAR[0],Q(-42,5,11),Q(40,5,11),Q(36,-5,11),Q(-42,-5,11));L(CHAR[3],1.2,Q(-42,5,10.4),Q(39,5,10.4));
for(const a of[-28,-16,-4,8,20])L(OUT,1.2,Q(a,5,1),Q(a+3,5,6),Q(a,5,10));
rock(-34,2,7,6,CHAR);rock(4,16,6,5,CHAR)}
function beamLive(t){g.globalAlpha=.6+.35*Math.sin(t*2.7);L('#ff9c3a',2.2,bq(34,5,2),bq(38,5,5),bq(34,5,8));L('#ffe0a0',1,bq(35,5,3.4),bq(37,5,5));g.globalAlpha=1}
function grave(){E('#0006',8,5,26,11);E('#1d1a22',-6,9,24,10);const d=P(0,-7);
g.save();g.transform(1,0,-.07,1,0,0);
const slab=(c,dx,dy,line)=>{g.save();g.transform(1,K,0,1,dx,dy);g.beginPath();g.moveTo(-15,0);g.lineTo(-15,-28);g.quadraticCurveTo(-14,-42,0,-42);g.quadraticCurveTo(14,-42,15,-28);g.lineTo(15,0);g.closePath();g.fillStyle=c;g.fill();g.strokeStyle=OUT;g.lineWidth=1.8;g.stroke();if(line)line();g.restore()};
slab(STONE[2],d[0],d[1]);F(STONE[2],P(15,0),P(15,-7),P(15,-7,28),P(15,0,28));
slab(STONE[1],0,0,()=>{g.strokeStyle=STONE[3];g.lineWidth=1.3;g.beginPath();g.moveTo(-13.6,-4);g.lineTo(-13.6,-28);g.quadraticCurveTo(-13,-40.4,0,-40.6);g.stroke();
L('#2b2838',2.6,[0,-34],[0,-18]);L('#2b2838',2.6,[-5,-29],[5,-29]);L('#2b2838',1.5,[-8,-12],[8,-12]);L('#2b2838',1.5,[-6,-8],[4,-8]);L(OUT,1.2,[15,-25],[9,-20],[11,-15],[6,-11])});
g.restore();tuft(-17,1,'#4a4a3e');tuft(14,13,'#4a4a3e');rock(24,13,5,4)}

// ---------- Forge Depths ----------
function anvil(){shadow(34,14,6,3);box(-15,15,-13,13,0,15,['#5e4c42','#463830','#28201e','#86705e']);L('#1d1715',1.2,P(-6,13,2),P(-5,13,13));L('#8f8aa0',2,P(-15,13,10),P(15,13,10));
box(-13,13,-8,8,15,20,IRON);box(-6,6,-5,5,20,28,IRON);
O(IRON[1],P(-15,7,28),P(-15,7,37),P(-33,1,37),P(-24,3,31));O(IRON[0],P(-15,7,37),P(-15,-7,37),P(-34,0,37));
box(-15,17,-7,7,28,38,IRON);
O('#e88a24',P(-8,2,38.6),P(12,2,38.6),P(12,-3,38.6),P(-8,-3,38.6));F('#ffe2a0',P(-4,.6,39.4),P(10,.6,39.4),P(10,-2,39.4),P(-4,-2,39.4))}
const anvilLive=t=>glow('#ffa63a',4,-38,30,20,.42+.14*Math.sin(t*2));
function chain(){strip(-45,45,-7,7);const post=a=>{box(a-7,a+7,-7,7,0,5,STONE);box(a-3.5,a+3.5,-3.5,3.5,5,32,IRON);const p=P(a,0,36);EO(IRON[1],p[0],p[1],5.4,5.4);E(IRON[3],p[0]-1.8,p[1]-2,1.6)};
post(-38);const n=13,w=0;for(let i=0;i<=n;i++){const u=i/n,a=-33+u*66,z=29-Math.sin(u*Math.PI)*21,p=P(a,3,z),X=p[0]+Math.sin(u*Math.PI)*w,Y=p[1];g.lineWidth=5;g.strokeStyle=OUT;g.beginPath();g.ellipse(X,Y,i%2?3.9:1.6,2.8,.5,0,7);g.stroke();g.lineWidth=2.1;g.strokeStyle=i%2?IRON[0]:IRON[1];g.stroke()}
post(38)}
function slag(){shadow(42,15,5,4);const S=['#4a4352','#352f3c','#1d1922','#726a7e'];
O(S[1],[-40,4],[-31,-10],[-20,-14],[-12,-29],[1,-34],[12,-25],[22,-20],[33,-6],[41,5],[22,14],[-14,15]);F(S[2],[1,-33],[12,-24],[22,-19],[33,-5],[40,5],[22,13],[4,14],[8,-6]);F(S[0],[-19,-13],[-12,-28],[1,-33],[3,-20],[-8,-12]);F(S[0],[-39,3],[-31,-9],[-21,-13],[-24,-1]);L(S[3],1.2,[-30,-10],[-20,-13.4],[-12,-28],[1,-33]);
rock(-33,9,7,6,S);rock(31,11,8,7,S);rock(8,16,6,5,S)}
function slagLive(t){const k=.7+.3*Math.sin(t*1.6);glow('#ff9a30',-2,-8,40,28,k*.4);g.globalAlpha=k;for(const p of[[[-9,-11],[-3,-4],[-7,4],[0,10]],[[2,-20],[9,-10],[8,-2],[17,4]],[[-24,-2],[-17,3],[-18,9]]]){L('#c86a1a',3.6,...p);L('#ffd58a',1.3,...p)}g.globalAlpha=1;}
function statue(){shadow(38,17,7,5);box(-21,21,-21,21,0,9,STONE);box(-15,15,-15,15,9,17,STONE);
O(STONE[1],[-14,-14],[-12,-36],[-17,-56],[-15,-68],[-7,-71],[-3,-64],[3,-69],[7,-61],[13,-63],[14,-50],[11,-36],[14,-13],[0,-8]);F(STONE[2],[3,-68],[7,-60],[13,-62],[13.2,-50],[10,-36],[13,-13.5],[2,-9],[4,-36]);F(STONE[0],[-14,-67],[-7,-70],[-3,-63],[-6,-54],[-15,-56]);
for(const p of[[[-8,-34],[-9,-13]],[[-1,-33],[-2,-10]],[[6,-34],[8,-12]]])L('#2a2736',1.5,...p);L('#2a2736',3,[-12,-37],[11,-37]);L(STONE[3],1.2,[-13,-16],[-11,-36],[-16,-56],[-14,-67],[-7,-70]);
L(OUT,8,[-15,-62],[-21,-48],[-8,-42]);L(STONE[1],5,[-15,-62],[-21,-48],[-8,-42]);L(OUT,6,[-5,-47],[-5,-13]);L(STONE[0],3,[-5,-47],[-5,-13]);L(OUT,5,[-11,-43],[1,-43]);L(STONE[0],2.4,[-11,-43],[1,-43]);
g.save();g.translate(33,17);g.rotate(.5);O(STONE[1],[-9,4],[-10,-5],[-5,-11],[3,-11],[9,-5],[8,4],[0,8]);F(STONE[2],[3,-10],[8,-5],[7,4],[1,7],[2,-2]);L('#14111b',2.6,[-7,-2],[4,-2]);L(STONE[3],1.1,[-9,-5],[-5,-10],[2,-10]);g.restore();rock(-33,11,7,6);rock(16,27,5,4)}

// ---------- anywhere ----------
const CH=['#7d6246','#5f4934','#352820','#aa8a62'],GOLD='#c99a45';
function chestStill(opened){shadow(32,14,5,3);const strap=(a,z0,z1)=>L(GOLD,3,P(a,11.4,z0),P(a,11.4,z1));
if(opened){O(CH[2],P(-18,-11,13),P(18,-11,13),P(18,-17,31),P(-18,-17,31));O(CH[1],P(-18,-17,31),P(18,-17,31),P(18,-22,29),P(-18,-22,29));for(const a of[-11,11])L('#8a6a34',3,P(a,-11,14),P(a,-17,31))}
O(CH[1],P(-18,11,0),P(18,11,0),P(18,11,14),P(-18,11,14));O(CH[2],P(18,11,0),P(18,-11,0),P(18,-11,14),P(18,11,14));
if(opened){O('#140f12',P(-18,-11,14),P(18,-11,14),P(18,11,14),P(-18,11,14));F('#d8962e',P(-14,-8,14),P(14,-8,14),P(14,8,14),P(-14,8,14));for(const[a,b]of[[-9,-3],[-2,4],[4,-4],[10,3],[-7,5],[2,0]]){const p=P(a,b,15.5);E('#ffdf8c',p[0],p[1],2.7,1.8)}}
else{O(CH[1],P(-18,11,14),P(18,11,14),P(18,8,21),P(-18,8,21));O(CH[0],P(-18,8,21),P(18,8,21),P(18,-8,21),P(-18,-8,21));O(CH[2],P(18,11,14),P(18,8,21),P(18,-8,21),P(18,-11,14));L(CH[3],1.2,P(-18,-7,20.4),P(-18,8,20.4),P(18,8,20.4));for(const a of[-11,11])L(GOLD,3,P(a,11.2,14.6),P(a,8,21),P(a,-8,21))}
strap(-11,1,13);strap(11,1,13);L(OUT,1.6,P(-18,11.2,14),P(18,11.2,14));for(const[a,z]of[[-16.6,1],[16.6,1]])L('#8a6a34',2.6,P(a,11.2,z),P(a,11.2,13));
const p=P(0,11.6,opened?9:13);O('#e3b65c',[p[0]-3.6,p[1]-4.4],[p[0]+3.6,p[1]-.6],[p[0]+3.6,p[1]+7],[p[0]-3.6,p[1]+3.2]);E('#1a130c',p[0],p[1]+1.4,1.3,1.8);}
function openLive(t){glow('#ffc05a',0,-22,46,44,.5+.1*Math.sin(t*2.4));for(let i=0;i<3;i++){const u=(t*.45+i/3)%1;g.globalAlpha=1-u;E('#fff0c0',Math.sin(i*2.4+t)*11,-16-u*34,1.5)}g.globalAlpha=1}
function shutLive(t){const p=P(0,11.6,13);g.globalAlpha=Math.max(0,Math.sin(t*1.9))**6;L('#fff3cf',1.3,[p[0]-7,p[1]-3],[p[0]+5,p[1]-3]);L('#fff3cf',1.3,[p[0]-1,p[1]-9],[p[0]-1,p[1]+3]);g.globalAlpha=1}
function pillar(){shadow(32,14,7,5);box(-17,17,-17,17,0,8,STONE);box(-14,14,-14,14,8,13,STONE);
const r=11;O(STONE[1],P(-r,r,13),P(r,r,13),P(r,r,88),P(-r,r,88));O(STONE[2],P(r,r,13),P(r,-r,13),P(r,-r,88),P(r,r,88));
F(STONE[0],P(-r,r,14),P(-r+4,r,14),P(-r+4,r,88),P(-r,r,88));L('#8d88a0',1.1,P(r,r,14),P(r,r,87));
for(const z of[36,62])L(OUT,1.4,P(-r,r,z),P(r,r,z),P(r,-r,z));L(OUT,1.3,P(-3,r,88),P(1,r,76),P(-3,r,69),P(2,r,62));L(OUT,1.2,P(r,3,36),P(r,-2,27),P(r,2,20));F('#1d1a27',P(4,r,13),P(r,r,13),P(r,r,23),P(7,r,19));
box(-14,14,-14,14,88,93,STONE);box(-17,17,-17,17,93,102,STONE);F('#2b2838',P(17,17,102),P(17,9,102),P(17,13,95));tuft(-25,3,'#454a40');rock(26,13,6,5)}

// still: painted once per size; live: every frame; l, t, r, b: how far the picture reaches from the ground point
const prop=(still,live,l,t,r,b)=>{let pic,at=0;return(G,x,y,s=1,time=0)=>{const m=G.getTransform(),k=Math.min(6,Math.ceil(s*Math.hypot(m.a,m.b)*10)/10);
if(k!==at){at=k;pic=document.createElement('canvas');pic.width=Math.ceil((l+r)*k);pic.height=Math.ceil((t+b)*k);g=pic.getContext('2d');g.scale(k,k);g.translate(l,t);g.lineJoin=g.lineCap='round';still()}
g=G;g.save();g.translate(x,y);g.scale(s,s);g.drawImage(pic,-l,-t,pic.width/k,pic.height/k);if(live){g.lineJoin=g.lineCap='round';live(time)}g.restore()}};
const shut=prop(()=>chestStill(false),shutLive,34,38,42,24),open=prop(()=>chestStill(true),openLive,34,57,42,24);
return{
ASHFORD_FIELDS:[prop(fence,null,60,62,54,38),prop(hay,null,46,46,52,34),prop(cart,cartLive,70,64,80,54),prop(tree,null,48,106,50,20)],
OLD_MINE:[prop(support,supportLive,66,122,66,36),prop(orecart,null,66,68,66,46),prop(crystals,crystalsLive,42,68,48,20),prop(rubble,null,48,44,52,24)],
BURNED_VILLAGE:[prop(house,houseLive,86,132,86,48),prop(well,null,42,84,50,26),prop(beam,beamLive,62,42,62,42),prop(grave,null,40,54,42,24)],
FORGE_DEPTHS:[prop(anvil,anvilLive,42,64,48,24),prop(chain,null,66,66,72,40),prop(slag,slagLive,50,42,56,26),prop(statue,null,46,78,56,38)],
chest:(G,x,y,s,t,opened)=>(opened?open:shut)(G,x,y,s,t),pillar:prop(pillar,null,42,126,48,28)}})();
