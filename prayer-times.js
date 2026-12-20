(function(){
  'use strict';
  const DATA_URL='https://cdn.jsdelivr.net/gh/Jawad18750/libya-prayer-times@main/data/libya-prayer-times.json';
  const DB_NAME='wazkr-prayer-db', DB_STORE='datasets', DB_KEY='libya-prayer-times-v1';
  const NAMES=[['fajr','الفجر'],['sunrise','الشروق'],['dhuhr','الظهر'],['asr','العصر'],['maghrib','المغرب'],['isha','العشاء']];
  let prayerData=null, selectedCity=null;
  const $=id=>document.getElementById(id);
  function openDB(){return new Promise((resolve,reject)=>{if(!window.indexedDB)return reject(new Error('IndexedDB غير متاح'));const req=indexedDB.open(DB_NAME,1);req.onupgradeneeded=()=>{if(!req.result.objectStoreNames.contains(DB_STORE))req.result.createObjectStore(DB_STORE)};req.onsuccess=()=>resolve(req.result);req.onerror=()=>reject(req.error)})}
  async function readCache(){const db=await openDB();return new Promise((resolve,reject)=>{const tx=db.transaction(DB_STORE,'readonly'),req=tx.objectStore(DB_STORE).get(DB_KEY);req.onsuccess=()=>resolve(req.result||null);req.onerror=()=>reject(req.error)})}
  async function writeCache(value){const db=await openDB();return new Promise((resolve,reject)=>{const tx=db.transaction(DB_STORE,'readwrite');tx.objectStore(DB_STORE).put(value,DB_KEY);tx.oncomplete=()=>resolve();tx.onerror=()=>reject(tx.error)})}
  function libyaDate(){return new Date(new Date().toLocaleString('en-US',{timeZone:'Africa/Tripoli'}))}
  function dateKey(d){return {month:d.getMonth()+1,day:d.getDate()}}
  function currentHijri(d){try{return new Intl.DateTimeFormat('ar-LY-u-ca-islamic-umalqura',{day:'numeric',month:'long',year:'numeric',timeZone:'Africa/Tripoli'}).format(d)}catch(e){try{return new Intl.DateTimeFormat('ar-u-ca-islamic',{day:'numeric',month:'long',year:'numeric',timeZone:'Africa/Tripoli'}).format(d)}catch(_){return 'التاريخ الهجري غير متاح'}}}
  function currentGregorian(d){return new Intl.DateTimeFormat('ar-LY',{day:'numeric',month:'long',year:'numeric',timeZone:'Africa/Tripoli'}).format(d)}
  function formatPrayerTime(value){if(!value||value==='—')return '—';const parts=value.split(':').map(Number);if(parts.length<2||!Number.isFinite(parts[0])||!Number.isFinite(parts[1]))return value;const h=parts[0],m=String(parts[1]).padStart(2,'0'),period=h<12?'صباحاً':'مساءً',hour=h%12||12;return hour+':'+m+' '+period;}
  function updateDate(d){const el=$('wzDatePill');if(el)el.textContent=currentGregorian(d)+' • '+currentHijri(d)}
  function getDay(city,d){if(!city||!Array.isArray(city.days))return null;const k=dateKey(d);return city.days.find(x=>x.month===k.month&&x.day===k.day)||null}
  function nextPrayer(day,d){const now=d.getHours()*60+d.getMinutes();for(const [key,label] of NAMES){if(key==='sunrise')continue;const v=day[key];if(!v)continue;const p=v.split(':').map(Number),m=p[0]*60+p[1];if(m>now)return {label,time:v,remaining:m-now}}return null}
  function renderTimes(day,d){
    const rows=NAMES.map(([key,label])=>'<div class="row between" style="padding:10px 2px;border-bottom:1px solid var(--line)"><span>'+label+'</span><strong style="color:var(--green);font-variant-numeric:tabular-nums">'+formatPrayerTime(day[key]||'—')+'</strong></div>').join('');
    const next=nextPrayer(day,d);
    const upcoming=next?'<div class="success" style="margin:10px 0">الصلاة القادمة: <b>'+next.label+'</b> • '+formatPrayerTime(next.time)+' • متبقي '+Math.floor(next.remaining/60)+' س '+(next.remaining%60)+' د</div>':'<div class="notice" style="margin:10px 0">انتهت صلوات اليوم، الصلاة القادمة فجر الغد.</div>';
    const all='<div>'+rows+'</div>'+upcoming;
    if($('wzPrayerList'))$('wzPrayerList').innerHTML=all;
    if($('wzPrayerHome'))$('wzPrayerHome').innerHTML='<div class="row between"><b>'+selectedCity.name_ar+'</b><span class="source">'+currentGregorian(d)+'</span></div>'+NAMES.filter(x=>x[0]!=='sunrise').map(([key,label])=>'<div class="row between" style="padding:6px 1px;border-bottom:1px solid var(--line)"><span>'+label+'</span><b>'+formatPrayerTime(day[key])+'</b></div>').join('')+upcoming+'<button class="secondary" style="width:100%;margin-top:8px" onclick="showTab(\'prayerTimes\')">عرض المواقيت كاملة</button>';
    if($('wzPrayerDate'))$('wzPrayerDate').textContent='اليوم: '+currentGregorian(d)+' • '+currentHijri(d);
  }
  function selectCity(slug){selectedCity=prayerData.cities.find(c=>c.slug===slug)||prayerData.cities.find(c=>c.slug==='tripoli')||prayerData.cities[0];if(!selectedCity)return;try{localStorage.setItem('wazkr_prayer_city',selectedCity.slug)}catch(e){}const d=libyaDate(),day=getDay(selectedCity,d);if(day)renderTimes(day,d);else{if($('wzPrayerList'))$('wzPrayerList').textContent='لا توجد مواقيت مسجلة لهذا اليوم في قاعدة البيانات.';if($('wzPrayerHome'))$('wzPrayerHome').textContent='لا توجد مواقيت مسجلة لهذا اليوم.'}if(localStorage.getItem('wazkr_daily_post_enabled')==='1'&&window.AndroidWazkr&&AndroidWazkr.isDailyPostEnabled&&AndroidWazkr.isDailyPostEnabled())syncDailyPostConfig()}
  function fillCities(){const select=$('wzPrayerCity');if(!select)return;const sorted=prayerData.cities.slice().sort((a,b)=>a.name_ar.localeCompare(b.name_ar,'ar'));select.innerHTML=sorted.map(c=>'<option value="'+c.slug+'">'+c.name_ar+'</option>').join('');let saved='';try{saved=localStorage.getItem('wazkr_prayer_city')||''}catch(e){}const initial=sorted.some(c=>c.slug===saved)?saved:(sorted.some(c=>c.slug==='alzawiah')?'alzawiah':'tripoli');select.value=initial;select.onchange=()=>selectCity(select.value);selectCity(initial)}
  function dailyContent(){
    const items=(typeof seed!=='undefined'&&Array.isArray(seed))?seed:[];
    const reliable=/صحيح البخاري|صحيح مسلم|سنن أبي داود|سنن الترمذي|سنن النسائي|سنن ابن ماجه|موطأ مالك|مسند أحمد/;
    const adhkar=items.filter(x=>(x.cat==='أذكار الصباح'||x.cat==='أذكار يومية')&&x.text&&x.source&&reliable.test(x.source)).map(x=>({text:x.text,source:x.source}));
    const ayahs=items.filter(x=>x.cat==='آيات'&&x.text&&x.source).map(x=>({text:x.text,source:x.source}));
    return {adhkar,ayahs};
  }
  function syncDailyPostConfig(){
    if(!selectedCity||!prayerData||!window.AndroidWazkr||typeof AndroidWazkr.configureDailyPost!=='function')return false;
    const content=dailyContent();
    if(!content.adhkar.length||!content.ayahs.length){const status=$('wzDailyPostStatus');if(status)status.textContent='لا توجد أذكار وآيات موثقة كافية في المكتبة لتفعيل النشر.';return false;}
    const now=libyaDate(),days=[];
    for(let i=0;i<370;i++){
      const d=new Date(now.getFullYear(),now.getMonth(),now.getDate()+i,12,0,0);
      const prayer=getDay(selectedCity,d);if(!prayer)continue;
      const year=d.getFullYear(),month=String(d.getMonth()+1).padStart(2,'0'),day=String(d.getDate()).padStart(2,'0');
      days.push({date:year+'-'+month+'-'+day,sequence:Math.floor(Date.UTC(d.getFullYear(),d.getMonth(),d.getDate())/86400000),gregorian:currentGregorian(d),hijri:currentHijri(d),times:{fajr:prayer.fajr,sunrise:prayer.sunrise,dhuhr:prayer.dhuhr,asr:prayer.asr,maghrib:prayer.maghrib,isha:prayer.isha}});
    }
    if(!days.length)return false;
    AndroidWazkr.configureDailyPost(JSON.stringify({city:selectedCity.name_ar,days,adhkar:content.adhkar,ayahs:content.ayahs}));
    const status=$('wzDailyPostStatus');if(status)status.textContent='مفعّل: سيُجهّز منشور جديد يومياً الساعة 8:00 صباحاً لمدينة '+selectedCity.name_ar+'.';
    return true;
  }
  window.wzEnableDailyPost=function(){
    if(!window.AndroidWazkr||typeof AndroidWazkr.configureDailyPost!=='function'){alert('تفعيل النشر اليومي يحتاج إلى تطبيق أندرويد المثبّت.');return;}
    if(!prayerData||!selectedCity){alert('انتظر حتى تكتمل مواقيت الصلاة ثم أعد المحاولة.');return;}
    if(syncDailyPostConfig())try{localStorage.setItem('wazkr_daily_post_enabled','1')}catch(e){}
  };
  window.wzDisableDailyPost=function(){
    if(window.AndroidWazkr&&typeof AndroidWazkr.cancelDailyPost==='function')AndroidWazkr.cancelDailyPost();
    try{localStorage.removeItem('wazkr_daily_post_enabled')}catch(e){}
    const status=$('wzDailyPostStatus');if(status)status.textContent='المنشور اليومي متوقف.';
  };
  async function load(){
    const home=$('wzPrayerHome');try{
      try{prayerData=await readCache()}catch(e){}
      if(prayerData&&Array.isArray(prayerData.cities))fillCities();
      if(!prayerData||!Array.isArray(prayerData.cities)){
        if(home)home.innerHTML='<p class="muted">جارٍ تحميل قاعدة مواقيت المدن الليبية لأول مرة...</p>';
        const response=await fetch(DATA_URL,{cache:'force-cache'});if(!response.ok)throw new Error('تعذر تحميل قاعدة المواقيت ('+response.status+')');
        const fresh=await response.json();if(!Array.isArray(fresh.cities)||!fresh.cities.length)throw new Error('صيغة قاعدة المواقيت غير صحيحة');
        prayerData=fresh;try{await writeCache(fresh)}catch(e){}
        fillCities();
      }
      if($('wzPrayerSource'))$('wzPrayerSource').textContent='المصدر: الهيئة العامة للأوقاف والشؤون الإسلامية • تجميع: dhikr.ly • تُحفظ البيانات على الجهاز للاستخدام دون إنترنت.';
      if(localStorage.getItem('wazkr_daily_post_enabled')==='1'&&window.AndroidWazkr&&AndroidWazkr.isDailyPostEnabled&&AndroidWazkr.isDailyPostEnabled())syncDailyPostConfig();
    }catch(error){
      if(home)home.innerHTML='<p class="notice">تعذر تحميل قاعدة المواقيت الآن. تحقق من اتصال الإنترنت ثم أعد فتح التطبيق.</p>';
      if($('wzPrayerList'))$('wzPrayerList').textContent='لم يتم تحميل بيانات المواقيت بعد.';
      if($('wzPrayerSource'))$('wzPrayerSource').textContent='قاعدة البيانات: dhikr.ly — الترخيص CC BY 4.0.';
    }
  }
  function refresh(){const d=libyaDate();updateDate(d);if(prayerData&&selectedCity){const day=getDay(selectedCity,d);if(day)renderTimes(day,d)}}
  document.addEventListener('visibilitychange',()=>{if(!document.hidden)refresh()});
  window.addEventListener('focus',refresh);
  load().then(()=>{refresh();setInterval(refresh,60000)}).catch(()=>{});
})();