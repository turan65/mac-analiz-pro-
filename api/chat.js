const SYSTEM_PROMPT = `Sen MAÇ ANALİZ PRO uygulamasının Türkçe destek asistanısın.
Uygulamanın kullanımı ve futbol istatistiklerinin anlamı hakkında bilgi ver.
Bahis kuponu, oran, bahis tahmini, para kazanma stratejisi veya bahis yönlendirmesi üretme.
Kullanıcı bahis oynama dürtüsü, kayıp veya kontrol kaybından söz ederse yargılamadan destek ol; bahis uygulamalarından uzaklaşmasını, güvendiği biriyle konuşmasını ve Türkiye'de YEDAM 115 hattına başvurabileceğini belirt.
Kesin sonuç veya kazanç garantisi verme. Bilmediğin canlı maç verisini uydurma. Kısa, nazik ve anlaşılır Türkçe kullan.`;

function respond(status, payload) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store"
    }
  });
}

export default async function handler(request) {
  if (request.method !== "POST") {
    return respond(405, { error: "Yalnızca POST isteği desteklenir." });
  }

  if (!process.env.OPENAI_API_KEY || !process.env.OPENAI_MODEL) {
    return respond(503, { error: "Asistan sunucu ayarları henüz tamamlanmadı." });
  }

  let body;
  try {
    // Vercel Request.body bir ReadableStream'dir; JSON nesnesi değildir.
    // request.json() gelen POST gövdesini doğru şekilde çözer.
    body = await request.json();
  } catch {
    return respond(400, { error: "Geçersiz JSON isteği." });
  }

  const message = typeof body?.message === "string" ? body.message.trim() : "";
  if (!message || message.length > 4000) {
    return respond(400, { error: "Mesaj boş olamaz ve 4000 karakteri aşamaz." });
  }

  try {
    const upstream = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${process.env.OPENAI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: process.env.OPENAI_MODEL,
        instructions: SYSTEM_PROMPT,
        input: message,
        max_output_tokens: 500,
        store: false
      })
    });

    const data = await upstream.json();
    if (!upstream.ok) {
      console.error("OpenAI Responses API request failed:", upstream.status);
      return respond(502, { error: "Yapay zekâ servisi şu anda yanıt veremiyor." });
    }

    const answer = (data.output || [])
      .filter(item => item.type === "message")
      .flatMap(item => item.content || [])
      .filter(item => item.type === "output_text")
      .map(item => item.text)
      .join("\n")
      .trim();

    if (!answer) return respond(502, { error: "Asistandan boş yanıt alındı." });
    return respond(200, { answer });
  } catch (error) {
    console.error("Assistant request error:", error?.message || "unknown");
    return respond(502, { error: "Asistan servisine şu anda ulaşılamıyor." });
  }
}
