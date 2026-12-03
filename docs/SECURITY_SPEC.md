# APK QO‘RIQCHI — Security & Privacy Specification

## 1. Privacy Guarantees
- **100% Local Processing**: No APK bytes, app lists, SHA-256 hashes, or device identifiers leave the device.
- **No Cloud Account / No Telemetry**: Zero analytics SDKs, zero tracking, `android:allowBackup="false"`.
- **Minimal Permissions**: No `QUERY_ALL_PACKAGES`, no `READ_EXTERNAL_STORAGE`, no `MANAGE_EXTERNAL_STORAGE`, no `REQUEST_INSTALL_PACKAGES`, no `AccessibilityService` required.
- **User Consent**: Files are never deleted or modified without an explicit confirmation sheet (`DocumentsContract.deleteDocument`).
- **Safe Logging**: Sensitive paths or personal data are never written to Android logs.

## 2. Risk Engine Principles
- Scoring range `0–100`: `0–19 LOW`, `20–49 MEDIUM`, `50–74 HIGH`, `75–100 CRITICAL`.
- A single permission alone never marks an app as `MALICIOUS`.
- High-confidence signals: known malicious SHA-256 match in `threat_hashes`, unsigned/corrupted APK signature, debug certificate in release-like packages, dangerous permission combinations (e.g., `READ_SMS` + `RECEIVE_SMS` + `SYSTEM_ALERT_WINDOW` + `REQUEST_INSTALL_PACKAGES`), low `targetSdkVersion` (< 26), or cleartext/debuggable flags.
- Absence of a threat-DB match never guarantees absolute safety.

## 3. Local Database Integrity
- Room database (`security_db`) stores versioned `threat_hashes` and `security_rules` tracked in `database_versions` with SHA-256 ruleset checksum metadata ready for future signed offline updates.
