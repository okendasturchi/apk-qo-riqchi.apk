# APK QO‘RIQCHI — Product Requirements Document (PRD)

## 1. Mahsulot Haqida
**APK QO‘RIQCHI** — Android qurilmalari uchun mustaqil, offline-first va maxfiylikka yo‘naltirilgan APK va o‘rnatilgan ilovalar xavfsizligi tahlilchisi.

### Maqsad
Foydalanuvchilarga Telegram, brauzerlar yoki boshqa manbalardan yuklab olingan APK fayllarni o‘rnatishdan oldin hamda qurilmadagi mavjud launcher ilovalarni ruxsatlar, imzo sertifikati va xesh belgilari bo‘yicha shaffof tahlil qilish imkonini berish.

## 2. Raqobatchi Tahlili (`com.baxtiyorov.security`)
- **O‘xshash vazifalar**: APK fayl skanerlash, o‘rnatilgan ilovalar ruxsatlarini tahlil qilish, xavfsizlik xabarnomalari.
- **APK QO‘RIQCHI ustunliklari**:
  - `QUERY_ALL_PACKAGES` va `MANAGE_EXTERNAL_STORAGE` o‘rniga Play-safe `<queries>` va Storage Access Framework (SAF) ishlatadi.
  - 0–100 balli tushuntiriladigan Risk Engine: har bir signal uchun dalil, izoh va ishonch darajasi.
  - Zamonaviy Dark Cybersecurity Cockpit + Light Mode + 3 til (O‘zbekcha, Русский, English).
  - Barcha ma’lumotlar qurilmaning o‘zida (Room/SQLite) saqlanadi; hech qanday serverga fayl yuborilmaydi.

## 3. Asosiy Funksional Talablar (MVP)
1. **Onboarding & Localization**: 3 tilda (UZ default, RU, EN) til tanlash, 4 bosqichli onboarding va just-in-time ruxsat tushuntirishi.
2. **Tactical Security Dashboard**: Real 0–100 xavfsizlik balli, o‘rnatilgan ilovalar/APK/shubhali/xavf statistikasi, tezkor amallar, xavfsizlik holati, oxirgi tekshiruvlar va tavsiyalar.
3. **Full Device Scan**: 6 bosqichli (Installed Apps, Permissions, APK Cache, Signatures, Device Security, Risk Assessment) jonli, bekor qilinadigan skan.
4. **APK & Folder Scanner**: SAF `OpenDocument` / `OpenDocumentTree` orqali `.apk` tahlili (format, hajm, SHA-256, package, version, SDK, imzo sertifikati, ruxsatlar, mahalliy tahdidlar bazasi).
5. **Installed Apps & Permission Analyzer**: Launcher ilovalar ro‘yxati, qidiruv/filtr/saralash, ilova tafsilotlari, 11 toifa bo‘yicha ruxsatlar auditi.
6. **History, Device Security, Monitor & Privacy Center**: Room tarixi, JSON hisobot eksporti, qurilma xavfsizligi inspeksiyasi, yangi ilova monitoringi va bir bosishda ma’lumotlarni tozalash.

## 4. Halollik va Cheklovlar
- Ilova o‘zini 100% antivirus yoki Google Play Protect o‘rnini bosuvchi sifatida ko‘rsatmaydi.
- `SAFE` natijasi yoki mahalliy bazada xesh topilmasligi mutlaq xavfsizlik kafolati emas.
- `UNKNOWN` holati hech qachon `SAFE` deb ko‘rsatilmaydi.
