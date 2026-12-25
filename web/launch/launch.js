// Only in the version with its own link: full screen, sideways, an icon on the phone, and play without internet.
{const app=()=>matchMedia('(display-mode: fullscreen),(display-mode: standalone)').matches;let ask=null;
addEventListener('beforeinstallprompt',e=>{e.preventDefault();ask=e;show()});addEventListener('appinstalled',()=>{ask=null;show()});
/** A button on the first screen, while the game is not on the phone yet. */
function show(){const old=document.getElementById('install'),t=document.querySelector('.title>div');if(!ask||!t){if(old)old.remove();return}if(old)return;const b=document.createElement('button');b.id='install';b.textContent='Install on this phone';b.onclick=async()=>{const q=ask;ask=null;b.remove();q.prompt()};t.append(b)}
new MutationObserver(show).observe(document.getElementById('menu'),{childList:true});
document.addEventListener('click',e=>{if(app()||!matchMedia('(pointer:coarse)').matches||!e.target.closest('.title button.main'))return;const d=document.documentElement;if(d.requestFullscreen)d.requestFullscreen({navigationUI:'hide'}).then(()=>screen.orientation&&screen.orientation.lock&&screen.orientation.lock('landscape')).catch(()=>{})},true);
if('serviceWorker'in navigator)addEventListener('load',()=>navigator.serviceWorker.register('sw.js').then(()=>navigator.serviceWorker.ready).then(r=>setTimeout(()=>r.active.postMessage({pics:[...new Set(document.documentElement.innerHTML.match(/pics\/[a-z_0-9]+-[0-9a-f]{8}\.(webp|mp3)/g))]}),6000)).catch(()=>{}));
if(navigator.storage&&navigator.storage.persist)navigator.storage.persist().catch(()=>{})}
