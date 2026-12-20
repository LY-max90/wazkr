(() => {
"use strict";
const main=document.querySelector("main"),home=document.getElementById("home"),footer=document.querySelector("footer");
if(!main||!home||document.getElementById("wzCalendarV134"))return;
const $=id=>document.getElementById(id);
const safeText=s=>String(s).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
function addTab(id,label){const nav=document.querySelector(".tabs");if(!nav||nav.querySelector('[data-tab="'+id+'"]'))return;const b=document.createElement("button");b.dataset.tab=id;b.textContent=label;b.onclick=()=>window.showTab(id);nav.insertBefore(b,nav.lastElementChild)}
function addSection(id,html){const s=document.createElement("section");s.id=id;s.className="hidden";s.innerHTML=html;main.insertBefore(s,footer);return s}
const css=document.createElement("style");css.textContent=".wz-home-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:9px}.wz-mini-tile{padding:13px;border:1px solid var(--line);border-radius:13px;background:white;color:var(--green);text-align:right}.wz-cal-grid{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:4px}.wz-cal-day{min-height:66px;padding:4px 1px;border:1px solid var(--line);border-radius:8px;background:white;font-size:12px}.wz-cal-day small{display:block;font-size:9px;color:var(--muted)}.wz-cal-day.today{border:2px solid var(--green);background:#edf5ef}.wz-cal-day.holiday{background:#fff5dc}.wz-cal-head{text-align:center;font-size:10px;color:var(--muted)}";document.head.appendChild(css);

const calendar=addSection("wzCalendarV134","<h2>التقويم الميلادي والهجري</h2><div class='card'><div id='wzBothDates'></div><div class='row between'><button class='secondary' id='wzCalPrev'>السابق</button><b id='wzCalTitle'></b><button class='secondary' id='wzCalNext'>التالي</button></div><div class='wz-cal-grid' id='wzCalGrid'></div><p class='mini'>التاريخ الهجري وفق تقويم أم القرى، وقد يختلف إعلان بداية الشهر في ليبيا.</p></div><div class='card'><h3>المناسبات الإسلامية</h3><p class='muted'>تظهر وفق التقويم الهجري الحسابي، وقد يتغير اليوم في ليبيا حسب ثبوت رؤية الهلال.</p><div id='wzIslamicEvents'></div></div><div class='card'><h3>مواعيدي الخاصة</h3><label>التاريخ</label><input id='wzCalDate' type='date'><label>اسم الموعد</label><input id='wzCalName' maxlength='100' placeholder='اكتب المناسبة أو الموعد'><button class='primary' id='wzCalSave'>حفظ الموعد</button><div id='wzCalEvents'></div></div><div class='card'><h3>مناسبات وطنية ليبية</h3><p>17 فبراير — ذكرى ثورة 17 فبراير</p><p>23 أكتوبر — يوم التحرير</p><p>24 ديسمبر — عيد الاستقلال</p><p class='mini'>العطلات المتغيرة تُضاف بعد الإعلان الرسمي السنوي.</p></div>");
let cursor=new Date();cursor.setDate(1);let editId="";const key="wazkr_calendar_events_v1";
function events(){try{return JSON.parse(localStorage.getItem(key)||"[]")}catch(e){return []}}
function iso(d){return d.getFullYear()+"-"+String(d.getMonth()+1).padStart(2,"0")+"-"+String(d.getDate()).padStart(2,"0")}
const hijriFmt=new Intl.DateTimeFormat("en-u-ca-islamic-umalqura-nu-latn",{day:"numeric",month:"numeric",year:"numeric"});
function hijriParts(d){const p={};hijriFmt.formatToParts(d).forEach(x=>{if(x.type==="day"||x.type==="month"||x.type==="year")p[x.type]=Number(x.value)});return p}
function hijri(d){try{return new Intl.DateTimeFormat("ar-TN-u-ca-islamic-umalqura",{day:"numeric",month:"short"}).format(d)}catch(e){return ""}}
const islamicDays={"1-1":"رأس السنة الهجرية","10-1":"يوم عاشوراء","12-3":"ذكرى المولد النبوي (بحسب التقويم)","27-7":"ذكرى الإسراء والمعراج (بحسب التقويم)","1-9":"بداية شهر رمضان (تقديري)","27-9":"إحدى ليالي العشر الأواخر؛ لا تتعين ليلة القدر بتاريخ محدد","1-10":"عيد الفطر المبارك","9-12":"يوم عرفة","10-12":"عيد الأضحى المبارك"};
function islamicName(d){const p=hijriParts(d);if(p.month===12&&p.day>=1&&p.day<=10)return "العشر الأوائل من ذي الحجة";if(p.month===12&&p.day>=11&&p.day<=13)return "أيام التشريق";return islamicDays[p.day+"-"+p.month]||""}
function renderEvents(){const m=cursor.getFullYear()+"-"+String(cursor.getMonth()+1).padStart(2,"0"),a=events().filter(x=>x.date.startsWith(m)).sort((x,y)=>x.date.localeCompare(y.date)),box=$("wzCalEvents");box.innerHTML=a.length?a.map(x=>"<div class='row' style='padding:8px 0;border-bottom:1px solid var(--line)'><span style='flex:1'>"+safeText(x.title)+"<small class='muted'>"+safeText(x.date)+"</small></span><button class='secondary' data-edit='"+safeText(x.id)+"'>تعديل</button><button class='danger' data-del='"+safeText(x.id)+"'>حذف</button></div>").join(""):"<p class='muted'>لا توجد مواعيد محفوظة لهذا الشهر.</p>";box.querySelectorAll("[data-edit]").forEach(b=>b.onclick=()=>{const x=events().find(v=>v.id===b.dataset.edit);if(x){editId=x.id;$("wzCalDate").value=x.date;$("wzCalName").value=x.title;$("wzCalSave").textContent="حفظ التعديل"}});box.querySelectorAll("[data-del]").forEach(b=>b.onclick=()=>{localStorage.setItem(key,JSON.stringify(events().filter(v=>v.id!==b.dataset.del)));draw()})}
function draw(){const now=new Date();$("wzBothDates").textContent="اليوم: "+now.toLocaleDateString("ar-LY",{weekday:"long",year:"numeric",month:"long",day:"numeric"})+" | "+new Intl.DateTimeFormat("ar-TN-u-ca-islamic-umalqura",{day:"numeric",month:"long",year:"numeric"}).format(now)+" هـ";$("wzCalTitle").textContent=new Intl.DateTimeFormat("ar",{month:"long",year:"numeric"}).format(cursor);const grid=$("wzCalGrid");grid.innerHTML=["الأحد","الإثنين","الثلاثاء","الأربعاء","الخميس","الجمعة","السبت"].map(x=>"<div class='wz-cal-head'>"+x+"</div>").join("");const first=new Date(cursor.getFullYear(),cursor.getMonth(),1),offset=first.getDay(),nDays=new Date(cursor.getFullYear(),cursor.getMonth()+1,0).getDate(),monthly=[];for(let i=0;i<offset;i++)grid.insertAdjacentHTML("beforeend","<div></div>");for(let n=1;n<=nDays;n++){const d=new Date(cursor.getFullYear(),cursor.getMonth(),n),date=iso(d),national=(d.getMonth()===1&&n===17)?"17 فبراير":(d.getMonth()===9&&n===23)?"التحرير":(d.getMonth()===11&&n===24)?"الاستقلال":"",islamic=islamicName(d),count=events().filter(x=>x.date===date).length,b=document.createElement("button");b.className="wz-cal-day"+(date===iso(now)?" today":"")+(national||islamic?" holiday":"");b.innerHTML="<b>"+n+"</b><small>"+safeText(hijri(d))+"</small>"+(islamic?"<small>"+safeText(islamic)+"</small>":"")+(national?"<small>"+national+"</small>":"")+(count?"<small>"+count+" موعد</small>":"");b.onclick=()=>{$("wzCalDate").value=date};grid.appendChild(b);if(islamic)monthly.push("<p><b>"+date+"</b> — "+safeText(islamic)+"</p>")} $("wzIslamicEvents").innerHTML=monthly.length?monthly.join(""):"<p class='muted'>لا توجد مناسبة إسلامية مدرجة في هذا الشهر.</p>";renderEvents()}
$("wzCalPrev").onclick=()=>{cursor.setMonth(cursor.getMonth()-1);draw()};$("wzCalNext").onclick=()=>{cursor.setMonth(cursor.getMonth()+1);draw()};$("wzCalSave").onclick=()=>{const date=$("wzCalDate").value,title=$("wzCalName").value.trim();if(!date||!title)return alert("أدخل التاريخ واسم الموعد.");const a=events();if(editId){const x=a.find(v=>v.id===editId);if(x){x.date=date;x.title=title}}else a.push({id:"ev"+Date.now(),date,title});localStorage.setItem(key,JSON.stringify(a));editId="";$("wzCalName").value="";$("wzCalSave").textContent="حفظ الموعد";const d=new Date(date+"T12:00:00");cursor=new Date(d.getFullYear(),d.getMonth(),1);draw()};draw();

const suppItems=[
["أدعية للمريض","أَذْهِبِ الْبَأْسَ رَبَّ النَّاسِ، اشْفِ أَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.","صحيح البخاري وصحيح مسلم","دعاء"],
["أدعية للمريض","أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ.","سنن أبي داود والترمذي","دعاء"],
["الرقية الشرعية","سورة الفاتحة.","القرآن الكريم؛ ثبتت الرقية بها في صحيح البخاري","رقية"],
["الرقية الشرعية","آية الكرسي — سورة البقرة، الآية 255.","القرآن الكريم","رقية"],
["الرقية الشرعية","سورة الإخلاص وسورة الفلق وسورة الناس.","القرآن الكريم؛ من الأذكار الثابتة","رقية"],
["الرقية الشرعية","أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.","صحيح مسلم","رقية"],
["أدعية الكرب والهم","لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.","سورة الأنبياء: 87","دعاء"],
["أدعية قضاء الدين","اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ.","سنن الترمذي","دعاء"],
["دعاء السفر","اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى.","صحيح مسلم","دعاء"],
["دعاء للوالدين","رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا.","سورة الإسراء: 24","دعاء"],
["أدعية الهداية","اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى.","صحيح مسلم","دعاء"]
];
if(typeof seed!=="undefined"&&Array.isArray(seed)){suppItems.forEach(x=>{if(!seed.some(y=>y.text===x[1]))seed.push({cat:x[0],text:x[1],source:x[2],kind:x[3]})});const filter=$("filter");if(filter)suppItems.map(x=>x[0]).filter((x,i,a)=>a.indexOf(x)===i).forEach(cat=>{if(![...filter.options].some(o=>o.value===cat)){const o=document.createElement("option");o.value=cat;o.textContent=cat;filter.appendChild(o)}});if(typeof window.renderLibrary==="function")window.renderLibrary()}
const homeCard=document.createElement("div");homeCard.className="card";homeCard.innerHTML="<h3>خدمات وَذَكِّرْ</h3><div class='wz-home-grid'><button class='wz-mini-tile' id='wzGoLibrary'>🤲 الأدعية في المكتبة</button><button class='wz-mini-tile' id='wzGoCal'>🗓️ التقويم والمناسبات</button><button class='wz-mini-tile' id='wzGoFacebook'>🌐 فتح متصفح فيسبوك</button></div><h3>تواصل معي</h3><p>لديك فكرة أو إضافة نافعة تقترحها لتطوير وَذَكِّرْ؟ تواصل معي، فربما تكون سببًا في نفع الكثيرين، ولك أجرها بإذن الله.</p><p><a href='tel:0926071570'>اتصال: 0926071570</a></p><p><a href='https://wa.me/218926071570' target='_blank' rel='noopener'>مراسلة عبر واتساب</a></p>";home.appendChild(homeCard);
// Remove only the old ruqya shortcut card from the home screen; keep the dedicated ruqya tab intact.
function removeHomeRuqyaShortcut(){home.querySelectorAll(".card").forEach(card=>{const t=(card.textContent||"").replace(/\\s+/g," ").trim();if(t.includes("الرقية الشرعية")&&t.includes("آيات وأدعية ثابتة للقراءة والنسخ")&&t.includes("فتح الرقية الشرعية"))card.remove()})}
removeHomeRuqyaShortcut();
function showExtra(id){document.querySelectorAll("main section").forEach(s=>s.classList.add("hidden"));$(id).classList.remove("hidden");document.querySelectorAll(".tabs button").forEach(b=>b.classList.toggle("active",b.dataset.tab===id));window.scrollTo(0,0)}
$("wzGoLibrary").onclick=()=>{if(typeof window.showTab==="function")window.showTab("library")};$("wzGoCal").onclick=()=>showExtra("wzCalendarV134");$("wzGoFacebook").onclick=()=>{if(window.AndroidWazkr&&typeof window.AndroidWazkr.openFacebookBrowser==="function")window.AndroidWazkr.openFacebookBrowser();else alert("متصفح فيسبوك المدمج يعمل داخل تطبيق Android.")};

const wzQuranDoors=[
{id:"asbab",title:"أسباب النزول",icon:"📖",intro:"الوقائع والأسئلة التي نزلت آيات بسببها، مع التمييز بين الصحيح وما لا يثبت.",items:[
["قصة الإفك — النور (11–20)","نزلت آيات من سورة النور تبرئةً لأم المؤمنين عائشة رضي الله عنها مما رماها به أهل الإفك.","صحيح البخاري وصحيح مسلم، حديث الإفك."],
["الصفا والمروة — البقرة (158)","بيّنت عائشة رضي الله عنها سياق الآية وما كان يقع في الجاهلية من الحرج في السعي بين الصفا والمروة.","صحيح البخاري، كتاب الحج؛ وصحيح مسلم، كتاب الحج."],
["قصة خولة والظهار — المجادلة (1)","تذكر روايات السنة شكوى خولة بنت ثعلبة رضي الله عنها في أمر الظهار، ونزول صدر سورة المجادلة.","سنن أبي داود، كتاب الطلاق، باب الظهار؛ ومسند أحمد."]
],note:"ليس لكل آية سبب نزول خاص. لا يُقبل في هذا الباب إلا ما ثبت نقله، ولا يكفي توافق القصة مع معنى الآية لإثبات سبب النزول."},
{id:"virtues",title:"فضائل القرآن",icon:"✨",intro:"فضائل تلاوة القرآن وتعلمه وتعليمه والعمل به، بأحاديث ثابتة.",items:[
["خير الناس","قال رسول الله ﷺ: «خيركم من تعلم القرآن وعلمه».","صحيح البخاري (5027)."],
["القرآن شفيع لأصحابه","قال رسول الله ﷺ: «اقرؤوا القرآن فإنه يأتي يوم القيامة شفيعًا لأصحابه».","صحيح مسلم (804)."],
["أجر الماهر والمتتعتع","قال رسول الله ﷺ: «الماهر بالقرآن مع السفرة الكرام البررة، والذي يقرأ القرآن ويتتعتع فيه وهو عليه شاق له أجران».","صحيح البخاري (4937)، وصحيح مسلم (798)."],
["الحسنة بعشر أمثالها","قال رسول الله ﷺ: «من قرأ حرفًا من كتاب الله فله به حسنة، والحسنة بعشر أمثالها».","جامع الترمذي (2910)، وقال: حسن صحيح."]
],note:"تُذكر فضائل السور والآيات الخاصة فقط إذا ثبت فيها حديث صحيح أو حسن معتبر؛ ولا ننسب فضيلة مخصوصة اعتمادًا على روايات واهية."},
{id:"tadabbur",title:"تدبر الآيات",icon:"💡",intro:"وقفة مع آية محددة: معنى إجمالي، وسؤال للتفكر، وخطوة عملية. هذه الوقفات لا تحل محل كتب التفسير.",items:[
["﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ وَلْتَنْظُرْ نَفْسٌ مَا قَدَّمَتْ لِغَدٍ﴾ — الحشر: 18","تدعونا الآية إلى محاسبة النفس والنظر فيما نقدمه للآخرة.","وقفة: ما العمل الصالح الذي أستطيع تقديمه اليوم؟ تطبيق: راجع عملك في نهاية اليوم وحدد عملًا تصلحه غدًا."],
["﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾ — الشرح: 5–6","تذكر الآيتان المؤمن بأن مع العسر يسرًا من الله.","وقفة: ما أبواب اليسر التي قد أغفل عنها؟ تطبيق: خذ بالأسباب واستعن بالله ولا تستسلم لليأس."],
["﴿لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا﴾ — البقرة: 286","في الآية تقرير لعدل الله ورحمته، وأن التكليف في حدود الوسع.","وقفة: هل أحمّل نفسي أو غيري ما لا يطيق؟ تطبيق: رتّب واجباتك ولا تترك ما تقدر عليه."],
["﴿فَمَنْ يَعْمَلْ مِثْقَالَ ذَرَّةٍ خَيْرًا يَرَهُ ۝ وَمَنْ يَعْمَلْ مِثْقَالَ ذَرَّةٍ شَرًّا يَرَهُ﴾ — الزلزلة: 7–8","تلفت الآيتان النظر إلى دقة الحساب، وأن العمل مهما صغر لا يضيع.","وقفة: ما العمل الصغير الذي أستهين به؟ تطبيق: داوم على خير يسير واحذر ظلم الناس ولو بكلمة."]
],note:"التدبر لا يعني تفسير الآية بالرأي المجرد؛ ارجع إلى التفسير الموثوق، وافهم الآية في سياقها، ولا تنسب إلى الله معنى بلا علم."},
{id:"memorize",title:"الحفظ والمراجعة",icon:"🧠",intro:"خطة عملية مرنة لحفظ القرآن وتثبيته، تراعي اختلاف القدرات والأوقات.",items:[
["ابدأ بقدر ثابت","اختر مقدارًا تستطيع المحافظة عليه يوميًا، ولو كان آيات قليلة. الثبات أهم من كثرة مؤقتة.","تطبيق: حدّد وقتًا ثابتًا بعد الفجر أو في وقت هادئ يناسبك."],
["طريقة حفظ المقطع","استمع إلى قراءة متقنة، واقرأ الآيات من المصحف، ثم كرر كل آية حتى تضبطها، واربط الآيات، ثم سمّع غيبًا.","تطبيق: لا تنتقل إلى مقطع جديد حتى تستطيع تسميع الحالي دون استعانة متكررة."],
["المراجعة اليومية","راجع محفوظ الأمس قبل الحفظ الجديد، ثم راجع مقدارًا أقدم من محفوظك.","تطبيق: اجعل وقت المراجعة مساويًا للحفظ أو أكثر إذا كان المحفوظ كثيرًا."],
["مراجعة أسبوعية","خصص يومًا لمراجعة ما حفظته خلال الأسبوع، وسجّل المواضع التي تتكرر فيها الأخطاء.","تطبيق: أعد تسميع المواضع المتشابهة، واستعن بمصحف واحد وقارئ متقن."],
["التثبيت بالتلاوة","اقرأ محفوظك في صلاتك ونوافلك، واستمع إليه، واعرضه على معلّم أو متقن متى تيسر.","تطبيق: صحح الخطأ فور اكتشافه، ولا تعتمد على الحفظ دون مراجعة."]
],note:"لا توجد كمية واحدة تناسب الجميع. اضبط خطتك بحسب وقتك وإتقانك، واجعل للمراجعة نصيبًا ثابتًا."}
];
const wzDoorList=document.createElement("div");
wzDoorList.id="wzQuranDoorList";wzDoorList.className="card";
wzDoorList.innerHTML="<h3>أبواب علوم القرآن</h3><p class='muted'>اختر بابًا لعرض مواده وفوائده.</p><div class='wz-home-grid'>"+wzQuranDoors.map(d=>"<button type='button' class='wz-mini-tile' data-wz-door='"+d.id+"'>"+d.icon+" "+safeText(d.title)+"</button>").join("")+"</div><div id='wzQuranDoorDetail' class='hidden' style='margin-top:14px'></div>";
const wzDoorDetail=wzDoorList.querySelector("#wzQuranDoorDetail");
wzQuranDoors.forEach(d=>{
const b=wzDoorList.querySelector("[data-wz-door='"+d.id+"']");
b.addEventListener("click",()=>{
wzDoorDetail.classList.remove("hidden");
wzDoorDetail.innerHTML="<button type='button' class='secondary' id='wzQuranDoorBack'>رجوع إلى الأبواب</button><h3>"+d.icon+" "+safeText(d.title)+"</h3><p class='muted'>"+safeText(d.intro)+"</p>"+d.items.map(x=>"<div class='item'><h3>"+safeText(x[0])+"</h3><p class='quote'>"+safeText(x[1])+"</p><p class='source'>"+safeText(x[2])+"</p></div>").join("")+"<div class='notice'>"+safeText(d.note)+"</div>";
wzDoorList.querySelector("#wzQuranDoorBack").onclick=()=>{wzDoorDetail.classList.add("hidden");wzDoorDetail.innerHTML=""};
});
});

const tafsirCard=document.getElementById("wzTafsirSurah")?.closest(".card");
if(tafsirCard){const tafsirSection=addSection("wzTafsirTab","<h2>علوم القرآن</h2><p class='muted'>التفسير وأبواب نافعة لفهم القرآن وتدبره وحفظه.</p>");tafsirSection.appendChild(wzDoorList);tafsirSection.appendChild(tafsirCard);addTab("wzTafsirTab","علوم القرآن");}
const oldShow=window.showTab;window.showTab=function(id){if(id==="wzCalendarV134"){showExtra(id);return}if(typeof oldShow==="function")oldShow(id)};
addTab("stories","القصص");

/* Wazkr completion: curated hadith qudsi, dedicated ruqya, and post preview. */
const wzQudsi=[
 {cat:"أحاديث قدسية صحيحة",text:"قال الله تعالى: أنا عند ظن عبدي بي، وأنا معه إذا ذكرني؛ فإن ذكرني في نفسه ذكرته في نفسي، وإن ذكرني في ملإ ذكرته في ملإ خير منهم.",source:"صحيح البخاري (7405)، وصحيح مسلم (2675)",kind:"حديث قدسي صحيح"},
 {cat:"أحاديث قدسية صحيحة",text:"قال الله تعالى: قسمت الصلاة بيني وبين عبدي نصفين، ولعبدي ما سأل؛ فإذا قال العبد: الحمد لله رب العالمين، قال الله: حمدني عبدي...",source:"صحيح مسلم (395) — مقتطف من الحديث",kind:"حديث قدسي صحيح"},
 {cat:"أحاديث قدسية صحيحة",text:"قال الله تعالى: يا عبادي، إني حرمت الظلم على نفسي، وجعلته بينكم محرماً، فلا تظالموا.",source:"صحيح مسلم (2577)",kind:"حديث قدسي صحيح"},
 {cat:"أحاديث قدسية صحيحة",text:"قال الله تعالى: يا ابن آدم، إنك ما دعوتني ورجوتني غفرت لك على ما كان منك ولا أبالي.",source:"جامع الترمذي (3540)، وقال: حسن غريب",kind:"حديث قدسي حسن"}
];
if(typeof seed!=="undefined"&&Array.isArray(seed)){
 wzQudsi.forEach(x=>{if(!seed.some(y=>y.text===x.text))seed.push(x)});
 const f=$("filter");if(f)wzQudsi.forEach(x=>{if(![...f.options].some(o=>o.value===x.cat))f.add(new Option(x.cat,x.cat))});
 if(typeof window.updateCounts==="function")window.updateCounts();
 if(typeof window.renderLibrary==="function")window.renderLibrary();
}
const wzRuqyaGroups={
 "الرقية العامة":[
  ["سورة الفاتحة","بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ۝ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ","القرآن الكريم — ثبتت الرقية بها في صحيح البخاري"],
  ["آية الكرسي","اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ","سورة البقرة، الآية 255"],
  ["سورة الإخلاص","قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ","القرآن الكريم — سورة الإخلاص"],
  ["سورة الفلق","قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِنْ شَرِّ مَا خَلَقَ ۝ وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ","القرآن الكريم — سورة الفلق"],
  ["سورة الناس","قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ","القرآن الكريم — سورة الناس"]
 ],
 "رقية الماء":[
  ["طريقة الرقية على الماء","أحضر ماءً طاهرًا في إناء، واستحضر نية الاستشفاء بالله. الوضوء مستحب وليس شرطًا. قل: بسم الله، ثم اقرأ على الماء ما تيسر من القرآن والأدعية الصحيحة، ويجوز النفث الخفيف في الماء. اشرب منه واغتسل به عند الحاجة، من غير اعتقاد أن الماء أو القراءة يؤثران بذاتهما؛ فالشفاء من الله.","طريقة جائزة عند عدد من أهل العلم، وليست وصفة نبوية محددة بأعداد لازمة."],
  ["الفاتحة","اقرأ سورة الفاتحة. ثبتت الرقية بها في صحيح البخاري، وورد تكرارها في قصة الصحابي الذي رقى بها اللديغ.","صحيح البخاري (5736)"],
  ["آية الكرسي","اقرأ آية الكرسي كاملة: سورة البقرة، الآية 255.","القرآن الكريم — البقرة (255). تقرأ للتحصين، وثبت فضلها عند النوم."],
  ["آخر آيتين من البقرة (285–286)","آمَنَ الرَّسُولُ بِمَا أُنْزِلَ إِلَيْهِ مِنْ رَبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِنْ رُسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ۝ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِنْ نَسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِنْ قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنْتَ مَوْلَانَا فَانْصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ","سورة البقرة (285–286) — صحيح البخاري (5009)، وصحيح مسلم (807): من قرأهما في ليلة كفتاه."],
  ["الإخلاص والفلق والناس","اقرأ سور الإخلاص والفلق والناس. ويُسن قراءتها ثلاث مرات صباحًا ومساءً، وعند النوم ينفث في كفيه ويمسح بهما ما استطاع من جسده.","أحاديث صحيحة في صحيح البخاري، ومنها حديث عائشة رضي الله عنها."],
  ["آيات من سورة البقرة","يمكن قراءة أوائل سورة البقرة (1–5)، وآية السحر (102)، مع تدبر المعنى. لا يثبت تخصيص هذه المواضع بعدد سبع مرات في الرقية.","القرآن الكريم — سورة البقرة."],
  ["آيات إبطال السحر","يمكن قراءة آيات موسى والسحرة: الأعراف (117–122)، ويونس (81–82)، وطه (69)، دون اعتقاد عدد مخصوص ثابت.","القرآن الكريم — سورة الأعراف ويونس وطه."]
 ],
 "رقية المريض وموضع الألم":[
  ["دعاء الشفاء","اللَّهُمَّ رَبَّ النَّاسِ، أَذْهِبِ الْبَأْسَ، اشْفِ أَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.","صحيح البخاري (5743)، وصحيح مسلم (2191)"],
  ["الاستعاذة عند الألم","ضع يدك على موضع الألم وقل: بِسْمِ اللَّهِ (ثلاث مرات)، ثم قل سبع مرات: أَعُوذُ بِعِزَّةِ اللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ.","صحيح مسلم (2202)"],
  ["دعاء الرقية","بِسْمِ اللَّهِ أَرْقِيكَ، مِنْ كُلِّ شَيْءٍ يُؤْذِيكَ، مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ، اللَّهُ يَشْفِيكَ، بِسْمِ اللَّهِ أَرْقِيكَ.","صحيح مسلم (2186)"]
 ],
 "ما يُقرأ للتحصين":[
  ["المعوذات صباحًا ومساءً","اقرأ سورة الإخلاص وسورة الفلق وسورة الناس ثلاث مرات في الصباح وثلاث مرات في المساء.","سنن أبي داود (5082)، وجامع الترمذي (3575) — حديث حسن صحيح."],
  ["آية الكرسي عند النوم","اقرأ آية الكرسي كاملة قبل النوم.","صحيح البخاري (2311): يكون على قارئها حافظ من الله ولا يقربه شيطان حتى يصبح."],
  ["آخر آيتين من سورة البقرة ليلًا","اقرأ الآيتين 285 و286 من سورة البقرة في الليل.","صحيح البخاري (5009)، وصحيح مسلم (807): من قرأهما في ليلة كفتاه."],
  ["ذكر الحفظ صباحًا ومساءً","بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ. يُقال ثلاث مرات صباحًا وثلاث مرات مساءً.","سنن أبي داود (5088)، وجامع الترمذي (3388)."],
  ["التعوذ عند النزول بمكان","أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ. يُقال عند النزول في مكان.","صحيح مسلم (2708)."],
  ["دعاء تحصين الأطفال","أُعِيذُكُمَا بِكَلِمَاتِ اللَّهِ التَّامَّةِ، مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ. ويقال للصبي الواحد: أُعِيذُكَ، وللبنت: أُعِيذُكِ.","صحيح البخاري (3371)، وكان النبي ﷺ يعوّذ الحسن والحسين."]
 ]
};
addSection("wzRuqya","<h2>الرقية الشرعية</h2><div class='card'><p class='muted'>الرقية تكون بالقرآن الكريم والأدعية المشروعة، مع اعتقاد أن الشفاء من الله وحده.</p><h3>قبل البدء بالرقية</h3><ol><li>الوضوء مستحب وأكمل، لكنه ليس شرطًا لصحة الرقية، ويجوز أن يرقي المسلم دون وضوء.</li><li>استحضر نية طلب الشفاء والاستعانة بالله في القلب، ولا تحتاج إلى صيغة لفظية مخصوصة.</li><li>ابدأ بحمد الله والصلاة على النبي ﷺ، ثم قل: بسم الله، ويمكنك قراءة القرآن والأدعية المأثورة.</li><li>يجوز أن ترقي نفسك، أو يرقيك غيرك، مع تجنب الطلاسم والتمائم والألفاظ المجهولة.</li></ol><h3>متى تُقرأ؟</h3><p>التحصين اليومي يكون بأذكار الصباح والمساء في وقتهما، وآية الكرسي والمعوذات عند النوم، وآخر آيتين من البقرة في الليل. وهناك أذكار تقال عند النزول بمكان أو لتحصين الأطفال. وليس كل دعاء رقية ذكرًا يوميًا للتحصين.</p><div class='item' style='border:2px solid var(--green);margin:12px 0;padding:14px;border-radius:12px'><h3>تحصين الأطفال</h3><p class='quote'>أُعِيذُكُمَا بِكَلِمَاتِ اللَّهِ التَّامَّةِ، مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ.</p><p>للطفل الواحد: أُعِيذُكَ، وللبنت: أُعِيذُكِ.</p><p class='source'>المصدر: صحيح البخاري (3371)، وكان النبي ﷺ يعوّذ الحسن والحسين.</p><button class='secondary' type='button' id='wzCopyChildProtection'>نسخ دعاء تحصين الأطفال</button></div><label for='wzRuqyaType'>اختر نوع الرقية</label><select id='wzRuqyaType'></select><div id='wzRuqyaContent'></div><p class='notice'>تنبيه: الوضوء ليس شرطًا، ولا تثبت الإصابة بعين أو سحر من مجرد الأعراض. الرقية لا تغني عن التشخيص والعلاج الطبي.</p></div>");
const wzRuqyaSelect=$("wzRuqyaType"),wzRuqyaContent=$("wzRuqyaContent");
const wzChildCopy=$("wzCopyChildProtection");if(wzChildCopy)wzChildCopy.onclick=()=>{const t="أُعِيذُكُمَا بِكَلِمَاتِ اللَّهِ التَّامَّةِ، مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ.";if(typeof window.copyText==="function")window.copyText(t);else if(navigator.clipboard)navigator.clipboard.writeText(t)};
Object.keys(wzRuqyaGroups).forEach(k=>wzRuqyaSelect.add(new Option(k,k)));
function drawWzRuqya(){
 const group=wzRuqyaGroups[wzRuqyaSelect.value]||[];
 wzRuqyaContent.innerHTML=group.map((v,i)=>"<div class='item'><h3>"+safeText(v[0])+"</h3><p class='quote'>"+safeText(v[1])+"</p><p class='source'>المصدر: "+safeText(v[2])+"</p><button class='secondary' type='button' data-wz-copy='"+i+"'>نسخ النص</button></div>").join("");
 wzRuqyaContent.querySelectorAll("[data-wz-copy]").forEach(b=>b.onclick=()=>{const v=group[Number(b.dataset.wzCopy)];if(typeof window.copyText==="function")window.copyText(v[0]+"\n"+v[1]+"\nالمصدر: "+v[2])});
}
wzRuqyaSelect.addEventListener("change",drawWzRuqya);drawWzRuqya();
addTab("wzRuqya","الرقية");

/* Preview and choose the exact library item before saving a schedule. */
const scheduleText=$("scheduleCustomText"),scheduleType=$("scheduleType");
let wzScheduleChoiceIndex=0,wzScheduleChoiceType="";
if(scheduleType&&typeof seed!=="undefined"){const known=new Set([...scheduleType.options].map(o=>o.value));[...new Set(seed.map(x=>x.cat).filter(Boolean))].forEach(cat=>{if(!known.has(cat))scheduleType.add(new Option(cat,cat))})}
if(scheduleText&&scheduleType&&!$("wzSchedulePreview")){
 const preview=document.createElement("div");preview.id="wzSchedulePreview";preview.className="card";preview.style.marginTop="10px";preview.innerHTML="<h3>معاينة المنشور قبل النشر</h3><div id='wzPreviewTitle' class='tag'>محتوى المكتبة</div><p id='wzPreviewText' class='quote'></p><p id='wzPreviewSource' class='source'></p><div class='actions' id='wzPreviewActions'><button class='secondary' type='button' id='wzChangeScheduleItem'>تغيير المحتوى</button><span class='muted' id='wzChoiceCount'></span></div>";
 scheduleText.insertAdjacentElement("afterend",preview);
 const updatePreview=(reset)=>{
  const custom=scheduleText.value.trim(),type=scheduleType.value;let item=null,options=[];
  if(reset||type!==wzScheduleChoiceType){wzScheduleChoiceIndex=0;wzScheduleChoiceType=type}
  if(custom){item={title:"منشور مخصص",text:custom,source:"النص الذي كتبته"};window.wzSelectedScheduleItem=null}
  else if(type==="منشوراتي الخاصة"){item=data.mine[0]||null;window.wzSelectedScheduleItem=null}
  else{options=seed.filter(x=>x.cat===type);if(options.length){wzScheduleChoiceIndex=((wzScheduleChoiceIndex%options.length)+options.length)%options.length;item=options[wzScheduleChoiceIndex];window.wzSelectedScheduleItem=item}else window.wzSelectedScheduleItem=null}
  $("wzPreviewTitle").textContent=item?(item.title||item.cat||type):type;
  $("wzPreviewText").textContent=item?(item.text||""):"لا يوجد محتوى في هذا القسم بعد.";
  $("wzPreviewSource").textContent=item?(item.source||""):"اختر قسماً آخر أو أضف محتوى.";
  $("wzPreviewActions").style.display=(!custom&&type!=="منشوراتي الخاصة"&&options.length>1)?"flex":"none";
  $("wzChoiceCount").textContent=options.length?(wzScheduleChoiceIndex+1)+" / "+options.length:"";
 };
 $("wzChangeScheduleItem").onclick=()=>{const options=seed.filter(x=>x.cat===scheduleType.value);if(options.length>1){wzScheduleChoiceIndex=(wzScheduleChoiceIndex+1)%options.length;updatePreview(false)}};
 scheduleText.addEventListener("input",()=>updatePreview(false));scheduleType.addEventListener("change",()=>updatePreview(true));updatePreview(true);
 const originalAddSchedule=window.addSchedule;
 window.addSchedule=function(){const before=data.schedules.length;originalAddSchedule();if(data.schedules.length>before){scheduleText.value="";wzScheduleChoiceIndex=0;window.wzSelectedScheduleItem=null;updatePreview(true)}};
}

})();