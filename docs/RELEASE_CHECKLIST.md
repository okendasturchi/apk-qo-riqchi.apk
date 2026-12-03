# APK QO‘RIQCHI — Release Checklist

- [x] Unique `applicationId` configured (`com.aistudio.apkqoriqchi.mzxkqr`)
- [x] Custom adaptive launcher icon + density PNGs generated
- [x] Inter & JetBrains Mono fonts bundled in `res/font/`
- [x] Play-safe `<queries>` and SAF used instead of `QUERY_ALL_PACKAGES` / `READ_EXTERNAL_STORAGE`
- [x] `allowBackup="false"` and zero external network calls enforced
- [x] All 3 languages (O‘zbekcha, Русский, English) verified across screens
- [x] Dark & Light modes tested with semantic non-color-only risk badges
- [x] `48.dp` minimum touch targets and `testTag` identifiers applied
- [x] Honest disclaimers: `SAFE` != 100% guarantee, `UNKNOWN` != `SAFE`
- [ ] Run `compile_applet` and `gradle :app:testDebugUnitTest` cleanly before release
