// ---------- the phone held sideways: gear, abilities, stats ----------
/* The same rules as the upright pages, laid out in three columns: a list or the hero, the thing itself, and one card that says everything about what was tapped.
   Tried out first as docs/ui/sideways. WD is true when the screen is clearly wider than it is tall. */
let onlySlot=null,abOn='CLEAVE',sockOn=null,rolls=false,pouch=false;
const WSLOTS=[['Weapon','Gloves','Ring'],['Helmet','Cuirass','Amulet','Boots']];
const wideNav=m=>h('div',{cls:'wnav'},[['bag','bag','Gear',0],['gems','skills','Abilities',V.gemDot],['stats','stat_strength','Stats',0],['tree','tree','Tree',m.tree.points]].map(([k,i,t,dot])=>h('button',{cls:kind===k?'on':'',...(kind===k?{'aria-current':'page'}:{}),on:()=>{if(kind!==k)open(k)}},pic(i),h('span',{},t),dot?h('i',{cls:'dot'}):null)),h('button',{cls:'out',on:leave},'×',h('span',{cls:'sr'},'Close')));
const widePage=(m,cls,...c)=>h('div',{cls:'wd '+cls},wideNav(m),...c);
const wideBox=(i,sel)=>h('div',{cls:'wi '+i.kind+(sel?' on':'')},pic(i.icon,i.name),i.found?h('b',{},'New'):i.num.delta>0?h('em',{},'▲'):null,i.locked?h('u',{},pic('lock')):null);
const wideHim=()=>h('div',{cls:'whim'},pic('him_'+(V.p.body||1),'You'));
const change=(sign,t)=>h('i',{cls:sign>0?'up':sign<0?'down':'same'},sign?(sign>0?'▲ ':'▼ ')+t:'same');
const ruleRow=(t,lost)=>t?h('div',{cls:'wrule'+(lost?' off':'')},pic(t.icon),h('p',{},h('b',{},(lost?'You lose: ':'')+t.title+'. '),t.text)):null;
const divide=()=>h('div',{cls:'wline','aria-hidden':'true'});
/** One card for an item. What it does comes first, then every number beside how it changes, and last what he would give up. */
function wideCard(i,m,acts){const w=wornIn(m,i.slot),own=w&&w.id===i.id,cmp=w&&!own,has=t=>[i.trait,i.also].some(q=>q&&t&&q.text===t.text),pc=/%/.test(i.num.value)?'%':'';
return h('aside',{cls:'wside wcard '+i.kind},h('div',{cls:'whead'},h('div',{cls:'grow'},h('h2',{},i.name),h('small',{},KINDS[i.kind]+' '+i.slot.toLowerCase()+(own?', you wear this':''))),h('div',{cls:'wart'},pic(i.icon,''))),h('div',{cls:'wnum'},h('b',{},i.num.value),h('span',{},i.num.label),cmp?change(Math.sign(i.num.delta),Math.abs(i.num.delta)+pc):null),divide(),
h('div',{cls:'wscroll keep'},ruleRow(i.trait),ruleRow(i.also),i.trait&&i.lines.length?divide():null,
h('div',{cls:'wrows'},i.lines.map(l=>h('div',{cls:l.perfect?'best':''},h('p',{},h('b',{},'+'+l.value),' '+l.title),cmp?change(l.sign,l.diff):h('i'),rolls?h('u',{},h('span',{},l.from),h('s',{style:`--w:${Math.max(4,l.k*100)}%`}),h('span',{},l.to)):null)),cmp?i.loses.map(l=>h('div',{cls:'gone'},h('p',{},'No '+l.title.toLowerCase()),change(-1,l.value))):null),
cmp&&(!has(w.trait)&&w.trait||!has(w.also)&&w.also)?divide():null,cmp&&!has(w.trait)?ruleRow(w.trait,1):null,cmp&&!has(w.also)?ruleRow(w.also,1):null,
i.lines.length?h('button',{cls:'wtext',on:()=>{rolls=!rolls;render()}},rolls?'Hide how good the rolls are':'Show how good the rolls are'):null),
h('div',{cls:'wacts'},acts||(own?h('button',{cls:'grow',on:()=>{picked=null;render()}},'Close'):[h('button',{cls:'key'+(i.locked?' on':''),'aria-label':i.locked?'Unlock':'Lock',on:()=>{G.lock(i.id);save();render()}},pic('lock')),h('button',{off:i.locked,on:()=>{G.melt(i.id);sfx('BOSS_SLAM');picked=null;save();render()}},'Salvage +'+i.melt),h('button',{cls:'main grow',on:()=>wearIt(i.id)},'Wear')])))}
function wideGear(m){const all=[...m.bag,...m.worn.map(w=>w.item).filter(Boolean)],i=all.find(q=>q.id===picked),list=m.bag.filter(q=>!onlySlot||q.slot===onlySlot);
const slot=s=>{const it=wornIn(m,s);return h('button',{cls:'wslot'+(onlySlot===s?' on':''),'aria-label':s,on:()=>{onlySlot=onlySlot===s?null:s;picked=onlySlot&&it?it.id:null;render()}},it?wideBox(it):h('div',{cls:'wi none'}),h('span',{},s))};
return widePage(m,'wgear',h('div',{cls:'wdoll'},wideHim(),WSLOTS.map((l,n)=>h('div',{cls:'wcol '+(n?'r':'l')},l.map(slot)))),
h('section',{cls:'wbag'},h('header',{},h('h1',{},onlySlot||'Bag'),onlySlot?h('button',{cls:'wtext',on:()=>{onlySlot=null;render()}},'Show all'):m.spares?h('button',{cls:'wtext',on:()=>{G.meltAll();sfx('BOSS_SLAM');picked=null;save();render()}},'Melt '+m.spares):null,h('small',{},m.bag.length+'/'+m.bagMax),money(m.shards)),
h('div',{cls:'wgrid wscroll keep'},list.map(q=>h('button',{'aria-label':q.name,on:()=>{picked=q.id;render()}},wideBox(q,q.id===picked))),Array.from({length:Math.max(0,onlySlot?0:Math.max(20,Math.ceil(m.bag.length/4)*4+4)-m.bag.length)},()=>h('div',{cls:'wi hole'})),list.length?null:h('p',{},onlySlot?`Nothing else for this place in your bag.`:'Your bag is empty. The glowing enemy in a zone always drops two items.'))),
i?wideCard(i,m):h('aside',{cls:'wside empty'},h('p',{},'Tap an item to read it.'),h('p',{},'Tap a place on the hero to see only what fits there.')))}
const WPLACES={0:[],1:[[50,84]],2:[[20,74],[80,74]],3:[[15,58],[50,85],[85,58]]};
const gemPic=u=>pic(u.icon||u.id.toLowerCase()),abPic=s=>pic(s.id==='QUENCH'?(s.form==='BLADESTORM'?'quench_bladestorm':'quench_plain'):s.id.toLowerCase());
const gemWords=u=>[h('b',{},(u.pas?u.value+' ':'')+u.title),h('small',{},u.pas?u.say:u.text)];
function wideAbilities(m0){const m=learnt(castMenuNow()),lines=[...(m.quench.sockets?[]:[m.quench]),...m.skills];
const s=lines.find(q=>q.id===abOn)||lines[0],room=q=>roomIn(m,q),used=q=>m.bar.includes(q.id)||q.id==='QUENCH'||q.id==='DASH',shut=q=>q.lvl>m.level,loose=allGems(m).filter(u=>u.owned&&!u.in);
const row=q=>h('button',{cls:(q===s&&!pouch?'on':'')+(shut(q)?' shut':''),on:()=>{abOn=q.id;sockOn=null;pouch=false;formSeen=null;render()}},abPic(q),h('span',{},h('b',{},q.title),shut(q)?h('small',{},'Level '+q.lvl):h('span',{cls:'wpips'},Array.from({length:room(q)},(_,k)=>h('i',{cls:gemsOf(q)[k]?'f '+gemsOf(q)[k].kind:''},gemsOf(q)[k]?gemPic(gemsOf(q)[k]):null)))));
const order={QUENCH:0,DASH:9},main=lines.filter(used).sort((a,b)=>(order[a.id]??1+m.bar.indexOf(a.id))-(order[b.id]??1+m.bar.indexOf(b.id))),rest=lines.filter(q=>!used(q)),on=gemsOf(s),n=shut(s)?0:room(s),P=WPLACES[Math.min(3,n)]||[],cur=sockOn!=null?on[sockOn]:null;
const forge=h('div',{cls:'wforge'});forge.insertAdjacentHTML('beforeend','<svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">'+P.map(([x,y],k)=>`<path d="M50 40L${x} ${y}" stroke="${on[k]?'#ff8a2e':'#4a382a'}" stroke-width="${on[k]?6:4}" vector-effect="non-scaling-stroke"/>`).join('')+'</svg>');
forge.append(h('h1',{},s.title),h('button',{cls:'wcore','aria-label':s.title,on:()=>{sockOn=null;pouch=false;render()}},abPic(s)),...P.map(([x,y],k)=>h('button',{cls:'wsock'+(on[k]?' f '+on[k].kind:'')+(sockOn===k?' on':'')+(on[k]&&popped===on[k].id?' pop':''),style:`left:${x}%;top:${y}%`,'aria-label':on[k]?on[k].title:'Empty socket',on:()=>{sockOn=sockOn===k?null:Math.min(k,on.length);pouch=false;render()}},on[k]?gemPic(on[k]):'+')));popped=null;
const put=u=>()=>{setGem(m,u.id,s.id,sockOn);castFx.length=0;sockOn=null;render()},pick=(u,f)=>h('button',{cls:'wpick '+u.kind,on:f},gemPic(u),h('span',{},gemWords(u)));
let side;if(pouch)side=[h('h2',{},'Loose gems'),h('div',{cls:'wscroll keep'},loose.length?loose.map(u=>h('div',{cls:'wpick '+u.kind},gemPic(u),h('span',{},gemWords(u)),u.pas?h('button',{on:()=>{G.meltGem(u.id);sfx('BOSS_SLAM');save();render()}},'Salvage +'+u.melt):null)):h('p',{},'Every gem you own is in use.')),h('div',{cls:'wacts'},h('button',{cls:'grow',on:()=>{pouch=false;render()}},'Close'))];
else if(sockOn!=null){const fit=loose.filter(u=>u.fits.some(q=>q.id===s.id));side=[h('h2',{},cur?'In this socket':'Choose a gem'),h('div',{cls:'wscroll keep'},cur?[h('div',{cls:'wrule'},gemPic(cur),h('p',{},gemWords(cur))),h('h3',{},'Change it for')]:null,fit.length?fit.map(u=>pick(u,put(u))):h('p',{},'You have no loose gem that fits here.')),h('div',{cls:'wacts'},cur?h('button',{on:()=>{G.support(s.id,cur.id);sockOn=null;save();render()}},'Take out'):null,h('button',{cls:'grow',on:()=>{sockOn=null;render()}},'Close'))]}
else{const Q=s.id==='QUENCH',f=Q&&(s.forms.find(f=>f.id===(formSeen||s.form))||s.forms[0]),heats=Q?f.heats.filter(q=>q.st):s.heats;
side=[h('div',{cls:'wscroll keep'},Q&&s.forms.length>1?h('div',{cls:'wforms'},s.forms.map(o=>h('button',{cls:o.id===f.id?'on':'',on:()=>{formSeen=o.id;render()}},o.title))):null,h('p',{},shut(s)?`Opens at level ${s.lvl}.`:Q?f.text:s.text||'Always with you, and free.'),
Q&&f.id!==s.form?h('button',{cls:'main',on:()=>{G.form(f.id);formSeen=null;sfx('FORGE');save();render()}},'Use '+f.title):null,
s.hit&&!shut(s)?h('div',{cls:'wtwo'},h('div',{},h('b',{},s.hit),h('span',{},'damage, cold blade')),h('div',{},h('b',{},s.ready+' s'),h('span',{},'until ready again'))):null,HELPS[s.id]?h('p',{cls:'dim'},Q&&s.forms.length<2?HELPS.QUENCH+' New forms open after the Warden.':HELPS[s.id]):null,
s.id==='DASH'&&m.dashSockets<2?h('p',{cls:'dim'},m.dashSockets?'A second socket opens at level 12.':'The first socket opens at level 4.'):null,
!used(s)&&!shut(s)?[h('h3',{},'Put it in place of'),seats(m,s)]:null,
h('h3',{},'What the heat changes'),h('div',{cls:'wheat'},heats.map(q=>[h('b',{style:'color:'+HEATCOL[q.st]},q.name),h('span',{},q.text)])),on.length?[h('h3',{},'Its gems'),on.map(u=>h('div',{cls:'wrule'},gemPic(u),h('p',{},gemWords(u))))]:null)]}
return widePage(m,'wabil',h('div',{cls:'wlist wscroll keep'},main.map(row),rest.length?[h('h3',{},'Not in use'),rest.map(row)]:null,loose.length?h('button',{cls:pouch?'on':'',on:()=>{pouch=true;sockOn=null;render()}},gemPic(loose[0]),h('span',{},h('b',{},'Loose gems'),h('small',{},loose.length))):null),forge,h('aside',{cls:'wside'},side))}
function wideStats(m){const s=m.stats.find(q=>q.id===statOn)||m.stats[0],n=v=>parseFloat(v)||0,parts=[[s.id==='crit'?'Start':'Level',s.level],['Gear',s.gear],['Tree',s.tree],['Gems',s.gems]],sum=parts.reduce((a,[,v])=>a+n(v),0);
return widePage(m,'wstat',h('div',{cls:'wdoll'},wideHim(),h('h1',{},'Level '+m.level),h('p',{cls:'wlife'},h('b',{},m.life),'life')),
h('div',{cls:'wlist wscroll keep'},m.stats.map(q=>h('button',{cls:q===s?'on':'',on:()=>{statOn=q.id;render()}},statPic(q.id),h('span',{},q.title),h('b',{},q.value)))),
h('aside',{cls:'wside'},h('div',{cls:'wscroll'},h('div',{cls:'wbig'},h('b',{},s.value),s.title),h('p',{cls:'now'},s.now),h('p',{},s.text),h('h3',{},'Where it comes from'),h('div',{cls:'wfrom'},parts.map(([t,v])=>h('div',{},h('span',{},t),h('s',{style:`--w:${sum?n(v)/sum*100:0}%`}),h('b',{},v)))),s.max?h('p',{cls:'dim'},`It never goes above ${s.max}.`):null)))}
// --- ways to play: the whole of a way, and what he already has of it ---
let waySeen=null;const FROM={2:'From Act 2',3:'From Act 3',4:'In the endgame'};
const gotIt=q=>q.on?h('small',{cls:'on'},'In use'):q.own?h('small',{cls:'own'},'You have it'):h('small',{},FROM[q.act]||'Not found yet');
const wayGems=l=>l.length?l.map(u=>h('span',{cls:'wgem'+(u.on?' on':u.own?' own':'')},pic(u.id.toLowerCase()),u.title)):h('span',{cls:'wgem'},'Any passive gems');
/** The parts of one way: abilities with their gems, Quench, Dash, and then what he wears. */
function wayParts(b,m){const skill=(p,t,q,...g)=>h('div',{cls:'wpart'},pic(p),h('div',{},h('b',{},t),q,h('p',{cls:'wgems'},...g)));
return[h('h3',{},'Abilities and gems'),b.bar.map(k=>skill(k.id.toLowerCase(),k.title,gotIt(k),wayGems(k.gems))),
skill(b.form==='Bladestorm'?'quench_bladestorm':'quench_plain','Quench: '+b.form,b.formOpen?gotIt({on:b.formOn,own:true}):h('small',{},'After the Warden'),wayGems([b.quenchGem])),
skill('dash','Dash',null,b.dash.map(g=>h('span',{cls:'wgem'},pic(g.icon),g.title))),
h('h3',{},'What to wear'),b.parts.map(t=>h('div',{cls:'wpart'},pic(t.icon),h('div',{},h('b',{},t.title),gotIt(t),h('p',{},t.slot+'. '+t.text)))),
h('h3',{},'If you are lucky'),h('div',{cls:'wpart'},pic(b.unique.icon),h('div',{},h('b',{},b.unique.title),gotIt(b.unique),h('p',{},b.unique.slot+'. '+b.unique.text)))]}
function wideWays(m,at){const B=m.tree.builds,b=B.find(q=>q.name===(waySeen||following))||B[0],keyOf=q=>q.ids.map(i=>at[i]).find(n=>n.size==='KEY'),got=q=>q.ids.filter(i=>at[i].on).length,K=keyOf(b),on=b.name===following;
return widePage(m,'wways',h('div',{cls:'wlist wscroll keep'},B.map(q=>h('button',{cls:q===b?'on':'',on:()=>{waySeen=q.name;render()}},pic(keyOf(q).id),h('span',{},h('b',{},q.name),h('small',{},q.name===following?'You follow this':got(q)+' of '+q.ids.length))))),
h('section',{cls:'wway'},h('div',{cls:'wscroll keep'},h('h1',{},b.name),h('p',{},b.play),h('div',{cls:'wrule'},pic(K.id),h('p',{},h('b',{},K.title+'. '),K.text,m.level<K.opens?h('small',{},'Opens at level '+K.opens):null))),
h('div',{cls:'wacts'},h('button',{on:()=>{waysOpen=false;waySeen=null;render()}},'Back'),h('button',{cls:'grow'+(on?'':' main'),on:()=>{follow(on?null:b.name);waysOpen=false;waySeen=null;picked=null;TV.s=0;render()}},on?'Stop following':'Follow'))),
h('aside',{cls:'wside'},h('div',{cls:'wscroll keep'},wayParts(b,m))))}
const wideOf=k=>({bag:wideGear,gems:wideAbilities,stats:wideStats})[k];
/** The same card wherever an item is looked at: in the shop, the vault, at a beam. */
const wideOver=(i,m,acts,cls)=>h('div',{cls:'wd wover '+(cls||'')},wideCard(i,m,acts));
/** Two finds and one to keep: both cards at once, with the words above them. */
const widePair=(left,m,words)=>h('div',{cls:'wd wpair'},h('header',{},words),left.map(i=>wideCard(i,m,[h('button',{cls:'main grow',on:()=>takeIt(i)},'Take')])));
