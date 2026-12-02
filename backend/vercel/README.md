# Vercel AI destek servisi — MAÇ ANALİZ PRO

Bu depo Vercel'e bağlandığında `api/chat.js` otomatik olarak `/api/chat` adresinde sunucu fonksiyonu olur.

## Vercel ayarları

Vercel projesinde **Settings → Environment Variables** bölümüne şu iki değişkeni ekleyin:

- `OPENAI_API_KEY`: OpenAI API anahtarı (Secret; hiçbir zaman Android uygulamasına veya GitHub'a koymayın).
- `OPENAI_MODEL`: OpenAI API hesabınızda kullanılabilir bir model adı.

Değişkenleri ekledikten sonra **Redeploy** yapın.

## İstek

`POST https://PROJE-ADRESINIZ/api/chat`

```json
{ "message": "Canlı maçları nereden görebilirim?" }
```

Başarılı yanıt:

```json
{ "answer": "Maçlar sekmesinden güncel fikstürü görebilirsin." }
```

## Güvenlik ve yayın öncesi

- API anahtarı yalnızca Vercel sunucu ortamında tutulur.
- İstek başına mesaj uzunluğu 4000 karakterle sınırlıdır.
- OpenAI Responses API isteğinde `store: false` kullanılır.
- Asistan bahis kuponu, oran veya bahis tahmini üretmeyecek şekilde yönlendirilir.
- Bu temel uç nokta henüz kullanıcı kimlik doğrulaması veya kalıcı hız sınırlaması içermez. Halka açık kullanıma açmadan önce Vercel Firewall / WAF veya güvenilir bir rate-limit servisi ve kötüye kullanım koruması ekleyin.
- Android uygulamasına bağlamak için Vercel dağıtımından sonra oluşan proje adresi gerekir.

Bu API, Vercel hesabına henüz dağıtılmadı. Dağıtım ve OpenAI anahtarı ekleme işlemleri Vercel hesabı sahibinin onayını gerektirir.
