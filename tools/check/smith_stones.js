const {chromium}=require('playwright'),fs=require('fs');(async()=>{const b=await chromium.launch(),E=[];const L=(n,...a)=>console.log(n,...a);
const c=await b.newContext({viewport:{width:800,height:350},hasTouch:true,isMobile:true}),p=await c.newPage();p.on('pageerror',e=>E.push(e.message));
const S=JSON.parse(fs.readFileSync('q4.json','utf8'));await p.addInitScript(s=>{if(!localStorage.getItem('emberforge_save_v1'))localStorage.setItem('emberforge_save_v1',s)},JSON.stringify(S));
await p.goto('http://localhost:8140/index.html');await p.waitForTimeout(2000);await p.tap('text=Continue');await p.waitForFunction(()=>!kind&&inHub(),null,{timeout:40000});await p.waitForTimeout(400);
const Q=(f,a)=>p.evaluate(f,a),W=()=>p.waitForTimeout(350),pic=n=>p.screenshot({path:'SM_'+n+'.png'});
L('old save gets',await Q(()=>[G.menu().whetstones,G.menu().marks]));
await Q(()=>{who='smith';const m=G.menu();atCounter=true;open('talk')});await W();await pic('smith');L('smith page',await Q(()=>menu.innerText.slice(0,160).replace(/\n+/g,' | ')));
const id=await Q(()=>{const m=G.menu(),i=m.worn.map(w=>w.item).find(i=>i&&i.lines.length>1);picked=i.id;render();return i.name});await W();await p.evaluate(()=>{const e=[...menu.querySelectorAll('h3')].find(e=>/Mark/.test(e.textContent));if(e)e.scrollIntoView({block:'center'})});await W();await pic('mark');L('item',id,await Q(()=>/Roll .* again/.test(menu.innerText)));
const r=p.getByRole('button',{name:/^Roll/});if(await r.count()){await r.first().tap();await W();await p.evaluate(()=>{const e=[...menu.querySelectorAll('h3')].find(e=>/Keep the old/.test(e.textContent));if(e)e.scrollIntoView({block:'center'})});await W();await pic('offer');L('offer',await Q(()=>JSON.stringify(G.menu().markOffer)))}
const k=p.getByRole('button',{name:/^Keep/});if(await k.count()){await k.first().tap();await W();L('after',await Q(()=>[G.menu().marks,G.menu().markOffer]))}
await Q(()=>{stones=[0,0];render()});await W();await pic('news');
await b.close();L('errors',E)})().catch(e=>{console.log('STOP',e.message.slice(0,400));process.exit(1)})
