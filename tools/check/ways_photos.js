const {chromium}=require('playwright'),fs=require('fs');(async()=>{const b=await chromium.launch();const E=[];
for(const [nm,vp] of [['w',{width:800,height:350}],['u',{width:390,height:780}]]){const c=await b.newContext({viewport:vp,hasTouch:true,isMobile:true});const p=await c.newPage();p.on('pageerror',e=>E.push(nm+e.message));
await p.addInitScript(s=>localStorage.setItem('emberforge_save_v1',s),fs.readFileSync('q4.json','utf8'));await p.goto('http://localhost:8140/index.html');await p.waitForTimeout(2000);await p.tap('text=Continue');await p.waitForFunction(()=>!kind&&inHub(),null,{timeout:40000});await p.waitForTimeout(400);
const S=n=>p.screenshot({path:'WY_'+nm+n+'.png'});
console.log(nm,await p.evaluate(()=>{const m=G.menu();return JSON.stringify({lv:m.level,bar:m.bar,dash:m.dashSockets,pas:m.passives.map(p=>p.icon+':'+p.in+':'+p.fits.includes('DASH'))})}));
if(nm==='w'){await p.evaluate(()=>{open('gems');abOn='DASH';render()});await p.waitForTimeout(400);await S('dash');
await p.evaluate(()=>{sockOn=0;render()});await p.waitForTimeout(200);await S('dash2');
await p.evaluate(()=>{open('tree');waysOpen=true;waySeen='The Millrace';render()});await p.waitForTimeout(400);await S('way');
await p.evaluate(()=>{waySeen='The Burning Road';render();document.querySelector('.wways .wside .wscroll').scrollTop=260});await p.waitForTimeout(300);await S('way2')}
else{await p.evaluate(()=>open('bag'));await p.waitForTimeout(1200);await S('bag');await p.evaluate(()=>{gemOn='DASH';render()});await p.waitForTimeout(300);await S('dash');
await p.evaluate(()=>{gemOn=null;const m=castMenuNow(),u=allGems(m).find(u=>u.pas&&!u.in&&u.fits.some(f=>f.id==='DASH'));if(u)setGem(m,u.id,'DASH',0);gemOn='DASH';render()});await p.waitForTimeout(300);await S('dash2');console.log('placed',await p.evaluate(()=>JSON.stringify(G.menu().passives.filter(p=>p.in==='DASH').map(p=>p.id))));
await p.evaluate(()=>{gemOn=null;open('tree');waysOpen=true;render()});await p.waitForTimeout(300);await p.evaluate(()=>document.querySelector('details').open=true);await S('way')}
await c.close()}await b.close();console.log('errors',E)})().catch(e=>{console.log('STOP',e.message.slice(0,500));process.exit(1)})
