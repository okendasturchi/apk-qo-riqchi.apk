package com.example.security.engine

import android.Manifest
import com.example.security.model.ConfidenceLevel
import com.example.security.model.RiskAssessment
import com.example.security.model.RiskEvidence
import com.example.security.model.RiskLevel
import com.example.security.model.ScanVerdict
import com.example.security.model.SignatureInfoResult

data class RiskEvaluationInput(
  val knownThreatFamily: String? = null,
  val signatureInfo: SignatureInfoResult,
  val permissions: List<String>,
  val targetSdk: Int,
  val isDebuggable: Boolean,
  val isUnknownOrigin: Boolean = false,
  val isSystemApp: Boolean = false,
  val isParseIncomplete: Boolean = false
)

object RiskEngine {

  fun evaluate(input: RiskEvaluationInput): RiskAssessment {
    if (input.isParseIncomplete) {
      return RiskAssessment(
        score = 50,
        riskLevel = RiskLevel.UNKNOWN,
        verdict = ScanVerdict.UNKNOWN,
        confidence = ConfidenceLevel.LOW,
        evidence = listOf(
          RiskEvidence(
            ruleId = "RULE_INCOMPLETE_METADATA",
            titleKey = "ev_incomplete_title",
            explanationKey = "ev_incomplete_desc",
            severity = RiskLevel.UNKNOWN,
            weight = 0
          )
        )
      )
    }

    val evidence = mutableListOf<RiskEvidence>()
    var score = 0

    // 1. Known Threat Hash Match (Highest Confidence Signal)
    if (!input.knownThreatFamily.isNullOrBlank()) {
      score += 90
      evidence += RiskEvidence(
        ruleId = "RULE_KNOWN_HASH",
        titleKey = "ev_known_hash_title",
        explanationKey = "ev_known_hash_desc",
        detailValue = input.knownThreatFamily,
        severity = RiskLevel.CRITICAL,
        weight = 90
      )
    } else {
      evidence += RiskEvidence(
        ruleId = "RULE_HASH_NOT_IN_LOCAL_DB",
        titleKey = "ev_no_hash_match_title",
        explanationKey = "ev_no_hash_match_desc",
        severity = RiskLevel.LOW,
        weight = 0
      )
    }

    // 2. Signature Checks
    if (!input.signatureInfo.isSigned) {
      score += 35
      evidence += RiskEvidence(
        ruleId = "RULE_UNSIGNED_APK",
        titleKey = "ev_unsigned_title",
        explanationKey = "ev_unsigned_desc",
        severity = RiskLevel.HIGH,
        weight = 35
      )
    } else if (input.signatureInfo.isDebugCertificate && !input.isSystemApp) {
      score += 25
      evidence += RiskEvidence(
        ruleId = "RULE_DEBUG_CERT",
        titleKey = "ev_debug_cert_title",
        explanationKey = "ev_debug_cert_desc",
        severity = RiskLevel.MEDIUM,
        weight = 25
      )
    } else {
      evidence += RiskEvidence(
        ruleId = "RULE_SIGNATURE_VALID",
        titleKey = "ev_sig_valid_title",
        explanationKey = "ev_sig_valid_desc",
        severity = RiskLevel.LOW,
        weight = 0
      )
    }

    // 3. Dangerous Permission Combinations (Never penalize a single permission alone)
    val dangerous = PermissionAnalyzer.filterDangerous(input.permissions)
    if (PermissionAnalyzer.hasHighRiskCombination(input.permissions) && !input.isSystemApp) {
      score += 35
      evidence += RiskEvidence(
        ruleId = "RULE_SMS_OVERLAY_COMBO",
        titleKey = "ev_perm_combo_title",
        explanationKey = "ev_perm_combo_desc",
        detailValue = dangerous.take(4).joinToString(", ") { PermissionAnalyzer.shortName(it) },
        severity = RiskLevel.HIGH,
        weight = 35
      )
    } else if (dangerous.size >= 5 && !input.isSystemApp) {
      score += 18
      evidence += RiskEvidence(
        ruleId = "RULE_MANY_SENSITIVE_PERMS",
        titleKey = "ev_many_perms_title",
        explanationKey = "ev_many_perms_desc",
        detailValue = dangerous.size.toString(),
        severity = RiskLevel.MEDIUM,
        weight = 18
      )
    } else if (Manifest.permission.REQUEST_INSTALL_PACKAGES in input.permissions && !input.isSystemApp) {
      score += 12
      evidence += RiskEvidence(
        ruleId = "RULE_INSTALL_CAPABILITY",
        titleKey = "ev_install_perm_title",
        explanationKey = "ev_install_perm_desc",
        severity = RiskLevel.MEDIUM,
        weight = 12
      )
    }

    // 4. Manifest & SDK Configuration
    if (input.isDebuggable && !input.isSystemApp) {
      score += 20
      evidence += RiskEvidence(
        ruleId = "RULE_DEBUGGABLE_FLAG",
        titleKey = "ev_debuggable_title",
        explanationKey = "ev_debuggable_desc",
        severity = RiskLevel.MEDIUM,
        weight = 20
      )
    }

    if (input.targetSdk in 1..25 && !input.isSystemApp) {
      score += 15
      evidence += RiskEvidence(
        ruleId = "RULE_LOW_TARGET_SDK",
        titleKey = "ev_low_sdk_title",
        explanationKey = "ev_low_sdk_desc",
        detailValue = input.targetSdk.toString(),
        severity = RiskLevel.MEDIUM,
        weight = 15
      )
    }

    if (input.isUnknownOrigin && !input.isSystemApp) {
      score += 10
      evidence += RiskEvidence(
        ruleId = "RULE_UNKNOWN_INSTALLER",
        titleKey = "ev_unknown_source_title",
        explanationKey = "ev_unknown_source_desc",
        severity = RiskLevel.MEDIUM,
        weight = 10
      )
    }

    val clampedScore = score.coerceIn(0, 100)
    val riskLevel = scoreToRiskLevel(clampedScore)
    val verdict =
      when {
        !input.knownThreatFamily.isNullOrBlank() || clampedScore >= 75 -> ScanVerdict.MALICIOUS
        clampedScore >= 20 -> ScanVerdict.SUSPICIOUS
        else -> ScanVerdict.SAFE
      }

    val confidence =
      when {
        !input.knownThreatFamily.isNullOrBlank() -> ConfidenceLevel.HIGH
        input.signatureInfo.isSigned && input.permissions.isNotEmpty() -> ConfidenceLevel.HIGH
        input.signatureInfo.isSigned -> ConfidenceLevel.MEDIUM
        else -> ConfidenceLevel.LOW
      }

    return RiskAssessment(
      score = clampedScore,
      riskLevel = riskLevel,
      verdict = verdict,
      confidence = confidence,
      evidence = evidence
    )
  }

  fun scoreToRiskLevel(score: Int): RiskLevel =
    when {
      score >= 75 -> RiskLevel.CRITICAL
      score >= 50 -> RiskLevel.HIGH
      score >= 20 -> RiskLevel.MEDIUM
      else -> RiskLevel.LOW
    }
}
