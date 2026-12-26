// node page_audit.js <address of the built page>: does every thing in the rules have its picture and its words on the page?
const {chromium}=require('playwright');(async()=>{const b=await chromium.launch(),p=await b.newPage(),E=[];p.on('pageerror',e=>E.push('error '+e.message));
await p.goto(process.argv[2]||'http://localhost:8140/index.html');await p.waitForTimeout(2500);
const bad=await p.evaluate(()=>{const o=[];for(const n of G.pictures())if(!ICON[n==='stat_resistance'?'stat_resilience':n])o.push('no picture: '+n);for(const a of G.abilities())if(!HELPS[a])o.push('no help text: '+a);for(const s of G.slots())if(!WSLOTS.flat().includes(s))o.push('no place on the gear page: '+s);
for(const f of FOLK)if(!f.who&&!f.chest&&!TALK[f.id])o.push('nothing to say: '+f.name);const m=G.menu();for(const q of m.zones)if(q.act>1&&!q.title)o.push('zone without a name');return o});
await b.close();const all=[...bad,...E];console.log(all.length?'PAGE AUDIT FAILED\n'+all.join('\n'):'PAGE AUDIT OK');process.exit(all.length?1:0)})().catch(e=>{console.log('PAGE AUDIT STOPPED',e.message.slice(0,300));process.exit(1)})
