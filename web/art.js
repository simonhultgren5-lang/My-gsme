// Characters drawn with the canvas, shared with the first web prototype.
const GEAR=[{n:'Leather',a:'#816950',b:'#503c2b',c:'#221812',t:'#7e7463',cape:'#32372a',cape2:'#171b14',blade:'#cfd8e8',glow:'200,215,255'},
{n:'Iron',a:'#9ea0a5',b:'#606474',c:'#222432',t:'#86693d',cape:'#5c232e',cape2:'#250d14',blade:'#95754f',glow:'255,160,60'},
{n:'Ember plate',a:'#5a5460',b:'#26202c',c:'#0c0910',t:'#8e5c34',cape:'#8b4b2d',cape2:'#37120d',blade:'#ffe08a',glow:'255,110,30'}];
function swing(h,p){const base=Math.atan2(h.fy*K,h.fx),e=1-Math.pow(1-clamp(p,0,1),3);
if(h.combo===0)return base-2.1+e*3.9;if(h.combo===1)return base+1.8-e*3.9;
const up=-Math.PI/2-(h.fx<0?-.5:.5);if(p<.45)return up;let q=Math.atan2(Math.sin(base-up),Math.cos(base-up));return up+q*Math.min(1,(p-.45)/.2)}
function knight(h){const G=GEAR[h.tier],m=h.moving,w=h.walk,br=Math.sin(T*2.4)*.7,b=m?Math.abs(Math.sin(w))*2.5:br,p=h.atk?1-h.atk/h.dur:0;
const lx=h.fx*(h.atk?4:m?2.5:0),ly=h.fy*K*(h.atk?2:m?1:0),x=h.x,y=h.y*K,cx=x+lx,cy=y-b+ly,dir=h.fx<0?-1:1,back=h.fy<-.3;
const cape=()=>{const c=h.cape;poly(shade(x,13,G.cape,G.cape,G.cape2),cx-7,cy-26,cx+7,cy-26,c[0].x+9,c[0].y*K-16,c[1].x+11,c[1].y*K-8,c[2].x+7,c[2].y*K-2,c[2].x,c[2].y*K-5+Math.sin(T*9)*2,c[2].x-7,c[2].y*K-2,c[1].x-11,c[1].y*K-8,c[0].x-9,c[0].y*K-16);
line('#0004',2,cx,cy-22,c[1].x,c[1].y*K-9)};
const leg=(s,ph)=>{const st=m?Math.sin(w+ph)*7:s*1.5,lift=m?Math.max(0,Math.cos(w+ph))*4:0,fx=x+s*4+h.fx*st,fy=y-1+h.fy*K*st-lift,hx=cx+s*3.5,hy=cy-13,kx=(hx+fx)/2+h.fx*(2+lift*.6),ky=(hy+fy)/2;
line(G.c,6,hx,hy,kx,ky,fx,fy);line(G.b,3,kx,ky,fx,fy);ell(fx+h.fx*2,fy,4,2.6,G.c);ell(kx,ky,2.6,2.6,G.a)};
const arm=(sx,hx,hy)=>{const ex=(sx+hx)/2,ey=(cy-23+hy)/2+4;line(G.c,5.5,sx,cy-23,ex,ey,hx,hy);line(G.b,3,ex,ey,hx,hy);ell(hx,hy,3,3,G.a)};
const a=h.atk?swing(h,p):Math.atan2(h.fy*K,h.fx)+dir*(1+(m?Math.sin(w)*.25:0)),hx=cx+Math.cos(a)*11,hy=cy-18+Math.sin(a)*7,L=26+h.tier*3;
const sword=()=>{const c=Math.cos(a),s=Math.sin(a)*.8;arm(cx+dir*8,hx,hy);line('#4a2e1c',3,hx-c*4,hy-s*4,hx+c*4,hy+s*4);line(G.t,2.5,hx+c*5-s*5,hy+s*5+c*5,hx+c*5+s*5,hy+s*5-c*5);
poly(G.blade,hx+c*6-s*3,hy+s*6+c*3,hx+c*L-s*2,hy+s*L+c*2,hx+c*(L+7),hy+s*(L+7),hx+c*L+s*2,hy+s*L-c*2,hx+c*6+s*3,hy+s*6-c*3);line('#fff',1,hx+c*7,hy+s*7,hx+c*L,hy+s*L)};
const trail=()=>{if(!h.atk)return;g.globalCompositeOperation='lighter';for(let i=0;i<8;i++){const q1=swing(h,p-i*.035),q2=swing(h,p-(i+1)*.035),r=L+8,r2=13;
poly(`rgba(${G.glow},${.5-i*.06})`,cx+Math.cos(q1)*r2,cy-18+Math.sin(q1)*r2*.7,cx+Math.cos(q1)*r,cy-18+Math.sin(q1)*r*.8,cx+Math.cos(q2)*r,cy-18+Math.sin(q2)*r*.8,cx+Math.cos(q2)*r2,cy-18+Math.sin(q2)*r2*.7)}g.globalCompositeOperation='source-over'};
if(!back)cape();else{trail();sword()}
leg(-1,0);leg(1,Math.PI);
arm(cx-dir*8,cx-dir*12+(m?Math.sin(w)*4*h.fx:0),cy-14+(m?Math.sin(w)*3:0));
poly(shade(cx,10,G.a,G.b,G.c),cx-9.5,cy-26,cx+9.5,cy-26,cx+6,cy-12,cx-6,cy-12);
poly(G.c,cx-7,cy-13,cx+7,cy-13,cx+8,cy-8,cx,cy-10,cx-8,cy-8);line(G.t,2,cx-6,cy-13,cx+6,cy-13);
if(!back){line(G.c,1,cx,cy-25,cx,cy-15);if(h.tier){ell(cx,cy-21,2.6,2.6,G.t);ell(cx,cy-21,1.1,1.1,'#fff6d8')}}
for(const s of[-1,1]){const px=cx+s*9.5;ell(px,cy-24,3.5+h.tier,3+h.tier*.8,s<0?G.a:G.b);if(h.tier===2)poly(G.t,px-2,cy-27,px+s*6,cy-35,px+3,cy-26)}
const hdx=cx+h.fx*1.5,hdy=cy-31.5;ell(hdx,hdy,5.4,6,shade(hdx,7,G.a,G.b,G.c));
if(h.tier===0){poly(G.cape,hdx-6.5,hdy+4,hdx-5,hdy-5,hdx,hdy-8.5,hdx+5,hdy-5,hdx+6.5,hdy+4,hdx+3.4,hdy-2,hdx-3.4,hdy-2);if(!back){ell(hdx+h.fx*1.5,hdy+1,2.9,3.2,'#e8b48c');line('#2a1810',1.5,hdx-2+h.fx*3,hdy,hdx-1+h.fx*3,hdy);line('#2a1810',1.5,hdx+2+h.fx*3,hdy,hdx+3+h.fx*3,hdy)}}
else{if(!back){line('#0a0610',3,hdx-4+h.fx*2,hdy,hdx+4+h.fx*2,hdy);line(G.blade,1.5,hdx-3+h.fx*3,hdy,hdx+3+h.fx*3,hdy)}
if(h.tier===2)for(const s of[-1,1])poly(G.t,hdx+s*4,hdy-5,hdx+s*12,hdy-14,hdx+s*7,hdy-2);else poly('#c22d44',hdx-2,hdy-6,hdx-h.fx*9,hdy-13+Math.sin(T*8),hdx+2,hdy-7)}
if(back)cape();else{sword();trail()}}
const ell=(x,y,rx,ry,c)=>{g.fillStyle=c;g.beginPath();g.ellipse(x,y,rx,ry,0,0,TAU);g.fill()};
const poly=(c,...p)=>{g.fillStyle=c;g.beginPath();g.moveTo(p[0],p[1]);for(let i=2;i<p.length;i+=2)g.lineTo(p[i],p[i+1]);g.fill()};
const line=(c,w,...p)=>{g.strokeStyle=c;g.lineWidth=w;g.lineCap='round';g.beginPath();g.moveTo(p[0],p[1]);for(let i=2;i<p.length;i+=2)g.lineTo(p[i],p[i+1]);g.stroke()};
const shade=(x,w,a,b,c)=>{const q=g.createLinearGradient(x-w,0,x+w,0);q.addColorStop(0,a);q.addColorStop(.45,b);q.addColorStop(1,c);return q};
function warden(e){const x=e.x,y=e.y*K,dir=hero.x<x?-1:1,s=Math.sin(e.walk*.6),b=Math.abs(s)*2,f=e.flash>0,hot=e.rage?'#ffd76a':'#ff8a2b',M=(a,b,c)=>f?'#ffe2c4':shade(x,24,a,b,c),up=e.wind>0?1-e.wind/full(e):0;
if(e.rise>0){const k=clamp(1-e.rise,0,1);ell(x,y,34*k,22*k,`rgba(255,110,30,${.3+k*.5})`);return}
for(const q of[-1,1]){const fx=x+q*11+s*q*4;poly(M('#484250','#23202a','#0e0c13'),x+q*4,y-26,x+q*16,y-26,fx+q*7,y,fx-q*6,y);line(hot,1.5,fx-3,y-9,fx+4,y-9)}
poly(M('#625c6c','#2f2b36','#110e16'),x-25,y-62-b,x+25,y-62-b,x+17,y-24,x-17,y-24);
poly('#141019',x-9,y-54-b,x+9,y-54-b,x+6,y-33,x-6,y-33);const p=.75+Math.sin(T*(e.rage?14:5))*.25;ell(x,y-44-b,6*p+1,9*p+1,hot);ell(x,y-44-b,3*p,5*p,'#fff3c0');
for(const q of[-1,1]){poly(M('#716b7b','#3b3543','#16121c'),x+q*17,y-70-b,x+q*36,y-66-b,x+q*34,y-50-b,x+q*18,y-52-b);line(hot,1.5,x+q*20,y-54-b,x+q*33,y-52-b)}
line('#16121c',9,x-dir*28,y-54-b,x-dir*33,y-38-b,x-dir*28,y-26-b);ell(x-dir*28,y-25-b,6,6,'#3b3543');
poly(M('#716b7b','#322d3a','#110e16'),x-9,y-66-b,x-10,y-80-b,x,y-86-b,x+10,y-80-b,x+9,y-66-b);line(hot,2.5,x-5+dir*2,y-75-b,x+5+dir*2,y-75-b);line(hot,1.5,x+dir*2,y-75-b,x+dir*2,y-68-b);
const A=e.slam>0?e.aim:-Math.PI/2-dir*(up*.5)+dir*(1-up)*.75,hx=x+dir*28+Math.cos(A)*4,hy=y-40-b-up*22+(e.slam>0?14:0),c=Math.cos(A),n=Math.sin(A)*.85,L=40,tx=hx+c*L,ty=hy+n*L;
line('#16121c',10,x+dir*27,y-56-b,hx,hy);line('#402f21',5,hx-c*12,hy-n*12,tx,ty);
poly(f?'#ffe2c4':'#464251',tx-n*17-c*9,ty+c*17-n*9,tx-n*17+c*11,ty+c*17+n*11,tx+n*17+c*11,ty-c*17+n*11,tx+n*17-c*9,ty-c*17-n*9);line(hot,3,tx-n*15,ty+c*15,tx+n*15,ty-c*15);ell(hx,hy,6,6,'#3b3543')}
function warlock(e){const x=e.x,y=e.y*K,s=Math.sin(e.walk)*1.5,f=e.flash>0,dir=hero.x<x?-1:1,h=Math.sin(T*3+e.x)*1.5-2,on=e.glow>0;
if(e.rise>0){const k=clamp(1-e.rise,0,1);ell(x,y,13*k,8*k,`rgba(160,80,255,${.3+k*.4})`);return}
poly(f?'#fff':shade(x,10,'#4d3b62','#2a1e3a','#100a18'),x-4,y-30+h,x+4,y-30+h,x+11+s,y-2,x+5,y-5,x,y-1,x-5,y-5,x-11+s,y-2);
poly(f?'#fff':shade(x,8,'#5a4771','#322445','#140e1f'),x-8,y-27+h,x-6,y-38+h,x-dir*3,y-47+h,x+6,y-38+h,x+8,y-27+h);ell(x+dir*2,y-32+h,4.5,5,'#08050d');line('#9b7faf',2,x+dir*1,y-33+h,x+dir*1.2,y-33+h);line('#9b7faf',2,x+dir*4,y-33+h,x+dir*4.2,y-33+h);
const sx=x+dir*13,sy=y-(on?8:0);line('#31261d',2.5,sx,sy-2+h,sx,sy-38+h);line('#2a1e3a',4,x+dir*5,y-23+h,sx,sy-20+h);ell(sx,sy-41+h,on?7:4,on?7:4,'#a85aff88');ell(sx,sy-41+h,2.5,2.5,'#f0dcff');
if(e.hp<e.max){g.fillStyle='#000a';g.fillRect(x-11,y-54,22,3);g.fillStyle='#ff5a4a';g.fillRect(x-11,y-54,22*Math.max(0,e.hp)/e.max,3)}}
function imp(e){const x=e.x,y=e.y*K;if(e.rise>0){const k=clamp(1-e.rise,0,1);ell(x,y,13*k,8*k,`rgba(255,90,30,${.3+k*.4})`);return}
const s=Math.sin(e.walk),b=Math.abs(s)*3,f=e.flash>0,dir=hero.x<e.x?-1:1,l=e.wind>0?5*dir:0;
line('#270f0e',4,x-4,y-9,x-5+s*4,y-1);line('#351714',4,x+4,y-9,x+5-s*4,y-1);
line('#411d18',2,x-dir*6,y-10,x-dir*14,y-14+s*3,x-dir*17,y-22);
ell(x+l,y-14-b,9,9,f?'#fff':shade(x,9,'#8c583d','#61271d','#230b0d'));
ell(x+l+dir*2,y-22.5-b,5.6,5.4,f?'#fff':shade(x,8,'#8e6244','#6b2f24','#2d0e10'));
for(const q of[-1,1])poly('#8b816d',x+l+q*3+dir*2,y-28-b,x+l+q*7+dir*2,y-27-b,x+l+q*10+dir*2,y-37-b);
line('#ffe36b',2,x+l+dir*3,y-24-b,x+l+dir*5,y-24-b);line('#ffe36b',2,x+l-dir,y-24-b,x+l+dir,y-24-b);
line('#79402f',4,x+l+dir*5,y-16-b,x+l+dir*(e.wind>0?6:13),y-(e.wind>0?32:12)-b);
if(e.hp<e.max){g.fillStyle='#000a';g.fillRect(x-11,y-42,22,3);g.fillStyle='#ff5a4a';g.fillRect(x-11,y-42,22*Math.max(0,e.hp)/e.max,3)}}
