/* What the enemies and the loot sound like (docs/from_chatgpt/sounds). Nothing here changes the game: it listens to what happened since the last picture. */
const VOICES=(()=>{const said={};let foes=null,loot=null,zone=null,shots=0;
/** gap: seconds before the same sound may come again, so that a horde does not become one long noise. */
function say(n,v=1,gap=.07,rate=1){if(!ac||ac.state!=='running')return;desk();threadTape();const t=ac.currentTime;if(t-(said[n]||-9)<gap)return;said[n]=t;reel(n,v,rate*R(.95,1.05))}
const DEATH={BRUTE:['brute_death',1],WARLOCK:['warlock_death',.8],SHIELDBEARER:['shield_death',.85],MENDER:['mender_death',.8],BOSS:['warden_death',1.2]},READY={IMP:['imp_attack',.35,.35],BRUTE:['brute_charge',.9,.5],WARLOCK:['warlock_cast',.6,.3],MENDER:['mender_heal',.8,.5]};
// the creatures of the Salt Stair have their own throats
const WETDEATH={IMP:['boar_death',.4,.09,1.5],BRUTE:['boar_death',1],WARLOCK:['bird_death',.85],TUGMUSSEL:['mussel_death',.9],UNDERWING:['ray_death',.9],LEECH:['mussel_death',.45,.12,1.5],BOSS:['hinge_death',1.2]},WETREADY={BRUTE:['boar_charge',.9,.5],WARLOCK:['bird_throat',.7,.3],TUGMUSSEL:['mussel_open',.8,.3],UNDERWING:['ray_rise',.4,.35,.55]};
const BELLDEATH={IMP:['imp_death_2',.6,.05,.7],BRUTE:['brute_death',1.1,.07,.85],WARLOCK:['choir_death',.9],BELL_RINGER:['ringer_death',1],BOSS:['mother_death',1.3]},BELLREADY={IMP:['hound_bark',.45,.35],BRUTE:['bellows_breath',1,.5],WARLOCK:['choir_sing',.7,.3],BELL_RINGER:0};
function step(){const v=V,sea=SALT.wet(),iron=FOUNDRY.here(),p=v.p,key=v.zone+'|'+runNo,near=e=>Math.hypot(e.x-p.x,e.y-p.y)<1.6,now={};let n=0;for(const s of v.shots)if(!s.mine)n++;
for(const e of v.enemies){const o=foes&&foes[e.id];now[e.id]={t:e.type,x:e.x,y:e.y,sleep:e.sleep,tel:e.tel>0,shell:e.shell,rage:e.rage,hp:e.hp};if(!o||!near(e))continue;
if(o.sleep&&!e.sleep&&e.type==='IMP')iron?say('hound_bark',.7,1.4,.85):sea?say('boar_dig',.4,1.6,1.4):say('imp_alert',.5,1.6);if(sea&&o.tel&&!(e.tel>0)&&e.move==='HOOK'&&e.type!=='BOSS')say('mussel_rope',.9,.2);
{const q=(iron?BELLREADY:sea?WETREADY:READY)[e.type];if(e.tel>0&&!o.tel&&q)say(...q)}
if(o.shell&&!e.shell&&e.type!=='BOSS')say(sea?'boar_salt_break':'shield_break',1,.2);
if(e.type==='BRUTE'&&o.hp-e.hp>.02)say('brute_hit',.55,.16);
if(e.type==='SHIELDBEARER'&&e.takes<1&&e.flash>.1&&o.hp-e.hp<.03)say('shield_block',.6,.2);
if(e.type==='BOSS'){if(e.rage&&!o.rage&&!sea&&!iron)say('warden_rage',1.2,2);if(!e.sleep&&!(e.tel>0)&&!(e.rest>0)&&Math.hypot(e.x-o.x,e.y-o.y)>.1*DT)sea?say('brute_step',.5,.3,.8):say('warden_step',.5,.62)}}
if(foes&&zone===key){for(const id in foes){const o=foes[id];if(now[id]||!near(o))continue;if(iron&&BELLDEATH[o.t])say(...BELLDEATH[o.t]);else if(sea&&WETDEATH[o.t])say(...WETDEATH[o.t]);else if(o.t==='IMP')say('imp_death_'+(1+(Math.random()*3|0)),.6,.05);else if(DEATH[o.t])say(...DEATH[o.t])}
if(n>shots)say(iron?'choir_shot':sea?'bird_shot':'warlock_shot',.55,.12);
for(const l of v.loot)if(!loot[l.id]){const q={PLAIN:['drop_common',.6],FINE:['drop_uncommon',.75],MARKED:['drop_rare',.9],LIVING:['drop_epic',1],LEGENDARY:[TAKES.drop_legendary?'drop_legendary':'drop_epic',1.3],UNIQUE:[TAKES.drop_unique?'drop_unique':'drop_epic',1.3],GEM:(l.gem||'').startsWith('pg_')?['gem_passive',1.1]:0}[l.kind];if(q){say(q[0],q[1],.09);if((l.kind==='LEGENDARY'||l.kind==='UNIQUE')&&!TAKES.drop_unique)say('forge_light',1.1,.09)}}}
foes=now;loot={};for(const l of v.loot)loot[l.id]=1;zone=key;shots=n}
return{say,step}})();
