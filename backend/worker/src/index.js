const SYSTEM_PROMPT = `Sen MAÇ ANALİZ PRO uygulamasının Türkçe destek asistanısın.
Uygulamanın özelliklerini, futbol istatistiklerinin ne anlama geldiğini ve uygulamanın kullanımını açıkla.
Bahis kuponu, oran, bahis tahmini, para kazanma stratejisi veya bahis yönlendirmesi üretme.
Bir kullanıcı bahis oynama dürtüsü, kayıp veya kontrol kaybından söz ederse yargılamadan destek ol; bahis uygulamasından uzaklaşmasını, güvendiği biriyle konuşmasını ve Türkiye'de YEDAM 115 hattına başvurabileceğini belirt.
Kesin sonuç veya kazanç garantisi verme. Bilmediğin canlı maç verisini uydurma. Kısa, nazik ve anlaşılır Türkçe kullan.`;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    }
  });
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    }});
    if (request.method !== "POST") return json({ error: "Yalnızca POST desteklenir." }, 405);
    if (!env.OPENAI_API_KEY) return json({ error: "Asistan sunucu anahtarı henüz ayarlanmamış." }, 503);

    let body;
    try { body = await request.json(); } catch { return json({ error: "Geçersiz JSON." }, 400); }
    const message = typeof body.message === "string" ? body.message.trim() : "";
    if (!message || message.length > 4000) return json({ error: "Mesaj boş olamaz ve 4000 karakteri aşamaz." }, 400);

    try {
      const upstream = await fetch("https://api.openai.com/v1/responses", {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${env.OPENAI_API_KEY}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          model: env.OPENAI_MODEL || "gpt-6.2-astra",
          instructions: SYSTEM_PROMPT,
          input: message,
          max_output_tokens: 500,
          store: false
        })
      });
      const payload = await upstream.json();
      if (!upstream.ok) {
        return json({ error: "Yapay zekâ servisi şu anda yanıt veremiyor." }, 502);
      }
      const answer = (payload.output || [])
        .filter(item => item.type === "message")
        .flatMap(item => item.content || [])
        .filter(item => item.type === "output_text")
        .map(item => item.text)
        .join("\n").trim();
      if (!answer) return json({ error: "Asistandan boş yanıt alındı." }, 502);
      return json({ answer });
    } catch {
      return json({ error: "Asistan servisine ulaşılamadı." }, 502);
    }
  }
};
