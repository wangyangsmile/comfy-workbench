
/* 相册架 · 挂在 ComfyUI /gallery；同源相对路径，无需另起服务。
   Lucian UX/UI Prompt elements ported (MIT License (c) 2026 Seokwoooo):
   #016 / #041 / #416 / #435 / #439 / #061 — https://lucianlabs.dev/uxui-prompt/ */

const API_BASE='';   // 插件版：与 ComfyUI /gallery 同源
const PAGE_LIMIT=200;
const PER_PAGE=6;                       // 每页 6 张：3 列 × 2 行
const SPINES=['#4F46E5','#0E7490','#BE185D','#B45309','#15803D','#6D28D9','#0F766E','#C2410C','#3F5F7A','#7C3AED'];
const WEEK=['周日','周一','周二','周三','周四','周五','周六'];
const RM=matchMedia('(prefers-reduced-motion: reduce)').matches;

let ALL=[], TRASH=[], GROUPS=new Map();
let VIEWDAY=null, VIEWMODE='album';
let PAGES=[], CUR=0, FLIPPING=false;
let GROUP=null;                         // 当前版本组 {id,name,members}
let MULTI=false, SEL=new Set();         // 多选合并态
let LB_IDX=0, LB_FROM_RECT=null, LB_FROM_ID=null, LB_PENDING=false;

const $=s=>document.querySelector(s);
function api(p){return API_BASE+p}

/* ---------- 主题 ---------- */
const THEME_KEY='albumShelf.theme';
function effectiveTheme(){
  const t=document.documentElement.getAttribute('data-theme');
  if(t)return t;
  return matchMedia('(prefers-color-scheme: dark)').matches?'dark':'light';
}
function updateThemeIcon(){
  const b=$('#btnTheme'); if(!b)return;
  const dark=effectiveTheme()==='dark';
  b.innerHTML=dark
    ?'<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2.5v2M12 19.5v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2.5 12h2M19.5 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>'
    :'<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20.5 14.8A8.8 8.8 0 0 1 9.2 3.5a7.3 7.3 0 1 0 11.3 11.3z"/></svg>';
  b.setAttribute('aria-label', dark?'切换到浅色主题':'切换到深色主题');
  b.title=dark?'切换到浅色主题':'切换到深色主题';
}
function setTheme(t,persist){
  if(t==='light'||t==='dark'){
    document.documentElement.setAttribute('data-theme',t);
    if(persist)localStorage.setItem(THEME_KEY,t);
  }else{
    document.documentElement.removeAttribute('data-theme');
    if(persist)localStorage.removeItem(THEME_KEY);
  }
  const meta=document.querySelector('meta[name="theme-color"]');
  if(meta)meta.content=effectiveTheme()==='dark'?'#07080d':'#f4f2ee';
  updateThemeIcon();
}
function toggleTheme(){
  const next=effectiveTheme()==='dark'?'light':'dark';
  setTheme(next,true);
}

/* ---------- Toast（#435 适配：无撤销，支持错误态/滑动关闭） ---------- */
const TOAST={list:[],h:56,gap:8,max:3,life:4500,paused:false,hover:false};
function layoutToasts(){
  const rg=$('#toastRg'); if(!rg)return;
  const live=TOAST.list.filter(t=>!t.gone), n=live.length;
  live.forEach((t,k)=>{
    const i=n-1-k;
    const y=TOAST.hover?-(i*(TOAST.h+TOAST.gap)):-i*11;
    const s=TOAST.hover?1:1-i*0.055;
    t.el.style.setProperty('--y',y+'px');
    t.el.style.setProperty('--s',s.toFixed(3));
    t.el.style.setProperty('--o',i<TOAST.max?1:0);
    t.el.style.zIndex=String(20-i);
  });
  rg.style.height=(TOAST.hover&&n>1?n*TOAST.h+(n-1)*TOAST.gap:TOAST.h+20)+'px';
}
function toastTimer(t){
  clearTimeout(t.tm); t.t0=Date.now();
  if(!TOAST.paused)t.tm=setTimeout(()=>dismissToast(t),t.left);
}
function dismissToast(t,dir){
  if(!t||t.gone)return;
  t.gone=true; clearTimeout(t.tm);
  const el=t.el;
  const cleanup=()=>{el.remove();const i=TOAST.list.indexOf(t);if(i>=0)TOAST.list.splice(i,1);layoutToasts();};
  if(RM||!el.animate){cleanup();return;}
  const y=el.style.getPropertyValue('--y')||'0px';
  const s=el.style.getPropertyValue('--s')||'1';
  el.classList.add('is-drag'); el.style.pointerEvents='none';
  const frames=dir
    ?[{transform:`translate3d(${t.dx||0}px,${y},0) scale(${s})`,opacity:1},{transform:`translate3d(${dir*340}px,${y},0) scale(${s}) rotate(${dir*5}deg)`,opacity:0}]
    :[{opacity:1},{transform:`translate3d(0,calc(${y} + 14px),0) scale(${s*0.94})`,opacity:0}];
  const anim=el.animate(frames,{duration:dir?220:260,easing:'cubic-bezier(.4,0,.6,1)',fill:'forwards'});
  anim.onfinish=cleanup;
}
function attachToastSwipe(t){
  const el=t.el;let on=false,x0=0;
  el.addEventListener('pointerdown',e=>{
    if(e.button!==0||e.target.closest('button')||t.gone)return;
    on=true;x0=e.clientX;t.dx=0;el.classList.add('is-drag');
    try{el.setPointerCapture(e.pointerId)}catch(_){}
  });
  el.addEventListener('pointermove',e=>{
    if(!on)return; t.dx=e.clientX-x0;
    el.style.setProperty('--x',t.dx.toFixed(1)+'px');
    el.style.opacity=String(Math.max(.35,1-Math.abs(t.dx)/320));
  });
  const end=()=>{
    if(!on)return; on=false; el.style.opacity='';
    if(Math.abs(t.dx)>80){dismissToast(t,t.dx>0?1:-1);return;}
    el.classList.remove('is-drag'); el.style.setProperty('--x','0px'); t.dx=0;
  };
  el.addEventListener('pointerup',end); el.addEventListener('pointercancel',end);
}
function toast(msg){
  const rg=$('#toastRg'); if(!rg)return;
  const el=document.createElement('div'); el.className='u435-t'; el.setAttribute('role','status');
  const err=/失败|错误|不可/.test(msg);
  el.innerHTML='<span class="u435-ic" aria-hidden="true"><span class="ok'+(err?' err':'')+'"><svg viewBox="0 0 24 24">'+(err?'<path d="M12 7v6"/><path d="M12 17h.01"/>':'<path d="m6 12.5 4 4 8-9"/>')+'</svg></span></span>'+
    '<span class="u435-tx"><b></b></span><button type="button" class="u435-x" aria-label="关闭"><svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6 6 18"/></svg></button>'+
    '<span class="u435-pb" aria-hidden="true"></span>';
  el.querySelector('b').textContent=msg;
  const t={el,left:TOAST.life,gone:false};
  el.querySelector('.u435-x').addEventListener('click',()=>dismissToast(t));
  attachToastSwipe(t);
  rg.appendChild(el);
  if(!RM){el.classList.add('is-in');el.style.transition='none';void el.offsetWidth;el.style.transition='';}
  t.left=TOAST.life;
  el.querySelector('.u435-pb').innerHTML='<i style="animation-duration:'+TOAST.life+'ms"></i>';
  TOAST.list.push(t); toastTimer(t);
  const live=TOAST.list.filter(x=>!x.gone);
  if(live.length>TOAST.max)dismissToast(live[0]);
  layoutToasts();
}
(function initToastDock(){
  const rg=$('#toastRg'); if(!rg)return;
  rg.addEventListener('pointerenter',()=>{
    TOAST.hover=true; TOAST.paused=true;
    TOAST.list.forEach(t=>{if(!t.gone){clearTimeout(t.tm);t.left=Math.max(600,t.left-(Date.now()-t.t0));}});
    layoutToasts();
  });
  rg.addEventListener('pointerleave',()=>{
    TOAST.hover=false; TOAST.paused=false;
    TOAST.list.forEach(t=>{if(!t.gone)toastTimer(t);});
    layoutToasts();
  });
})();

/* ---------- 工具 ---------- */
const DAY_FMT=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Shanghai',year:'numeric',month:'2-digit',day:'2-digit'});
const DAY_CACHE=new Map();
function dayKey(createdAt){
  if(DAY_CACHE.has(createdAt))return DAY_CACHE.get(createdAt);
  const iso=createdAt.replace(' ','T')+(/Z$|[+-]\d\d:\d\d$/.test(createdAt)?'':'Z');
  const p=DAY_FMT.formatToParts(new Date(iso));
  const g=t=>p.find(x=>x.type===t).value;
  const key=g('year')+'-'+g('month')+'-'+g('day');
  DAY_CACHE.set(createdAt,key);return key;
}
function imgURL(a){
  const rel=a.url||('/view?filename='+encodeURIComponent(a.filename)+'&subfolder='+encodeURIComponent(a.subfolder)+'&type='+encodeURIComponent(a.source));
  return /^data:|^https?:/.test(rel)?rel:API_BASE+rel;
}
function inTrash(a){
  return (a.subfolder||'').split('/').some(s=>s.toLowerCase()==='_trash');
}

/* ---------- 数据：全量分页 ---------- */
async function fetchQuery(folder,onProgress){
  const out=[];let offset=0;
  while(true){
    // collapse=0 拉全量（服务端 collapse=1 分页会漏数据），前端按 group_id 自行折叠
    const u=api('/houtai/assets/query?source=output&collapse=0&limit='+PAGE_LIMIT+'&offset='+offset+(folder?'&folder='+encodeURIComponent(folder):''));
    const r=await fetch(u,{cache:'no-store'});
    if(!r.ok)throw new Error('HTTP '+r.status);
    const j=await r.json();
    const batch=folder?(j.assets||[]):(j.assets||[]).filter(a=>!inTrash(a));
    out.push(...batch);
    onProgress&&onProgress(out.length);
    if(!j.has_more||(j.assets||[]).length===0)break;
    offset+=PAGE_LIMIT;
    if(offset>20000)break;
  }
  return out;
}
function groupByDay(){
  GROUPS=new Map();
  const visible=ALL.filter(a=>!a.group_id||a.is_cover);
  for(const a of visible){
    const k=dayKey(a.created_at);
    if(!GROUPS.has(k))GROUPS.set(k,[]);
    GROUPS.get(k).push(a);
  }
  for(const arr of GROUPS.values())arr.sort((x,y)=>y.created_at.localeCompare(x.created_at));
}
function membersOfGroup(gid){
  return ALL.filter(a=>a.group_id===gid).sort((a,b)=>(b.is_cover?1:0)-(a.is_cover?1:0)||b.created_at.localeCompare(a.created_at));
}

/* ---------- 离线演示数据 ---------- */
function mockData(){
  const out=[];let n=0;
  const months=[['2026-10',8],['2026-11',10],['2026-12',9]];
  for(const [ym,days] of months){
    for(let d=1;d<=days;d++){
      const day=ym+'-'+String(d).padStart(2,'0');
      const cnt=5+((d*13+Number(ym.slice(-2))*7)%36);
      for(let i=0;i<cnt;i++){
        const h=(i*37+d*11+Number(ym.slice(-2))*13)%360;
        const svg='<svg xmlns="http://www.w3.org/2000/svg" width="400" height="560"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop stop-color="hsl('+h+',64%,62%)"/><stop offset="1" stop-color="hsl('+((h+55)%360)+',58%,34%)"/></linearGradient></defs><rect width="400" height="560" fill="url(#g)"/><circle cx="'+(80+i*13%240)+'" cy="'+(90+i*17%300)+'" r="54" fill="rgba(255,255,255,.22)"/><text x="20" y="530" fill="rgba(255,255,255,.92)" font-size="22" font-family="sans-serif">'+day+' #'+(i+1)+'</text></svg>';
        const demoGid=(i<3)?('g_'+day):'';
        out.push({id:'m'+(n++),created_at:day+' 05:40:00',filename:'mock_'+day+'_'+i+'.png',subfolder:'',source:'output',
          rating:(i%5===0?4:0),fav:false,group_id:demoGid,group_name:'',is_cover:(i===0),group_count:(demoGid?3:0),
          url:'data:image/svg+xml;utf8,'+encodeURIComponent(svg)});
      }
    }
  }
  return out;
}
function mockTrash(){
  const out=[];
  for(let i=0;i<3;i++){
    const h=(i*70)%360;
    const svg='<svg xmlns="http://www.w3.org/2000/svg" width="400" height="560"><rect width="400" height="560" fill="hsl('+h+',40%,45%)"/><text x="20" y="300" fill="#fff" font-size="26" font-family="sans-serif">TRASH '+i+'</text></svg>';
    out.push({id:'t'+i,created_at:'2026-12-15 05:40:00',filename:'trash_'+i+'.png',subfolder:'_trash',source:'output',rating:0,fav:false,url:'data:image/svg+xml;utf8,'+encodeURIComponent(svg)});
  }
  return out;
}

/* ---------- Hero 统计 ---------- */
function updateHeroMeta(){
  const meta=$('#heroMeta'); if(!meta)return;
  const days=GROUPS.size;
  const total=ALL.filter(a=>!inTrash(a)).length;
  const gcount=new Set(ALL.filter(a=>a.group_id&&!inTrash(a)).map(a=>a.group_id)).size;
  const chips=['<span class="meta-chip"><b>'+days+'</b> 天</span>','<span class="meta-chip"><b>'+total+'</b> 张</span>'];
  if(gcount)chips.push('<span class="meta-chip"><b>'+gcount+'</b> 个版本组</span>');
  if(!$('#dot').classList.contains('on'))chips.push('<span class="meta-chip subtle">演示数据</span>');
  meta.innerHTML=chips.join('');
}

/* ---------- #439 Skeleton 初始加载 ---------- */
function renderSkeletonShelf(){
  const ws=[52,88,38,112,46,72,58,98,36,82,50,66];
  const books=ws.map((w,i)=>'<i class="sk-book sk-shimmer" style="--w:'+w+'px;--h:'+(196+(i%3)*26)+'px"></i>').join('');
  $('#shelfArea').innerHTML='<div class="shelf-skel" aria-hidden="true"><div class="sk-month"><i class="sk-line sk-shimmer"></i></div><div class="shelf-board sk-board">'+books+'</div></div>';
}

/* ---------- 书架 ---------- */
function renderShelf(){
  const area=$('#shelfArea');
  if(GROUPS.size===0){
    area.innerHTML='<div class="empty-shelf"><div class="empty-ico" aria-hidden="true">◈</div><b>书架是空的</b><span>去 ComfyUI 生成几张图吧。</span></div>';
    updateHeroMeta();
    return;
  }
  const days=[...GROUPS.keys()].sort().reverse();
  const months=new Map();
  for(const d of days){const m=d.slice(0,7);if(!months.has(m))months.set(m,[]);months.get(m).push(d);}
  let html='',gi=0;
  for(const [month,ds] of months){
    const [y,m]=month.split('-');
    html+='<div class="month-divider"><span class="plaque"><b>'+ (+m) +' 月</b><small>'+y+' · '+ds.length+' 天</small></span><span class="rule"></span></div>';
    html+='<div class="shelf-board">';
    for(const day of ds){
      const arr=GROUPS.get(day);
      const cnt=arr.length;
      const thick=Math.max(30,Math.min(120,30+cnt*0.62));
      const avg=arr.reduce((a,b)=>a+(+b.rating||0),0)/arr.length;
      const stars=Math.round(avg);
      const d=day.split('-')[2];
      const spine=SPINES[gi%SPINES.length];
      const thin=thick<38?' thin':'';
      html+='<button class="book'+thin+'" type="button" style="--thick:'+thick+'px;--spine:'+spine+';--d:'+Math.min(gi*24,460)+'ms" data-day="'+day+'" title="'+day+' · '+cnt+' 张">'+
        '<div class="spine"><span class="day">'+(+m)+'.'+(+d)+'</span><span class="ym">'+y+'</span>'+
        '<span class="cnt">'+cnt+' 张</span>'+
        '<span class="mini-stars">'+[1,2,3,4,5].map(i=>'<i class="'+(i<=stars?'on':'')+'"></i>').join('')+'</span>'+
        '</div></button>';
      gi++;
    }
    html+='</div>';
  }
  area.innerHTML=html;
  area.querySelectorAll('.book').forEach(b=>b.onclick=()=>openBook(b.dataset.day));
  updateHeroMeta();
}

/* ---------- 书册 ---------- */
function isSpread(){return window.innerWidth>900 && window.innerHeight<=window.innerWidth;}
function splitPages(arr){
  const out=[];
  for(let i=0;i<arr.length;i+=PER_PAGE)out.push(arr.slice(i,i+PER_PAGE));
  return out;
}
function showView(){
  const v=$('#bookview');v.classList.remove('hidden');
  bindNav();
  setSeg(VIEWMODE==='trash'?'trash':'shelf');
  if(VIEWMODE!=='trash')navSelect(0);else navSelect(1);
}
function openBook(day){
  VIEWMODE='album';VIEWDAY=day;GROUP=null;
  if(MULTI)exitMulti();
  $('#bvGroupBack').classList.add('hidden');$('#btnMulti').classList.remove('hidden');
  const arr=GROUPS.get(day)||[];
  PAGES=splitPages(arr);CUR=0;
  const d=new Date(day.replace(/-/g,'/'));
  $('#bvTitle').innerHTML=(d.getMonth()+1)+'月'+d.getDate()+'日<span>'+d.getFullYear()+'</span>';
  const avg=arr.reduce((a,b)=>a+(+b.rating||0),0)/arr.length;
  $('#bvStat').textContent=arr.length+' 张 · 平均 '+avg.toFixed(1)+' 星';
  renderSpread();showView();
}
function openTrash(){
  VIEWMODE='trash';VIEWDAY=null;GROUP=null;
  if(MULTI)exitMulti();
  $('#bvGroupBack').classList.add('hidden');$('#btnMulti').classList.add('hidden');
  PAGES=splitPages(TRASH);CUR=0;
  $('#bvTitle').innerHTML='回收站<span>output/_trash</span>';
  $('#bvStat').textContent=TRASH.length+' 张';
  renderSpread();showView();
}
function showShelf(){
  $('#bookview').classList.add('hidden');
  if(MULTI)exitMulti();
  VIEWDAY=null;VIEWMODE='album';GROUP=null;
  $('#bvGroupBack').classList.add('hidden');$('#btnMulti').classList.remove('hidden');
  setSeg('shelf');navSelect(0);
}
function currentList(){
  if(VIEWMODE==='trash')return TRASH;
  if(VIEWMODE==='group')return GROUP?GROUP.members:[];
  return GROUPS.get(VIEWDAY)||[];
}

/* ---------- #416 顶栏分段标签 ---------- */
function setSeg(view){
  const nav=$('#segNav'); if(!nav)return;
  const tl=nav.querySelector('.u416-tl');
  const tabs=[...nav.querySelectorAll('.u416-tab')];
  tabs.forEach(t=>{const on=t.dataset.view===view;t.setAttribute('aria-selected',String(on));t.tabIndex=on?0:-1;});
  const t=tabs.find(x=>x.dataset.view===view);
  if(t&&tl){nav.style.setProperty('--l',t.offsetLeft+'px');nav.style.setProperty('--r',(tl.clientWidth-t.offsetLeft-t.offsetWidth)+'px');}
}
function initSegNav(){
  const nav=$('#segNav'); if(!nav)return;
  const tabs=[...nav.querySelectorAll('.u416-tab')];
  tabs.forEach((t,i)=>{
    t.addEventListener('click',()=>{
      if(t.dataset.view==='trash')openTrash();else showShelf();
    });
    t.addEventListener('keydown',e=>{
      const d=e.key==='ArrowRight'?1:e.key==='ArrowLeft'?-1:0;
      if(!d)return; e.preventDefault();
      const n=(i+d+tabs.length)%tabs.length; tabs[n].focus(); tabs[n].click();
    });
  });
  setSeg('shelf');
}

/* ---------- #041 底部导航（移动端） ---------- */
let NAV={x:0,v:0,target:0,raf:0,tabs:[],root:null};
function navCenter(t){return t.parentNode.offsetLeft+t.offsetWidth/2;}
function navStep(){
  const a=(NAV.target-NAV.x)*0.16-NAV.v*0.42;
  NAV.v+=a;NAV.x+=NAV.v;
  NAV.root.style.setProperty('--x',NAV.x.toFixed(2)+'px');
  if(Math.abs(NAV.target-NAV.x)>0.3||Math.abs(NAV.v)>0.3)NAV.raf=requestAnimationFrame(navStep);
  else{NAV.x=NAV.target;NAV.v=0;NAV.root.style.setProperty('--x',NAV.x+'px');NAV.raf=0;}
}
function navSelect(i,focus){
  const root=$('#bottomNav'); if(!root)return;
  const tabs=[...root.querySelectorAll('.u041-tab')];
  if(!tabs.length)return;
  i=Math.max(0,Math.min(tabs.length-1,i));
  tabs.forEach((t,k)=>{t.setAttribute('aria-selected',String(k===i));t.tabIndex=k===i?0:-1;});
  if(focus)tabs[i].focus();
  NAV.root=root;NAV.tabs=tabs;NAV.target=navCenter(tabs[i]);
  if(RM){NAV.x=NAV.target;root.style.setProperty('--x',NAV.x+'px');return;}
  if(!NAV.raf)NAV.raf=requestAnimationFrame(navStep);
}
function initBottomNav(){
  const root=$('#bottomNav'); if(!root)return;
  const tabs=[...root.querySelectorAll('.u041-tab')];
  NAV.root=root;NAV.tabs=tabs;
  tabs.forEach((t,i)=>{
    t.addEventListener('click',()=>{ if(i===0)showShelf();else openTrash(); });
    t.addEventListener('keydown',e=>{
      const d=e.key==='ArrowRight'?1:e.key==='ArrowLeft'?-1:0;
      if(!d)return; e.preventDefault();
      const n=(i+d+tabs.length)%tabs.length; tabs[n].focus();
    });
  });
  requestAnimationFrame(()=>{const c=navCenter(tabs[0]);NAV.x=NAV.target=c;root.style.setProperty('--x',c+'px');navSelect(0);});
}

/* ---------- 版本组：多选合并 ---------- */
function toggleSel(id){
  if(SEL.has(id))SEL.delete(id);else SEL.add(id);
  updateMultiBar();
  const card=[...document.querySelectorAll('.photo')].find(c=>c.dataset.id===id);
  if(card)card.classList.toggle('sel',SEL.has(id));
}
function updateMultiBar(){
  $('#multiCnt').textContent='已选 '+SEL.size+' 张';
  $('#btnMerge').disabled=SEL.size<2;
}
function enterMulti(){
  MULTI=true;SEL=new Set();document.body.classList.add('multimode');
  $('#multiBar').classList.add('show');updateMultiBar();renderSpread();
}
function exitMulti(){
  MULTI=false;SEL=new Set();document.body.classList.remove('multimode');
  $('#multiBar').classList.remove('show');renderSpread();
}
async function doMerge(){
  if(SEL.size<2)return;
  const ids=[...SEL];
  try{
    const r=await fetch(api('/houtai/groups/create'),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({ids,cover_id:ids[0]})});
    if(!r.ok)throw new Error('HTTP '+r.status);
    toast('已合并 '+ids.length+' 张为版本组 · 已折叠为 1 张封面');
    exitMulti();await load();
    if(!$('#bookview').classList.contains('hidden')){
      if(VIEWMODE==='group')backFromGroup();
      else if(VIEWDAY)openBook(VIEWDAY);
      else if(VIEWMODE==='trash')openTrash();
    }
  }catch(e){
    if(!$('#dot').classList.contains('on')){
      const picked=ALL.filter(a=>SEL.has(a.id));const gid='mockg'+Date.now();
      picked.forEach((a,i)=>{a.group_id=gid;a.is_cover=i===0;a.group_count=picked.length;a.group_name=''});
      toast('演示模式：已合并 '+picked.length+' 张（未写入服务器）');
      exitMulti();groupByDay();renderShelf();openBook(VIEWDAY);
    }else toast('合并失败：'+e.message);
  }
}
async function openGroup(cover){
  const gid=cover.group_id;
  let members=membersOfGroup(gid);
  if(members.length<2){
    try{
      const r=await fetch(api('/houtai/groups/members?id='+encodeURIComponent(gid)),{cache:'no-store'});
      if(r.ok){const j=await r.json();if((j.assets||[]).length)members=j.assets}
    }catch(e){}
  }
  if(!members.length){toast('组内没有图片');return}
  VIEWMODE='group';
  GROUP={id:gid,name:cover.group_name||'',cover_id:cover.id,members};
  PAGES=splitPages(members);CUR=0;
  $('#bvTitle').innerHTML='版本组<span>'+members.length+' 张 · 封面 '+cover.filename.slice(0,16)+'</span>';
  $('#bvStat').textContent=members.length+' 张 · 可评分';
  $('#bvGroupBack').classList.remove('hidden');$('#btnMulti').classList.add('hidden');
  renderOps();renderSpread();showView();
}
function backFromGroup(){
  $('#bvGroupBack').classList.add('hidden');$('#btnMulti').classList.remove('hidden');
  GROUP=null;
  if(VIEWDAY)openBook(VIEWDAY);else showShelf();
}

/* ---------- 组内操作 ---------- */
function renderOps(){
  const box=$('#lbOps');
  if(VIEWMODE==='group'&&GROUP){
    box.classList.remove('hidden');
    box.innerHTML='<button type="button" id="opCover">☆ 设为封面</button><button type="button" id="opRemove">移出此组</button><button type="button" class="danger" id="opDissolve">解散组</button>';
    $('#opCover').onclick=()=>groupOp('cover');
    $('#opRemove').onclick=()=>groupOp('remove');
    $('#opDissolve').onclick=()=>groupOp('dissolve');
  }else{box.classList.add('hidden');box.innerHTML='';}
}
async function groupOp(action){
  const a=currentList()[LB_IDX];if(!a||!GROUP)return;
  let url,body;
  if(action==='cover'){url='/houtai/groups/cover';body={id:GROUP.id,asset_id:a.id}}
  else if(action==='remove'){url='/houtai/groups/remove';body={ids:[a.id]}}
  else{url='/houtai/groups/update';body={id:GROUP.id,action:'delete'}}
  try{
    const r=await fetch(api(url),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});
    if(!r.ok)throw new Error('HTTP '+r.status);
    toast(action==='cover'?'已设为封面':action==='remove'?'已移出组':'已解散组');
    if(action==='dissolve'){closeLightbox(true);backFromGroup();await load();return}
    const j=await fetch(api('/houtai/groups/members?id='+encodeURIComponent(GROUP.id)),{cache:'no-store'}).then(x=>x.json());
    GROUP.members=j.assets||[];
    if(!GROUP.members.length){closeLightbox(true);backFromGroup();await load();return}
    for(const m of GROUP.members){
      const la=ALL.find(x=>x.id===m.id);
      if(la){la.group_id=m.group_id;la.is_cover=m.is_cover;la.group_count=GROUP.members.length}
    }
    if(action==='remove'){const gone=ALL.findIndex(x=>x.id===a.id);if(gone>=0)ALL.splice(gone,1)}
    LB_IDX=Math.min(LB_IDX,GROUP.members.length-1);PAGES=splitPages(GROUP.members);CUR=0;
    renderLightbox();renderSpread();renderShelf();
  }catch(e){toast('操作失败：'+e.message)}
}

/* ---------- 书页渲染 ---------- */
function renderSpread(){
  const spread=isSpread();
  const leftEl=$('#pageLeft'),rightEl=$('#pageRight');
  const li=$('#pageLeftInner'),ri=$('#pageRightInner');
  const total=PAGES.length;
  const leftIdx=spread?CUR:null;
  const rightIdx=spread?CUR+1:CUR;
  if(leftIdx!==null&&leftIdx<total){
    li.innerHTML=renderPage(PAGES[leftIdx],leftIdx);
    leftEl.classList.remove('hidden');$('#pageNumLeft').textContent='— '+(leftIdx+1)+' —';
  }else{
    li.innerHTML='';leftEl.classList.add('hidden');
  }
  if(rightIdx<total){
    ri.innerHTML=renderPage(PAGES[rightIdx],rightIdx);
    rightEl.classList.remove('hidden');$('#pageNumRight').textContent='— '+(rightIdx+1)+' —';
  }else{
    ri.innerHTML='<div class="empty-page">'+(VIEWMODE==='trash'?'回收站是空的':'这一页是空白的')+'</div>';rightEl.classList.remove('hidden');$('#pageNumRight').textContent='';
  }
  $('#book').classList.toggle('single',!spread);
  const step=spread?2:1;
  $('#navPrev').disabled=CUR<=0;
  $('#navNext').disabled=CUR+step>total-1;
  $('#pageIndicator').textContent=(total?Math.min(CUR+1,total):0)+' / '+total+' 页'+(spread?' · 摊开双页':' · 单页');
  li.querySelectorAll('.photo').forEach(bindCard);
  ri.querySelectorAll('.photo').forEach(bindCard);
}
function renderPage(items,pageIdx){
  if(!items||!items.length)return '<div class="empty-page">— 空白 —</div>';
  return items.map((a,i)=>{
    const r=+a.rating||0;
    const isTrash=VIEWMODE==='trash';
    const absIdx=pageIdx*PER_PAGE+i;
    const isGroupCover=!!(a.group_id&&a.is_cover&&a.group_count>1);
    const picked=SEL.has(a.id);
    return '<div class="photo'+(picked?' sel':'')+'" data-id="'+a.id+'" data-idx="'+absIdx+'" style="--d:'+(i*45)+'ms">'+
      '<div class="imgbox sk-shimmer">'+
        '<img class="zoomable" src="'+imgURL(a)+'" alt="" loading="lazy" decoding="async" title="点击查看大图">'+
        '<span class="'+(isTrash?'trash-tag':(isGroupCover?'group-tag':'badge'))+'">'+(isTrash?'待删除':(isGroupCover?'⊞ '+a.group_count+' 张':'#'+(absIdx+1)))+'</span>'+
        (isTrash?'<button class="restore" type="button" title="移回原目录">移回</button>':'<button class="del" type="button" title="移入待删除" aria-label="删除"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 7h14M9.5 7V5h5v2M7.5 7l1 12h7l1-12M10.5 11v5M13.5 11v5"/></svg></button>')+
        '<span class="pick">✓</span>'+
      '</div>'+
      '<div class="stars">'+[1,2,3,4,5].map(n=>'<button class="star '+(n<=r?'on':'')+'" type="button" data-n="'+n+'" aria-label="'+n+'星"><svg viewBox="0 0 24 24" aria-hidden="true"><path class="bg" d="M12 2.6l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5L12 17.5 6.2 20.5l1.1-6.5L2.6 9.4l6.5-.9z"/><path class="fg" d="M12 2.6l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5L12 17.5 6.2 20.5l1.1-6.5L2.6 9.4l6.5-.9z"/></svg></button>').join('')+'</div>'+
    '</div>';
  }).join('');
}

/* ---------- 翻页 ---------- */
function turn(dir){
  if(FLIPPING)return;
  const spread=isSpread();
  const step=spread?2:1;
  const next=CUR+dir*step;
  if(next<0||next>PAGES.length-1)return;
  FLIPPING=true;
  const flipEl=$('#pageRight');
  flipEl.classList.remove('flipping');void flipEl.offsetWidth;flipEl.classList.add('flipping');
  setTimeout(()=>{
    flipEl.classList.remove('flipping');
    CUR=next;renderSpread();FLIPPING=false;
  },520);
}
function bindNav(){
  $('#navPrev').onclick=()=>turn(-1);
  $('#navNext').onclick=()=>turn(1);
}

/* ---------- #016 星级评分（大图用） ---------- */
const RATE_WORDS=['点击星星评分','较差','一般','不错','很好','极佳'];
const RATE_COLORS=['var(--ux-ink-3)','#FF8A8A','#FFB26B','#FFD66B','#7EE8C0','#B7A4FF'];
const STAR_PATH='M26 4.5l6.4 13.2 14.4 2-10.5 10.1 2.6 14.3L26 37.3l-12.9 6.8 2.6-14.3L5.2 19.7l14.4-2z';
function mountStarRating(box,value,onChange){
  box.innerHTML='';
  const root=document.createElement('div'); root.className='ux u016';
  const gid='u016-g-'+Math.random().toString(36).slice(2,7);
  root.innerHTML='<div class="u016-stars" role="slider" tabindex="0" aria-label="评分" aria-valuemin="0" aria-valuemax="5" aria-valuenow="0" aria-valuetext="未评分">'+
    '<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs><linearGradient id="'+gid+'" x1="0" y1="0" x2=".6" y2="1"><stop offset="0" stop-color="#FFD66B"/><stop offset=".6" stop-color="#FFAA2C"/><stop offset="1" stop-color="#FF7A45"/></linearGradient></defs></svg></div>'+
    '<div class="u016-out"><span class="u016-score">—</span><span class="u016-word"><span>点击星星评分</span></span></div>';
  box.appendChild(root);
  const wrap=root.querySelector('.u016-stars'),score=root.querySelector('.u016-score'),word=root.querySelector('.u016-word');
  const stars=[];
  for(let i=0;i<5;i++){
    const b=document.createElement('button'); b.type='button'; b.className='u016-s'; b.dataset.v=i+1; b.setAttribute('aria-label',(i+1)+' 星');
    let sparks=''; for(let k=0;k<5;k++)sparks+='<i style="--a:'+(k*72)+'deg"></i>';
    b.innerHTML='<svg viewBox="0 0 52 52" aria-hidden="true"><path class="bg" d="'+STAR_PATH+'" stroke-linejoin="round"/><path class="fg" d="'+STAR_PATH+'" style="fill:url(#'+gid+')"/></svg>'+sparks;
    wrap.appendChild(b); stars.push(b);
  }
  let val=0;
  function paint(n){
    score.textContent=n?n.toFixed(1):'—';
    score.style.color=n?RATE_COLORS[n]:'';
    wrap.setAttribute('aria-valuenow',String(n));
    wrap.setAttribute('aria-valuetext',n?'评分 '+n+' 星，'+RATE_WORDS[n]:'未评分');
  }
  function setWord(n){
    const old=word.lastElementChild;
    const s=document.createElement('span'); s.textContent=RATE_WORDS[n]; s.style.color=RATE_COLORS[n];
    s.style.transform='translateY(100%)'; s.style.opacity='0';
    word.appendChild(s); void s.offsetWidth;
    s.style.transform='none'; s.style.opacity='1';
    old.style.transform='translateY(-100%)'; old.style.opacity='0';
    setTimeout(()=>old.remove(),520);
  }
  function set(n,fire){
    n=Math.max(0,Math.min(5,n));
    if(fire&&n===value)return;
    const prev=val; val=n;
    stars.forEach((s,i)=>{
      const on=i<n; s.classList.remove('is-pre'); s.classList.toggle('is-on',on);
      if(on&&i>=prev&&!RM){s.classList.remove('is-pop');void s.offsetWidth;s.classList.add('is-pop');}
    });
    paint(n); setWord(n);
    if(fire)onChange(n);
  }
  stars.forEach(s=>{
    s.addEventListener('pointerenter',()=>{
      if(RM)return; const n=+s.dataset.v;
      stars.forEach((x,i)=>x.classList.toggle('is-pre',i<n&&i>=val));
    });
    s.addEventListener('click',()=>set(+s.dataset.v,true));
  });
  wrap.addEventListener('pointerleave',()=>stars.forEach(x=>x.classList.remove('is-pre')));
  wrap.addEventListener('keydown',e=>{
    const d={ArrowRight:1,ArrowUp:1,ArrowLeft:-1,ArrowDown:-1}[e.key];
    if(e.key==='Home'){e.preventDefault();set(0,true);}
    else if(e.key==='End'){e.preventDefault();set(5,true);}
    else if(d){e.preventDefault();set(val+d,true);}
    else if(/^[0-5]$/.test(e.key))set(+e.key,true);
  });
  val=Math.max(0,Math.min(5,value));
  stars.forEach((s,i)=>s.classList.toggle('is-on',i<val));
  paint(val);
  word.innerHTML='<span style="color:'+RATE_COLORS[val]+'">'+RATE_WORDS[val]+'</span>';
}

async function rateAsset(id,v){
  if(!$('#dot').classList.contains('on')){toast('演示模式：已评 '+v+' 星');return;}
  try{
    const r=await fetch(api('/houtai/assets/rating'),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({ids:[id],rating:v})});
    if(r.ok)toast('已评 '+v+' 星');else toast('评分写入失败');
  }catch(e){toast('评分写入失败：'+e.message)}
}

/* ---------- #061 大图查看器 ---------- */
function animateLbOpen(){
  const im=$('#lbImg'); const s=LB_FROM_RECT;
  if(!s||!im.animate||RM){LB_FROM_RECT=null;return;}
  const r=im.getBoundingClientRect();
  if(!r.width||!r.height)return;
  const dx=s.left+s.width/2-(r.left+r.width/2);
  const dy=s.top+s.height/2-(r.top+r.height/2);
  const sx=Math.max(.1,s.width/r.width), sy=Math.max(.1,s.height/r.height);
  im.animate([
    {transform:'translate('+dx+'px,'+dy+'px) scale('+sx+','+sy+')',opacity:.6,borderRadius:'12px'},
    {transform:'none',opacity:1,borderRadius:'16px'}
  ],{duration:460,easing:'cubic-bezier(.2,.8,.2,1)'});
  LB_FROM_RECT=null;
}
function openLightbox(idx,srcEl){
  LB_IDX=idx;LB_PENDING=false;
  LB_FROM_ID=null;LB_FROM_RECT=null;
  if(srcEl){
    const r=srcEl.getBoundingClientRect();
    if(r.width&&r.height){
      LB_FROM_RECT={left:r.left,top:r.top,width:r.width,height:r.height};
      const card=srcEl.closest('.photo'); if(card)LB_FROM_ID=card.dataset.id;
    }
  }
  $('#lightbox').classList.remove('hidden');
  renderLightbox();
  const im=$('#lbImg');
  LB_PENDING=true;
  if(im.complete&&im.naturalWidth){LB_PENDING=false;animateLbOpen();}
  else{im.onload=()=>{if(LB_PENDING){LB_PENDING=false;animateLbOpen();}};}
  requestAnimationFrame(()=>{if(LB_PENDING&&im.complete&&im.naturalWidth){LB_PENDING=false;animateLbOpen();}});
}
function resetLightbox(){
  const im=$('#lbImg'); im.classList.remove('zoomed');
  const fig=$('#lightbox .lb-figure'); if(fig){fig.style.transform='';fig.style.opacity='';}
  LB_FROM_RECT=null;LB_PENDING=false;
}
function closeLightbox(immediate){
  const lb=$('#lightbox'); if(lb.classList.contains('hidden'))return;
  const im=$('#lbImg');
  const target=LB_FROM_ID&&document.querySelector('.photo[data-id="'+LB_FROM_ID+'"] .zoomable');
  if(!immediate&&target&&im.animate&&!RM){
    const r=im.getBoundingClientRect(), s=target.getBoundingClientRect();
    if(r.width&&r.height&&s.width&&s.height){
      im.classList.remove('zoomed');
      const anim=im.animate([
        {transform:'none'},
        {transform:'translate('+(s.left+s.width/2-(r.left+r.width/2))+'px,'+(s.top+s.height/2-(r.top+r.height/2))+'px) scale('+(s.width/r.width)+','+(s.height/r.height)+')',opacity:.4}
      ],{duration:340,easing:'cubic-bezier(.2,.8,.2,1)',fill:'forwards'});
      anim.onfinish=()=>{lb.classList.add('hidden');resetLightbox();};
      return;
    }
  }
  lb.classList.add('hidden');resetLightbox();
}
function renderLightbox(){
  const list=currentList();
  const a=list[LB_IDX];
  if(!a){closeLightbox(true);return;}
  const im=$('#lbImg'); im.classList.remove('zoomed'); im.src=imgURL(a);
  $('#lbCap').textContent=dayKey(a.created_at)+' · '+a.filename;
  $('#lbCount').textContent=(LB_IDX+1)+' / '+list.length;
  $('#lbPrev').disabled=LB_IDX<=0;
  $('#lbNext').disabled=LB_IDX>=list.length-1;
  renderOps();
  mountStarRating($('#lbStars'),+(a.rating||0),async n=>{
    a.rating=n;renderShelf();
    await rateAsset(a.id,n);
  });
}
function lightboxStep(dir){
  const list=currentList();
  const next=LB_IDX+dir;
  if(next<0||next>=list.length)return;
  LB_IDX=next;renderLightbox();
}
$('#lbClose').onclick=()=>closeLightbox();
$('#lbPrev').onclick=()=>lightboxStep(-1);
$('#lbNext').onclick=()=>lightboxStep(1);
$('#lightbox').onclick=e=>{if(e.target.id==='lightbox')closeLightbox();};
$('#lbImg').addEventListener('dblclick',()=>{$('#lbImg').classList.toggle('zoomed');});

/* 大图下滑关闭（#061 手势适配） */
let lbDrag=null;
$('#lbImg').addEventListener('pointerdown',e=>{
  if(e.pointerType==='mouse'&&e.button!==0)return;
  lbDrag={x:e.clientX,y:e.clientY,mode:''};
});
document.addEventListener('pointermove',e=>{
  if(!lbDrag)return;
  const dx=e.clientX-lbDrag.x,dy=e.clientY-lbDrag.y;
  if(!lbDrag.mode){ if(Math.hypot(dx,dy)>8) lbDrag.mode=(Math.abs(dy)>Math.abs(dx)&&dy>0)?'down':'other'; }
  if(lbDrag.mode==='down'){
    const d=Math.max(0,dy), fig=$('#lightbox .lb-figure');
    if(fig){fig.style.transform='translateY('+d+'px) scale('+(1-d/1800)+')';fig.style.opacity=String(Math.max(.35,1-d/420));}
  }
});
document.addEventListener('pointerup',e=>{
  if(!lbDrag)return;
  const d=lbDrag; lbDrag=null;
  if(d.mode==='down'){
    const dy=e.clientY-d.y, fig=$('#lightbox .lb-figure');
    if(fig){fig.style.transform='';fig.style.opacity='';}
    if(dy>110){closeLightbox(true);}
  }
});

/* ---------- 卡片交互 ---------- */
function bindCard(card){
  const id=card.dataset.id;
  const asset=currentList().find(a=>a.id===id);
  if(!asset)return;
  const im=card.querySelector('img');
  const box=card.querySelector('.imgbox');
  const clearSk=()=>box&&box.classList.remove('sk-shimmer');
  if(im){ if(im.complete)clearSk(); else {im.addEventListener('load',clearSk,{once:true});im.addEventListener('error',clearSk,{once:true});} }
  card.onclick=e=>{
    if(MULTI){if(e.target.closest('.star,.del,.restore'))return;toggleSel(id);return}
    if(e.target.closest('.star,.del,.restore'))return;
    if(VIEWMODE==='album'&&asset.group_id&&asset.is_cover&&asset.group_count>1){openGroup(asset);return}
    openLightbox(Number(card.dataset.idx),im);
  };
  const sbtns=[...card.querySelectorAll('.star')];
  const paint=v=>sbtns.forEach((b,i)=>b.classList.toggle('pre',i<v));
  const clear=()=>sbtns.forEach(b=>b.classList.remove('pre'));
  sbtns.forEach((b,i)=>{
    b.onmouseenter=()=>paint(i+1);b.onmouseleave=clear;
    b.onfocus=()=>paint(i+1);b.onblur=clear;
    b.onclick=async()=>{
      const v=i+1;
      sbtns.forEach((s,j)=>s.classList.toggle('on',j<v));
      b.classList.remove('pop');void b.offsetWidth;b.classList.add('pop');
      asset.rating=v;
      renderShelf();
      await rateAsset(id,v);
    };
  });
  const del=card.querySelector('.del');
  if(del)del.onclick=async()=>{
    try{
      const r=await fetch(api('/houtai/assets/move'),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({ids:[id],folder:'_trash'})});
      const j=await r.json();
      if(r.ok&&!(j.failed>0)){
        card.classList.add('removing');setTimeout(()=>card.remove(),360);
        const idx=ALL.findIndex(a=>a.id===id);if(idx>=0)ALL.splice(idx,1);
        const g=GROUPS.get(VIEWDAY);if(g){const gi=g.findIndex(a=>a.id===id);if(gi>=0)g.splice(gi,1)}
        if(GROUP&&VIEWMODE==='group'){const mi=GROUP.members.findIndex(a=>a.id===id);if(mi>=0)GROUP.members.splice(mi,1)}
        TRASH.push(asset);
        toast('已移入 output/_trash');renderShelf();updateHeroMeta();
      }else toast('删除失败：'+(j.error||'未知错误'));
    }catch(e){toast('删除失败：'+e.message)}
  };
  const restore=card.querySelector('.restore');
  if(restore)restore.onclick=async()=>{
    try{
      const r=await fetch(api('/houtai/assets/restore'),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({ids:[id]})});
      const j=await r.json();
      if(r.ok&&(j.moved>0)){
        card.classList.add('removing');setTimeout(()=>card.remove(),360);
        const ti=TRASH.findIndex(a=>a.id===id);if(ti>=0)TRASH.splice(ti,1);
        toast('已移回原目录');
      }else toast('移回失败：'+(j.error||'未知错误'));
    }catch(e){toast('移回失败：'+e.message)}
  };
}

/* ---------- 手势 / 键盘 ---------- */
let touchX=0,touchY=0;
const lbOpen=()=>!$('#lightbox').classList.contains('hidden');
document.addEventListener('touchstart',e=>{
  if($('#bookview').classList.contains('hidden')&&!lbOpen())return;
  const t=e.changedTouches[0];touchX=t.clientX;touchY=t.clientY;
},{passive:true});
document.addEventListener('touchend',e=>{
  if($('#bookview').classList.contains('hidden')&&!lbOpen())return;
  const t=e.changedTouches[0];
  const dx=t.clientX-touchX,dy=t.clientY-touchY;
  if(Math.abs(dx)>60&&Math.abs(dx)>Math.abs(dy)*1.5){
    if(lbOpen())lightboxStep(dx<0?1:-1);
    else turn(dx<0?1:-1);
  }
},{passive:true});
document.addEventListener('keydown',e=>{
  if(lbOpen()){
    if(e.key==='ArrowRight')lightboxStep(1);
    if(e.key==='ArrowLeft')lightboxStep(-1);
    if(e.key==='Escape')closeLightbox();
    return;
  }
  if($('#bookview').classList.contains('hidden'))return;
  if(e.key==='ArrowRight')turn(1);
  if(e.key==='ArrowLeft')turn(-1);
  if(e.key==='Escape'){ if(VIEWMODE==='group')backFromGroup(); else showShelf(); }
});
window.addEventListener('resize',()=>{
  if(!$('#bookview').classList.contains('hidden'))renderSpread();
  setSeg(VIEWMODE==='trash'?'trash':'shelf');
  navSelect(VIEWMODE==='trash'?1:0);
});

/* ---------- 启动 ---------- */
async function load(){
  $('#statusTxt').textContent='连接中…';$('#dot').classList.remove('on');
  $('#progress').classList.remove('hidden');$('#progressBar').style.width='0%';
  if(!GROUPS.size)renderSkeletonShelf();
  try{
    ALL=await fetchQuery('',n=>{$('#progressBar').style.width=Math.min(95,n/4200*100).toFixed(0)+'%';});
    if(!ALL.length)throw new Error('空相册');
    $('#dot').classList.add('on');$('#statusTxt').textContent='已连接 · '+ALL.length+' 张';
    fetchQuery('_trash').then(a=>TRASH=a).catch(()=>{});
  }catch(e){
    ALL=mockData();TRASH=mockTrash();
    $('#dot').classList.remove('on');$('#statusTxt').textContent='演示数据';
    console.warn('ComfyUI 不可达，使用演示数据：',e);
  }
  $('#progressBar').style.width='100%';setTimeout(()=>$('#progress').classList.add('hidden'),420);
  groupByDay();renderShelf();
  updateHeroMeta();
}

/* ---------- 绑定 ---------- */
setTheme(localStorage.getItem(THEME_KEY)||'',false);
$('#btnTheme').onclick=toggleTheme;
$('#btnRefresh').onclick=load;
$('#bvBack').onclick=showShelf;
$('#bvGroupBack').onclick=backFromGroup;
$('#btnMulti').onclick=()=>{MULTI?exitMulti():enterMulti()};
$('#btnMerge').onclick=doMerge;
$('#btnMultiCancel').onclick=exitMulti;
$('#btnMultiAll').onclick=()=>{
  const list=currentList();SEL=new Set(list.map(a=>a.id));updateMultiBar();renderSpread();
};
initSegNav();
initBottomNav();

load();
