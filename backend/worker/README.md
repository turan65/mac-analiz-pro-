# MAÇ ANALİZ PRO — Güvenli AI asistan sunucusu

Bu klasör, Android uygulamasındaki destek sohbeti için Cloudflare Worker tabanlı sunucu iskeletidir.

## Güvenlik

- OpenAI API anahtarı Android uygulamasına veya Git deposuna EKLENMEZ.
- Anahtar yalnızca Cloudflare Worker secret olarak tanımlanır.
- İstek gövdesi 4000 karakterle sınırlıdır.
- API yanıtları `store: false` ile istenir.
- Asistan bahis kuponu, oran veya bahis tahmini üretmemesi için sınırlandırılmıştır.

## Kurulum

1. Cloudflare hesabında Workers & Pages bölümünden yeni bir Worker oluşturun.
2. Bu klasörü Wrangler ile dağıtın: `npx wrangler deploy`.
3. Anahtarı güvenli şekilde ekleyin: `npx wrangler secret put OPENAI_API_KEY`.
4. Worker adresini Android istemcisinin yapılandırmasına ekleyin.
5. Cloudflare tarafında üretim öncesi istek başına hız sınırı ve kötüye kullanım koruması etkinleştirin.

Model varsayılanı `gpt-6.2-astra`; hesabınızda kullanılabilir model adını `OPENAI_MODEL` değişkeniyle değiştirebilirsiniz.

## API

POST `/`

```json
{ "message": "Uygulamada canlı maçları nereden görebilirim?" }
```

Başarılı yanıt:

```json
{ "answer": "Maçlar sekmesinden güncel fikstürü görebilirsin..." }
```

Bu sunucu henüz dağıtılmamıştır. Cloudflare hesabı, OpenAI API erişimi ve secret kurulumu tamamlanmadan uygulamada gerçek AI sohbeti çalışmaz.
