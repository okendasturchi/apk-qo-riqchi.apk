# APK QO‘RIQCHI

**APK QO‘RIQCHI** — Android qurilmalari uchun offline-first, maxfiylikni birinchi o‘ringa qo‘yadigan APK fayllar, o‘rnatilgan ilovalar, ruxsatlar va qurilma xavfsizligi tahlilchisi.

## Asosiy Imkoniyatlar
- **Tactical Security Cockpit**: Real telemetriya asosida 0–100 xavfsizlik balli va tezkor tahlil.
- **APK va Papka Skaneri (SAF)**: Storage Access Framework orqali `.apk` fayl formati, SHA-256 xeshi, imzo sertifikati, manifest, SDK versiyalari va ruxsatlar tahlili.
- **O‘rnatilgan Ilovalar va Ruxsatlar Tahlilchisi**: Play-safe `<queries>` orqali launcher ilovalar ro‘yxati, qidiruv/filtr/saralash va 11 toifa bo‘yicha ruxsatlar auditi.
- **Dalillarga Asoslangan Risk Engine**: Har bir natija (`SAFE`, `SUSPICIOUS`, `MALICIOUS`, `UNKNOWN`) texnik dalillar bilan tushuntiriladi.
- **3 Til va 2 Mavzu**: O‘zbekcha (default), Русский, English; Dark Mode (asosiy) va Light Mode.
- **100% Lokal Baza**: Room (SQLite) va DataStore — internet va akkaunt talab qilinmaydi.

## Ma’lum Cheklovlar (Android Platform)
- Google Play siyosatiga muvofiq `QUERY_ALL_PACKAGES` ishlatilmaydi; faqat ishga tushiriladigan (launcher) ilovalar ko‘rinadi.
- `SAFE` natijasi yoki mahalliy tahdid bazasida topilmaslik mutlaq xavfsizlik kafolati emas.

Hujjatlar `docs/` katalogida joylashgan (`PRD.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `UX_SPEC.md`, `SECURITY_SPEC.md`, `TEST_PLAN.md`, `RELEASE_CHECKLIST.md`).
