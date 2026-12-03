# APK QO‘RIQCHI — Technical Architecture

## 1. Qatlamli Arxitektura (Native Kotlin + Jetpack Compose)

```text
Jetpack Compose UI (Material 3 + UZ/RU/EN Localization + Adaptive Layout)
        ↓ StateFlow / Unidirectional Actions
ViewModel Layer (MainViewModel / Screen StateHolders)
        ↓ Repository & Security Facade
Kotlin Security Engine (com.example.security.*)
  ├── ApkAnalyzer        (PackageArchiveInfo + ZIP/Manifest header check)
  ├── HashEngine         (Streaming SHA-256 via MessageDigest)
  ├── SignatureAnalyzer  (SigningInfo / PackageInfo SHA-256 cert fingerprint)
  ├── PermissionAnalyzer (11 privacy categories & dangerous combos)
  ├── AppInventory       (Play-safe launcher PackageManager queries)
  ├── FileScanner        (SAF OpenDocumentTree recursive/folder APK listing)
  ├── RiskEngine         (0–100 explainable scoring + confidence + evidence)
  ├── DeviceInspector    (OS version, security patch, ADB/debug checks)
  └── SecurityModule     (Unified async orchestrator on Dispatchers.IO)
        ↓
Local Persistence Layer
  ├── SecurityDatabase (Room + KSP: 8 tables, indexed queries, transactions)
  └── PreferencesStore (DataStore: theme, language, onboarding, monitor flags)
```

## 2. Package Visibility va Scoped Storage
- `AndroidManifest.xml` da `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) orqali Android 11+ (API 30+) tizimlarida `QUERY_ALL_PACKAGES` ruxsatisiz foydalanuvchi ishga tushira oladigan ilovalar tahlil qilinadi.
- Foydalanuvchi tanlagan APK fayllar va papkalar uchun Storage Access Framework (`OpenDocument`, `OpenDocumentTree`, `CreateDocument`, `DocumentsContract.deleteDocument`) ishlatiladi.
- Tahlil jarayonida ContentResolver oqimi vaqtinchalik keshga nusxalanib, `PackageManager.getPackageArchiveInfo` tugashi bilan `finally` blokida xavfsiz o‘chiriladi.

## 3. Concurrency va Performance
- Barcha SHA-256 hisoblash, APK parsing, PackageManager so‘rovlari va Room tranzaksiyalari `Dispatchers.IO` da bajariladi; UI thread hech qachon bloklanmaydi.
- Katta ro‘yxatlar `LazyColumn` da barqaror `key` lar bilan render qilinadi.
