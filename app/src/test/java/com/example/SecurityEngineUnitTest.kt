package com.example

import android.Manifest
import com.example.security.engine.HashEngine
import com.example.security.engine.PermissionAnalyzer
import com.example.security.engine.RiskEngine
import com.example.security.engine.RiskEvaluationInput
import com.example.security.model.ConfidenceLevel
import com.example.security.model.PermissionCategory
import com.example.security.model.RiskLevel
import com.example.security.model.ScanVerdict
import com.example.security.model.SignatureInfoResult
import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityEngineUnitTest {

  private val validSig =
    SignatureInfoResult(
      isSigned = true,
      isDebugCertificate = false,
      sha256Fingerprint = "AA:BB:CC",
      subjectDn = "CN=Release",
      issuerDn = "CN=Release",
      statusLabel = "VALID_SIGNED"
    )

  @Test
  fun `hash engine computes standard SHA-256 vectors and handles empty input`() {
    val abcHash = HashEngine.sha256(ByteArrayInputStream("abc".toByteArray()))
    assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", abcHash)

    val emptyHash = HashEngine.sha256(ByteArray(0))
    assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", emptyHash)
  }

  @Test
  fun `hash engine validates zip magic bytes`() {
    assertTrue(HashEngine.hasZipMagicBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
    assertFalse(HashEngine.hasZipMagicBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03)))
    assertFalse(HashEngine.hasZipMagicBytes(byteArrayOf(0x50, 0x4B)))
  }

  @Test
  fun `single sensitive permission never flags app as malicious`() {
    val result =
      RiskEngine.evaluate(
        RiskEvaluationInput(
          signatureInfo = validSig,
          permissions = listOf(Manifest.permission.CAMERA),
          targetSdk = 35,
          isDebuggable = false
        )
      )
    assertEquals(ScanVerdict.SAFE, result.verdict)
    assertEquals(RiskLevel.LOW, result.riskLevel)
    assertTrue(result.score < 20)
  }

  @Test
  fun `dangerous permission combo + unsigned escalates risk score`() {
    val result =
      RiskEngine.evaluate(
        RiskEvaluationInput(
          signatureInfo = validSig.copy(isSigned = false),
          permissions =
            listOf(
              Manifest.permission.READ_SMS,
              Manifest.permission.SYSTEM_ALERT_WINDOW,
              Manifest.permission.REQUEST_INSTALL_PACKAGES
            ),
          targetSdk = 24,
          isDebuggable = true
        )
      )
    assertTrue(result.score >= 75)
    assertEquals(RiskLevel.CRITICAL, result.riskLevel)
    assertEquals(ScanVerdict.MALICIOUS, result.verdict)
    assertTrue(result.evidence.any { it.ruleId == "RULE_SMS_OVERLAY_COMBO" })
  }

  @Test
  fun `known malicious hash produces high confidence malicious verdict`() {
    val result =
      RiskEngine.evaluate(
        RiskEvaluationInput(
          knownThreatFamily = "EICAR-Test",
          signatureInfo = validSig,
          permissions = emptyList(),
          targetSdk = 34,
          isDebuggable = false
        )
      )
    assertEquals(ScanVerdict.MALICIOUS, result.verdict)
    assertEquals(RiskLevel.CRITICAL, result.riskLevel)
    assertEquals(ConfidenceLevel.HIGH, result.confidence)
  }

  @Test
  fun `incomplete metadata stays UNKNOWN and never SAFE`() {
    val result =
      RiskEngine.evaluate(
        RiskEvaluationInput(
          signatureInfo = validSig.copy(isSigned = false),
          permissions = emptyList(),
          targetSdk = 0,
          isDebuggable = false,
          isParseIncomplete = true
        )
      )
    assertEquals(ScanVerdict.UNKNOWN, result.verdict)
    assertEquals(RiskLevel.UNKNOWN, result.riskLevel)
  }

  @Test
  fun `permission analyzer categorizes and detects combinations`() {
    assertEquals(PermissionCategory.CAMERA, PermissionAnalyzer.categorize(Manifest.permission.CAMERA))
    assertEquals(PermissionCategory.SMS, PermissionAnalyzer.categorize(Manifest.permission.READ_SMS))
    assertEquals(
      PermissionCategory.OVERLAY,
      PermissionAnalyzer.categorize(Manifest.permission.SYSTEM_ALERT_WINDOW)
    )
    assertTrue(
      PermissionAnalyzer.hasHighRiskCombination(
        listOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.SYSTEM_ALERT_WINDOW)
      )
    )
    assertFalse(PermissionAnalyzer.hasHighRiskCombination(listOf(Manifest.permission.CAMERA)))
  }

  @Test
  fun `accessibility plus overlay triggers high risk combination`() {
    val result =
      RiskEngine.evaluate(
        RiskEvaluationInput(
          signatureInfo = validSig,
          permissions =
            listOf(
              Manifest.permission.BIND_ACCESSIBILITY_SERVICE,
              Manifest.permission.SYSTEM_ALERT_WINDOW,
              Manifest.permission.REQUEST_INSTALL_PACKAGES
            ),
          targetSdk = 34,
          isDebuggable = false
        )
      )
    assertTrue(result.score >= 35)
    assertEquals(ScanVerdict.SUSPICIOUS, result.verdict)
    assertTrue(result.evidence.any { it.ruleId == "RULE_SMS_OVERLAY_COMBO" })

    val sideloaded =
      RiskEngine.evaluate(
        RiskEvaluationInput(
          signatureInfo = validSig,
          permissions =
            listOf(
              Manifest.permission.BIND_ACCESSIBILITY_SERVICE,
              Manifest.permission.SYSTEM_ALERT_WINDOW
            ),
          targetSdk = 34,
          isDebuggable = true,
          isUnknownOrigin = true
        )
      )
    assertTrue(sideloaded.score >= 50)
    assertEquals(RiskLevel.HIGH, sideloaded.riskLevel)
  }

  @Test
  fun `all supported languages include self app verification, stage labels, and simplified 3-tab strings`() {
    com.example.data.local.AppLanguage.entries.forEach { lang ->
      val strings = com.example.ui.localization.getAppStrings(lang)
      assertTrue(strings.selfAppBadge.isNotBlank())
      assertTrue(strings.navApps.isNotBlank())
      assertTrue(strings.navScan.isNotBlank())
      assertTrue(strings.navStorage.isNotBlank())
      assertTrue(strings.storageBlockedApks.isNotBlank())
      assertTrue(strings.storageDeletedApks.isNotBlank())
      assertTrue(strings.deleteApkBtn.isNotBlank())
      assertTrue(strings.evidenceMap.containsKey("ev_self_verified_title"))
      com.example.security.model.FullScanStageId.entries.forEach { stage ->
        assertTrue(strings.stageLabels.containsKey(stage))
      }
    }
  }

  @Test
  fun `app inventory excludes android system services and keeps user apps`() {
    // Android internal services / verifiers must be excluded
    assertFalse(
      com.example.security.engine.AppInventory.shouldIncludePackage(
        packageName = "com.google.android.safetycore",
        isSelfApp = false,
        isSystemApp = true,
        hasLauncherActivity = false,
        hasCode = true,
        isEnabled = true,
        appName = "Android System SafetyCore"
      )
    )
    assertFalse(
      com.example.security.engine.AppInventory.shouldIncludePackage(
        packageName = "com.google.android.contactkeys",
        isSelfApp = false,
        isSystemApp = true,
        hasLauncherActivity = true,
        hasCode = true,
        isEnabled = true,
        appName = "Android System Key Verifier"
      )
    )
    assertFalse(
      com.example.security.engine.AppInventory.shouldIncludePackage(
        packageName = "com.android.settings",
        isSelfApp = false,
        isSystemApp = true,
        hasLauncherActivity = true,
        hasCode = true,
        isEnabled = true,
        appName = "Settings"
      )
    )
    assertFalse(
      com.example.security.engine.AppInventory.shouldIncludePackage(
        packageName = "com.google.android.gms",
        isSelfApp = false,
        isSystemApp = true,
        hasLauncherActivity = true,
        hasCode = true,
        isEnabled = true,
        appName = "Google Play Services"
      )
    )

    // User-installed apps (including iconless sideloaded APKs) and self app must be included
    assertTrue(
      com.example.security.engine.AppInventory.shouldIncludePackage(
        packageName = "org.telegram.messenger",
        isSelfApp = false,
        isSystemApp = false,
        hasLauncherActivity = true,
        hasCode = true,
        isEnabled = true,
        appName = "Telegram"
      )
    )
    assertTrue(
      com.example.security.engine.AppInventory.shouldIncludePackage(
        packageName = "com.hidden.sideloaded.apk",
        isSelfApp = false,
        isSystemApp = false,
        hasLauncherActivity = false,
        hasCode = true,
        isEnabled = true,
        appName = "Hidden Sideload"
      )
    )
    assertTrue(
      com.example.security.engine.AppInventory.shouldIncludePackage(
        packageName = "com.aistudio.apkqoriqchi.mzxkqr",
        isSelfApp = true,
        isSystemApp = false,
        hasLauncherActivity = true,
        hasCode = true,
        isEnabled = true,
        appName = "APK Qo‘riqchi"
      )
    )
  }
}
