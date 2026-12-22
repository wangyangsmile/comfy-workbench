
/* PC 相册：挂在 ComfyUI /gallery，同源相对路径；单文件 demo 直开时跨域连 8188，
   连不上自动切演示数据。数据走 comfyui-WYGZT 插件 /houtai/* 接口，与 Android APP 共用。
   硬约束：只认 output 图片（服务端已过滤视频）；删除只移 output/_trash，绝不真删；
   拉全量 collapse=0，前端按 group_id/is_cover 自行折叠版本组（collapse=1 分页会漏数据）。 */

const API_BASE='';   // 插件版：与 ComfyUI /gallery 同源
const PAGE_LIMIT=200;
const CHUNK=360;
const WEEK=['周日','周一','周二','周三','周四','周五','周六'];
const RATE_WORDS=['未评分','较差','一般','不错','很好','极佳'];
const STAR_PATH='M12 2.6l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5L12 17.5 6.2 20.5l1.1-6.5L2.6 9.4l6.5-.9z';

let ALL=[], TRASH=[], ONLINE=false;
let VIEW='all';                 // all | fav | unrated | trash
let GROUP=null;                 // 当前版本组 {id,name,members}
let MULTI=false, SEL=new Set();
let CURRENT=[];                 // 当前视图扁平列表（大图左右切换的顺序）
let LB_IDX=0, LB_META=null, LB_TOKEN=0;
const META_CACHE=new Map();
const PREFS_KEY='albumShelf.prefs.v2';
let PREFS={group:'date',sort:'latest',density:'comfortable'};
try{Object.assign(PREFS,JSON.parse(localStorage.getItem(PREFS_KEY)||'{}'))}catch(_){}
let QUERY='';

const $=s=>document.querySelector(s);
function api(p){return API_BASE+p}
function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function savePrefs(){try{localStorage.setItem(PREFS_KEY,JSON.stringify(PREFS))}catch(_){}}

/* ---------- Toast ---------- */
function toast(msg){
  const dock=$('#toastDock'); if(!dock)return;
  const err=/失败|错误|不可/.test(msg);
  const el=document.createElement('div');
  el.className='toast'+(err?' err':''); el.setAttribute('role','status');
  el.innerHTML='<span class="t-ic" aria-hidden="true"><svg viewBox="0 0 24 24">'+
    (err?'<path d="M12 7v6"/><path d="M12 17h.01"/>':'<path d="m6 12.5 4 4 8-9"/>')+
    '</svg></span><span></span>';
  el.lastElementChild.textContent=msg;
  dock.appendChild(el);
  while(dock.children.length>3)dock.firstElementChild.remove();
  setTimeout(()=>{el.classList.add('out');setTimeout(()=>el.remove(),320)},3600);
}

/* ---------- 日期：created_at 是 UTC，按 Asia/Shanghai 分组 ---------- */
const DAY_FMT=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Shanghai',year:'numeric',month:'2-digit',day:'2-digit'});
const TIME_FMT=new Intl.DateTimeFormat('zh-CN',{timeZone:'Asia/Shanghai',month:'numeric',day:'numeric',hour:'2-digit',minute:'2-digit',hour12:false});
const DAY_CACHE=new Map();
function parseUTC(s){
  if(!s)return null;
  const iso=String(s).replace(' ','T')+(/Z$|[+-]\d\d:\d\d$/.test(s)?'':'Z');
  const d=new Date(iso);
  return isNaN(d)?null:d;
}
function dayKey(createdAt){
  if(DAY_CACHE.has(createdAt))return DAY_CACHE.get(createdAt);
  const d=parseUTC(createdAt);
  let key='未知日期';
  if(d){
    const p=DAY_FMT.formatToParts(d);
    const g=t=>p.find(x=>x.type===t).value;
    key=g('year')+'-'+g('month')+'-'+g('day');
  }
  DAY_CACHE.set(createdAt,key);return key;
}
function dayTitle(key){
  const m=/^(\d{4})-(\d{2})-(\d{2})$/.exec(key);
  if(!m)return{title:key,week:''};
  const wd=new Date(Date.UTC(+m[1],+m[2]-1,+m[3])).getUTCDay();
  return{title:(+m[1])+'年'+(+m[2])+'月'+(+m[3])+'日',week:WEEK[wd]};
}
function fmtTime(createdAt){
  const d=parseUTC(createdAt);
  return d?TIME_FMT.format(d):'';
}

/* ---------- 模型识别：按文件名关键词，先出现者归类（不分大小写） ---------- */
const MODELS=[
  {key:'moss',label:'Moss',re:/moss/},
  {key:'krea2',label:'Krea2',re:/krea[\s_-]?2/},
  {key:'qwen',label:'Qwen2.1',re:/qwen[\s_-]?(?:image[\s_-]?)?2[._]1/},
];
const MODEL_OTHER={key:'other',label:'其他'};
function modelOf(a){
  const name=String(a.filename||'').toLowerCase();
  let best=null,bestIdx=Infinity;
  for(const m of MODELS){
    const i=name.search(m.re);
    if(i>=0&&i<bestIdx){best=m;bestIdx=i}
  }
  return best||MODEL_OTHER;
}

/* ---------- 工具 ---------- */
function imgURL(a){
  const rel=a.url||('/view?filename='+encodeURIComponent(a.filename)+'&subfolder='+encodeURIComponent(a.subfolder||'')+'&type='+encodeURIComponent(a.source||'output'));
  return /^data:|^https?:/.test(rel)?rel:API_BASE+rel;
}
function inTrash(a){return (a.subfolder||'').split('/').some(s=>s.toLowerCase()==='_trash')}
function avgRated(arr){
  const rated=arr.filter(a=>(+a.rating||0)>0);
  if(!rated.length)return null;
  return rated.reduce((s,a)=>s+(+a.rating||0),0)/rated.length;
}
function visibleAssets(){return ALL.filter(a=>!a.group_id||a.is_cover)}
async function fetchJSON(url,timeoutMs){
  const ctrl=timeoutMs?new AbortController():null;
  const tm=ctrl?setTimeout(()=>ctrl.abort(),timeoutMs):null;
  try{
    const r=await fetch(url,{cache:'no-store',signal:ctrl?ctrl.signal:undefined});
    if(!r.ok)throw new Error('HTTP '+r.status);
    return await r.json();
  }finally{if(tm)clearTimeout(tm)}
}
async function postJSON(path,body){
  const r=await fetch(api(path),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});
  let j=null; try{j=await r.json()}catch(_){}
  if(!r.ok)throw new Error((j&&j.error)||('HTTP '+r.status));
  return j||{};
}

/* ---------- 数据：全量分页（collapse=0，前端折叠） ---------- */
async function fetchQuery(folder,onProgress){
  const out=[];let offset=0;
  while(true){
    const u=api('/houtai/assets/query?source=output&collapse=0&limit='+PAGE_LIMIT+'&offset='+offset+(folder?'&folder='+encodeURIComponent(folder):''));
    const j=await fetchJSON(u,offset===0?10000:0);
    const batch=folder?(j.assets||[]):(j.assets||[]).filter(a=>!inTrash(a));
    out.push(...batch);
    onProgress&&onProgress(out.length);
    if(!j.has_more||!(j.assets||[]).length)break;
    offset+=PAGE_LIMIT;
    if(offset>40000)break;
  }
  return out;
}
function membersOfGroup(gid){
  return ALL.filter(a=>a.group_id===gid)
    .sort((a,b)=>(b.is_cover?1:0)-(a.is_cover?1:0)||String(b.created_at).localeCompare(String(a.created_at)));
}

/* ---------- 离线演示数据（覆盖 Moss/Krea2/Qwen2.1/其他 + meta 参数） ---------- */
function mockMeta(model,i){
  const ckpt={moss:'moss_image_v1_bf16.safetensors',krea2:'krea2_turbo_fp8.safetensors',
    qwen:'Qwen-Image-2.1_fp8_e4m3fn.safetensors',other:'flux1-dev-fp8.safetensors'}[model];
  return{
    prompt:'a portrait of a young woman in a sunlit cafe, warm afternoon light through the window, '+
      'soft film grain, shallow depth of field, detailed skin texture, editorial photography -- demo #'+(i+1),
    negative_prompt:'blurry, lowres, deformed hands, extra fingers, watermark, text, oversaturated',
    resources:[
      {type:'checkpoint',name:ckpt,weight:null},
      {type:'lora',name:'detail_enhancer_v3.safetensors',weight:0.65},
      {type:'lora',name:'warm_film_tone.safetensors',weight:0.4},
      {type:'lora',name:'portrait_lighting.safetensors',weight:0.85},
    ],
    params:{seed:100000+i*7919,steps:28,cfg:4.5,denoise:1,sampler_name:'euler',scheduler:'simple',width:1024,height:1408},
    has_workflow:true,
  };
}
function mockData(){
  const out=[];let n=0;
  const prefixes=[
    ['moss_portrait_','moss'],['Krea2_cafe_','krea2'],['Qwen-Image-2.1_street_','qwen'],
    ['qwen2_1_studio_','qwen'],['moss_krea2_compare_','moss'],['flux_landscape_','other'],
    ['qwen2.1_night_','qwen'],['krea2_moss_test_','krea2'],
  ];
  const days=['2026-12-22','2026-12-21','2026-12-20','2026-12-18','2026-12-15','2026-12-12','2026-12-09'];
  days.forEach((day,di)=>{
    const cnt=14+((di*7)%9);
    for(let i=0;i<cnt;i++){
      const [pre,model]=prefixes[(i+di*3)%prefixes.length];
      const h=[18,32,96,140,24,48,80,120][(i+di)%8];       // 暖色/墨绿系，无蓝色
      const H=430+((i*53+di*31)%260);
      const svg='<svg xmlns="http://www.w3.org/2000/svg" width="400" height="'+H+'">'+
        '<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1">'+
        '<stop stop-color="hsl('+h+',46%,66%)"/><stop offset="1" stop-color="hsl('+((h+36)%360)+',42%,36%)"/></linearGradient></defs>'+
        '<rect width="400" height="'+H+'" fill="url(#g)"/>'+
        '<circle cx="'+(90+(i*37)%220)+'" cy="'+(110+(i*61)%260)+'" r="56" fill="rgba(255,255,255,.22)"/>'+
        '<text x="20" y="'+(H-24)+'" fill="rgba(255,255,255,.92)" font-size="21" font-family="sans-serif">'+day+' #'+(i+1)+'</text></svg>';
      const demoGid=(di===0&&i<3)?'g_demo':'';
      out.push({
        id:'m'+(n++),created_at:day+' '+String(2+(i%12)).padStart(2,'0')+':'+String((i*7)%60).padStart(2,'0')+':00',
        filename:pre+String(1000+i)+'.png',subfolder:'',source:'output',
        rating:[0,5,4,0,3,5,2,4,0,1][(i+di)%10],fav:i%7===0,
        group_id:demoGid,group_name:'',is_cover:i===0,group_count:demoGid?3:0,
        url:'data:image/svg+xml;utf8,'+encodeURIComponent(svg),
        _meta:mockMeta(model,i),
      });
    }
  });
  return out;
}
function mockTrash(){
  const out=[];
  for(let i=0;i<3;i++){
    const h=[24,96,40][i];
    const svg='<svg xmlns="http://www.w3.org/2000/svg" width="400" height="520"><rect width="400" height="520" fill="hsl('+h+',36%,46%)"/><text x="20" y="280" fill="#fff" font-size="26" font-family="sans-serif">TRASH '+i+'</text></svg>';
    out.push({id:'t'+i,created_at:'2026-12-15 05:40:00',filename:'moss_trash_'+i+'.png',subfolder:'_trash',source:'output',
      rating:0,fav:false,group_id:'',is_cover:false,group_count:0,
      url:'data:image/svg+xml;utf8,'+encodeURIComponent(svg),_meta:mockMeta('moss',i)});
  }
  return out;
}

/* ---------- 左侧统计 ---------- */
function distRow(label,count,max,cls){
  const pct=max?Math.max(count?3:0,Math.round(count/max*100)):0;
  return '<div class="dist-row"><span class="lab">'+esc(label)+'</span>'+
    '<span class="dist-bar"><i class="'+cls+'" style="width:'+pct+'%"></i></span>'+
    '<span class="val">'+count+'</span></div>';
}
function updateStats(){
  const vis=visibleAssets();
  const rated=ALL.filter(a=>(+a.rating||0)>0);
  const avg=avgRated(ALL);
  $('#statTotal').textContent=ALL.length;
  $('#statRated').textContent=rated.length;
  $('#statAvg').textContent=avg==null?'—':avg.toFixed(1);
  $('#statFav').textContent=ALL.filter(a=>a.fav).length;
  $('#statGroups').textContent=new Set(ALL.filter(a=>a.group_id).map(a=>a.group_id)).size;
  const counts={all:vis.length,fav:vis.filter(a=>a.fav).length,
    unrated:vis.filter(a=>!(+a.rating>0)).length,trash:TRASH.length};
  document.querySelectorAll('[data-count]').forEach(el=>{el.textContent=counts[el.dataset.count]});
  const mc={moss:0,krea2:0,qwen:0,other:0};
  for(const a of ALL)mc[modelOf(a).key]++;
  const mMax=Math.max(1,mc.moss,mc.krea2,mc.qwen,mc.other);
  $('#modelDist').innerHTML=
    distRow('Moss',mc.moss,mMax,'m-moss')+distRow('Krea2',mc.krea2,mMax,'m-krea2')+
    distRow('Qwen2.1',mc.qwen,mMax,'m-qwen')+distRow('其他',mc.other,mMax,'m-other');
  const rc=[0,0,0,0,0,0];
  for(const a of ALL)rc[Math.max(0,Math.min(5,+a.rating||0))]++;
  const rMax=Math.max(1,...rc);
  $('#ratingDist').innerHTML=[5,4,3,2,1].map(n=>distRow(n+' 星',rc[n],rMax,'r-star')).join('')+
    distRow('未评分',rc[0],rMax,'r-none');
}

/* ---------- 当前视图 -> 分组 ---------- */
function baseItems(){
  if(GROUP)return GROUP.members.slice();
  if(VIEW==='trash')return TRASH.slice();
  let arr=visibleAssets();
  if(VIEW==='fav')arr=arr.filter(a=>a.fav);
  else if(VIEW==='unrated')arr=arr.filter(a=>!(+a.rating>0));
  return arr;
}
function sortItems(arr){
  const byLatest=(a,b)=>String(b.created_at).localeCompare(String(a.created_at))||String(a.id).localeCompare(String(b.id));
  if(PREFS.sort==='rating')arr.sort((a,b)=>(+b.rating||0)-(+a.rating||0)||byLatest(a,b));
  else arr.sort(byLatest);
  return arr;
}
function buildSections(){
  let arr=baseItems();
  if(QUERY){
    const q=QUERY.toLowerCase();
    arr=arr.filter(a=>String(a.filename||'').toLowerCase().includes(q)||String(a.subfolder||'').toLowerCase().includes(q));
  }
  sortItems(arr);
  if(GROUP)return[{key:'group',title:'版本组成员',week:'',items:arr}];
  const map=new Map();
  const push=(key,title,week,a)=>{
    if(!map.has(key))map.set(key,{key,title,week,items:[]});
    map.get(key).items.push(a);
  };
  if(PREFS.group==='model'){
    const order=['moss','krea2','qwen','other'];
    for(const a of arr){const m=modelOf(a);push(m.key,m.label,'',a)}
    return order.filter(k=>map.has(k)).map(k=>map.get(k));
  }
  if(PREFS.group==='rating'){
    for(const a of arr){
      const r=Math.max(0,Math.min(5,+a.rating||0));
      push('r'+r,r?r+' 星':'未评分',r?RATE_WORDS[r]:'',a);
    }
    return[5,4,3,2,1,0].filter(r=>map.has('r'+r)).map(r=>map.get('r'+r));
  }
  for(const a of arr){
    const k=dayKey(a.created_at);
    const t=dayTitle(k);
    push(k,t.title,t.week,a);
  }
  return[...map.values()].sort((a,b)=>b.key.localeCompare(a.key));
}

/* ---------- 卡片 ---------- */
function starsHTML(r){
  return '<span class="stars" role="group" aria-label="评分">'+[1,2,3,4,5].map(n=>
    '<button class="star '+(n<=r?'on':'')+'" type="button" data-action="star" data-n="'+n+'" aria-label="'+n+' 星（再点同星清除）">'+
    '<svg viewBox="0 0 24 24" aria-hidden="true"><path class="bg" d="'+STAR_PATH+'"/><path class="fg" d="'+STAR_PATH+'"/></svg></button>'
  ).join('')+'</span>';
}
function cardHTML(a){
  const r=+a.rating||0;
  const m=modelOf(a);
  const isTrash=VIEW==='trash'&&!GROUP;
  const isGroupCover=!!(a.group_id&&a.is_cover&&a.group_count>1&&!GROUP);
  return '<article class="card'+(SEL.has(a.id)?' sel':'')+'" data-id="'+esc(a.id)+'">'+
    '<div class="imgbox sk-shimmer">'+
      '<img src="'+esc(imgURL(a))+'" alt="'+esc(a.filename)+'" loading="lazy" decoding="async">'+
      '<span class="badge m-'+m.key+'">'+m.label+'</span>'+
      (isGroupCover?'<button class="badge group-badge" type="button" data-action="group" title="打开版本组">⊞ '+a.group_count+' 张</button>':'')+
      '<button class="fav'+(a.fav?' is-fav':'')+'" type="button" data-action="fav" aria-label="'+(a.fav?'取消收藏':'收藏')+'" title="'+(a.fav?'取消收藏':'收藏')+'">'+
        '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 20.5S4 15.3 4 9.6A4.4 4.4 0 0 1 12 6.7a4.4 4.4 0 0 1 8 2.9c0 5.7-8 10.9-8 10.9z"/></svg></button>'+
      (isTrash?'':'<button class="del" type="button" data-action="del" aria-label="移入回收站" title="移入回收站（output/_trash，不真删）">'+
        '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 7h14M9.5 7V5h5v2M7.5 7l1 12h7l1-12M10.5 11v5M13.5 11v5"/></svg></button>')+
      '<span class="pick" aria-hidden="true">✓</span>'+
    '</div>'+
    '<div class="card-foot">'+
      '<div class="card-name" title="'+esc(a.filename)+'">'+esc(a.filename)+'</div>'+
      '<div class="card-row"><span class="card-date">'+esc(fmtTime(a.created_at))+'</span>'+
      (isTrash?'<button class="restore-btn" type="button" data-action="restore">移回</button>':starsHTML(r))+
      '</div>'+
    '</div></article>';
}

/* ---------- 分组渲染（分批追加，避免几千张一次进 DOM） ---------- */
let RENDER={sections:[],s:0,i:0,rendered:0,els:[]};
function sectionHeadHTML(sec){
  const avg=avgRated(sec.items);
  return '<div class="section-head"><h2>'+esc(sec.title)+'</h2>'+
    (sec.week?'<span class="week">'+esc(sec.week)+'</span>':'')+
    '<span class="meta">'+sec.items.length+' 张'+(avg==null?'':' · 平均 '+avg.toFixed(1)+' 星')+'</span>'+
    '<span class="rule"></span></div>';
}
function renderMore(count){
  const box=$('#sections');
  let budget=count;
  while(budget>0&&RENDER.s<RENDER.sections.length){
    const sec=RENDER.sections[RENDER.s];
    if(RENDER.i===0){
      const el=document.createElement('section');
      el.className='section';
      el.innerHTML=sectionHeadHTML(sec)+'<div class="masonry"></div>';
      box.appendChild(el);
      RENDER.els[RENDER.s]=el.querySelector('.masonry');
    }
    const take=Math.min(budget,sec.items.length-RENDER.i);
    const html=sec.items.slice(RENDER.i,RENDER.i+take).map(cardHTML).join('');
    RENDER.els[RENDER.s].insertAdjacentHTML('beforeend',html);
    RENDER.i+=take;RENDER.rendered+=take;budget-=take;
    if(RENDER.i>=sec.items.length){RENDER.s++;RENDER.i=0}
  }
  $('#sentinel').style.display=RENDER.s<RENDER.sections.length?'':'none';
}
function emptyHTML(){
  const msg=QUERY?['没有匹配的图片','换个关键词试试，搜索只匹配文件名。']
    :GROUP?['组里没有图片','这个版本组是空的。']
    :VIEW==='trash'?['回收站是空的','删除的图片会先移到 output/_trash，可以在这里移回。']
    :VIEW==='fav'?['还没有收藏','点卡片右上角的心形收藏喜欢的图。']
    :VIEW==='unrated'?['全部评完啦','没有未评分的图片。']
    :['相册是空的','去 ComfyUI 生成几张图吧。'];
  return '<div class="empty-state"><div class="empty-ico" aria-hidden="true">'+
    '<svg viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="3"/><circle cx="9" cy="10" r="1.6"/><path d="m5 17 5-4.5 3.5 3L17 12l2 2"/></svg></div>'+
    '<b>'+msg[0]+'</b><span>'+msg[1]+'</span></div>';
}
function renderAll(opts){
  opts=opts||{};
  const keepScroll=opts.keepScroll?window.scrollY:null;
  const prevRendered=RENDER.rendered;
  const sections=buildSections();
  CURRENT=sections.flatMap(s=>s.items);
  RENDER={sections,s:0,i:0,rendered:0,els:[]};
  const box=$('#sections');
  box.innerHTML=sections.length?'':emptyHTML();
  if(sections.length)renderMore(Math.max(CHUNK,opts.keepCount?prevRendered:0));
  $('#resultMeta').textContent=CURRENT.length?CURRENT.length+' 张':'';
  if(keepScroll!=null)requestAnimationFrame(()=>window.scrollTo(0,keepScroll));
  updateStats();
  updateMultiBar();
}
/* 评分/收藏等局部变更后：涉及分组或筛选时整表重渲染，否则只更新统计 */
function refreshAfterChange(kind){
  const needRender=
    (kind==='rating'&&(PREFS.group==='rating'||PREFS.sort==='rating'||VIEW==='unrated'))||
    (kind==='fav'&&VIEW==='fav')||kind==='structure';
  if(needRender)renderAll({keepScroll:true,keepCount:true});
  else updateStats();
}

/* ---------- 评分 / 收藏 / 删除 / 恢复 ---------- */
async function rateAsset(a,v){
  const prev=+a.rating||0;
  if(prev===v)return;
  a.rating=v;
  if(!ONLINE){toast(v?'演示模式：已评 '+v+' 星':'演示模式：已清除评分');refreshAfterChange('rating');return}
  try{
    await postJSON('/houtai/assets/rating',{ids:[a.id],rating:v});
    toast(v?'已评 '+v+' 星':'已清除评分');
  }catch(e){
    a.rating=prev;
    toast('评分写入失败：'+e.message);
    renderAll({keepScroll:true,keepCount:true});
    return;
  }
  refreshAfterChange('rating');
}
async function favAsset(a){
  const next=!a.fav;
  a.fav=next;
  if(!ONLINE){toast(next?'演示模式：已收藏':'演示模式：已取消收藏');refreshAfterChange('fav');return}
  try{
    await postJSON('/houtai/assets/fav',{ids:[a.id],fav:next});
    toast(next?'已收藏':'已取消收藏');
  }catch(e){
    a.fav=!next;
    toast('收藏失败：'+e.message);
    renderAll({keepScroll:true,keepCount:true});
    return;
  }
  refreshAfterChange('fav');
}
function removeFromAll(a){
  const i=ALL.findIndex(x=>x.id===a.id); if(i>=0)ALL.splice(i,1);
  if(GROUP){const mi=GROUP.members.findIndex(x=>x.id===a.id); if(mi>=0)GROUP.members.splice(mi,1)}
}
async function deleteAsset(a,cardEl){
  /* 只移 output/_trash，绝不真删 */
  if(ONLINE){
    try{
      const j=await postJSON('/houtai/assets/move',{ids:[a.id],folder:'_trash'});
      if(j.failed>0)throw new Error(j.error||'移动失败');
    }catch(e){toast('删除失败：'+e.message);return false}
  }
  removeFromAll(a);
  a.subfolder='_trash';
  if(!TRASH.some(x=>x.id===a.id))TRASH.unshift(a);
  toast(ONLINE?'已移入回收站（output/_trash）':'演示模式：已移入回收站');
  if(cardEl){cardEl.classList.add('removing');setTimeout(()=>renderAll({keepScroll:true,keepCount:true}),300)}
  else renderAll({keepScroll:true,keepCount:true});
  return true;
}
async function restoreAsset(a,cardEl){
  if(ONLINE){
    try{
      const j=await postJSON('/houtai/assets/restore',{ids:[a.id]});
      if(!(j.moved>0))throw new Error(j.error||'移回失败');
    }catch(e){toast('移回失败：'+e.message);return false}
  }
  const ti=TRASH.findIndex(x=>x.id===a.id); if(ti>=0)TRASH.splice(ti,1);
  a.subfolder='';
  if(!ALL.some(x=>x.id===a.id))ALL.unshift(a);
  toast(ONLINE?'已移回原目录':'演示模式：已移回');
  if(cardEl){cardEl.classList.add('removing');setTimeout(()=>renderAll({keepScroll:true,keepCount:true}),300)}
  else renderAll({keepScroll:true,keepCount:true});
  return true;
}
function findAsset(id){
  return CURRENT.find(a=>String(a.id)===String(id))||
    ALL.find(a=>String(a.id)===String(id))||TRASH.find(a=>String(a.id)===String(id));
}

/* 卡片事件委托 */
function bindSections(){
  const box=$('#sections');
  box.addEventListener('click',async e=>{
    const card=e.target.closest('.card'); if(!card)return;
    const a=findAsset(card.dataset.id); if(!a)return;
    const actEl=e.target.closest('[data-action]');
    const act=actEl?actEl.dataset.action:null;
    if(MULTI){toggleSel(a.id,card);return}
    if(act==='star'){
      const n=+actEl.dataset.n;
      const v=(+a.rating||0)===n?0:n;      /* 再点同星清除 */
      actEl.classList.remove('pop');void actEl.offsetWidth;actEl.classList.add('pop');
      card.querySelectorAll('.star').forEach((s,j)=>s.classList.toggle('on',j<v));
      rateAsset(a,v);
      return;
    }
    if(act==='fav'){
      favAsset(a).then(()=>{
        const b=card.querySelector('.fav');
        if(b){b.classList.toggle('is-fav',!!a.fav);b.title=a.fav?'取消收藏':'收藏'}
      });
      return;
    }
    if(act==='del'){deleteAsset(a,card);return}
    if(act==='restore'){restoreAsset(a,card);return}
    if(act==='group'||(!GROUP&&VIEW!=='trash'&&a.group_id&&a.is_cover&&a.group_count>1)){
      openGroup(a);return;
    }
    const idx=CURRENT.findIndex(x=>String(x.id)===String(a.id));
    if(idx>=0)openLightbox(idx);
  });
  /* 星星悬停预览 */
  box.addEventListener('mouseover',e=>{
    const star=e.target.closest('.star'); if(!star)return;
    const n=+star.dataset.n;
    star.closest('.stars').querySelectorAll('.star').forEach((s,j)=>s.classList.toggle('pre',j<n));
  });
  box.addEventListener('mouseout',e=>{
    const star=e.target.closest('.star'); if(!star)return;
    star.closest('.stars').querySelectorAll('.star').forEach(s=>s.classList.remove('pre'));
  });
  /* 图片加载完去掉扫光 */
  box.addEventListener('load',e=>{
    if(e.target.tagName==='IMG'){const b=e.target.closest('.imgbox');if(b)b.classList.remove('sk-shimmer')}
  },true);
  box.addEventListener('error',e=>{
    if(e.target.tagName==='IMG'){const b=e.target.closest('.imgbox');if(b)b.classList.remove('sk-shimmer')}
  },true);
}

/* ---------- 多选合并版本组 ---------- */
function toggleSel(id,card){
  if(SEL.has(id))SEL.delete(id);else SEL.add(id);
  if(card)card.classList.toggle('sel',SEL.has(id));
  updateMultiBar();
}
function updateMultiBar(){
  $('#multiCnt').textContent='已选 '+SEL.size+' 张';
  $('#btnMerge').disabled=SEL.size<2;
}
function enterMulti(){
  MULTI=true;SEL=new Set();
  document.body.classList.add('multimode');
  $('#multiBar').classList.add('show');
  $('#btnMulti').classList.add('on');
  updateMultiBar();
}
function exitMulti(){
  MULTI=false;SEL=new Set();
  document.body.classList.remove('multimode');
  $('#multiBar').classList.remove('show');
  $('#btnMulti').classList.remove('on');
  document.querySelectorAll('.card.sel').forEach(c=>c.classList.remove('sel'));
}
async function doMerge(){
  if(SEL.size<2)return;
  const ids=[...SEL];
  if(ONLINE){
    try{
      await postJSON('/houtai/groups/create',{ids,cover_id:ids[0]});
    }catch(e){toast('合并失败：'+e.message);return}
    toast('已合并 '+ids.length+' 张为版本组 · 已折叠为 1 张封面');
    exitMulti();
    await reloadData();
    renderAll({keepScroll:true,keepCount:true});
  }else{
    /* 演示模式本地合并（含把已选封面的组内成员一并并入） */
    const gid='mockg'+Date.now();
    const picked=[];
    for(const id of ids){
      const a=findAsset(id); if(!a)continue;
      if(a.group_id)picked.push(...membersOfGroup(a.group_id));
      else picked.push(a);
    }
    const uniq=[...new Map(picked.map(a=>[a.id,a])).values()];
    uniq.forEach((a,i)=>{a.group_id=gid;a.is_cover=String(a.id)===String(ids[0]);a.group_count=uniq.length;a.group_name=''});
    if(!uniq.some(a=>a.is_cover)&&uniq[0])uniq[0].is_cover=true;
    toast('演示模式：已合并 '+uniq.length+' 张（未写入服务器）');
    exitMulti();
    renderAll({keepScroll:true,keepCount:true});
  }
}

/* ---------- 版本组视图 ---------- */
async function openGroup(cover){
  let members=membersOfGroup(cover.group_id);
  if(members.length<2&&ONLINE){
    try{
      const j=await fetchJSON(api('/houtai/groups/members?id='+encodeURIComponent(cover.group_id)));
      if((j.assets||[]).length)members=j.assets;
    }catch(_){}
  }
  if(!members.length){toast('组内没有图片');return}
  GROUP={id:cover.group_id,name:cover.group_name||'',members};
  if(MULTI)exitMulti();
  $('#groupBanner').classList.remove('hidden');
  $('#btnMulti').classList.add('hidden');
  $('#groupTitle').textContent='版本组'+(GROUP.name?' · '+GROUP.name:'');
  $('#groupSub').textContent=members.length+' 张 · 封面 '+cover.filename;
  window.scrollTo(0,0);
  renderAll();
}
function backFromGroup(){
  GROUP=null;
  $('#groupBanner').classList.add('hidden');
  $('#btnMulti').classList.toggle('hidden',VIEW==='trash');
  renderAll();
}
async function groupOp(action,a){
  /* cover / remove / dissolve；大图与横幅共用 */
  if(!GROUP)return;
  const gid=GROUP.id;
  if(ONLINE){
    try{
      if(action==='cover')await postJSON('/houtai/groups/cover',{id:gid,asset_id:a.id});
      else if(action==='remove')await postJSON('/houtai/groups/remove',{ids:[a.id]});
      else await postJSON('/houtai/groups/update',{id:gid,action:'delete'});
    }catch(e){toast('操作失败：'+e.message);return}
    toast(action==='cover'?'已设为封面':action==='remove'?'已移出组':'已解散组');
    await reloadData();
    if(action==='dissolve'){closeLightbox();backFromGroup();return}
    const members=membersOfGroup(gid);
    if(members.length<2){closeLightbox();backFromGroup();return}
    GROUP.members=members;
    $('#groupSub').textContent=members.length+' 张';
    renderAll({keepScroll:true,keepCount:true});
    if(!$('#lightbox').classList.contains('hidden')){
      LB_IDX=Math.min(LB_IDX,CURRENT.length-1);
      renderLightbox();
    }
  }else{
    if(action==='cover'){
      GROUP.members.forEach(m=>{m.is_cover=String(m.id)===String(a.id)});
      GROUP.members=membersOfGroup(gid);
      toast('演示模式：已设为封面');
    }else if(action==='remove'){
      a.group_id='';a.is_cover=false;a.group_count=0;
      GROUP.members=membersOfGroup(gid);
      GROUP.members.forEach(m=>{m.group_count=GROUP.members.length});
      if(GROUP.members.length===1){GROUP.members[0].group_id='';GROUP.members[0].is_cover=false;GROUP.members[0].group_count=0}
      toast('演示模式：已移出组');
      if(GROUP.members.length<2){closeLightbox();backFromGroup();return}
    }else{
      GROUP.members.forEach(m=>{m.group_id='';m.is_cover=false;m.group_count=0});
      toast('演示模式：已解散组');
      closeLightbox();backFromGroup();return;
    }
    $('#groupSub').textContent=GROUP.members.length+' 张';
    renderAll({keepScroll:true,keepCount:true});
    if(!$('#lightbox').classList.contains('hidden')){
      LB_IDX=Math.min(LB_IDX,Math.max(0,CURRENT.length-1));
      renderLightbox();
    }
  }
}

/* ---------- 大图查看器 ---------- */
function openLightbox(idx){
  LB_IDX=idx;
  $('#lightbox').classList.remove('hidden');
  document.body.style.overflow='hidden';
  renderLightbox();
}
function closeLightbox(){
  const lb=$('#lightbox');
  if(lb.classList.contains('hidden'))return;
  lb.classList.add('hidden');
  document.body.style.overflow='';
  const im=$('#lbImg'); im.classList.remove('zoomed'); im.removeAttribute('src');
  LB_TOKEN++;
}
function lightboxStep(dir){
  const next=LB_IDX+dir;
  if(next<0||next>=CURRENT.length)return;
  LB_IDX=next;
  renderLightbox();
}
function renderLightbox(){
  const a=CURRENT[LB_IDX];
  if(!a){closeLightbox();return}
  const im=$('#lbImg');
  im.classList.remove('zoomed');
  im.src=imgURL(a);
  im.alt=a.filename||'';
  $('#lbCount').textContent=(LB_IDX+1)+' / '+CURRENT.length;
  $('#lbFile').textContent=a.filename||'';
  $('#lbPrev').disabled=LB_IDX<=0;
  $('#lbNext').disabled=LB_IDX>=CURRENT.length-1;
  renderInfo(a);
  loadMeta(a);
}
function renderInfo(a){
  const m=modelOf(a);
  const r=+a.rating||0;
  const isTrash=VIEW==='trash'&&!GROUP;
  const ops=[];
  ops.push('<button type="button" id="opFav" class="'+(a.fav?'is-fav':'')+'">'+(a.fav?'♥ 已收藏':'♡ 收藏')+'</button>');
  if(isTrash)ops.push('<button type="button" id="opRestore">移回原目录</button>');
  else ops.push('<button type="button" class="danger" id="opDel">移入回收站</button>');
  if(GROUP){
    ops.push('<button type="button" id="opCover">☆ 设为封面</button>');
    ops.push('<button type="button" id="opRemove">移出此组</button>');
    ops.push('<button type="button" class="danger" id="opDissolve">解散组</button>');
  }
  $('#lbInfo').innerHTML=
    '<h2>'+esc(a.filename)+'</h2>'+
    '<div class="lb-sub"><span class="badge m-'+m.key+'">'+m.label+'</span>'+
      '<span>'+esc(dayTitle(dayKey(a.created_at)).title)+' '+esc(dayTitle(dayKey(a.created_at)).week)+'</span>'+
      (a.subfolder?'<span>'+esc(a.subfolder)+'/</span>':'')+
      (a.group_id&&a.group_count>1?'<span>版本组 '+a.group_count+' 张'+(a.is_cover?' · 封面':'')+'</span>':'')+
    '</div>'+
    '<div class="lb-rate">'+starsHTML(r)+
      '<span class="rate-word">'+(r?r+' 星 · '+RATE_WORDS[r]:'未评分')+'<small>点星评分，再点同星或按 0 清除</small></span></div>'+
    '<div class="lb-ops">'+ops.join('')+'</div>'+
    '<div id="metaArea"><div class="meta-sec"><h3>生图参数</h3>'+
      '<div class="meta-loading" aria-hidden="true"><i></i><i></i><i></i></div></div></div>';
  const info=$('#lbInfo');
  info.querySelectorAll('.star').forEach(btn=>{
    btn.addEventListener('click',()=>{
      const n=+btn.dataset.n;
      const v=(+a.rating||0)===n?0:n;
      rateAsset(a,v).then(()=>syncLightboxAfterChange(a));
    });
  });
  const favBtn=$('#opFav');
  if(favBtn)favBtn.onclick=()=>favAsset(a).then(()=>syncLightboxAfterChange(a));
  const delBtn=$('#opDel');
  if(delBtn)delBtn.onclick=async()=>{
    if(await deleteAsset(a,null)){
      if(!CURRENT.length){closeLightbox();return}
      LB_IDX=Math.min(LB_IDX,CURRENT.length-1);
      renderLightbox();
    }
  };
  const resBtn=$('#opRestore');
  if(resBtn)resBtn.onclick=async()=>{
    if(await restoreAsset(a,null)){
      if(!CURRENT.length){closeLightbox();return}
      LB_IDX=Math.min(LB_IDX,CURRENT.length-1);
      renderLightbox();
    }
  };
  const coverBtn=$('#opCover'); if(coverBtn)coverBtn.onclick=()=>groupOp('cover',a);
  const removeBtn=$('#opRemove'); if(removeBtn)removeBtn.onclick=()=>groupOp('remove',a);
  const dissolveBtn=$('#opDissolve'); if(dissolveBtn)dissolveBtn.onclick=()=>groupOp('dissolve',a);
}
/* 大图内评分/收藏后：当前项可能离开筛选视图（如未评分/收藏），同步查看器位置 */
function syncLightboxAfterChange(a){
  if($('#lightbox').classList.contains('hidden'))return;
  const idx=CURRENT.findIndex(x=>String(x.id)===String(a.id));
  if(idx>=0){LB_IDX=idx;renderInfoKeepMeta(a)}
  else if(CURRENT.length){LB_IDX=Math.min(LB_IDX,CURRENT.length-1);renderLightbox()}
  else closeLightbox();
}
/* 评分/收藏后只刷新信息栏上部，保留已加载的 meta 区域 */
function renderInfoKeepMeta(a){
  const metaHTML=($('#metaArea')||{}).innerHTML;
  renderInfo(a);
  if(metaHTML&&LB_META){$('#metaArea').innerHTML=metaHTML;bindCopyButtons()}
}

/* ---------- 生图参数 meta ---------- */
async function loadMeta(a){
  const token=++LB_TOKEN;
  LB_META=null;
  let meta=null,failed=false;
  if(!ONLINE){
    meta=a._meta||null;
  }else if(META_CACHE.has(a.id)){
    meta=META_CACHE.get(a.id);
  }else{
    try{
      meta=await fetchJSON(api('/houtai/assets/meta?id='+encodeURIComponent(a.id)));
      META_CACHE.set(a.id,meta);
    }catch(e){
      failed=true;   /* 失败不缓存，下次打开重试 */
    }
  }
  if(token!==LB_TOKEN||CURRENT[LB_IDX]!==a)return;   /* 已切图，丢弃过期结果 */
  LB_META=meta;
  const area=$('#metaArea'); if(!area)return;
  area.innerHTML=metaHTML(meta,failed);
  bindCopyButtons();
}
function fmtNum(v){
  const n=Number(v);
  if(!isFinite(n))return String(v);
  return Number.isInteger(n)?String(n):String(Math.round(n*100)/100);
}
function metaHTML(meta,failed){
  if(failed||!meta){
    return '<div class="meta-sec"><h3>生图参数</h3>'+
      '<div class="meta-empty">参数读取失败，可能是后端未响应；图片本身不受影响，刷新后可重试。</div></div>';
  }
  const resources=Array.isArray(meta.resources)?meta.resources:[];
  const ckpts=resources.filter(r=>r&&r.type==='checkpoint'&&r.name);
  const loras=resources.filter(r=>r&&r.type==='lora'&&r.name);
  const p=meta.params||{};
  const cells=[];
  const cell=(lab,val)=>{if(val!==undefined&&val!==null&&val!=='')cells.push('<div class="param-cell"><span>'+lab+'</span><b title="'+esc(val)+'">'+esc(val)+'</b></div>')};
  cell('Seed',p.seed);
  cell('Steps',p.steps);
  cell('CFG',p.cfg==null?null:fmtNum(p.cfg));
  cell('Denoise',p.denoise==null?null:fmtNum(p.denoise));
  cell('Sampler',p.sampler_name);
  cell('Scheduler',p.scheduler);
  cell('尺寸',(p.width&&p.height)?p.width+' × '+p.height:null);
  const pos=meta.prompt||'';
  const neg=meta.negative_prompt||'';
  if(!ckpts.length&&!loras.length&&!cells.length&&!pos&&!neg){
    return '<div class="meta-sec"><h3>生图参数</h3>'+
      '<div class="meta-empty">这张图没有可读取的生图参数（PNG 里未嵌入工作流信息）。</div></div>';
  }
  let html='';
  if(ckpts.length){
    html+='<div class="meta-sec"><h3>基座模型</h3>'+
      ckpts.map(c=>'<div class="ckpt-name">'+esc(c.name)+'</div>').join('')+'</div>';
  }
  if(loras.length){
    html+='<div class="meta-sec"><h3>LoRA · '+loras.length+' 个</h3>'+loras.map(l=>{
      const w=(l.weight===null||l.weight===undefined||!isFinite(Number(l.weight)))?null:Number(l.weight);
      const pct=w==null?0:Math.min(100,Math.abs(w)/1.2*100);
      return '<div class="lora-row"><div class="lora-top">'+
        '<span class="lora-name">'+esc(l.name)+'</span>'+
        '<span class="lora-w">'+(w==null?'—':w.toFixed(2))+'</span></div>'+
        '<div class="lora-bar"><i style="width:'+pct.toFixed(0)+'%"></i></div></div>';
    }).join('')+'</div>';
  }
  if(cells.length){
    html+='<div class="meta-sec"><h3>采样参数</h3><div class="params-grid">'+cells.join('')+'</div></div>';
  }
  if(pos){
    html+='<div class="meta-sec"><h3>正向提示词</h3>'+
      '<div class="prompt-box has-copy"><button class="copy-btn" type="button" data-copy="pos">复制</button>'+
      '<pre>'+esc(pos)+'</pre></div></div>';
  }
  if(neg){
    html+='<div class="meta-sec"><h3>负向提示词</h3>'+
      '<details class="neg"><summary>展开负向提示词</summary>'+
      '<div class="prompt-box has-copy"><button class="copy-btn" type="button" data-copy="neg">复制</button>'+
      '<pre>'+esc(neg)+'</pre></div></details></div>';
  }
  return html;
}
async function copyText(text,btn){
  let ok=false;
  try{
    await navigator.clipboard.writeText(text);
    ok=true;
  }catch(_){
    try{
      const ta=document.createElement('textarea');
      ta.value=text;ta.style.position='fixed';ta.style.opacity='0';
      document.body.appendChild(ta);ta.select();
      ok=document.execCommand('copy');
      ta.remove();
    }catch(__){}
  }
  if(ok){
    const old=btn.textContent;
    btn.textContent='已复制 ✓';
    btn.classList.add('copied');
    setTimeout(()=>{btn.textContent=old;btn.classList.remove('copied')},1600);
    toast('提示词已复制');
  }else toast('复制失败，请手动选中文本复制');
}
function bindCopyButtons(){
  document.querySelectorAll('#metaArea [data-copy]').forEach(btn=>{
    btn.onclick=()=>{
      if(!LB_META)return;
      copyText(btn.dataset.copy==='neg'?(LB_META.negative_prompt||''):(LB_META.prompt||''),btn);
    };
  });
}

/* ---------- 视图 / 工具条 ---------- */
function setView(v){
  VIEW=v;
  if(GROUP)backFromGroupSilent();
  if(MULTI)exitMulti();
  document.querySelectorAll('#navList .nav-item').forEach(b=>
    b.setAttribute('aria-current',String(b.dataset.view===v)));
  $('#btnMulti').classList.toggle('hidden',v==='trash');
  window.scrollTo(0,0);
  renderAll();
}
function backFromGroupSilent(){
  GROUP=null;
  $('#groupBanner').classList.add('hidden');
}
function applyPrefsUI(){
  document.querySelectorAll('#segGroup button').forEach(b=>
    b.setAttribute('aria-pressed',String(b.dataset.group===PREFS.group)));
  document.querySelectorAll('#segSort button').forEach(b=>
    b.setAttribute('aria-pressed',String(b.dataset.sort===PREFS.sort)));
  document.querySelectorAll('#segDensity button').forEach(b=>
    b.setAttribute('aria-pressed',String(b.dataset.density===PREFS.density)));
  document.body.classList.toggle('compact',PREFS.density==='compact');
}
function bindToolbar(){
  document.querySelectorAll('#navList .nav-item').forEach(b=>{
    b.onclick=()=>setView(b.dataset.view);
  });
  document.querySelectorAll('#segGroup button').forEach(b=>{
    b.onclick=()=>{PREFS.group=b.dataset.group;savePrefs();applyPrefsUI();renderAll()};
  });
  document.querySelectorAll('#segSort button').forEach(b=>{
    b.onclick=()=>{PREFS.sort=b.dataset.sort;savePrefs();applyPrefsUI();renderAll({keepScroll:true})};
  });
  document.querySelectorAll('#segDensity button').forEach(b=>{
    b.onclick=()=>{PREFS.density=b.dataset.density;savePrefs();applyPrefsUI()};
  });
  let searchTimer=null;
  const input=$('#searchInput');
  input.addEventListener('input',()=>{
    $('#searchBox').classList.toggle('has-q',!!input.value);
    clearTimeout(searchTimer);
    searchTimer=setTimeout(()=>{QUERY=input.value.trim();renderAll()},160);
  });
  $('#searchClear').onclick=()=>{
    input.value='';QUERY='';
    $('#searchBox').classList.remove('has-q');
    renderAll();input.focus();
  };
  $('#btnMulti').onclick=()=>{MULTI?exitMulti():enterMulti()};
  $('#btnMerge').onclick=doMerge;
  $('#btnMultiCancel').onclick=exitMulti;
  $('#btnMultiAll').onclick=()=>{
    SEL=new Set(CURRENT.map(a=>a.id));
    document.querySelectorAll('.card').forEach(c=>c.classList.add('sel'));
    updateMultiBar();
  };
  $('#btnGroupBack').onclick=backFromGroup;
  $('#btnDissolve').onclick=()=>{if(GROUP)groupOp('dissolve',GROUP.members[0])};
  $('#btnRefresh').onclick=()=>load(true);
}

/* ---------- 大图交互：键盘 / 手势 ---------- */
function bindLightbox(){
  $('#lbClose').onclick=closeLightbox;
  $('#lbPrev').onclick=()=>lightboxStep(-1);
  $('#lbNext').onclick=()=>lightboxStep(1);
  $('#lbImg').addEventListener('dblclick',e=>e.currentTarget.classList.toggle('zoomed'));
  $('#lbStage').addEventListener('click',e=>{
    if(e.target.id==='lbStage')closeLightbox();
  });
  let touchX=0,touchY=0;
  const lb=$('#lightbox');
  lb.addEventListener('touchstart',e=>{
    const t=e.changedTouches[0];touchX=t.clientX;touchY=t.clientY;
  },{passive:true});
  lb.addEventListener('touchend',e=>{
    if(e.target.closest('.lb-info'))return;
    const t=e.changedTouches[0];
    const dx=t.clientX-touchX,dy=t.clientY-touchY;
    if(Math.abs(dx)>60&&Math.abs(dx)>Math.abs(dy)*1.5)lightboxStep(dx<0?1:-1);
    else if(dy>110&&Math.abs(dy)>Math.abs(dx)*1.5)closeLightbox();
  },{passive:true});
  document.addEventListener('keydown',e=>{
    const lbOpen=!lb.classList.contains('hidden');
    if(lbOpen){
      if(e.key==='Escape')closeLightbox();
      else if(e.key==='ArrowRight')lightboxStep(1);
      else if(e.key==='ArrowLeft')lightboxStep(-1);
      else if(/^[0-5]$/.test(e.key)&&!e.metaKey&&!e.ctrlKey&&!e.altKey){
        const a=CURRENT[LB_IDX]; if(!a)return;
        rateAsset(a,+e.key).then(()=>syncLightboxAfterChange(a));
      }
      return;
    }
    if(e.key==='Escape'){
      if(MULTI)exitMulti();
      else if(GROUP)backFromGroup();
    }
    if(e.key==='/'&&document.activeElement!==$('#searchInput')){
      e.preventDefault();$('#searchInput').focus();
    }
  });
}

/* ---------- 加载 ---------- */
function renderSkeleton(){
  const hs=[300,420,260,380,320,460,280,400];
  $('#sections').innerHTML='<div class="skel-grid" aria-hidden="true">'+
    hs.map(h=>'<div class="skel-card sk-shimmer" style="height:'+h+'px"></div>').join('')+'</div>';
}
async function reloadData(){
  /* 在线时重新拉全量（合并/组操作后同步服务端状态）；离线保持本地数据 */
  if(!ONLINE)return;
  try{
    ALL=await fetchQuery('');
    try{TRASH=await fetchQuery('_trash')}catch(_){}
    META_CACHE.clear();
  }catch(e){console.warn('重新拉取失败，保留本地数据：',e)}
}
async function load(isRefresh){
  const btn=$('#btnRefresh');
  btn.classList.add('spinning');
  $('#statusTxt').textContent='连接中…';
  $('#dot').classList.remove('on');
  $('#progress').classList.remove('hidden');
  $('#progressBar').style.width='4%';
  if(!ALL.length&&!isRefresh)renderSkeleton();
  try{
    ALL=await fetchQuery('',n=>{
      $('#progressBar').style.width=Math.min(92,4+n/45).toFixed(0)+'%';
    });
    ONLINE=true;
    $('#dot').classList.add('on');
    $('#statusTxt').textContent='已连接 · '+ALL.length+' 张';
    try{TRASH=await fetchQuery('_trash')}catch(_){TRASH=[]}
    META_CACHE.clear();
    if(isRefresh)toast('已刷新 · '+ALL.length+' 张');
  }catch(e){
    ONLINE=false;
    ALL=mockData();TRASH=mockTrash();
    $('#dot').classList.remove('on');
    $('#statusTxt').textContent='演示数据（未连接 ComfyUI）';
    console.warn('ComfyUI 不可达，使用演示数据：',e);
  }
  $('#progressBar').style.width='100%';
  setTimeout(()=>$('#progress').classList.add('hidden'),420);
  btn.classList.remove('spinning');
  if(GROUP){
    const members=membersOfGroup(GROUP.id);
    if(members.length)GROUP.members=members;
    else backFromGroupSilent();
  }
  renderAll(isRefresh?{keepScroll:true,keepCount:true}:{});
}

/* ---------- 启动 ---------- */
applyPrefsUI();
bindToolbar();
bindSections();
bindLightbox();
new IntersectionObserver(entries=>{
  if(entries.some(en=>en.isIntersecting))renderMore(240);
},{rootMargin:'700px'}).observe($('#sentinel'));
load();
