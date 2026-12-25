const {chromium}=require('playwright'),fs=require('fs');(async()=>{const b=await chromium.launch(),E=[];
for(const [t,how] of [['ANVIL_HEEL','stand'],['BACKDRAFT_SABATONS','dash']]){const c=await b.newContext({viewport:{width:800,height:350},hasTouch:true,isMobile:true}),p=await c.newPage();p.on('pageerror',e=>E.push(e.message));
const q=JSON.parse(fs.readFileSync('q4.json','utf8')),i={id:'ub',slot:'BOOTS',kind:'UNIQUE',quality:2,look:1,locked:false,trait:t,lines:[{s:'STAMINA',t:2,v:9},{s:'RESISTANCE',t:2,v:60}]};q.equipped.push?q.equipped.push(i):q.equipped.BOOTS=i;
await p.addInitScript(s=>localStorage.setItem('emberforge_save_v1',s),JSON.stringify(q));await p.goto('http://localhost:8140/index.html');await p.waitForTimeout(2000);await p.tap('text=Continue');await p.waitForFunction(()=>!kind&&inHub(),null,{timeout:40000});await p.waitForTimeout(300);
if(how==='stand'){await p.evaluate(()=>{open('bag');onlySlot='Boots';picked='ub';render()});await p.waitForTimeout(400);await p.screenshot({path:'UB_card.png'});await p.evaluate(()=>close())}
await p.evaluate(()=>go(G.menu().zones.find(z=>z.id==='WHITE_FORD')));await p.waitForFunction(()=>!kind&&!inHub(),null,{timeout:40000});await p.waitForTimeout(1700);
const at=()=>p.evaluate(()=>[V.p.x.toFixed(2),V.p.y.toFixed(2),V.p.slams,V.p.drafts,V.p.dashLock]);console.log(t,'before',await at());
await p.evaluate(()=>G.dash(1,0));await p.waitForTimeout(130);await p.screenshot({path:'UB_'+how+'.png'});await p.waitForTimeout(400);console.log(t,'after',await at());await c.close()}
await b.close();console.log('errors',E)})().catch(e=>{console.log('STOP',e.message.slice(0,400));process.exit(1)})
