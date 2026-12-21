(function(){
  'use strict';
  const DATA_URL='https://cdn.jsdelivr.net/gh/Jawad18750/libya-prayer-times@main/data/libya-prayer-times.json';
  const DB_NAME='wazkr-prayer-db', DB_STORE='datasets', DB_KEY='libya-prayer-times-v1';
  const NAMES=[['fajr','الفجر'],['sunrise','الشروق'],['dhuhr','الظهر'],['asr','العصر'],['maghrib','المغرب'],['isha','العشاء']];
  let prayerData=null, selectedCity=null;
  const $=id=>document.getElementById(id);
  function bridgeDiagnostic(){
    const b=window.AndroidWazkr;
    return 'نتيجة فحص ربط أندرويد\\n'+
      'الجسر: '+(b?'موجود':'غير موجود')+'\\n'+
      'الصباح: '+typeof (b&&b.configureMorningPost)+'\\n'+
      'المساء: '+typeof (b&&b.configureEveningPost)+'\\n'+
      'مواقيت الصلاة: '+typeof (b&&b.configurePrayerPost)+'\\n'+
      'فيسبوك: '+typeof (b&&b.openFacebookBrowser);
  }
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
  function selectCity(slug){selectedCity=prayerData.cities.find(c=>c.slug===slug)||prayerData.cities.find(c=>c.slug==='tripoli')||prayerData.cities[0];if(!selectedCity)return;try{localStorage.setItem('wazkr_prayer_city',selectedCity.slug)}catch(e){}const d=libyaDate(),day=getDay(selectedCity,d);if(day)renderTimes(day,d);else{if($('wzPrayerList'))$('wzPrayerList').textContent='لا توجد مواقيت مسجلة لهذا اليوم في قاعدة البيانات.';if($('wzPrayerHome'))$('wzPrayerHome').textContent='لا توجد مواقيت مسجلة لهذا اليوم.'}if(localStorage.getItem('wazkr_prayer_post_enabled')==='1')syncPrayerPostConfig()}
  function fillCities(){const select=$('wzPrayerCity');if(!select)return;const sorted=prayerData.cities.slice().sort((a,b)=>a.name_ar.localeCompare(b.name_ar,'ar'));select.innerHTML=sorted.map(c=>'<option value="'+c.slug+'">'+c.name_ar+'</option>').join('');let saved='';try{saved=localStorage.getItem('wazkr_prayer_city')||''}catch(e){}const initial=sorted.some(c=>c.slug===saved)?saved:(sorted.some(c=>c.slug==='alzawiah')?'alzawiah':'tripoli');select.value=initial;select.onchange=()=>selectCity(select.value);selectCity(initial)}
  function dailyContent(){
    const items=(typeof seed!=='undefined'&&Array.isArray(seed))?seed:[];
    // Use the verified library entries as stored. Many authentic built-in adhkar
    // carry descriptive source labels rather than book titles, so do not reject
    // them with a narrow source-name allowlist.
    const adhkar=items.filter(x=>(x.cat==='أذكار الصباح'||x.cat==='أذكار يومية')&&x.text).map(x=>({text:x.text,source:x.source||''}));
    const ayahs=items.filter(x=>x.cat==='آيات'&&x.text).map(x=>({text:x.text,source:x.source||''}));
    return {adhkar,ayahs};
  }
  function morningContent(){
    const items=(typeof seed!=='undefined'&&Array.isArray(seed))?seed:[];
    return items.filter(x=>x.cat==='أذكار الصباح'&&x.text)
      .map(x=>({text:x.text,source:x.source||''}));
  }
  function eveningContent(){
    const items=(typeof seed!=='undefined'&&Array.isArray(seed))?seed:[];
    return items.filter(x=>x.cat==='أذكار المساء'&&x.text)
      .map(x=>({text:x.text,source:x.source||''}));
  }
  function prayerDays(){
    const now=libyaDate(),days=[];
    for(let i=0;i<370;i++){
      const d=new Date(now.getFullYear(),now.getMonth(),now.getDate()+i,12,0,0);
      const prayer=getDay(selectedCity,d);if(!prayer)continue;
      const year=d.getFullYear(),month=String(d.getMonth()+1).padStart(2,'0'),day=String(d.getDate()).padStart(2,'0');
      days.push({date:year+'-'+month+'-'+day,gregorian:currentGregorian(d),hijri:currentHijri(d),
        times:{fajr:prayer.fajr,sunrise:prayer.sunrise,dhuhr:prayer.dhuhr,asr:prayer.asr,maghrib:prayer.maghrib,isha:prayer.isha}});
    }
    return days;
  }
  function syncMorningPostConfig(){
    if(!window.AndroidWazkr||typeof AndroidWazkr.configureMorningPost!=='function')return false;
    const adhkar=morningContent();
    if(!adhkar.length){alert('لا توجد أذكار صباحية في المكتبة حالياً.');return false;}
    const time=$('wzMorningPostTime')?.value||localStorage.getItem('wazkr_morning_post_time')||'08:00';
    AndroidWazkr.configureMorningPost(JSON.stringify({adhkar}),time);
    try{localStorage.setItem('wazkr_morning_post_time',time)}catch(e){}
    const status=$('wzMorningPostStatus');if(status)status.textContent='مفعّلة يومياً الساعة '+time+'. يتغير الذكر تلقائياً.';
    return true;
  }
  function syncEveningPostConfig(){
    if(!window.AndroidWazkr||typeof AndroidWazkr.configureEveningPost!=='function')return false;
    const adhkar=eveningContent();
    if(!adhkar.length){alert('لا توجد أذكار مسائية في المكتبة حالياً.');return false;}
    const time=$('wzEveningPostTime')?.value||localStorage.getItem('wazkr_evening_post_time')||'18:00';
    AndroidWazkr.configureEveningPost(JSON.stringify({adhkar}),time);
    try{localStorage.setItem('wazkr_evening_post_time',time)}catch(e){}
    const status=$('wzEveningPostStatus');if(status)status.textContent='مفعّلة يومياً الساعة '+time+'. يتغير الذكر تلقائياً.';
    return true;
  }
  function syncPrayerPostConfig(){
    if(!selectedCity||!prayerData||!window.AndroidWazkr||typeof AndroidWazkr.configurePrayerPost!=='function')return false;
    const days=prayerDays();if(!days.length)return false;
    const time=$('wzPrayerPostTime')?.value||localStorage.getItem('wazkr_prayer_post_time')||'08:00';
    AndroidWazkr.configurePrayerPost(JSON.stringify({city:selectedCity.name_ar,days}),time);
    try{localStorage.setItem('wazkr_prayer_post_time',time)}catch(e){}
    const status=$('wzPrayerPostStatus');if(status)status.textContent='مفعّلة يومياً الساعة '+time+' لمدينة '+selectedCity.name_ar+'.';
    return true;
  }
  window.wzEnableMorningPost=function(){
    if(!window.AndroidWazkr||typeof AndroidWazkr.configureMorningPost!=='function'){alert(bridgeDiagnostic());return;}
    if(syncMorningPostConfig())try{localStorage.setItem('wazkr_morning_post_enabled','1')}catch(e){}
  };
  window.wzDisableMorningPost=function(){
    if(window.AndroidWazkr&&typeof AndroidWazkr.cancelMorningPost==='function')AndroidWazkr.cancelMorningPost();
    try{localStorage.removeItem('wazkr_morning_post_enabled')}catch(e){}
    const status=$('wzMorningPostStatus');if(status)status.textContent='جدولة أذكار الصباح متوقفة.';
  };
  window.wzEnableEveningPost=function(){
    if(!window.AndroidWazkr||typeof AndroidWazkr.configureEveningPost!=='function'){alert(bridgeDiagnostic());return;}
    if(syncEveningPostConfig())try{localStorage.setItem('wazkr_evening_post_enabled','1')}catch(e){}
  };
  window.wzDisableEveningPost=function(){
    if(window.AndroidWazkr&&typeof AndroidWazkr.cancelEveningPost==='function')AndroidWazkr.cancelEveningPost();
    try{localStorage.removeItem('wazkr_evening_post_enabled')}catch(e){}
    const status=$('wzEveningPostStatus');if(status)status.textContent='جدولة أذكار المساء متوقفة.';
  };
  window.wzEnablePrayerPost=function(){
    if(!window.AndroidWazkr||typeof AndroidWazkr.configurePrayerPost!=='function'){alert('تفعيل الجدولة يحتاج إلى تطبيق أندرويد المثبّت.');return;}
    if(!prayerData||!selectedCity){alert('انتظر حتى تكتمل مواقيت الصلاة ثم أعد المحاولة.');return;}
    if(syncPrayerPostConfig())try{localStorage.setItem('wazkr_prayer_post_enabled','1')}catch(e){}
  };
  window.wzDisablePrayerPost=function(){
    if(window.AndroidWazkr&&typeof AndroidWazkr.cancelPrayerPost==='function')AndroidWazkr.cancelPrayerPost();
    try{localStorage.removeItem('wazkr_prayer_post_enabled')}catch(e){}
    const status=$('wzPrayerPostStatus');if(status)status.textContent='جدولة مواقيت الصلاة متوقفة.';
  };
  function restoreDailyPostControls(){
    const morningTime=$('wzMorningPostTime'),prayerTime=$('wzPrayerPostTime');
    if(morningTime)morningTime.value=localStorage.getItem('wazkr_morning_post_time')||'08:00';
    if(prayerTime)prayerTime.value=localStorage.getItem('wazkr_prayer_post_time')||'08:00';
    if(localStorage.getItem('wazkr_morning_post_enabled')==='1')syncMorningPostConfig();
    if(localStorage.getItem('wazkr_prayer_post_enabled')==='1')syncPrayerPostConfig();
  }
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
      if($('wzPrayerSource'))$('wzPrayerSource').style.display='none';
    }catch(error){
      if(home)home.innerHTML='<p class="notice">تعذر تحميل قاعدة المواقيت الآن. تحقق من اتصال الإنترنت ثم أعد فتح التطبيق.</p>';
      if($('wzPrayerList'))$('wzPrayerList').textContent='لم يتم تحميل بيانات المواقيت بعد.';
      if($('wzPrayerSource'))$('wzPrayerSource').style.display='none';
    }
  }
  function refresh(){const d=libyaDate();updateDate(d);if(prayerData&&selectedCity){const day=getDay(selectedCity,d);if(day)renderTimes(day,d)}}
  document.addEventListener('visibilitychange',()=>{if(!document.hidden)refresh()});
  window.addEventListener('focus',refresh);
  load().then(()=>{refresh();restoreDailyPostControls();setInterval(refresh,60000)}).catch(()=>{});
})();