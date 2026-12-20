(() => {
"use strict";
if (document.getElementById("wazkrFeatureHub")) return;
const main=document.querySelector("main"),home=document.getElementById("home"),tools=document.getElementById("tools"),library=document.getElementById("library");
if(!main||!home||!tools||!library)return;
const style=document.createElement("style");
style.textContent=".wz-home-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin:12px 0}.wz-home-tile{border:1px solid var(--line);background:#fff;border-radius:16px;padding:15px 12px;text-align:right;color:var(--green);min-height:94px}.wz-home-tile .wz-icon{font-size:25px;display:block;margin-bottom:6px}.wz-home-tile strong{display:block;font-size:14px}.wz-home-tile small{display:block;color:var(--muted);font-size:11px;margin-top:4px}.wz-counter{font-size:42px;font-weight:800;color:var(--green);text-align:center;padding:15px}.wz-task{display:flex;gap:9px;align-items:flex-start;padding:10px 0;border-bottom:1px solid var(--line)}.wz-task.done .wz-task-title{text-decoration:line-through;color:var(--muted)}.wz-task-title{font-weight:700;flex:1;overflow-wrap:anywhere}.wz-task-meta{font-size:11px;color:var(--muted);margin-top:3px}.wz-tafsir-links{display:grid;grid-template-columns:1fr 1fr;gap:8px}.wz-kahf-note{font-size:12px;line-height:1.9;color:var(--muted);background:#f7f5ed;border-radius:12px;padding:12px}.wz-kahf-text{font-family:'Noto Naskh Arabic','Noto Naskh','Amiri',serif;font-weight:400;text-align:justify;line-height:2.5;padding:14px 4px;direction:rtl}.wz-quran-ayah{font-size:1em;color:#183f32}.wz-ayah-marker{font-size:.65em;color:#b28b3e;white-space:nowrap}.wz-tafsir-result{font-family:'Noto Naskh Arabic','Noto Naskh','Amiri',serif;font-weight:400;font-size:19px;white-space:pre-wrap;overflow-wrap:anywhere;line-height:2.15;margin-top:14px;padding:14px;background:#f7f5ed;border-radius:12px;color:#273c32;direction:rtl;text-align:justify}";
document.head.appendChild(style);
const kahf=document.createElement("section");kahf.id="kahf";kahf.className="hidden";
kahf.innerHTML="<h2>سورة الكهف</h2><div class='card'><span class='tag'>مصحف الأوقاف الليبية · رواية قالون عن نافع</span><p class='muted'>النص القرآني مضبوط من مصحف قالون، ويُعرض هنا داخل التطبيق. يلزم اتصال أول مرة لجلب النص من الموسوعة القرآنية.</p><div class='row between'><button class='secondary' id='wzKahfSmaller'>تصغير الخط</button><button class='secondary' id='wzKahfLarger'>تكبير الخط</button></div><div id='wzKahfText' class='wz-kahf-text'><p class='muted'>جارٍ تحميل سورة الكهف برواية قالون...</p></div><p class='mini'>مصدر النص: الموسوعة القرآنية Quranpedia، مصحف الأوقاف الليبية (قالون).</p></div>";
main.insertBefore(kahf,document.querySelector("footer"));
let kahfLoaded=false,kahfFont=25;
function renderKahfAyahs(ayahs){const box=document.getElementById("wzKahfText");box.innerHTML=ayahs.map(v=>"<span class='wz-quran-ayah'>"+safe(v.text||"")+"</span><span class='wz-ayah-marker'> ۞"+safe(v.number||v.ayah||"")+" </span>").join(" ");box.style.fontSize=kahfFont+"px"}
window.loadKahf=async function(){
if(kahfLoaded)return;
const box=document.getElementById("wzKahfText");
try{const cached=localStorage.getItem("wazkr_kahf_qalun");if(cached){const saved=JSON.parse(cached);if(Array.isArray(saved)&&saved.length){renderKahfAyahs(saved);kahfLoaded=true;return}}}catch(e){}
box.innerHTML="<p class='muted'>جارٍ تحميل النص القرآني...</p>";
try{
const r=await fetch("https://api.quranpedia.net/v1/mushafs/12/18");
if(!r.ok)throw Error("HTTP "+r.status);
const j=await r.json(),payload=j.data??j,arr=Array.isArray(payload)?payload:(payload.ayahs||j.ayahs||[]);
if(!Array.isArray(arr)||!arr.length)throw Error("empty");
localStorage.setItem("wazkr_kahf_qalun",JSON.stringify(arr));
renderKahfAyahs(arr);kahfLoaded=true;
}catch(e){box.innerHTML="<p class='notice'>تعذر تحميل النص الآن. تحقق من اتصال الإنترنت ثم افتح سورة الكهف مرة أخرى.</p><button class='primary' onclick='loadKahf()'>إعادة المحاولة</button>"}
};
document.getElementById("wzKahfSmaller").onclick=()=>{kahfFont=Math.max(18,kahfFont-2);document.getElementById("wzKahfText").style.fontSize=kahfFont+"px"};
document.getElementById("wzKahfLarger").onclick=()=>{kahfFont=Math.min(38,kahfFont+2);document.getElementById("wzKahfText").style.fontSize=kahfFont+"px"};
const hub=document.createElement("div");hub.id="wazkrFeatureHub";hub.innerHTML="<h2>الوصول السريع</h2><div class='wz-home-grid'><button class='wz-home-tile' onclick=\"showTab('tools')\"><span class='wz-icon'>✦</span><strong>الأدوات</strong><small>المسبحة الإلكترونية والمكتبة</small></button><button class='wz-home-tile' onclick=\"showTab('kahf')\"><span class='wz-icon'>۞</span><strong>سورة الكهف</strong><small>كاملة برواية قالون</small></button><button class='wz-home-tile' onclick=\"showTab('library')\"><span class='wz-icon'>▤</span><strong>المكتبة</strong><small>الأذكار والمواعظ والتفسير</small></button><button class='wz-home-tile' onclick=\"showTab('wzRuqya')\"><span class='wz-icon'>☪</span><strong>الرقية الشرعية</strong><small>الآيات والأدعية المأثورة</small></button></div>";
const daily=document.getElementById("dailyCard");if(daily)daily.parentNode.insertBefore(hub,daily);else home.appendChild(hub);
const surahNames=["الفاتحة","البقرة","آل عمران","النساء","المائدة","الأنعام","الأعراف","الأنفال","التوبة","يونس","هود","يوسف","الرعد","إبراهيم","الحجر","النحل","الإسراء","الكهف","مريم","طه","الأنبياء","الحج","المؤمنون","النور","الفرقان","الشعراء","النمل","القصص","العنكبوت","الروم","لقمان","السجدة","الأحزاب","سبأ","فاطر","يس","الصافات","ص","الزمر","غافر","فصلت","الشورى","الزخرف","الدخان","الجاثية","الأحقاف","محمد","الفتح","الحجرات","ق","الذاريات","الطور","النجم","القمر","الرحمن","الواقعة","الحديد","المجادلة","الحشر","الممتحنة","الصف","الجمعة","المنافقون","التغابن","الطلاق","التحريم","الملك","القلم","الحاقة","المعارج","نوح","الجن","المزمل","المدثر","القيامة","الإنسان","المرسلات","النبأ","النازعات","عبس","التكوير","الانفطار","المطففين","الانشقاق","البروج","الطارق","الأعلى","الغاشية","الفجر","البلد","الشمس","الليل","الضحى","الشرح","التين","العلق","القدر","البينة","الزلزلة","العاديات","القارعة","التكاثر","العصر","الهمزة","الفيل","قريش","الماعون","الكوثر","الكافرون","النصر","المسد","الإخلاص","الفلق","الناس"];
const tafsir=document.createElement("div");tafsir.className="card";tafsir.innerHTML="<h3>علوم القرآن</h3><p class='muted'>اختر السورة ثم الآية، وبعدها حدد ما تريد معرفته عنها.</p><label for='wzTafsirSurah'>السورة</label><select id='wzTafsirSurah'>"+surahNames.map((n,i)=>"<option value='"+(i+1)+"' "+(i===17?"selected":"")+">سورة "+n+"</option>").join("")+"</select><label for='wzTafsirAyah'>الآية</label><select id='wzTafsirAyah'><option value='1'>جارٍ تحميل آيات السورة...</option></select><label for='wzQuranInfoType'>نوع المعلومات</label><select id='wzQuranInfoType'><option value='tafsir'>التفسير</option><option value='asbab'>سبب النزول</option><option value='tadabbur'>التدبر والفوائد</option><option value='virtues'>فضائل السورة أو الآية</option></select><div id='wzTafsirBookWrap'><label for='wzTafsirBook'>كتاب التفسير</label><select id='wzTafsirBook'><option value='2012'>التفسير الميسر</option><option value='3'>تفسير السعدي</option><option value='272'>تفسير الجلالين</option></select></div><button class='primary' id='wzShowTafsir'>عرض</button><div id='wzTafsirResult' class='wz-tafsir-result muted'>اختر السورة والآية ونوع المعلومات ثم اضغط «عرض».</div><p class='mini'>تُعرض أسباب النزول والفضائل عند ثبوت الرواية، ولا يُنسب سبب نزول أو فضل مخصوص دون مصدر.</p>";
if(daily)daily.after(tafsir);else home.appendChild(tafsir);
function cleanTafsir(raw){
let value=String(raw??"").replace(/\\\\*/g," ").replace(/\\\*/g," ");
for(let i=0;i<3;i++){
const doc=new DOMParser().parseFromString(value,"text/html");
doc.querySelectorAll("script,style,iframe,svg").forEach(x=>x.remove());
const decoded=doc.body.textContent||"";
if(decoded===value)break;
value=decoded;
}
value=value.replace(/<[^>]*>/g," ").replace(/&nbsp;|&#160;/gi," ").replace(/\\s+/g," ").trim();
return value;
}
let tafsirAyahRequest=0;
window.populateWazkrTafsirAyahs=async function(){
const request=++tafsirAyahRequest,s=Number(document.getElementById("wzTafsirSurah").value||18),select=document.getElementById("wzTafsirAyah"),out=document.getElementById("wzTafsirResult");
select.innerHTML="<option value='1'>جارٍ تحميل آيات السورة...</option>";
try{
const r=await fetch("https://api.quranpedia.net/v1/mushafs/12/"+s);
if(!r.ok)throw Error("HTTP "+r.status);
const j=await r.json(),payload=j.data??j,ayahs=Array.isArray(payload)?payload:(payload.ayahs||j.ayahs||[]);
if(!Array.isArray(ayahs)||!ayahs.length)throw Error("empty");
if(request!==tafsirAyahRequest)return;
select.innerHTML=ayahs.map((v,i)=>{
const n=i+1,raw=cleanTafsir(v.text??v.content??v.ayah_text??"");
const preview=raw.length>85?raw.slice(0,85)+"…":raw;
return "<option value='"+n+"'>"+n+" — "+(preview||"الآية "+n)+"</option>";
}).join("");
select.value="1";
}catch(e){
if(request!==tafsirAyahRequest)return;
select.innerHTML="<option value='1'>تعذر تحميل قائمة الآيات — تحقق من الاتصال</option>";
out.textContent="تعذر تحميل آيات السورة. تحقق من الاتصال ثم اختر السورة مرة أخرى.";
}
};
document.getElementById("wzTafsirSurah").addEventListener("change",()=>window.populateWazkrTafsirAyahs());
window.populateWazkrTafsirAyahs();
const wzQuranNotes=[
{type:"asbab",s:24,from:11,to:20,title:"حادثة الإفك",text:"نزلت هذه الآيات في شأن الإفك، وفيها تبرئة أم المؤمنين عائشة رضي الله عنها، وتعليم المؤمنين أدب التثبت وحفظ الأعراض وعدم تلقي الشائعات.",source:"حديث الإفك في صحيح البخاري وصحيح مسلم. سبب النزول متعلق بمقطع الآيات (11–20) لا بآية واحدة منفردة."},
{type:"asbab",s:2,from:158,to:158,title:"الصفا والمروة",text:"ورد عن عائشة رضي الله عنها بيان أن الآية نزلت في سياق ما كان يقع في الجاهلية من الحرج في السعي بين الصفا والمروة، فبيّنت الآية أن السعي من شعائر الله.",source:"صحيح البخاري وصحيح مسلم، حديث عروة عن عائشة في الصفا والمروة."},
{type:"asbab",s:58,from:1,to:1,title:"شكوى خولة بنت ثعلبة",text:"ورد في السنة خبر خولة بنت ثعلبة رضي الله عنها حين شكت إلى النبي ﷺ ما قاله زوجها في الظهار، فأنزل الله صدر سورة المجادلة.",source:"خبر خولة في السنن والمسانيد؛ يُعرض سبب النزول هنا إجمالًا، وتُراجع ألفاظ الروايات وأسانيدها عند التفصيل."},
{type:"tadabbur",s:59,from:18,to:18,title:"محاسبة النفس",text:"﴿وَلْتَنْظُرْ نَفْسٌ مَا قَدَّمَتْ لِغَدٍ﴾. تدعو الآية إلى مراجعة الأعمال والاستعداد للقاء الله.",source:"وقفة تدبرية مستفادة من معنى الآية، وليست تفسيرًا مستقلًا عن كتب التفسير.",reflection:"ما العمل الذي أقدمه لآخرتي اليوم؟ تطبيق: خصص دقائق في نهاية يومك لمراجعة عملك وتصحيح ما تستطيع."},
{type:"tadabbur",s:94,from:5,to:6,title:"الأمل مع العسر",text:"﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾. تفتح الآيتان باب الرجاء وحسن الظن بالله مع الأخذ بالأسباب.",source:"وقفة تدبرية مستفادة من معنى الآيتين.",reflection:"ما باب اليسر الذي قد أغفل عنه؟ تطبيق: خذ بالأسباب، واستعن بالله، ولا تستسلم لليأس."},
{type:"tadabbur",s:2,from:286,to:286,title:"رحمة الله ووسع التكليف",text:"﴿لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا﴾. تذكّر الآية بعدل الله ورحمته، وتدعو إلى أداء الواجب بحسب الاستطاعة.",source:"وقفة تدبرية مستفادة من معنى الآية.",reflection:"هل أحمّل نفسي أو غيري ما لا يطيق؟ تطبيق: رتّب واجباتك، واستعن بالله، ولا تترك ما تقدر عليه."},
{type:"tadabbur",s:99,from:7,to:8,title:"لا يضيع العمل",text:"تلفت الآيتان إلى دقة الحساب، وأن الخير والشر مهما صغر لا يضيع عند الله.",source:"وقفة تدبرية مستفادة من معنى الآيتين.",reflection:"ما العمل الصغير الذي أستهين به؟ تطبيق: داوم على خير يسير واحذر ظلم الناس ولو بكلمة."},
{type:"virtues",s:1,from:1,to:7,title:"فضل سورة الفاتحة",text:"سورة الفاتحة أعظم سورة في القرآن، وثبتت الرقية بها في السنة.",source:"صحيح البخاري (4474) في فضل أعظم سورة، وصحيح البخاري (5736) في الرقية بالفاتحة."},
{type:"virtues",s:2,from:255,to:255,title:"فضل آية الكرسي",text:"ثبت أن من قرأ آية الكرسي عند النوم لا يزال عليه من الله حافظ، ولا يقربه شيطان حتى يصبح.",source:"صحيح البخاري (2311)، حديث أبي هريرة في قصة الشيطان."},
{type:"virtues",s:2,from:285,to:286,title:"فضل آخر آيتين من البقرة",text:"من قرأ الآيتين من آخر سورة البقرة في ليلة كفتاه.",source:"صحيح البخاري (5009)، وصحيح مسلم (807)."},
{type:"virtues",s:112,from:1,to:4,title:"فضل سورة الإخلاص",text:"ثبت أن سورة الإخلاص تعدل ثلث القرآن في الفضل.",source:"صحيح البخاري (5013)، وصحيح مسلم (811)."}
];
function renderQuranInfo(type,s,a,out){
const match=wzQuranNotes.find(x=>x.type===type&&x.s===s&&a>=x.from&&a<=x.to);
if(!match){
const label=type==="asbab"?"سبب النزول":type==="tadabbur"?"التدبر والفوائد":"فضائل السورة أو الآية";
out.classList.remove("muted");
out.textContent="لا تتوفر لدينا حاليًا مادة موثقة ومخصصة لهذه الآية في باب "+label+". لن نضع سبب نزول أو فضلًا غير ثابت. يمكنك اختيار آية أخرى.";
return;
}
out.classList.remove("muted");
out.textContent=match.title+"\n\n"+match.text+"\n\n"+(match.reflection?match.reflection+"\n\n":"")+"المصدر: "+match.source;
}
window.loadWazkrTafsir=async function(){
const s=Math.max(1,Math.min(114,Number(document.getElementById("wzTafsirSurah").value||18))),a=Math.max(1,Number(document.getElementById("wzTafsirAyah").value||1)),type=document.getElementById("wzQuranInfoType").value,out=document.getElementById("wzTafsirResult");
if(type!=="tafsir"){out.textContent="جارٍ البحث في المواد الموثقة...";renderQuranInfo(type,s,a,out);return}
const book=document.getElementById("wzTafsirBook").value;
out.textContent="جارٍ جلب التفسير...";
try{
let hafsAyah=a;
const m=await fetch("https://api.quranpedia.net/v1/mushafs/12/"+s+"/"+a);
if(m.ok){const mj=await m.json(),mv=mj.data||mj,nums=mv.number_in_hafs||mv.numberInHafs;if(Array.isArray(nums)&&nums.length)hafsAyah=nums[0]}
const r=await fetch("https://api.quranpedia.net/v1/ayah/"+s+"/"+hafsAyah+"/book/"+book);
if(!r.ok)throw Error("HTTP "+r.status);
const j=await r.json(),contents=j.content||j.data?.content||[];
const text=contents.map(x=>cleanTafsir(typeof x==="string"?x:(x.text??x.content??""))).filter(Boolean).join("\n\n");
if(!text)throw Error("empty");
out.classList.remove("muted");out.textContent="سورة "+surahNames[s-1]+" · الآية "+a+"\n\n"+text;
}catch(e){out.textContent="تعذر جلب التفسير الآن. تحقق من الاتصال أو جرّب آية أخرى."}
};
document.getElementById("wzQuranInfoType").addEventListener("change",()=>{
document.getElementById("wzTafsirBookWrap").style.display=document.getElementById("wzQuranInfoType").value==="tafsir"?"":"none";
document.getElementById("wzTafsirResult").textContent="اختر السورة والآية ثم اضغط «عرض».";
});
document.getElementById("wzShowTafsir").onclick=()=>window.loadWazkrTafsir();
const additions=[
{cat:"أذكار يومية",text:"سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",source:"صحيح البخاري وصحيح مسلم",kind:"ذكر"},
{cat:"أذكار يومية",text:"سُبْحَانَ اللَّهِ الْعَظِيمِ وَبِحَمْدِهِ.",source:"صحيح مسلم، حديث 2731",kind:"ذكر"},
{cat:"أذكار يومية",text:"لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.",source:"صحيح البخاري وصحيح مسلم؛ كنز من كنوز الجنة",kind:"ذكر"},
{cat:"أذكار يومية",text:"سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ.",source:"صحيح مسلم؛ أحب الكلام إلى الله",kind:"ذكر"},
{cat:"أذكار يومية",text:"اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.",source:"سنن أبي داود والنسائي؛ وصية النبي ﷺ لمعاذ",kind:"دعاء"},
{cat:"أذكار النوم",text:"بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",source:"صحيح البخاري، حديث 6324",kind:"ذكر"},
{cat:"أذكار النوم",text:"اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ.",source:"صحيح البخاري وصحيح مسلم؛ من أذكار النوم",kind:"دعاء"},
{cat:"أذكار الاستيقاظ",text:"الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",source:"صحيح البخاري، حديث 6312",kind:"ذكر"},
{cat:"أذكار الكرب",text:"لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",source:"سورة الأنبياء، الآية 87",kind:"دعاء"},
{cat:"أدعية نبوية",text:"اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى.",source:"صحيح مسلم، حديث 2721",kind:"دعاء"},
{cat:"أدعية نبوية",text:"يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ.",source:"سنن الترمذي؛ حسن صحيح",kind:"دعاء"},
{cat:"أدعية نبوية",text:"اللَّهُمَّ اغْفِرْ لِي وَارْحَمْنِي وَاهْدِنِي وَعَافِنِي وَارْزُقْنِي.",source:"صحيح مسلم، حديث 2697",kind:"دعاء"},
{cat:"أذكار بعد الصلاة",text:"اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",source:"صحيح البخاري، حديث 844؛ صحيح مسلم، حديث 593",kind:"ذكر"},
{cat:"أذكار بعد الصلاة",text:"أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ.",source:"صحيح مسلم، حديث 591",kind:"ذكر"},
{cat:"أذكار المسجد",text:"اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ.",source:"صحيح مسلم، حديث 713؛ عند دخول المسجد",kind:"دعاء"},
{cat:"أذكار المسجد",text:"اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ.",source:"صحيح مسلم، حديث 713؛ عند الخروج من المسجد",kind:"دعاء"},
{cat:"مواعظ",text:"لا تؤجل التوبة؛ فالعمر يمضي، والفرصة التي بين يديك نعمة لا تدري متى تُطوى.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"اجعل لك خبيئة من عمل صالح لا يعلمها إلا الله؛ فالقلوب تصلح حين تصدق مع خالقها.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"قد تتأخر أمنية، لكن لا يتأخر عن الله علمه بحاجتك؛ فخذ بالأسباب وأحسن الظن به.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تجعل انشغالك بالناس ينسيك إصلاح نفسك؛ فكل إنسان مسؤول عن عمله.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"الصلاة ليست عبئاً على يومك؛ إنها الموعد الذي تستريح فيه روحك من ضجيج الدنيا.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"إذا أخطأت فارجع، وإذا ضعفت فاستعن بالله، وإذا وقعت فلا تيأس من رحمته.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"الكلمة الطيبة قد تجبر قلباً لا تعرف ما مرّ به؛ فلا تبخل بها.",source:"صياغة تحريرية مستفادة من معنى حديث الكلمة الطيبة",kind:"موعظة"},
{cat:"مواعظ",text:"بر الوالدين باب عظيم من أبواب الخير؛ لا تنتظر مناسبة لتسأل عنهما وتدخل السرور عليهما.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تقارن رزقك برزق غيرك؛ انظر إلى ما أنعم الله به عليك، واسأله من فضله.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"من علامات صدق المحبة أن يظهر أثرها في الطاعة وحسن الخلق، لا في الكلام وحده.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"حين يضيق صدرك، افتح المصحف قبل أن تفتح أبواب الشكوى لكل أحد.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تحتقر عملاً صالحاً صغيراً؛ فقد يكون سبباً في خير عظيم لا تراه الآن.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"سامح ما استطعت، وابتعد عما يؤذيك، ولا تحمل قلبك ما لا يطيق من الضغائن.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"اجعل لسانك رطباً بذكر الله، ولا تجعل ساعات يومك تمضي كلها في حديث لا ينفع.",source:"صياغة تحريرية تذكّر بمعنى حديث الذكر",kind:"موعظة"},
{cat:"مواعظ",text:"ليس الغنى بكثرة ما تملك، بل بقلب يعرف القناعة ويشكر المنعم.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"إذا رأيت من أخيك تقصيراً، فانصحه برفق، وتذكر أنك تحتاج إلى النصيحة كما يحتاج إليها.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تجعل هاتفك يأخذ من وقت القرآن أكثر مما تعطيه أنت لنفسك.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"الاستقامة ليست ألا تخطئ أبداً؛ بل أن تجاهد نفسك وتعود إلى الطريق كلما زللت.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"أحسن إلى الناس دون انتظار مقابل؛ فالله يرى المعروف وإن نسيه صاحبه.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تستهِن بدعوة صادقة في جوف الليل؛ فاللجوء إلى الله قوة لا ضعف.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"قبل أن تنام، راجع يومك: حقاً أديته، أو خطأ تستغفر منه، أو نعمة تستحق الشكر.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"من أراد بركة وقته فليحفظ فرائضه، ويترك ما لا يعنيه، ويستعن بالله على يومه.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تفرح بزلة أحد؛ فالثبات نعمة نسأل الله أن يديمها علينا.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"اجعل القرآن صاحباً لك في الرخاء، تجده نوراً وهداية حين تشتد بك الأيام.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"الصدقة لا تنقص المال؛ فابحث كل يوم عن محتاج، ولو كان عطاؤك قليلاً.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"إذا فتح الله لك باب خير، فلا تغلقه بالتسويف؛ ابدأ اليوم ولو بخطوة صغيرة.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"احفظ وقتك؛ فالأيام صفحات من عمرك، وما مضى منها لا يعود.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تجعل طلب الرزق يشغلك عن رازقك؛ خذ بالأسباب وأقم الصلاة وتوكل على الله.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"القلوب تتغير، فاسأل الله الثبات، ولا تغتر بما عندك من طاعة اليوم.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"من أراد إصلاح بيته فليبدأ بنفسه: رحمةً، وصدقاً، وعدلاً، وحسن عشرة.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تنشر كل ما يصلك؛ تثبّت من الآية والحديث والخبر قبل أن تكون سبباً في نشر الخطأ.",source:"موعظة تحريرية؛ تذكير بوجوب التثبت",kind:"موعظة"},
{cat:"مواعظ",text:"قد يكون أعظم إنجاز في يومك صلاة في وقتها، أو كف أذى، أو قلباً سامحته.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تنتظر أن تصبح مثالياً لتبدأ الطاعة؛ ابدأ بما تستطيع، واستعن بالله على الزيادة.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"من حفظ سر أخيه وصان عرضه فقد حفظ حقاً عظيماً من حقوق الأخوة.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"اجعل بينك وبين الغضب مهلة؛ فكم من كلمة قيلت في لحظة وأفسدت مودة سنين.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"لا تزن الناس بمظاهرهم؛ فالقلوب والأعمال وما تخفي الصدور لا يعلمها إلا الله.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"مواعظ",text:"كلما زادت نعم الله عليك، فزد شكراً وتواضعاً وإحساناً إلى خلقه.",source:"موعظة تحريرية؛ ليست حديثاً ولا أثراً",kind:"موعظة"},
{cat:"أذكار الصباح والمساء",text:"اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي، فَاغْفِرْ لِي؛ فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",source:"صحيح البخاري، حديث 6306؛ سيد الاستغفار",kind:"ذكر"},
{cat:"أذكار الصباح والمساء",text:"بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ، وَهُوَ السَّمِيعُ الْعَلِيمُ.",source:"سنن أبي داود والترمذي؛ حديث عثمان بن عفان، وحسنه أهل العلم",kind:"ذكر"},
{cat:"أذكار الصباح والمساء",text:"رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.",source:"سنن أبي داود والترمذي؛ حديث ثوبان",kind:"ذكر"},
{cat:"أذكار الكرب",text:"لَا إِلَهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ السَّمَوَاتِ وَرَبُّ الْأَرْضِ وَرَبُّ الْعَرْشِ الْكَرِيمِ.",source:"صحيح البخاري، حديث 6346؛ صحيح مسلم، حديث 2730",kind:"دعاء"},
{cat:"أذكار الكرب",text:"اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ.",source:"صحيح البخاري، حديث 6369",kind:"دعاء"},
{cat:"أذكار المطر",text:"اللَّهُمَّ صَيِّبًا نَافِعًا.",source:"صحيح البخاري، حديث 1032؛ عند نزول المطر",kind:"دعاء"},
{cat:"أذكار المطر",text:"مُطِرْنَا بِفَضْلِ اللَّهِ وَرَحْمَتِهِ.",source:"صحيح البخاري، حديث 846؛ يقال بعد نزول المطر",kind:"ذكر"},
{cat:"أذكار الإفطار",text:"ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ.",source:"سنن أبي داود، حديث 2357؛ حسنه أهل العلم",kind:"دعاء"},
{cat:"أدعية للمريض",text:"أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ.",source:"سنن أبي داود، حديث 3106؛ يقال سبع مرات",kind:"دعاء"},
{cat:"أدعية نبوية",text:"اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ.",source:"سنن الترمذي، حديث 3563؛ حسنه أهل العلم",kind:"دعاء"},
{cat:"أدعية نبوية",text:"اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ، دِقَّهُ وَجِلَّهُ، وَأَوَّلَهُ وَآخِرَهُ، وَعَلَانِيَتَهُ وَسِرَّهُ.",source:"صحيح مسلم، حديث 483",kind:"دعاء"},
{cat:"أذكار المجالس",text:"سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ.",source:"سنن أبي داود والترمذي؛ كفارة المجلس",kind:"ذكر"},
{cat:"أدعية قرآنية",text:"رَبَّنَا أَفْرِغْ عَلَيْنَا صَبْرًا وَثَبِّتْ أَقْدَامَنَا وَانْصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ.",source:"سورة البقرة، الآية 250",kind:"دعاء قرآني"},
{cat:"أدعية قرآنية",text:"رَبِّ إِنِّي لِمَا أَنْزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ.",source:"سورة القصص، الآية 24",kind:"دعاء قرآني"},
{cat:"أدعية قرآنية",text:"رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ.",source:"سورة البقرة، الآية 127",kind:"دعاء قرآني"},
{cat:"أدعية قرآنية",text:"رَبَّنَا لَا تُؤَاخِذْنَا إِنْ نَسِينَا أَوْ أَخْطَأْنَا.",source:"سورة البقرة، الآية 286",kind:"دعاء قرآني"},
{cat:"أدعية قرآنية",text:"رَبَّنَا اغْفِرْ لَنَا وَلِإِخْوَانِنَا الَّذِينَ سَبَقُونَا بِالْإِيمَانِ وَلَا تَجْعَلْ فِي قُلُوبِنَا غِلًّا لِلَّذِينَ آمَنُوا رَبَّنَا إِنَّكَ رَءُوفٌ رَحِيمٌ.",source:"سورة الحشر، الآية 10",kind:"دعاء قرآني"},
{cat:"أدعية قرآنية",text:"رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ.",source:"سورة آل عمران، الآية 8",kind:"دعاء قرآني"}
];
if(typeof seed!=="undefined"&&Array.isArray(seed)){additions.forEach(x=>{if(!seed.some(y=>y.text===x.text))seed.push(x)});const f=document.getElementById("filter");if(f)[...new Set(additions.map(x=>x.cat))].forEach(cat=>{if(![...f.options].some(o=>o.value===cat))f.add(new Option(cat,cat))});if(typeof updateCounts==="function")updateCounts();if(typeof renderLibrary==="function")renderLibrary();const scheduleType=document.getElementById("scheduleType");if(scheduleType&&![...scheduleType.options].some(o=>o.value==="مواعظ"))scheduleType.add(new Option("مواعظ","مواعظ"));const mawaiz=additions.filter(x=>x.cat==="مواعظ");const daily=document.getElementById("dailyCard");if(daily&&mawaiz.length&&typeof cardHTML==="function"){const pick=new Date().getDate()%mawaiz.length;daily.innerHTML="<b>موعظة اليوم</b>"+cardHTML(mawaiz[pick])}}
const tas=document.createElement("div");tas.className="card";tas.innerHTML="<h3>المسبحة الإلكترونية</h3><label for='wzDhikrType'>اختر الذكر</label><select id='wzDhikrType'><option>سبحان الله</option><option>الحمد لله</option><option>الله أكبر</option><option>لا إله إلا الله</option><option>أستغفر الله</option><option>اللهم صل وسلم على نبينا محمد</option><option>لا حول ولا قوة إلا بالله</option></select><div class='wz-counter' id='wzTasbeehCount'>0</div><div class='actions'><button class='secondary' id='wzMinus'>−1</button><button class='primary' id='wzAdd'>تسبيح +1</button><button class='secondary' id='wzAdd33'>+33</button></div><button class='secondary' id='wzReset' style='width:100%;margin-top:8px'>تصفير عداد الذكر</button><p class='mini'>يُحفظ عداد كل ذكر على هذا الجهاز مع سجل يومي مستقل.</p>";tools.appendChild(tas);
function today(){return new Date().toLocaleDateString("en-CA")}
function tasKey(){return "wazkr_tasbeeh_"+today()+"_"+document.getElementById("wzDhikrType").value}
function drawTas(){document.getElementById("wzTasbeehCount").textContent=localStorage.getItem(tasKey())||"0"}
function incTas(n){localStorage.setItem(tasKey(),String(Math.max(0,Number(localStorage.getItem(tasKey())||0)+n)));drawTas()}
document.getElementById("wzDhikrType").onchange=drawTas;document.getElementById("wzMinus").onclick=()=>incTas(-1);document.getElementById("wzAdd").onclick=()=>incTas(1);document.getElementById("wzAdd33").onclick=()=>incTas(33);document.getElementById("wzReset").onclick=()=>{if(typeof window.wzAskDelete==="function"){window.wzAskDelete("هل تريد تصفير عداد هذا الذكر؟",()=>{localStorage.removeItem(tasKey());drawTas()},"تأكيد التصفير","تصفير العداد")}else if(confirm("تصفير عداد هذا الذكر؟")){localStorage.removeItem(tasKey());drawTas()}};drawTas();
const task=document.createElement("div");task.className="card";task.innerHTML="<h3>مهامي ووردي اليومي</h3><p class='muted'>أضف وردك اليومي أو أي مهمة تريد تذكّرها. تحفظ المهام على الجهاز.</p><label for='wzTaskText'>المهمة</label><input id='wzTaskText' maxlength='120' placeholder='مثلاً: قراءة سورة الكهف'><label for='wzTaskTime'>موعد التذكير (اختياري)</label><input id='wzTaskTime' type='datetime-local'><label><input id='wzTaskDaily' type='checkbox' style='width:auto'> تكرار التذكير يومياً</label><button class='primary' id='wzTaskAdd'>إضافة المهمة</button><div id='wzTaskList'></div><p class='mini' id='wzReminderStatus'>التنبيه في الخلفية يتطلب السماح بإشعارات التطبيق. خارج تطبيق أندرويد لا يمكن ضمان التنبيه بعد إغلاق الصفحة.</p>";tools.appendChild(task);
const TASKKEY="wazkr_tasks_v1";
function tasks(){try{return JSON.parse(localStorage.getItem(TASKKEY)||"[]")}catch(e){return []}}
function safe(v){return String(v).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
function cancelReminder(t){if(window.AndroidWazkr&&typeof window.AndroidWazkr.cancelReminder==="function")window.AndroidWazkr.cancelReminder(t.id)}
function renderTasks(){const list=document.getElementById("wzTaskList"),arr=tasks();if(!arr.length){list.innerHTML="<p class='muted'>لا توجد مهام بعد.</p>";return}list.innerHTML=arr.map(t=>"<div class='wz-task "+((t.repeatDaily?t.doneDate===today():t.done)?"done":"")+"'><input type='checkbox' style='width:auto' "+((t.repeatDaily?t.doneDate===today():t.done)?"checked":"")+" data-check='"+safe(t.id)+"'><div class='grow'><div class='wz-task-title'>"+safe(t.title)+"</div><div class='wz-task-meta'>"+(t.when?safe(new Date(t.when).toLocaleString("ar")):"دون موعد")+"</div></div><button class='danger' data-del='"+safe(t.id)+"'>حذف</button></div>").join("");list.querySelectorAll("[data-check]").forEach(el=>el.onchange=()=>{const a=tasks(),t=a.find(x=>x.id===el.dataset.check);if(t){if(t.repeatDaily)t.doneDate=el.checked?today():"";else{t.done=el.checked;if(t.done)cancelReminder(t)}localStorage.setItem(TASKKEY,JSON.stringify(a));renderTasks()}});list.querySelectorAll("[data-del]").forEach(el=>el.onclick=()=>{const a=tasks(),t=a.find(x=>x.id===el.dataset.del);if(t)cancelReminder(t);localStorage.setItem(TASKKEY,JSON.stringify(a.filter(x=>x.id!==el.dataset.del)));renderTasks()})}
document.getElementById("wzTaskAdd").onclick=()=>{const title=document.getElementById("wzTaskText").value.trim();if(!title)return alert("اكتب اسم المهمة أولاً.");const raw=document.getElementById("wzTaskTime").value,when=raw?new Date(raw).toISOString():"",t={id:"wztask_"+Date.now(),title,when,done:false,repeatDaily:document.getElementById("wzTaskDaily").checked};const a=tasks();a.unshift(t);localStorage.setItem(TASKKEY,JSON.stringify(a));if(when&&new Date(when).getTime()>Date.now()){if(window.AndroidWazkr&&typeof window.AndroidWazkr.scheduleReminder==="function"){window.AndroidWazkr.scheduleReminder(t.id,t.title,"حان موعد مهمتك في وَذَكِّرْ",new Date(when).getTime(),t.repeatDaily);document.getElementById("wzReminderStatus").textContent="تم إرسال موعد التذكير إلى أندرويد."}else document.getElementById("wzReminderStatus").textContent="حُفظت المهمة؛ التنبيه عند إغلاق الصفحة يحتاج تطبيق أندرويد."}document.getElementById("wzTaskText").value="";document.getElementById("wzTaskTime").value="";document.getElementById("wzTaskDaily").checked=false;renderTasks()};renderTasks();
const event=document.createElement("div");event.className="card";event.innerHTML="<h3>حدث في مثل هذا اليوم من التاريخ الإسلامي</h3><div id='wzHistoryContent' class='muted'>جارٍ تحديد التاريخ الهجري...</div>";home.appendChild(event);
try{const p=new Intl.DateTimeFormat("ar-TN-u-ca-islamic-umalqura",{day:"numeric",month:"long",year:"numeric"}).formatToParts(new Date()),d=Number(p.find(x=>x.type==="day").value),m=p.find(x=>x.type==="month").value,date=p.filter(x=>["day","month","year"].includes(x.type)).map(x=>x.value).join(" ");const el=document.getElementById("wzHistoryContent");if(d===17&&m.includes("رمضان"))el.innerHTML="<b>غزوة بدر الكبرى</b><p>وقعت في 17 رمضان سنة 2هـ، وهو التاريخ المشهور في كتب السيرة. وتُعرف في القرآن بيوم الفرقان.</p><a href='https://www.islamic-relief.org.uk/giving/islamic-giving/ramadan/battle-of-badr/' target='_blank' rel='noopener'>اقرأ عن غزوة بدر</a>";else el.textContent="التاريخ الهجري اليوم: "+date+". لا توجد في قائمة البداية واقعة محددة لهذا اليوم؛ ستضاف الأحداث بعد التحقق من تاريخها ومصدرها."}catch(e){document.getElementById("wzHistoryContent").textContent="تعذر تحديد التاريخ الهجري على هذا الجهاز."}
const old=window.showTab;window.showTab=function(id){if(id==="kahf"){if(id==="kahf"&&typeof window.loadKahf==="function")window.loadKahf();document.querySelectorAll("main section").forEach(s=>s.classList.add("hidden"));document.getElementById(id).classList.remove("hidden");document.querySelectorAll(".tabs button").forEach(b=>b.classList.toggle("active",b.dataset.tab===id));window.scrollTo(0,0);return}if(typeof old==="function")old(id)};
})();