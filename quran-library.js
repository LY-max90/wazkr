(() => {
"use strict";
const tab=document.getElementById("wzTafsirTab");
if(!tab)return;
const box=document.createElement("div");
box.id="wzQuranLibrary";
box.innerHTML=`
<h2>المصحف والتلاوات الليبية</h2>
<div class="card">
 <h3>مصحف الأوقاف الليبية — رواية قالون عن نافع</h3>
 <p class="muted">النص القرآني بالرسم المعتمد في مصحف الأوقاف الليبية. اختر السورة لعرض آياتها.</p>
 <label for="wzQalunSurah">اختر السورة</label>
 <select id="wzQalunSurah"></select>
 <button class="primary" id="wzLoadQalun">عرض السورة</button>
 <div id="wzQalunText" class="wz-qalun-text" aria-live="polite"><p class="muted">اختر سورة ثم اضغط «عرض السورة».</p></div>
 <p class="source">مصدر النص: الموسوعة القرآنية — مصحف الأوقاف الليبية (قالون)، رقم المصحف 12.</p>
</div>
<div class="card">
 <h3>ختمة الشيخ محمد عبد السلام أبو سنينة</h3>
 <p class="muted">ختمة كاملة برواية قالون عن نافع. مشغل مباشر داخل وَذَكِّرْ، مثل الشكل السابق.</p>
 <div style="width:100%;overflow:hidden;border-radius:12px;background:#f7f7f4">
  <iframe title="ختمة محمد أبو سنينة برواية قالون عن نافع" src="https://www.tvquran.com/ar/recitation/294/collection_embeddable" style="width:100%;height:680px;border:0" loading="lazy" allow="autoplay"></iframe>
 </div>
</div>
<div class="card">
 <h3>ختمات قرّاء ليبيين أخرى — رواية قالون</h3>
 <p class="muted">اختر القارئ من البطاقات التالية لفتح ختمته الكاملة.</p>
 <div id="wzLibyanReciters"></div>
</div>`;
tab.appendChild(box);
const names=["الفاتحة","البقرة","آل عمران","النساء","المائدة","الأنعام","الأعراف","الأنفال","التوبة","يونس","هود","يوسف","الرعد","إبراهيم","الحجر","النحل","الإسراء","الكهف","مريم","طه","الأنبياء","الحج","المؤمنون","النور","الفرقان","الشعراء","النمل","القصص","العنكبوت","الروم","لقمان","السجدة","الأحزاب","سبأ","فاطر","يس","الصافات","ص","الزمر","غافر","فصلت","الشورى","الزخرف","الدخان","الجاثية","الأحقاف","محمد","الفتح","الحجرات","ق","الذاريات","الطور","النجم","القمر","الرحمن","الواقعة","الحديد","المجادلة","الحشر","الممتحنة","الصف","الجمعة","المنافقون","التغابن","الطلاق","التحريم","الملك","القلم","الحاقة","المعارج","نوح","الجن","المزمل","المدثر","القيامة","الإنسان","المرسلات","النبأ","النازعات","عبس","التكوير","الانفطار","المطففين","الانشقاق","البروج","الطارق","الأعلى","الغاشية","الفجر","البلد","الشمس","الليل","الضحى","الشرح","التين","العلق","القدر","البينة","الزلزلة","العاديات","القارعة","التكاثر","العصر","الهمزة","الفيل","قريش","الماعون","الكوثر","الكافرون","النصر","المسد","الإخلاص","الفلق","الناس"];
const select=document.getElementById("wzQalunSurah");
names.forEach((n,i)=>select.add(new Option((i+1)+" — سورة "+n,String(i+1))));
const output=document.getElementById("wzQalunText"),button=document.getElementById("wzLoadQalun");
let request=0;
function safe(v){return String(v??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));}
button.addEventListener("click",async()=>{
 const id=Number(select.value),token=++request;
 button.disabled=true;button.textContent="جارٍ تحميل السورة...";
 output.innerHTML="<p class='muted'>جارٍ تحميل الآيات...</p>";
 try{
  const response=await fetch("https://api.quranpedia.net/v1/mushafs/12/"+id);
  if(!response.ok)throw new Error("HTTP "+response.status);
  const json=await response.json(),payload=json.data??json;
  const ayahs=Array.isArray(payload)?payload:(payload.ayahs||json.ayahs||[]);
  if(!Array.isArray(ayahs)||!ayahs.length)throw new Error("No ayahs");
  if(token!==request)return;
  output.innerHTML=ayahs.map((v,i)=>{
   const t=v.text??v.content??v.ayah_text??v.uthmani??"";
   const n=v.number_in_surah??v.ayah_number??v.number??(i+1);
   return "<span class='wz-qalun-ayah'>"+safe(t)+" <small>﴿"+safe(n)+"﴾</small></span>";
  }).join(" ");
 }catch(e){
  if(token===request)output.innerHTML="<p class='notice'>تعذر تحميل السورة الآن. تحقق من الاتصال ثم أعد المحاولة.</p>";
 }finally{if(token===request){button.disabled=false;button.textContent="عرض السورة";}}
});
const reciters=[
 ["الشيخ محمد عبد السلام أبو سنينة","ختمة كاملة برواية قالون — 60 مقطعًا","https://qrl.ly/reciters/mp3quran_274_274"],
 ["الشيخ أحمد عبدالله القليب","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/ahmed_alqulaib"],
 ["الشيخ أحمد الهادي العالم","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/ahmed_hussein_alalam"],
 ["الشيخ طارق عبدالغني دعوب","ختمة كاملة برواية قالون — 60 حزبًا","https://qrl.ly/reciters/mp3quran_212_212"],
 ["الشيخ أحمد صالح رجب","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/ahmed_saleh_rajab"],
 ["الشيخ محمد خليل الزروق","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/mohamed_khalil_alzarouq"],
 ["الشيخ محمد الحضيري","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/mohamed_alhudairi"],
 ["الشيخ علي اليونسي","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/ali_alyounse"],
 ["الشيخ أحمد القريو","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/ahmed_algriw"],
 ["الشيخ عبدالحميد القريو","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/abdulhamid_algriw"],
 ["الشيخ محمد صالح كتي","المصحف كاملًا — 114 سورة","https://qrl.ly/reciters/mohamed_saleh_kitti"],
 ["الشيخ محمد الأمين قنيوة","ختمة كاملة — 114 سورة، من منظمة الزيتونة","https://zaitoonaquran.org.ly/reciter/الشيخ-محمد-الأمين-قنيوة"],
 ["الشيخ يوسف الفنّادي","ختمة كاملة برواية قالون — 114 سورة","https://yousefalfenadi.com.ly/"]
];
document.getElementById("wzLibyanReciters").innerHTML=reciters.map(r=>"<div class='wz-reciter'><div><b>"+safe(r[0])+"</b><small>"+safe(r[1])+"</small></div><a href='"+safe(r[2])+"' target='_blank' rel='noopener noreferrer'>استمع للختمة</a></div>").join("");
const style=document.createElement("style");
style.textContent="#wzQuranLibrary{margin-top:18px}.wz-qalun-text{margin-top:14px;padding:16px 12px;background:#fbfaf5;border:1px solid var(--line);border-radius:12px;font-size:20px;line-height:2.25;text-align:justify;white-space:normal}.wz-qalun-ayah{display:inline}.wz-qalun-ayah small{display:inline-block;color:var(--green);font-size:12px;margin:0 2px}.wz-reciter{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:12px 0;border-bottom:1px solid var(--line)}.wz-reciter:last-child{border:0}.wz-reciter b,.wz-reciter small{display:block}.wz-reciter small{font-size:11px;color:var(--muted);margin-top:4px}.wz-reciter a{flex-shrink:0;background:var(--green);color:white;text-decoration:none;border-radius:10px;padding:9px 11px;font-size:12px;font-weight:700}";
document.head.appendChild(style);
})();