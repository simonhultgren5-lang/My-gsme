// Opens every screen with a mid-game hero and takes a picture of each: node ui.js [prefix] [w h]
const {chromium}=require('playwright');const pre=process.argv[2]||'u',W=+process.argv[3]||390,H=+process.argv[4]||780;
(async()=>{const b=await chromium.launch();const c=await b.newContext({viewport:{width:W,height:H},hasTouch:true,deviceScaleFactor:1.5});const p=await c.newPage();p.on('pageerror',e=>console.log('ERR',e.stack.slice(0,400)));
await p.goto('file:///home/claude/web/index.html');await p.waitForTimeout(900);const snap=n=>p.screenshot({path:pre+'_'+n+'.png'});await snap('village0');
await p.evaluate(()=>{const s=JSON.parse(G.save());s.act1={...(s.act1||{})};window.S0=s});console.log(await p.evaluate(()=>JSON.stringify(S0).slice(0,1500)));
const sv=process.env.SAVE&&require('fs').existsSync(process.env.SAVE)?require('fs').readFileSync(process.env.SAVE,'utf8'):null;
if(sv){await p.evaluate(s=>{localStorage.setItem('emberforge_save_v1',s)},sv);await p.reload();await p.waitForTimeout(900)}
for(const k of['village','bag','gems','shop','forge']){await p.evaluate(k=>open(k),k);await p.waitForTimeout(250);await snap(k)}
await p.evaluate(()=>{G.zone('ASHFORD_FIELDS');runNo++;fresh();close()});await p.waitForTimeout(900);await snap('hud');await p.evaluate(()=>open('pause'));await p.waitForTimeout(200);await snap('pause');
await b.close()})();
