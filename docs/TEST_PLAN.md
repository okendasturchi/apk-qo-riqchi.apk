# APK QO‘RIQCHI — Test Plan

## 1. Test Scope
- **HashEngine**: Empty stream, deterministic SHA-256 output against known NIST test vectors, large buffered stream handling.
- **RiskEngine**: Score bounds (0–100), single-permission non-malicious invariant, dangerous combination escalation, known malicious hash detection, `UNKNOWN` handling.
- **ApkAnalyzer**: Invalid/corrupted non-ZIP header rejection, clean error handling on unreadable URIs.
- **PermissionAnalyzer**: Classification across 11 privacy categories and combination rule detection.
- **SecurityDatabase (Robolectric + Room)**: Insert/query/filter/clear across `scan_history`, `apk_reports`, `threat_hashes`, and `notifications`.
- **UI Flows (Robolectric + Compose Test)**: Language selection, onboarding progression, dashboard telemetry rendering, and navigation `testTag` assertions.

## 2. Execution
Run local JVM & Robolectric tests via:
`gradle :app:testDebugUnitTest`
