(() => {
  const main = document.querySelector("main");
  if (!main || document.getElementById("tools")) return;
  const nav = document.querySelector(".tabs");
  const tab = document.createElement("button");
  tab.dataset.tab = "tools";
  tab.innerHTML = "<b>✦</b>الأدوات";
  tab.onclick = () => showTab("tools");
  nav.insertBefore(tab, nav.lastElementChild);

  const home = document.getElementById("home");
  const shortcuts = document.createElement("div");
  shortcuts.className = "card";
  shortcuts.innerHTML = '<h3>مركز أدوات وَذَكِّرْ</h3><div class="tool-grid"><button class="tool-tile" onclick="showTab(\'tools\')"><b>✍️ صانع المنشورات</b><span class="mini">جهّز منشوراً للحفظ</span></button><button class="tool-tile" onclick="showTab(\'tools\');document.getElementById(\'seriesText\').focus()"><b>📚 المنشورات المتسلسلة</b><span class="mini">قسّم الموضوع إلى أجزاء</span></button><button class="tool-tile" onclick="showTab(\'tools\');document.getElementById(\'wirdBox\').scrollIntoView()"><b>📿 وِردي اليوم</b><span class="mini">تابع إنجازك اليومي</span></button><button class="tool-tile" onclick="showTab(\'schedule\')"><b>🗓️ تقويم النشر</b><span class="mini">نظّم المواعيد</span></button></div>';
  home.appendChild(shortcuts);

  const section = document.createElement("section");
  section.id = "tools";
  section.className = "hidden";
  section.innerHTML = `
    <h2>مركز الإنتاج والعبادة</h2>
    <div class="card"><h3>صانع المنشورات</h3>
      <label>نوع المنشور</label><select id="makerType"><option>تذكير إيماني</option><option>دعاء</option><option>حديث نبوي موثق</option><option>آية قرآنية</option><option>معلومة إسلامية</option><option>لغة عربية</option></select>
      <label>العنوان</label><input id="makerTitle" placeholder="عنوان مختصر">
      <label>نص المنشور</label><textarea id="makerText" placeholder="اكتب محتوى المنشور هنا"></textarea>
      <label>خاتمة أو توقيع اختياري</label><input id="makerFooter" placeholder="مثلاً: وَذَكِّرْ">
      <button class="primary" onclick="makePost()">تجهيز وحفظ المنشور</button>
      <p class="mini">مجاني بالكامل ويعمل على جهازك دون خدمات مدفوعة.</p>
    </div>
    <div class="card"><h3>إنشاء سلسلة منشورات</h3><p class="muted">افصل بين كل جزء بسطر فارغ، وسيُحفظ كل جزء كمنشور مستقل ومرقم.</p>
      <label>عنوان السلسلة</label><input id="seriesTitle" placeholder="مثلاً: من هدي النبي ﷺ">
      <label>الأجزاء</label><textarea id="seriesText" rows="6" placeholder="الجزء الأول...&#10;&#10;الجزء الثاني..."></textarea>
      <button class="primary" onclick="makeSeries()">إنشاء السلسلة وحفظها</button>
    </div>
    <div class="card" id="wirdBox"><h3>وِردي اليوم</h3><p class="muted">عداد شخصي محفوظ على هذا الجهاز.</p>
      <b id="wirdCount">0 / 100</b><div class="progress"><span id="wirdProgress"></span></div>
      <label>الهدف اليومي</label><input id="wirdGoal" type="number" min="1" max="10000" value="100" oninput="renderWird()">
      <div class="actions"><button class="secondary" onclick="changeWird(1)">+1</button><button class="secondary" onclick="changeWird(10)">+10</button><button class="danger" onclick="resetWird()">تصفير اليوم</button></div>
    </div>
    <div class="card"><h3>صانع بطاقة نصية</h3><p class="muted">أنشئ بطاقة بسيطة من النص الذي تكتبه واحفظها كصورة PNG، دون اشتراك أو خدمة خارجية.</p>
      <label>النص على البطاقة</label><textarea id="posterText" placeholder="اكتب الذكر أو الدعاء أو التذكير"></textarea>
      <label>التوقيع</label><input id="posterSign" value="وَذَكِّرْ">
      <button class="primary" onclick="makePoster()">إنشاء الصورة وحفظها</button>
      <canvas id="posterCanvas" width="1080" height="1080" class="hidden"></canvas>
    </div>
    <div class="card"><h3>الاستماع إلى النصوص</h3><p class="muted">استمع إلى النصوص العربية باستخدام محرك القراءة الموجود في الهاتف، دون تحميل أو اشتراك.</p><textarea id="listenText" placeholder="الصق النص الذي تريد الاستماع إليه"></textarea><div class="actions"><button class="secondary" onclick="listenWazkr()">استمع</button><button class="danger" onclick="stopWazkr()">إيقاف</button></div></div>
 <div class="card"><h3>مكتبة المصادر</h3><p class="muted">نحرص على ذكر مصدر الآيات والأحاديث. الأقوال المنسوبة للعلماء والشعراء لا تُضاف إلا بعد التحقق من نسبتها ومصدرها.</p><button class="secondary" onclick="showTab('library')">العودة إلى المكتبة</button></div>
  `;
  main.insertBefore(section, document.querySelector("footer"));

  const style = document.createElement("style");
  style.textContent = ".tool-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}.tool-tile{background:#fff;border:1px solid var(--line);border-radius:14px;padding:13px;text-align:right}.tool-tile b{display:block;color:var(--green);margin-bottom:5px}.progress{height:9px;background:#e9eee9;border-radius:20px;overflow:hidden;margin:9px 0}.progress span{display:block;height:100%;background:var(--green);width:0}.mini{font-size:11px;color:var(--muted)}";
  document.head.appendChild(style);

  const extra = [
    {cat:"معلومات إسلامية",text:"الصلاة المفروضة في اليوم والليلة خمس صلوات.",source:"حديث طلحة بن عبيد الله؛ صحيح البخاري وصحيح مسلم",kind:"معلومة موثقة"},
    {cat:"معلومات إسلامية",text:"شهر رمضان هو الشهر الذي أُنزل فيه القرآن.",source:"سورة البقرة، الآية 185",kind:"معلومة قرآنية"},
    {cat:"ذاكرة التاريخ الإسلامي",text:"اتُّخذت الهجرة النبوية بدايةً للتقويم الهجري في عهد الخليفة عمر بن الخطاب رضي الله عنه.",source:"كتب التاريخ الإسلامي؛ خبر التأريخ في خلافة عمر",kind:"محطة تاريخية"},
    {cat:"ذاكرة التاريخ الإسلامي",text:"غزوة بدر الكبرى من أبرز أحداث السنة الثانية للهجرة، وقد ورد ذكرها في سورة آل عمران.",source:"سورة آل عمران، الآيات 123–127؛ كتب السيرة",kind:"محطة تاريخية"},
    {cat:"لغتنا العربية",text:"الفرق بين (إن شاء الله) و(إنشاء الله): الأولى تعني إذا أراد الله، والثانية مصدر الفعل أنشأ.",source:"تنبيه إملائي ولغوي",kind:"لغتنا"}
  ];
  if (Array.isArray(seed)) extra.forEach(x => { if (!seed.some(y => y.text === x.text)) seed.push(x); });
  const filter = document.getElementById("filter");
  if (filter) ["معلومات إسلامية","ذاكرة التاريخ الإسلامي","لغتنا العربية"].forEach(x => {
    if (![...filter.options].some(o => o.value === x || o.text === x)) filter.add(new Option(x,x));
  });
  if (typeof updateCounts === "function") updateCounts();

  window.makePost = function() {
    const value = document.getElementById("makerText").value.trim();
    if (!value) return alert("اكتب نص المنشور أولاً.");
    const title = document.getElementById("makerTitle").value.trim() || document.getElementById("makerType").value;
    const footer = document.getElementById("makerFooter").value.trim();
    const finalText = title + "\n\n" + value + (footer ? "\n\n" + footer : "");
    if (data.mine.some(p => String(p.text||"").trim() === finalText.trim())) return alert("هذا المنشور محفوظ مسبقاً.");
    data.mine.unshift({id:crypto.randomUUID(),title,text:finalText,created:new Date().toLocaleString("ar")});
    save(); renderPosts(); showTab("posts"); alert("تم حفظ المنشور في منشوراتي.");
  };
  window.makeSeries = function() {
    const title = document.getElementById("seriesTitle").value.trim() || "سلسلة تذكيرية";
    const parts = document.getElementById("seriesText").value.split(/\n\s*\n/).map(x=>x.trim()).filter(Boolean);
    if (parts.length < 2) return alert("أدخل جزأين على الأقل وافصل بينهما بسطر فارغ.");
    const stamp = new Date().toLocaleString("ar");
    parts.forEach((part,i) => data.mine.unshift({id:crypto.randomUUID(),title:title+" — "+(i+1)+"/"+parts.length,text:part,created:stamp}));
    save(); renderPosts(); showTab("posts"); alert("تم حفظ "+parts.length+" أجزاء.");
  };
  function dayKey(){return "wazkr_wird_"+new Date().toLocaleDateString("en-CA")}
  window.renderWird = function() {
    const count = Number(localStorage.getItem(dayKey())||0);
    const goal = Math.max(1,Number(document.getElementById("wirdGoal").value||100));
    document.getElementById("wirdCount").textContent = count+" / "+goal;
    document.getElementById("wirdProgress").style.width = Math.min(100,count/goal*100)+"%";
  };
  window.changeWird = function(n){localStorage.setItem(dayKey(),String(Number(localStorage.getItem(dayKey())||0)+n));renderWird()};
  window.resetWird = function(){if(confirm("تصفير عداد الورد لهذا اليوم؟")){localStorage.removeItem(dayKey());renderWird()}};
  window.makePoster = function() {
    const textValue = document.getElementById("posterText").value.trim();
    if (!textValue) return alert("اكتب النص أولاً.");
    const canvas = document.getElementById("posterCanvas"), ctx = canvas.getContext("2d");
    const g = ctx.createLinearGradient(0,0,1080,1080); g.addColorStop(0,"#123d32"); g.addColorStop(1,"#28664f");
    ctx.fillStyle=g;ctx.fillRect(0,0,1080,1080);
    ctx.strokeStyle="#c6a45b";ctx.lineWidth=8;ctx.strokeRect(48,48,984,984);
    ctx.fillStyle="#f4e7c4";ctx.textAlign="center";ctx.font="bold 42px Tahoma";ctx.fillText("وَذَكِّرْ",540,150);
    ctx.fillStyle="#ffffff";ctx.font="bold 52px Tahoma";
    const words=textValue.split(/\s+/);let lines=[],line="";
    for(const word of words){const test=line?line+" "+word:word;if(ctx.measureText(test).width>850&&line){lines.push(line);line=word}else line=test}
    if(line)lines.push(line);
    const lineHeight=76;let y=540-(lines.length-1)*lineHeight/2;
    lines.slice(0,9).forEach(t=>{ctx.fillText(t,540,y,860);y+=lineHeight});
    ctx.fillStyle="#e6d6ad";ctx.font="32px Tahoma";ctx.fillText(document.getElementById("posterSign").value.trim()||"وَذَكِّرْ",540,920);
    const a=document.createElement("a");a.download="wazkr-card.png";a.href=canvas.toDataURL("image/png");a.click();
  };
  const oldUse = window.useAsPost;
  window.useAsPost = function(t) {
    if (data.mine.some(p => String(p.text||"").trim() === String(t||"").trim())) return alert("هذا النص موجود بالفعل في منشوراتك؛ تم منع التكرار.");
    oldUse(t);
  };
  const dateLabel = document.createElement("label");
  dateLabel.textContent = "تاريخ الموعد (اختياري)";
  const dateInput = document.createElement("input"); dateInput.type="date";dateInput.id="scheduleDate";
  const time = document.getElementById("scheduleTime");
  if(time && !document.getElementById("scheduleDate")){const timeLabel=time.previousElementSibling;time.parentNode.insertBefore(dateLabel,timeLabel);time.parentNode.insertBefore(dateInput,timeLabel)}
  const oldAdd = window.addSchedule;
  window.addSchedule = function(){
    const date=document.getElementById("scheduleDate")?.value||"";
    const before=data.schedules.length;oldAdd();
    if(data.schedules.length>before){data.schedules[data.schedules.length-1].date=date;save();renderSchedules()}
  };
  const oldRender = window.renderSchedules;
  window.renderSchedules = function(){
    oldRender();
    document.querySelectorAll("#scheduleList .card").forEach((card,i)=>{
      const item=data.schedules[i];if(item?.date){const p=card.querySelector(".muted");if(p&&!p.textContent.includes(item.date))p.textContent=item.date+" • "+p.textContent}
    });
  };
  const oldAddPost = window.addPost;
  window.addPost = function(){
    const value=document.getElementById("postText").value.trim();
    if(value && data.mine.some(p=>String(p.text||"").trim()===value)) return alert("هذا النص محفوظ مسبقاً؛ تم منع التكرار.");
    oldAddPost();
  };
  window.listenWazkr = function(){
    const value=document.getElementById("listenText").value.trim();
    if(!value) return alert("أدخل النص أولاً.");
    if(!("speechSynthesis" in window)) return alert("ميزة القراءة الصوتية غير مدعومة في هذا المتصفح.");
    speechSynthesis.cancel();
    const utterance=new SpeechSynthesisUtterance(value);utterance.lang="ar";utterance.rate=.9;speechSynthesis.speak(utterance);
  };
  window.stopWazkr = function(){if("speechSynthesis" in window)speechSynthesis.cancel()};
  renderWird();
})();