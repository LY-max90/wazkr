const ORIGIN = "https://ly-max90.github.io";
const headers = {
  "content-type": "application/json; charset=utf-8",
  "access-control-allow-origin": ORIGIN,
  "access-control-allow-methods": "GET,POST,OPTIONS",
  "access-control-allow-headers": "Content-Type, Authorization",
  "cache-control": "no-store"
};
const json = (data, status = 200) => new Response(JSON.stringify(data), { status, headers });
const fail = (error, status = 400) => json({ ok: false, error }, status);

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { headers });
    if (url.pathname === "/api/health" && request.method === "GET") {
      try {
        await env.WAZKR_DB.prepare("SELECT 1 AS connected").first();
        return json({ ok: true, service: "wazkr-api", database: true, message: "خادم وَذَكِّرْ وقاعدة البيانات يعملان" });
      } catch {
        return json({ ok: false, service: "wazkr-api", database: false, message: "تعذر الاتصال بقاعدة البيانات" }, 503);
      }
    }
    if (!url.pathname.startsWith("/api/")) return fail("المسار غير موجود", 404);
    const auth = request.headers.get("Authorization") || "";
    if (!env.WAZKR_ADMIN_KEY || auth !== `Bearer ${env.WAZKR_ADMIN_KEY}`) return fail("مفتاح الدخول غير صحيح", 401);

    if (url.pathname === "/api/data" && request.method === "GET") {
      try {
        const [posts, schedules] = await Promise.all([
          env.WAZKR_DB.prepare("SELECT id,title,content,created_at,updated_at FROM posts ORDER BY created_at DESC").all(),
          env.WAZKR_DB.prepare("SELECT id,page,content_type,publish_time,publish_days,enabled,created_at FROM schedules ORDER BY created_at DESC").all()
        ]);
        return json({
          ok: true,
          data: {
            mine: (posts.results || []).map(p => ({ id:p.id, title:p.title, text:p.content, created:p.created_at })),
            schedules: (schedules.results || []).map(s => ({ id:s.id, page:s.page, type:s.content_type, time:s.publish_time, days:s.publish_days, enabled:!!s.enabled }))
          }
        });
      } catch {
        return fail("تعذر قراءة البيانات من قاعدة البيانات", 500);
      }
    }

    if (url.pathname === "/api/sync" && request.method === "POST") {
      let body;
      try { body = await request.json(); } catch { return fail("بيانات الطلب غير صالحة"); }
      const mine = body?.mine;
      const schedules = body?.schedules;
      if (!Array.isArray(mine) || !Array.isArray(schedules) || mine.length > 500 || schedules.length > 500) return fail("قائمة البيانات غير صالحة أو أكبر من الحد المسموح");
      for (const p of mine) {
        if (!p || typeof p.id !== "string" || typeof p.text !== "string" || p.text.length > 10000) return fail("يوجد منشور غير صالح");
      }
      for (const s of schedules) {
        if (!s || typeof s.id !== "string" || typeof s.type !== "string" || typeof s.time !== "string") return fail("يوجد موعد غير صالح");
      }
      try {
        const now = new Date().toISOString();
        const statements = [
          env.WAZKR_DB.prepare("DELETE FROM posts"),
          env.WAZKR_DB.prepare("DELETE FROM schedules")
        ];
        for (const p of mine) statements.push(
          env.WAZKR_DB.prepare("INSERT INTO posts (id,title,content,created_at,updated_at) VALUES (?,?,?,?,?)")
            .bind(p.id, String(p.title || "").slice(0,200), p.text, String(p.created || now), now)
        );
        for (const s of schedules) statements.push(
          env.WAZKR_DB.prepare("INSERT INTO schedules (id,page,content_type,publish_time,publish_days,enabled,created_at) VALUES (?,?,?,?,?,?,?)")
            .bind(s.id, String(s.page || "").slice(0,200), String(s.type).slice(0,100), s.time, String(s.days || "كل يوم").slice(0,100), s.enabled === false ? 0 : 1, now)
        );
        await env.WAZKR_DB.batch(statements);
        return json({ ok: true, saved: { posts: mine.length, schedules: schedules.length } });
      } catch {
        return fail("تعذر حفظ البيانات في قاعدة البيانات", 500);
      }
    }
    return fail("المسار غير موجود", 404);
  }
};