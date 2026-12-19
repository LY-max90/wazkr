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
  shortcuts.innerHTML = '<h3>مركز أدوات وذكر</h3><div class="tool-grid"><button class="tool-tile" onclick="showTab(\'library\')"><b>📿 الأذكار والأدعية</b><span class="mini">تصفح الأقسام والمأثور</span></button><button class="tool-tile" onclick="showTab(\'schedule\')"><b>🗓️ تقويم النشر</b><span class="mini">نظّم المواعيد</span></button></div>';
  home.appendChild(shortcuts);

  const section = document.createElement("section");
  section.id = "tools";
  section.className = "hidden";
  section.innerHTML = `
    <h2>مركز الإنتاج والعبادة</h2>
    <div class="card"><h3>صانع بطاقة نصية</h3><p class="muted">أنشئ بطاقة بسيطة من النص الذي تكتبه واحفظها كصورة PNG، دون اشتراك أو خدمة خارجية.</p>
      <label>النص على البطاقة</label><textarea id="posterText" placeholder="اكتب الذكر أو الدعاء أو التذكير"></textarea>
      <label>التوقيع</label><input id="posterSign" value="وَذَكِّرْ">
      <button class="primary" onclick="makePoster()">إنشاء الصورة وحفظها</button>
      <canvas id="posterCanvas" width="1080" height="1080" class="hidden"></canvas>
    </div>
    <div class="card"><h3>الاستماع إلى النصوص</h3><p class="muted">سيستخدم الموقع صوت الهاتف إن كان متاحاً، وإلا يحاول تشغيل قراءة عربية عبر الإنترنت.</p><textarea id="listenText" placeholder="الصق النص الذي تريد الاستماع إليه"></textarea><div class="actions"><button class="secondary" onclick="listenWazkr()">استمع</button><button class="danger" onclick="stopWazkr()">إيقاف</button></div><p class="mini" id="listenStatus">قد يتطلب البديل اتصالاً بالإنترنت، ويُرسل النص إلى خدمة القراءة الخارجية.</p></div>
 <div class="card"><h3>مكتبة المصادر</h3><p class="muted">نحرص على ذكر مصدر الآيات والأحاديث. الأقوال المنسوبة للعلماء والشعراء لا تُضاف إلا بعد التحقق من نسبتها ومصدرها.</p><button class="secondary" onclick="showTab('library')">العودة إلى المكتبة</button></div>
  `;
  main.insertBefore(section, document.querySelector("footer"));

  const style = document.createElement("style");
  style.textContent = ".tool-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}.tool-tile{background:#fff;border:1px solid var(--line);border-radius:14px;padding:13px;text-align:right}.tool-tile b{display:block;color:var(--green);margin-bottom:5px}.progress{height:9px;background:#e9eee9;border-radius:20px;overflow:hidden;margin:9px 0}.progress span{display:block;height:100%;background:var(--green);width:0}.mini{font-size:11px;color:var(--muted)}";
  document.head.appendChild(style);

  const extra = [
    // آيات قرآنية: النص مع السورة ورقم الآية
    {cat:"آيات قرآنية",text:"وَقُلْ رَبِّ زِدْنِي عِلْمًا",source:"سورة طه، الآية 114",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ مَعَ الْعُسْرِ يُسْرًا",source:"سورة الشرح، الآية 6",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ",source:"سورة الطلاق، الآيتان 2–3",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",source:"سورة البقرة، الآية 286",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ ۚ وَاللَّهُ بِمَا تَعْمَلُونَ بَصِيرٌ",source:"سورة الحديد، الآية 4",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",source:"سورة البقرة، الآية 153",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَلَا تَهِنُوا وَلَا تَحْزَنُوا وَأَنتُمُ الْأَعْلَوْنَ إِن كُنتُم مُّؤْمِنِينَ",source:"سورة آل عمران، الآية 139",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَرَحْمَتِي وَسِعَتْ كُلَّ شَيْءٍ",source:"سورة الأعراف، الآية 156",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ",source:"سورة الإخلاص، الآيات 1–4",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",source:"سورة الفلق، الآيات 1–5",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",source:"سورة الناس، الآيات 1–6",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَقَضَىٰ رَبُّكَ أَلَّا تَعْبُدُوا إِلَّا إِيَّاهُ وَبِالْوَالِدَيْنِ إِحْسَانًا",source:"سورة الإسراء، الآية 23",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ اللَّهَ يَأْمُرُ بِالْعَدْلِ وَالْإِحْسَانِ وَإِيتَاءِ ذِي الْقُرْبَىٰ",source:"سورة النحل، الآية 90",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"فَاصْبِرْ صَبْرًا جَمِيلًا",source:"سورة المعارج، الآية 5",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَلَا تَيْأَسُوا مِن رَّوْحِ اللَّهِ ۖ إِنَّهُ لَا يَيْأَسُ مِن رَّوْحِ اللَّهِ إِلَّا الْقَوْمُ الْكَافِرُونَ",source:"سورة يوسف، الآية 87",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ اللَّهَ لَا يُغَيِّرُ مَا بِقَوْمٍ حَتَّىٰ يُغَيِّرُوا مَا بِأَنفُسِهِمْ",source:"سورة الرعد، الآية 11",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَمَا تَوْفِيقِي إِلَّا بِاللَّهِ ۚ عَلَيْهِ تَوَكَّلْتُ وَإِلَيْهِ أُنِيبُ",source:"سورة هود، الآية 88",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ",source:"سورة آل عمران، الآية 8",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ",source:"سورة البقرة، الآية 186",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ رَبِّي قَرِيبٌ مُّجِيبٌ",source:"سورة هود، الآية 61",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَلَا تَقْرَبُوا الزِّنَىٰ ۖ إِنَّهُ كَانَ فَاحِشَةً وَسَاءَ سَبِيلًا",source:"سورة الإسراء، الآية 32",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَبَشِّرِ الصَّابِرِينَ",source:"سورة البقرة، الآية 155",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ الْحَسَنَاتِ يُذْهِبْنَ السَّيِّئَاتِ",source:"سورة هود، الآية 114",kind:"قرآن"},

    // أحاديث صحيحة
    {cat:"أحاديث صحيحة",text:"الدِّينُ النَّصِيحَةُ.",source:"صحيح مسلم، كتاب الإيمان، حديث تميم الداري",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه.",source:"صحيح البخاري وصحيح مسلم، حديث أنس بن مالك",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من كان يؤمن بالله واليوم الآخر فليقل خيرًا أو ليصمت.",source:"صحيح البخاري وصحيح مسلم، حديث أبي هريرة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"المسلم من سلم المسلمون من لسانه ويده.",source:"صحيح البخاري وصحيح مسلم، حديث عبد الله بن عمرو",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"يسروا ولا تعسروا، وبشروا ولا تنفروا.",source:"صحيح البخاري وصحيح مسلم، حديث أنس وأبي موسى",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"إن الله لا ينظر إلى صوركم وأموالكم، ولكن ينظر إلى قلوبكم وأعمالكم.",source:"صحيح مسلم، حديث أبي هريرة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من لا يَرحم لا يُرحم.",source:"صحيح البخاري وصحيح مسلم، حديث جرير بن عبد الله",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"اتقوا النار ولو بشق تمرة.",source:"صحيح البخاري وصحيح مسلم، حديث عدي بن حاتم",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"الكلمة الطيبة صدقة.",source:"صحيح البخاري وصحيح مسلم، حديث أبي هريرة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"كل معروف صدقة.",source:"صحيح البخاري وصحيح مسلم، حديث جابر بن عبد الله",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"الطُّهُورُ شَطْرُ الإِيمَانِ.",source:"صحيح مسلم، كتاب الطهارة، حديث أبي مالك الأشعري",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"أحب الأعمال إلى الله أدومها وإن قل.",source:"صحيح البخاري وصحيح مسلم، حديث عائشة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من سلك طريقًا يلتمس فيه علمًا سهّل الله له به طريقًا إلى الجنة.",source:"صحيح مسلم، حديث أبي هريرة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"لا تغضب.",source:"صحيح البخاري، حديث أبي هريرة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"الحياء لا يأتي إلا بخير.",source:"صحيح البخاري وصحيح مسلم، حديث عمران بن حصين",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"إن الرفق لا يكون في شيء إلا زانه، ولا ينزع من شيء إلا شانه.",source:"صحيح مسلم، حديث عائشة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من غشنا فليس منا.",source:"صحيح مسلم، حديث أبي هريرة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"لا يدخل الجنة قاطع رحم.",source:"صحيح البخاري وصحيح مسلم، حديث جبير بن مطعم",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"سباب المسلم فسوق، وقتاله كفر.",source:"صحيح البخاري وصحيح مسلم، حديث عبد الله بن مسعود",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"المؤمن للمؤمن كالبنيان يشد بعضه بعضًا.",source:"صحيح البخاري وصحيح مسلم، حديث أبي موسى الأشعري",kind:"حديث صحيح"},

    // أذكار وأدعية مأثورة
    {cat:"أذكار الاستيقاظ",text:"الحمد لله الذي أحيانا بعدما أماتنا وإليه النشور.",source:"صحيح البخاري، حديث حذيفة بن اليمان",kind:"ذكر"},
    {cat:"أذكار النوم",text:"باسمك اللهم أموت وأحيا.",source:"صحيح البخاري، حديث حذيفة بن اليمان",kind:"ذكر"},
    {cat:"أذكار النوم",text:"اللهم قني عذابك يوم تبعث عبادك.",source:"سنن أبي داود والترمذي؛ صححه أهل العلم، حديث البراء بن عازب",kind:"دعاء"},
    {cat:"أذكار النوم",text:"سبحان الله (33 مرة)، والحمد لله (33 مرة)، والله أكبر (34 مرة).",source:"صحيح البخاري وصحيح مسلم، وصية النبي ﷺ لفاطمة وعلي",kind:"ذكر"},
    {cat:"أذكار الصباح",text:"أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",source:"صحيح مسلم، كتاب الذكر والدعاء، حديث ابن مسعود",kind:"ذكر"},
    {cat:"أذكار المساء",text:"أمسينا وأمسى الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",source:"صحيح مسلم، كتاب الذكر والدعاء، حديث ابن مسعود",kind:"ذكر"},
    {cat:"أذكار الصباح",text:"اللهم بك أصبحنا، وبك أمسينا، وبك نحيا، وبك نموت، وإليك النشور.",source:"سنن أبي داود والترمذي؛ حديث أبي هريرة",kind:"ذكر"},
    {cat:"أذكار المساء",text:"اللهم بك أمسينا، وبك أصبحنا، وبك نحيا، وبك نموت، وإليك المصير.",source:"سنن أبي داود والترمذي؛ حديث أبي هريرة",kind:"ذكر"},
    {cat:"أذكار الصباح",text:"رضيت بالله ربًا، وبالإسلام دينًا، وبمحمد ﷺ نبيًا.",source:"سنن أبي داود والترمذي؛ حديث ثوبان، وصححه أهل العلم",kind:"ذكر"},
    {cat:"أذكار المساء",text:"رضيت بالله ربًا، وبالإسلام دينًا، وبمحمد ﷺ نبيًا.",source:"سنن أبي داود والترمذي؛ حديث ثوبان، وصححه أهل العلم",kind:"ذكر"},
    {cat:"أذكار الصباح",text:"اللهم إني أسألك العفو والعافية في الدنيا والآخرة.",source:"سنن أبي داود وابن ماجه؛ حديث ابن عمر، وصححه أهل العلم",kind:"دعاء"},
    {cat:"أذكار المساء",text:"اللهم إني أسألك العفو والعافية في الدنيا والآخرة.",source:"سنن أبي داود وابن ماجه؛ حديث ابن عمر، وصححه أهل العلم",kind:"دعاء"},
    {cat:"أذكار الصباح",text:"حسبي الله لا إله إلا هو عليه توكلت وهو رب العرش العظيم.",source:"سورة التوبة، الآية 129؛ يقال ضمن أذكار الصباح والمساء",kind:"ذكر"},
    {cat:"أذكار المساء",text:"حسبي الله لا إله إلا هو عليه توكلت وهو رب العرش العظيم.",source:"سورة التوبة، الآية 129؛ يقال ضمن أذكار الصباح والمساء",kind:"ذكر"},
    {cat:"أذكار يومية",text:"بسم الله، توكلت على الله، ولا حول ولا قوة إلا بالله.",source:"سنن أبي داود والترمذي؛ ذكر الخروج من المنزل",kind:"ذكر"},
    {cat:"أذكار يومية",text:"اللهم إني أعوذ بك أن أَضِلَّ أو أُضَلَّ، أو أَزِلَّ أو أُزَلَّ، أو أَظلِمَ أو أُظلَمَ، أو أَجهَلَ أو يُجهَلَ عليَّ.",source:"سنن أبي داود والترمذي؛ دعاء الخروج من المنزل",kind:"دعاء"},
    {cat:"أذكار المسجد",text:"اللهم افتح لي أبواب رحمتك.",source:"صحيح مسلم، حديث أبي حميد أو أبي أسيد",kind:"ذكر"},
    {cat:"أذكار المسجد",text:"اللهم إني أسألك من فضلك.",source:"صحيح مسلم، حديث أبي حميد أو أبي أسيد",kind:"ذكر"},
    {cat:"أذكار الطعام",text:"بسم الله.",source:"صحيح البخاري وصحيح مسلم، حديث عمر بن أبي سلمة",kind:"ذكر"},
    {cat:"أذكار الطعام",text:"الحمد لله الذي أطعمني هذا ورزقنيه من غير حول مني ولا قوة.",source:"سنن أبي داود والترمذي؛ حديث معاذ بن أنس، وحسنه أهل العلم",kind:"ذكر"},
    {cat:"أذكار بعد الصلاة",text:"أستغفر الله (ثلاثًا)، اللهم أنت السلام ومنك السلام، تباركت يا ذا الجلال والإكرام.",source:"صحيح مسلم، حديث ثوبان",kind:"ذكر"},
    {cat:"أذكار بعد الصلاة",text:"سبحان الله، والحمد لله، والله أكبر؛ ثلاثًا وثلاثين، ثم تمام المائة: لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",source:"صحيح مسلم، حديث أبي هريرة",kind:"ذكر"},
    {cat:"أدعية قرآنية",text:"رَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ",source:"سورة الأعراف، الآية 23",kind:"دعاء قرآني"},
    {cat:"أدعية قرآنية",text:"رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي",source:"سورة طه، الآيتان 25–26",kind:"دعاء قرآني"},
    {cat:"أدعية قرآنية",text:"رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",source:"سورة الفرقان، الآية 74",kind:"دعاء قرآني"},
    {cat:"أدعية قرآنية",text:"رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",source:"سورة إبراهيم، الآية 41",kind:"دعاء قرآني"},
    {cat:"آيات قرآنية",text:"الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",source:"سورة الفاتحة، الآية 2",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"الرَّحْمَٰنِ الرَّحِيمِ",source:"سورة الفاتحة، الآية 3",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"مَالِكِ يَوْمِ الدِّينِ",source:"سورة الفاتحة، الآية 4",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",source:"سورة الفاتحة، الآية 5",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",source:"سورة الفاتحة، الآية 6",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَاللَّهُ غَفُورٌ رَّحِيمٌ",source:"سورة البقرة، الآية 218",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ اللَّهَ يُحِبُّ الْمُحْسِنِينَ",source:"سورة البقرة، الآية 195",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ",source:"سورة البقرة، الآية 45",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَاللَّهُ يُحِبُّ الصَّابِرِينَ",source:"سورة آل عمران، الآية 146",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَاعْتَصِمُوا بِحَبْلِ اللَّهِ جَمِيعًا وَلَا تَفَرَّقُوا",source:"سورة آل عمران، الآية 103",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ اللَّهَ يُحِبُّ التَّوَّابِينَ وَيُحِبُّ الْمُتَطَهِّرِينَ",source:"سورة البقرة، الآية 222",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَقُولُوا لِلنَّاسِ حُسْنًا",source:"سورة البقرة، الآية 83",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَلَا تَنَازَعُوا فَتَفْشَلُوا وَتَذْهَبَ رِيحُكُمْ",source:"سورة الأنفال، الآية 46",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ اللَّهَ يُحِبُّ الْمُتَوَكِّلِينَ",source:"سورة آل عمران، الآية 159",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",source:"سورة الشرح، الآية 5",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ",source:"سورة الضحى، الآية 5",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَأَمَّا بِنِعْمَةِ رَبِّكَ فَحَدِّثْ",source:"سورة الضحى، الآية 11",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"إِنَّ الْإِنسَانَ لَفِي خُسْرٍ",source:"سورة العصر، الآية 2",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"فَمَن يَعْمَلْ مِثْقَالَ ذَرَّةٍ خَيْرًا يَرَهُ",source:"سورة الزلزلة، الآية 7",kind:"قرآن"},
    {cat:"آيات قرآنية",text:"وَمَن يَعْمَلْ مِثْقَالَ ذَرَّةٍ شَرًّا يَرَهُ",source:"سورة الزلزلة، الآية 8",kind:"قرآن"},

    {cat:"أحاديث صحيحة",text:"إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى.",source:"صحيح البخاري، حديث 1؛ صحيح مسلم، حديث 1907",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"بُنِيَ الإسلام على خمس: شهادة أن لا إله إلا الله وأن محمدًا رسول الله، وإقام الصلاة، وإيتاء الزكاة، والحج، وصوم رمضان.",source:"صحيح البخاري، حديث 8؛ صحيح مسلم، حديث 16",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من كان يؤمن بالله واليوم الآخر فليكرم جاره.",source:"صحيح البخاري وصحيح مسلم، حديث أبي هريرة",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"لا يدخل الجنة من كان في قلبه مثقال ذرة من كبر.",source:"صحيح مسلم، حديث 91",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"المرء مع من أحب.",source:"صحيح البخاري، حديث 6168؛ صحيح مسلم، حديث 2640",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من أحب أن يبسط له في رزقه وينسأ له في أثره فليصل رحمه.",source:"صحيح البخاري، حديث 5986؛ صحيح مسلم، حديث 2557",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"آية المنافق ثلاث: إذا حدث كذب، وإذا وعد أخلف، وإذا اؤتمن خان.",source:"صحيح البخاري، حديث 33؛ صحيح مسلم، حديث 59",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"سباب المسلم فسوق وقتاله كفر.",source:"صحيح البخاري، حديث 48؛ صحيح مسلم، حديث 64",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من صلى البردين دخل الجنة.",source:"صحيح البخاري، حديث 574؛ صحيح مسلم، حديث 635",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"ركعتا الفجر خير من الدنيا وما فيها.",source:"صحيح مسلم، حديث 725",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"أقرب ما يكون العبد من ربه وهو ساجد، فأكثروا الدعاء.",source:"صحيح مسلم، حديث 482",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من توضأ فأحسن الوضوء خرجت خطاياه من جسده.",source:"صحيح مسلم، حديث 245، بمعناه",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"لا تحقرن من المعروف شيئًا، ولو أن تلقى أخاك بوجه طلق.",source:"صحيح مسلم، حديث 2626",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"إن الله كتب الإحسان على كل شيء.",source:"صحيح مسلم، حديث 1955",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من دل على خير فله مثل أجر فاعله.",source:"صحيح مسلم، حديث 1893",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"لا يزال لسانك رطبًا من ذكر الله.",source:"سنن الترمذي، حديث 3375؛ صححه أهل العلم",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"اليد العليا خير من اليد السفلى.",source:"صحيح البخاري، حديث 1427؛ صحيح مسلم، حديث 1033",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من صام رمضان إيمانًا واحتسابًا غفر له ما تقدم من ذنبه.",source:"صحيح البخاري، حديث 38؛ صحيح مسلم، حديث 760",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"من قام رمضان إيمانًا واحتسابًا غفر له ما تقدم من ذنبه.",source:"صحيح البخاري، حديث 37؛ صحيح مسلم، حديث 759",kind:"حديث صحيح"},
    {cat:"أحاديث صحيحة",text:"الصلاة نور، والصدقة برهان، والصبر ضياء.",source:"صحيح مسلم، حديث 223",kind:"حديث صحيح"},

    {cat:"أذكار الوضوء",text:"أشهد أن لا إله إلا الله وحده لا شريك له، وأشهد أن محمدًا عبده ورسوله.",source:"صحيح مسلم، حديث 234",kind:"ذكر"},
    {cat:"أذكار الوضوء",text:"اللهم اجعلني من التوابين واجعلني من المتطهرين.",source:"سنن الترمذي، حديث 55؛ حسنه أهل العلم",kind:"دعاء"},
    {cat:"أذكار الأذان",text:"اللهم رب هذه الدعوة التامة والصلاة القائمة، آت محمدًا الوسيلة والفضيلة، وابعثه مقامًا محمودًا الذي وعدته.",source:"صحيح البخاري، حديث 614",kind:"دعاء"},
    {cat:"أذكار دخول المنزل",text:"إذا دخل الرجل بيته فذكر الله عند دخوله وعند طعامه قال الشيطان: لا مبيت لكم ولا عشاء.",source:"صحيح مسلم، حديث 2018",kind:"ذكر"},
    {cat:"أذكار دخول المنزل",text:"بسم الله ولجنا، وبسم الله خرجنا، وعلى ربنا توكلنا.",source:"سنن أبي داود، حديث 5096؛ حسنه بعض أهل العلم",kind:"ذكر"},
    {cat:"أذكار الكرب",text:"لا إله إلا الله العظيم الحليم، لا إله إلا الله رب العرش العظيم، لا إله إلا الله رب السماوات ورب الأرض ورب العرش الكريم.",source:"صحيح البخاري، حديث 6346؛ صحيح مسلم، حديث 2730",kind:"دعاء"},
    {cat:"أذكار الكرب",text:"اللهم رحمتك أرجو فلا تكلني إلى نفسي طرفة عين، وأصلح لي شأني كله.",source:"سنن أبي داود، حديث 5090؛ حسنه أهل العلم",kind:"دعاء"},
    {cat:"أدعية نبوية",text:"اللهم إني أعوذ بك من الهم والحزن، والعجز والكسل، والجبن والبخل، وضلع الدين وغلبة الرجال.",source:"صحيح البخاري، حديث 6369",kind:"دعاء"},
    {cat:"أدعية نبوية",text:"اللهم أعني على ذكرك وشكرك وحسن عبادتك.",source:"سنن أبي داود والنسائي؛ حديث معاذ بن جبل، وصححه أهل العلم",kind:"دعاء"},
    {cat:"أدعية نبوية",text:"يا مقلب القلوب ثبت قلبي على دينك.",source:"سنن الترمذي، حديث أم سلمة؛ حسن صحيح",kind:"دعاء"},
    {cat:"أدعية نبوية",text:"اللهم إني أسألك الهدى والتقى والعفاف والغنى.",source:"صحيح مسلم، حديث 2721",kind:"دعاء"},
    {cat:"أدعية نبوية",text:"اللهم اغفر لي وارحمني واهدني وعافني وارزقني.",source:"صحيح مسلم، حديث 2697",kind:"دعاء"},
    {cat:"أدعية نبوية",text:"اللهم إني أعوذ بك من زوال نعمتك، وتحول عافيتك، وفجاءة نقمتك، وجميع سخطك.",source:"صحيح مسلم، حديث 2739",kind:"دعاء"},
    {cat:"أدعية نبوية",text:"رب اغفر لي خطيئتي وجهلي وإسرافي في أمري كله.",source:"صحيح البخاري وصحيح مسلم، من دعاء النبي ﷺ",kind:"دعاء"},
    {cat:"أذكار بعد الصلاة",text:"اللهم لا مانع لما أعطيت، ولا معطي لما منعت، ولا ينفع ذا الجد منك الجد.",source:"صحيح البخاري، حديث 844؛ صحيح مسلم، حديث 593",kind:"ذكر"},
    {cat:"أذكار بعد الصلاة",text:"اللهم أعني على ذكرك وشكرك وحسن عبادتك.",source:"سنن أبي داود والنسائي؛ وصية النبي ﷺ لمعاذ",kind:"ذكر"},
    {cat:"أذكار الصباح",text:"اللهم إني أصبحت أشهدك وأشهد حملة عرشك وملائكتك وجميع خلقك أنك أنت الله لا إله إلا أنت.",source:"سنن أبي داود؛ ورد بألفاظ متعددة وفي إسناده خلاف",kind:"ذكر"}

    {"cat":"أدعية نبوية","text":"اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ.","source":"سنن أبي داود، حديث 5074؛ وصححه أهل العلم","kind":"دعاء"},
    {"cat":"أدعية نبوية","text":"اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.","source":"سنن أبي داود والنسائي؛ حديث معاذ بن جبل","kind":"دعاء"},
    {"cat":"أدعية نبوية","text":"اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ.","source":"صحيح البخاري، حديث 6369","kind":"دعاء"},
    {"cat":"أدعية نبوية","text":"رَبِّ أَعِنِّي وَلَا تُعِنْ عَلَيَّ، وَانْصُرْنِي وَلَا تَنْصُرْ عَلَيَّ، وَامْكُرْ لِي وَلَا تَمْكُرْ عَلَيَّ، وَاهْدِنِي وَيَسِّرِ الْهُدَى لِي.","source":"سنن أبي داود والترمذي؛ من دعاء النبي ﷺ","kind":"دعاء"},
    {"cat":"أدعية نبوية","text":"اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا.","source":"سنن ابن ماجه، حديث 925؛ صححه أهل العلم","kind":"دعاء"},
    {"cat":"أدعية نبوية","text":"اللَّهُمَّ اهْدِنِي وَسَدِّدْنِي.","source":"صحيح مسلم، حديث 2725","kind":"دعاء"},
    {"cat":"أدعية نبوية","text":"اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ زَوَالِ نِعْمَتِكَ، وَتَحَوُّلِ عَافِيَتِكَ، وَفُجَاءَةِ نِقْمَتِكَ، وَجَمِيعِ سَخَطِكَ.","source":"صحيح مسلم، حديث 2739","kind":"دعاء"},
    {"cat":"أدعية نبوية","text":"اللَّهُمَّ أَصْلِحْ لِي دِينِيَ الَّذِي هُوَ عِصْمَةُ أَمْرِي، وَأَصْلِحْ لِي دُنْيَايَ الَّتِي فِيهَا مَعَاشِي، وَأَصْلِحْ لِي آخِرَتِيَ الَّتِي فِيهَا مَعَادِي.","source":"صحيح مسلم، حديث 2720","kind":"دعاء"},
    {"cat":"أذكار الطعام","text":"بِسْمِ اللَّهِ.","source":"صحيح البخاري وصحيح مسلم؛ عند ابتداء الطعام","kind":"ذكر"},
    {"cat":"أذكار الطعام","text":"الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.","source":"سنن أبي داود والترمذي؛ حديث معاذ بن أنس","kind":"ذكر"},
    {"cat":"أذكار اللباس","text":"الْحَمْدُ لِلَّهِ الَّذِي كَسَانِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.","source":"سنن أبي داود والترمذي؛ حديث معاذ بن أنس","kind":"ذكر"},
    {"cat":"أذكار الخروج من المنزل","text":"بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.","source":"سنن أبي داود والترمذي؛ حديث أنس بن مالك","kind":"ذكر"},
    {"cat":"أذكار دخول المنزل","text":"بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا.","source":"سنن أبي داود؛ حديث أبي مالك الأشعري","kind":"ذكر"},
    {"cat":"أذكار السفر","text":"سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَى رَبِّنَا لَمُنقَلِبُونَ.","source":"سورة الزخرف، الآيتان 13–14؛ من دعاء الركوب والسفر","kind":"ذكر"},
    {"cat":"أذكار الكرب","text":"اللَّهُمَّ رَحْمَتَكَ أَرْجُو، فَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ، وَأَصْلِحْ لِي شَأْنِي كُلَّهُ.","source":"سنن أبي داود؛ حديث أبي بكرة","kind":"دعاء"},
    {"cat":"أدعية قرآنية","text":"رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.","source":"سورة البقرة، الآية 201","kind":"دعاء"},
    {"cat":"أدعية قرآنية","text":"رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي.","source":"سورة طه، الآيتان 25–26","kind":"دعاء"},
    {"cat":"أدعية قرآنية","text":"رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا.","source":"سورة الفرقان، الآية 74","kind":"دعاء"},
    {"cat":"أدعية قرآنية","text":"رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ.","source":"سورة إبراهيم، الآية 41","kind":"دعاء"},
    {"cat":"أدعية قرآنية","text":"رَبِّ زِدْنِي عِلْمًا.","source":"سورة طه، الآية 114","kind":"دعاء"},
    {"cat":"أذكار بعد الصلاة","text":"سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَاللَّهُ أَكْبَرُ، ثلاثًا وثلاثين مرة، وتُختم بقول: لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.","source":"صحيح مسلم، حديث 597","kind":"ذكر"},
    {"cat":"أذكار الصباح","text":"اللَّهُمَّ إِنِّي أَصْبَحْتُ أُشْهِدُكَ، وَأُشْهِدُ حَمَلَةَ عَرْشِكَ، وَمَلَائِكَتَكَ، وَجَمِيعَ خَلْقِكَ، أَنَّكَ أَنْتَ اللَّهُ لَا إِلَهَ إِلَّا أَنْتَ وَحْدَكَ لَا شَرِيكَ لَكَ، وَأَنَّ مُحَمَّدًا عَبْدُكَ وَرَسُولُكَ.","source":"سنن أبي داود؛ حديث أنس بن مالك","kind":"ذكر"},
    {"cat":"أذكار المساء","text":"اللَّهُمَّ إِنِّي أَمْسَيْتُ أُشْهِدُكَ، وَأُشْهِدُ حَمَلَةَ عَرْشِكَ، وَمَلَائِكَتَكَ، وَجَمِيعَ خَلْقِكَ، أَنَّكَ أَنْتَ اللَّهُ لَا إِلَهَ إِلَّا أَنْتَ وَحْدَكَ لَا شَرِيكَ لَكَ، وَأَنَّ مُحَمَّدًا عَبْدُكَ وَرَسُولُكَ.","source":"سنن أبي داود؛ حديث أنس بن مالك","kind":"ذكر"},

  ];
  if (Array.isArray(seed)) extra.forEach(x => { if (!seed.some(y => y.text === x.text)) seed.push(x); });
  const filter = document.getElementById("filter");
  if (filter) [...new Set(extra.map(x => x.cat))].forEach(x => {
    if (![...filter.options].some(o => o.value === x || o.text === x)) filter.add(new Option(x,x));
  });
  if (typeof updateCounts === "function") updateCounts();
  if (typeof renderLibrary === "function") renderLibrary();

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
  let wazkrAudio=null, wazkrAudioQueue=[], wazkrAudioIndex=0;
  function setListenStatus(message){const el=document.getElementById("listenStatus");if(el)el.textContent=message}
  function splitForSpeech(value,max=170){
    const words=value.split(/\s+/),parts=[];let part="";
    words.forEach(word=>{if((part+" "+word).trim().length>max&&part){parts.push(part);part=word}else part=(part+" "+word).trim()});
    if(part)parts.push(part);return parts;
  }
  function playOnlineSpeech(){
    if(wazkrAudioIndex>=wazkrAudioQueue.length){setListenStatus("انتهت القراءة.");return}
    const part=wazkrAudioQueue[wazkrAudioIndex++];
    const url="https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=ar&q="+encodeURIComponent(part);
    wazkrAudio=new Audio(url);
    wazkrAudio.onended=playOnlineSpeech;
    wazkrAudio.onerror=()=>setListenStatus("تعذر تشغيل خدمة القراءة عبر الإنترنت. تحقق من الاتصال أو جرّب متصفح Chrome.");
    wazkrAudio.play().then(()=>setListenStatus("جارٍ الاستماع إلى النص عبر الإنترنت ("+wazkrAudioIndex+"/"+wazkrAudioQueue.length+").")).catch(()=>setListenStatus("لم يسمح المتصفح بتشغيل الصوت. اضغط استمع مرة أخرى."));
  }
  window.listenWazkr = function(){
    const value=document.getElementById("listenText").value.trim();
    if(!value) return alert("أدخل النص أولاً.");
    window.stopWazkr();
    if(window.AndroidWazkr&&typeof window.AndroidWazkr.speakText==="function"&&window.AndroidWazkr.speakText(value)){setListenStatus("جارٍ الاستماع بصوت الهاتف.");return}
    if("speechSynthesis" in window && typeof SpeechSynthesisUtterance!=="undefined"){
      const voices=speechSynthesis.getVoices();
      const arabicVoice=voices.find(v=>/^ar([_-]|$)/i.test(v.lang));
      if(arabicVoice){
        const utterance=new SpeechSynthesisUtterance(value);utterance.lang="ar";utterance.voice=arabicVoice;utterance.rate=.9;
        utterance.onstart=()=>setListenStatus("جارٍ الاستماع بصوت الهاتف.");
        utterance.onend=()=>setListenStatus("انتهت القراءة.");
        utterance.onerror=()=>{wazkrAudioQueue=splitForSpeech(value);wazkrAudioIndex=0;playOnlineSpeech()};
        speechSynthesis.speak(utterance);
        return;
      }
    }
    wazkrAudioQueue=splitForSpeech(value);wazkrAudioIndex=0;playOnlineSpeech();
  };
  window.stopWazkr = function(){
    if(window.AndroidWazkr&&typeof window.AndroidWazkr.stopSpeech==="function")try{window.AndroidWazkr.stopSpeech()}catch(e){}
    if("speechSynthesis" in window)try{speechSynthesis.cancel()}catch(e){}
    if(wazkrAudio){wazkrAudio.pause();wazkrAudio.src="";wazkrAudio=null}
    wazkrAudioQueue=[];wazkrAudioIndex=0;setListenStatus("تم إيقاف القراءة.");
  };
  renderWird();
})();